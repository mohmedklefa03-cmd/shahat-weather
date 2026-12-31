package ly.nidaa.app.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.net.Uri
import androidx.core.app.NotificationCompat
import ly.nidaa.app.MainActivity
import ly.nidaa.app.R
import ly.nidaa.app.data.cities.LibyaCities
import ly.nidaa.app.data.model.IqamaAlertMode
import ly.nidaa.app.data.model.Prayer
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
    const val CH_IQAMA_SOUND = "nidaa_iqama_sound"
    const val CH_IQAMA_VIBRATE = "nidaa_iqama_vibrate"
    const val CH_IQAMA_SILENT = "nidaa_iqama_silent"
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

        val notifAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val softChimeUri = Uri.parse("android.resource://${context.packageName}/${R.raw.soft_chime}")

        val chFirstFajr = NotificationChannel(
            CH_FAJR_FIRST,
            "الأذان الأول للفجر",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "تنبيه مستقل للأذان الأول قبل الفجر"
            enableVibration(true)
            setSound(null, alarmAttrs)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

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

        val chPrayers = NotificationChannel(
            CH_PRAYERS,
            "أذان الصلوات",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "تنبيهات الظهر/الجمعة والعصر والمغرب والعشاء"
            enableVibration(true)
            setSound(null, alarmAttrs)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val chReminders = NotificationChannel(
            CH_REMINDERS,
            "تذكير قبل الأذان والجمعة",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "تذكير هادئ قبل دخول وقت الصلاة أو قبل صلاة الجمعة"
            enableVibration(true)
            setSound(softChimeUri, notifAttrs)
        }

        val chIqamaSound = NotificationChannel(
            CH_IQAMA_SOUND,
            "منبه الإقامة (صوت خفيف)",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "تنبيه صوتي هادئ لإقامة الصلاة بعد الأذان"
            enableVibration(true)
            setSound(softChimeUri, notifAttrs)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val chIqamaVibrate = NotificationChannel(
            CH_IQAMA_VIBRATE,
            "منبه الإقامة (اهتزاز)",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "تنبيه اهتزاز فقط عند موعد إقامة الصلاة"
            enableVibration(true)
            setSound(null, notifAttrs)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val chIqamaSilent = NotificationChannel(
            CH_IQAMA_SILENT,
            "منبه الإقامة (صامت)",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "إشعار صامت عند موعد إقامة الصلاة"
            enableVibration(false)
            setSound(null, notifAttrs)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val chSunnah = NotificationChannel(
            CH_SUNNAH,
            "التذكيرات السننية",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "سورة الكهف، قيام الليل، الإثنين والخميس، الأيام البيض، عاشوراء وعرفة"
            enableVibration(false)
        }

        val chLive = NotificationChannel(
            CH_LIVE_ONGOING,
            "الإشعار الدائم ومواقيت اليوم",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "إشعار دائم اختياري يعرض الصلاة القادمة ومواقيت اليوم"
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        nm.createNotificationChannels(
            listOf(
                chFirstFajr, chSecondFajr, chPrayers, chReminders,
                chIqamaSound, chIqamaVibrate, chIqamaSilent,
                chSunnah, chLive
            )
        )
    }

    fun iqamaChannelFor(mode: IqamaAlertMode): String = when (mode) {
        IqamaAlertMode.SOFT_SOUND -> CH_IQAMA_SOUND
        IqamaAlertMode.VIBRATE -> CH_IQAMA_VIBRATE
        IqamaAlertMode.SILENT -> CH_IQAMA_SILENT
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
            .setColor(0xFFF2C96B.toInt())
            .build()
        runCatching { nm.notify(notifId, notif) }
    }

    /**
     * Ongoing status-bar notification using standard NotificationCompat for safe Live Updates fallback
     * on compileSdk 35 without any unresolved platform references.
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
        val activeIqama = PrayerTimeCalculator.activeIqama(now, todayTimes, settings)
        val next = PrayerTimeCalculator.nextPrayer(now, todayTimes, tomorrowTimes)
        val hijri = HijriCalendar.fromGregorian(today, settings.hijriOffsetDays)

        val pattern = if (settings.use24HourFormat) "HH:mm" else "hh:mm a"
        val fmt = DateTimeFormatter.ofPattern(pattern, Locale.ENGLISH)

        val title: String
        val progress: Int
        if (activeIqama != null) {
            val minsLeft = ((activeIqama.remainingMillis + 59_999L) / 60_000L).coerceAtLeast(1L)
            title = "إقامة ${activeIqama.label} • ${activeIqama.iqamaTime.format(fmt)} (بعد $minsLeft د)"
            progress = (activeIqama.progressFraction * 100f).toInt().coerceIn(0, 100)
        } else {
            val remMinutes = next.remainingMillis / 60_000L
            val remH = remMinutes / 60L
            val remM = remMinutes % 60L
            val remText = when {
                remH > 0 -> "بعد $remH س $remM د"
                remM > 0 -> "بعد $remM دقيقة"
                else -> "الآن"
            }
            title = "${next.label} • ${next.targetTime.format(fmt)} ($remText)"
            progress = (next.progressFraction * 100f).toInt().coerceIn(0, 100)
        }

        val dhuhrLbl = Prayer.DHUHR.displayNameFor(today)
        val summary = "${city.nameAr} • ${hijri.formatted()}"
        val allTimesLine =
            "فجر ${todayTimes.fajr.format(fmt)} | $dhuhrLbl ${todayTimes.dhuhr.format(fmt)} | " +
                "عصر ${todayTimes.asr.format(fmt)} | مغرب ${todayTimes.maghrib.format(fmt)} | " +
                "عشاء ${todayTimes.isha.format(fmt)}"

        val builder = NotificationCompat.Builder(context, CH_LIVE_ONGOING)
            .setSmallIcon(R.drawable.ic_nidaa_notif)
            .setContentTitle(title)
            .setContentText(allTimesLine)
            .setSubText(summary)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setColor(0xFFF2C96B.toInt())
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openAppPendingIntent(context))
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(
                        "$allTimesLine\nالأذان الأول للفجر: ${todayTimes.fajrFirstAdhan.format(fmt)} • الشروق: ${todayTimes.sunrise.format(fmt)}"
                    )
            )

        if (settings.liveUpdatesEnabled) {
            builder.setProgress(100, progress, false)
        }

        runCatching { nm.notify(NOTIF_ID_LIVE_ONGOING, builder.build()) }
    }
}
