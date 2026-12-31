package ly.nidaa.app.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import ly.nidaa.app.MainActivity
import ly.nidaa.app.R
import ly.nidaa.app.data.cities.LibyaCities
import ly.nidaa.app.data.prefs.NidaaPreferences
import ly.nidaa.app.engine.HijriCalendar
import ly.nidaa.app.engine.PrayerTimeCalculator
import java.time.format.DateTimeFormatter
import java.util.Locale

object NotificationHelper {

    const val CH_FAJR_FIRST = "nidaa_fajr_first_adhan"
    const val CH_FAJR_SECOND = "nidaa_fajr_second_adhan"
    const val CH_PRAYERS = "nidaa_prayers_adhan"
    const val CH_REMINDERS = "nidaa_reminders"
    const val CH_IQAMA = "nidaa_iqama"
    const val CH_SUNNAH = "nidaa_sunnah"
    const val CH_LIVE_ONGOING = "nidaa_live_ongoing"

    const val NOTIF_ID_ADHAN = 1001
    const val NOTIF_ID_LIVE_ONGOING = 2001
    const val NOTIF_ID_REMINDER_BASE = 3000

    fun createChannels(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val alarmAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        // Independent channel & sound for First Fajr Adhan
        val chFirstFajr = NotificationChannel(
            CH_FAJR_FIRST,
            "الأذان الأول للفجر",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "تنبيه مستقل للأذان الأول قبل الفجر"
            enableVibration(true)
            setSound(null, alarmAttrs) // Sound managed by AdhanPlaybackService for custom/flip-to-mute control
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        // Independent channel for Second Fajr Adhan
        val chSecondFajr = NotificationChannel(
            CH_FAJR_SECOND,
            "الأذان الثاني للفجر",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "تنبيه الأذان الثاني (دخول وقت صلاة الفجر)"
            enableVibration(true)
            setSound(null, alarmAttrs)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        // Prayers Adhan channel
        val chPrayers = NotificationChannel(
            CH_PRAYERS,
            "أذان الصلوات",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "تنبيهات الظهر والعصر والمغرب والعشاء"
            enableVibration(true)
            setSound(null, alarmAttrs)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        // Pre-Adhan Reminder channel
        val chReminders = NotificationChannel(
            CH_REMINDERS,
            "تذكير قبل الأذان",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "تذكير هادئ قبل دخول وقت الصلاة"
            enableVibration(true)
            setSound(
                Uri.parse("android.resource://${context.packageName}/${R.raw.soft_chime}"),
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
        }

        // Iqama channel
        val chIqama = NotificationChannel(
            CH_IQAMA,
            "منبه الإقامة",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "تذكير بإقامة الصلاة بعد الأذان"
            enableVibration(true)
            setSound(
                Uri.parse("android.resource://${context.packageName}/${R.raw.soft_chime}"),
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
        }

        // Sunnah reminders channel
        val chSunnah = NotificationChannel(
            CH_SUNNAH,
            "التذكيرات السننية",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "سورة الكهف، قيام الليل، الإثنين والخميس، الأيام البيض، عاشوراء وعرفة"
            enableVibration(false)
        }

        // Ongoing / Android Live Updates channel
        val chLive = NotificationChannel(
            CH_LIVE_ONGOING,
            "التحديثات الحيّة ومواقيت اليوم",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "إشعار دائم اختياري يعرض الصلاة القادمة والخط الزمني"
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        nm.createNotificationChannels(
            listOf(chFirstFajr, chSecondFajr, chPrayers, chReminders, chIqama, chSunnah, chLive)
        )
    }

    fun openAppPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun stopAdhanPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, AdhanActionReceiver::class.java).apply {
            action = AdhanActionReceiver.ACTION_STOP_ADHAN
        }
        return PendingIntent.getBroadcast(
            context,
            10,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun showSimpleNotification(
        context: Context,
        channelId: String,
        notifId: Int,
        title: String,
        body: String
    ) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notif = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_nidaa_notif)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openAppPendingIntent(context))
            .setColor(0xFFE7C278.toInt())
            .build()
        runCatching { nm.notify(notifId, notif) }
    }

    /**
     * Updates or clears the ongoing notification & Android 16/17+ Live Update (FLAG_PROMOTED_ONGOING).
     * Uses reflection on API 36+ so it compiles cleanly with compileSdk 35 while lighting up natively
     * on Android 16/17+ devices, with a rich progress bar fallback on Android 8–15.
     */
    fun updateOngoingLiveNotification(context: Context) {
        val prefs = NidaaPreferences(context)
        val settings = prefs.getCurrentSettings()
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (!settings.ongoingNotificationEnabled) {
            nm.cancel(NOTIF_ID_LIVE_ONGOING)
            return
        }

        val city = LibyaCities.byId(settings.selectedCityId)
        val now = PrayerTimeCalculator.nowInLibya()
        val today = now.toLocalDate()
        val todayTimes = PrayerTimeCalculator.calculate(today, city, settings)
        val tomorrowTimes = PrayerTimeCalculator.calculate(today.plusDays(1), city, settings)
        val next = PrayerTimeCalculator.nextPrayer(now, todayTimes, tomorrowTimes)
        val hijri = HijriCalendar.fromGregorian(today, settings.hijriOffsetDays)

        val pattern = if (settings.use24HourFormat) "HH:mm" else "hh:mm a"
        val fmt = DateTimeFormatter.ofPattern(pattern, Locale.ENGLISH)

        val remMinutes = next.remainingMillis / 60_000L
        val remH = remMinutes / 60L
        val remM = remMinutes % 60L
        val remText = when {
            remH > 0 -> "بعد $remH س $remM د"
            remM > 0 -> "بعد $remM دقيقة"
            else -> "الآن"
        }

        val title = "${next.label} • ${next.targetTime.format(fmt)} ($remText)"
        val summary = "${city.nameAr} • ${hijri.formatted()}"
        val allTimesLine =
            "فجر ${todayTimes.fajr.format(fmt)} | ظهر ${todayTimes.dhuhr.format(fmt)} | " +
                "عصر ${todayTimes.asr.format(fmt)} | مغرب ${todayTimes.maghrib.format(fmt)} | " +
                "عشاء ${todayTimes.isha.format(fmt)}"

        val progress = (next.progressFraction * 100f).toInt().coerceIn(0, 100)

        val builder = Notification.Builder(context, CH_LIVE_ONGOING)
            .setSmallIcon(R.drawable.ic_nidaa_notif)
            .setContentTitle(title)
            .setContentText(allTimesLine)
            .setSubText(summary)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setColor(0xFFE7C278.toInt())
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setCategory(Notification.CATEGORY_PROGRESS)
            .setContentIntent(openAppPendingIntent(context))
            .setStyle(
                Notification.BigTextStyle()
                    .bigText("$allTimesLine\nالأذان الأول للفجر: ${todayTimes.fajrFirstAdhan.format(fmt)}")
            )

        val liveApplied = if (settings.liveUpdatesEnabled && Build.VERSION.SDK_INT >= 36) {
            applyAndroid16LiveUpdateStyle(builder, progress)
        } else {
            false
        }

        if (!liveApplied) {
            builder.setProgress(100, progress, false)
        }

        val notification = builder.build()

        // Apply FLAG_PROMOTED_ONGOING reflectively when present on Android 16/17+
        if (settings.liveUpdatesEnabled && Build.VERSION.SDK_INT >= 36) {
            runCatching {
                val field = Notification::class.java.getField("FLAG_PROMOTED_ONGOING")
                val flag = field.getInt(null)
                notification.flags = notification.flags or flag
            }
        }

        runCatching { nm.notify(NOTIF_ID_LIVE_ONGOING, notification) }
    }

    private fun applyAndroid16LiveUpdateStyle(
        builder: Notification.Builder,
        progress: Int
    ): Boolean {
        return runCatching {
            val reqMethod = builder.javaClass.getMethod("setRequestPromotedOngoing", Boolean::class.javaPrimitiveType)
            reqMethod.invoke(builder, true)
            val progressStyleClass = Class.forName("android.app.Notification\$ProgressStyle")
            val styleInstance = progressStyleClass.getDeclaredConstructor().newInstance()
            progressStyleClass.getMethod("setProgress", Int::class.javaPrimitiveType)
                .invoke(styleInstance, progress)
            builder.setStyle(styleInstance as Notification.Style)
            true
        }.getOrDefault(false)
    }
}
