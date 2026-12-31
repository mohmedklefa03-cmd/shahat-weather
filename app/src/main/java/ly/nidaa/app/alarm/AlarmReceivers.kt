package ly.nidaa.app.alarm

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import androidx.core.content.ContextCompat
import ly.nidaa.app.data.prefs.NidaaPreferences
import ly.nidaa.app.engine.PrayerTimeCalculator
import ly.nidaa.app.widget.WidgetUpdater

class AdhanAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        NotificationHelper.createChannels(context)

        val kind = intent.getStringExtra(EXTRA_KIND) ?: return
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "حان وقت الصلاة"
        val body = intent.getStringExtra(EXTRA_BODY) ?: "نداء"
        val channelId = intent.getStringExtra(EXTRA_CHANNEL_ID) ?: NotificationHelper.CH_PRAYERS
        val soundType = intent.getStringExtra(EXTRA_SOUND_TYPE) ?: ""
        val customUri = intent.getStringExtra(EXTRA_CUSTOM_URI)

        when (kind) {
            AlarmScheduler.KIND_FIRST_FAJR,
            AlarmScheduler.KIND_ADHAN -> {
                val serviceIntent = Intent(context, AdhanPlaybackService::class.java).apply {
                    action = AdhanPlaybackService.ACTION_PLAY
                    putExtra(AdhanPlaybackService.EXTRA_TITLE, title)
                    putExtra(AdhanPlaybackService.EXTRA_BODY, body)
                    putExtra(AdhanPlaybackService.EXTRA_CHANNEL_ID, channelId)
                    putExtra(AdhanPlaybackService.EXTRA_SOUND_TYPE, soundType)
                    putExtra(AdhanPlaybackService.EXTRA_CUSTOM_URI, customUri)
                }
                runCatching { ContextCompat.startForegroundService(context, serviceIntent) }
                    .onFailure {
                        NotificationHelper.showSimpleNotification(
                            context, channelId, NotificationHelper.NOTIF_ID_ADHAN, title, body
                        )
                    }
            }
            AlarmScheduler.KIND_AUTO_SILENT_START -> {
                activateAutoSilentSafely(context)
            }
            AlarmScheduler.KIND_PRE_REMINDER,
            AlarmScheduler.KIND_FRIDAY_EARLY -> {
                NotificationHelper.showSimpleNotification(
                    context, NotificationHelper.CH_REMINDERS,
                    NotificationHelper.NOTIF_ID_REMINDER_BASE + 1, title, body
                )
            }
            AlarmScheduler.KIND_IQAMA -> {
                NotificationHelper.showSimpleNotification(
                    context, channelId,
                    NotificationHelper.NOTIF_ID_REMINDER_BASE + 2, title, body
                )
            }
            AlarmScheduler.KIND_SUNNAH -> {
                NotificationHelper.showSimpleNotification(
                    context, NotificationHelper.CH_SUNNAH,
                    NotificationHelper.NOTIF_ID_REMINDER_BASE + 3, title, body
                )
            }
        }

        // Continuously reschedule today + tomorrow alarms and refresh widgets/ongoing notification
        AlarmScheduler.rescheduleAll(context)
        WidgetUpdater.updateAll(context)
    }

    /**
     * Activates DND Silent Mode for the configured duration (5..45 min, default 15 min)
     * while preserving the user's previous ringer mode.
     * IMPORTANT: If the phone is ALREADY silent before prayer, it will NOT be restored to Normal later.
     */
    private fun activateAutoSilentSafely(context: Context) {
        val prefs = NidaaPreferences(context)
        val settings = prefs.getCurrentSettings()
        if (!settings.autoSilentEnabled) return

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (!nm.isNotificationPolicyAccessGranted) return

        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val currentMode = am.ringerMode

        if (currentMode == AudioManager.RINGER_MODE_SILENT) {
            // Already silent before prayer -> record calm badge window only, do NOT restore to normal
            val until = System.currentTimeMillis() + settings.autoSilentDurationMinutes.coerceIn(5, 45) * 60_000L
            prefs.saveAutoSilentSession(AudioManager.RINGER_MODE_SILENT, until)
            return
        }

        val restoreAtMs = AlarmScheduler.scheduleAutoSilentRestore(
            context,
            settings.autoSilentDurationMinutes
        )
        prefs.saveAutoSilentSession(currentMode, restoreAtMs)
        runCatching { am.ringerMode = AudioManager.RINGER_MODE_SILENT }
    }

    companion object {
        const val EXTRA_KIND = "extra_kind"
        const val EXTRA_PRAYER = "extra_prayer"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_BODY = "extra_body"
        const val EXTRA_CHANNEL_ID = "extra_channel_id"
        const val EXTRA_SOUND_TYPE = "extra_sound_type"
        const val EXTRA_CUSTOM_URI = "extra_custom_uri"
    }
}

class AdhanActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_STOP_ADHAN) {
            AdhanPlaybackService.stop(context)
        }
    }

    companion object {
        const val ACTION_STOP_ADHAN = "ly.nidaa.app.ACTION_STOP_ADHAN_BROADCAST"
    }
}

class AutoSilentRestoreReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prefs = NidaaPreferences(context)
        val previous = prefs.consumePreviousRingerMode() ?: return
        if (previous == AudioManager.RINGER_MODE_SILENT) return

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.isNotificationPolicyAccessGranted) {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            runCatching { am.ringerMode = previous }
        }
    }
}

class LiveUpdateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        NotificationHelper.createChannels(context)
        NotificationHelper.updateOngoingLiveNotification(context)
        WidgetUpdater.updateAll(context)
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        AlarmScheduler.scheduleLiveRefresh(context, am, PrayerTimeCalculator.nowInLibya().plusMinutes(15))
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val valid = action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_LOCKED_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED
        if (!valid) return

        NotificationHelper.createChannels(context)
        AlarmScheduler.rescheduleAll(context)
        WidgetUpdater.updateAll(context)
    }
}
