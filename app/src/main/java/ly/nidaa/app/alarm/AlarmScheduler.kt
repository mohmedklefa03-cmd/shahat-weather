package ly.nidaa.app.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import ly.nidaa.app.data.cities.LibyaCities
import ly.nidaa.app.data.model.AutoSilentTrigger
import ly.nidaa.app.data.model.Prayer
import ly.nidaa.app.data.model.SunnahReminderType
import ly.nidaa.app.data.prefs.NidaaPreferences
import ly.nidaa.app.engine.HijriCalendar
import ly.nidaa.app.engine.PrayerTimeCalculator
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime

object AlarmScheduler {

    const val KIND_FIRST_FAJR = "first_fajr"
    const val KIND_ADHAN = "adhan"
    const val KIND_PRE_REMINDER = "pre_reminder"
    const val KIND_FRIDAY_EARLY = "friday_early"
    const val KIND_IQAMA = "iqama"
    const val KIND_AUTO_SILENT_START = "auto_silent_start"
    const val KIND_SUNNAH = "sunnah"

    fun rescheduleAll(context: Context) {
        val prefs = NidaaPreferences(context)
        val settings = prefs.getCurrentSettings()
        val city = LibyaCities.byId(settings.selectedCityId)
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        cancelKnownAlarms(context, am)

        val now = PrayerTimeCalculator.nowInLibya()
        val today = now.toLocalDate()
        val days = listOf(today, today.plusDays(1))

        days.forEachIndexed { dayIdx, date ->
            val times = PrayerTimeCalculator.calculate(date, city, settings)
            val isFriday = date.dayOfWeek == DayOfWeek.FRIDAY

            // 1) Independent First Adhan for Fajr (calculated relative to manually adjusted Fajr)
            if (settings.firstFajrEnabled && times.fajrFirstAdhan.isAfter(now)) {
                scheduleExact(
                    context = context,
                    am = am,
                    requestCode = 100 + dayIdx,
                    triggerTime = times.fajrFirstAdhan,
                    kind = KIND_FIRST_FAJR,
                    prayerName = Prayer.FAJR.name,
                    title = "الأذان الأول للفجر — ${city.nameAr}",
                    body = "متبقي ${settings.firstFajrOffsetMinutes} دقيقة على الأذان الثاني للفجر",
                    channelId = NotificationHelper.CH_FAJR_FIRST,
                    soundType = settings.firstFajrSoundType.name,
                    customUri = settings.firstFajrCustomUri
                )
            }

            // 2) Five fard prayers: Adhan, Pre-Reminder, Friday Early Reminder, Iqamah, Auto-Silent
            Prayer.fivePrayers.forEachIndexed { pIdx, prayer ->
                val cfg = settings.configFor(prayer)
                val prayerTime = times.timeOf(prayer)
                val displayName = prayer.displayNameFor(date)

                if (cfg.enabled && prayerTime.isAfter(now)) {
                    val isFajr = prayer == Prayer.FAJR
                    val title = when {
                        isFajr -> "الأذان الثاني — صلاة الفجر (${city.nameAr})"
                        prayer == Prayer.DHUHR && isFriday -> "حان الآن وقت صلاة الجمعة — ${city.nameAr}"
                        else -> "حان الآن وقت صلاة $displayName — ${city.nameAr}"
                    }
                    scheduleExact(
                        context = context,
                        am = am,
                        requestCode = 200 + dayIdx * 10 + pIdx,
                        triggerTime = prayerTime,
                        kind = KIND_ADHAN,
                        prayerName = prayer.name,
                        title = title,
                        body = if (isFajr) "الصلاة خير من النوم — حيّ على الصلاة" else "الله أكبر — حيّ على الصلاة",
                        channelId = if (isFajr) NotificationHelper.CH_FAJR_SECOND else NotificationHelper.CH_PRAYERS,
                        soundType = cfg.soundType.name,
                        customUri = cfg.customAudioUri
                    )
                }

                // Pre-Adhan reminder
                if (cfg.preAdhanMinutes > 0) {
                    val remTime = prayerTime.minusMinutes(cfg.preAdhanMinutes.toLong())
                    if (remTime.isAfter(now)) {
                        scheduleExact(
                            context = context,
                            am = am,
                            requestCode = 300 + dayIdx * 10 + pIdx,
                            triggerTime = remTime,
                            kind = KIND_PRE_REMINDER,
                            prayerName = prayer.name,
                            title = "تذكير قبل صلاة $displayName",
                            body = "متبقي ${cfg.preAdhanMinutes} دقيقة على الأذان في ${city.nameAr}",
                            channelId = NotificationHelper.CH_REMINDERS,
                            soundType = "",
                            customUri = null
                        )
                    }
                }

                // Dedicated Friday Early Reminder (e.g. 30 or 60 min before Friday Adhan)
                if (prayer == Prayer.DHUHR && isFriday && settings.fridayEarlyReminderMinutes > 0) {
                    val fridayEarly = prayerTime.minusMinutes(settings.fridayEarlyReminderMinutes.toLong())
                    if (fridayEarly.isAfter(now)) {
                        scheduleExact(
                            context = context,
                            am = am,
                            requestCode = 360 + dayIdx,
                            triggerTime = fridayEarly,
                            kind = KIND_FRIDAY_EARLY,
                            prayerName = Prayer.DHUHR.name,
                            title = "تذكير التبكير لصلاة الجمعة — ${city.nameAr}",
                            body = "متبقي ${settings.fridayEarlyReminderMinutes} دقيقة على أذان الجمعة — بادر بالاغتسال والتبكير",
                            channelId = NotificationHelper.CH_REMINDERS,
                            soundType = "",
                            customUri = null
                        )
                    }
                }

                // Iqamah reminder (respects skipFridayIqama & independent IqamaAlertMode channel)
                val iqamaTime = times.iqamaTimeOf(prayer, settings)
                if (cfg.iqamaEnabled && iqamaTime != null && iqamaTime.isAfter(now)) {
                    scheduleExact(
                        context = context,
                        am = am,
                        requestCode = 400 + dayIdx * 10 + pIdx,
                        triggerTime = iqamaTime,
                        kind = KIND_IQAMA,
                        prayerName = prayer.name,
                        title = "حان وقت إقامة صلاة $displayName",
                        body = "أقم الصلاة يرحمك الله — ${city.nameAr}",
                        channelId = NotificationHelper.iqamaChannelFor(cfg.iqamaAlertMode),
                        soundType = cfg.iqamaAlertMode.name,
                        customUri = null
                    )
                }

                // Auto-Silent trigger when configured at Iqamah (or at Adhan even if prayer alert was disabled)
                if (settings.autoSilentEnabled) {
                    val silentStartTime = when (settings.autoSilentTrigger) {
                        AutoSilentTrigger.AT_ADHAN -> prayerTime
                        AutoSilentTrigger.AT_IQAMA -> iqamaTime ?: prayerTime
                    }
                    if (silentStartTime.isAfter(now)) {
                        scheduleExact(
                            context = context,
                            am = am,
                            requestCode = 600 + dayIdx * 10 + pIdx,
                            triggerTime = silentStartTime,
                            kind = KIND_AUTO_SILENT_START,
                            prayerName = prayer.name,
                            title = "الوضع الصامت التلقائي",
                            body = "تفعيل الصامت لوقت صلاة $displayName",
                            channelId = NotificationHelper.CH_LIVE_ONGOING,
                            soundType = "",
                            customUri = null
                        )
                    }
                }
            }

            // 3) Sunnah Reminders (text reminders only, NO full surahs)
            val hijri = HijriCalendar.fromGregorian(date, settings.hijriOffsetDays)
            val enabledSunnah = settings.enabledSunnahReminders

            if (SunnahReminderType.FRIDAY_KAHF in enabledSunnah && isFriday) {
                val t = LocalDateTime.of(date, LocalTime.of(9, 30))
                if (t.isAfter(now)) {
                    scheduleExact(
                        context, am, 500 + dayIdx, t, KIND_SUNNAH, "",
                        "تذكير الجمعة: سورة الكهف",
                        "نور ما بين الجمعتين، وأكثر من الصلاة على النبي ﷺ",
                        NotificationHelper.CH_SUNNAH, "", null
                    )
                }
            }

            if (SunnahReminderType.QIYAM_AL_LAYL in enabledSunnah) {
                val qiyamTime = times.lastThirdOfNight
                if (qiyamTime.isAfter(now)) {
                    scheduleExact(
                        context, am, 510 + dayIdx, qiyamTime, KIND_SUNNAH, "",
                        "الثلث الأخير من الليل — قيام الليل",
                        "فرصة للدعاء والاستغفار قبل الفجر في ${city.nameAr}",
                        NotificationHelper.CH_SUNNAH, "", null
                    )
                }
            }

            if (SunnahReminderType.MON_THU_FAST in enabledSunnah &&
                (date.dayOfWeek == DayOfWeek.SUNDAY || date.dayOfWeek == DayOfWeek.WEDNESDAY)
            ) {
                val t = LocalDateTime.of(date, LocalTime.of(20, 0))
                if (t.isAfter(now)) {
                    val fastDay = if (date.dayOfWeek == DayOfWeek.SUNDAY) "الإثنين" else "الخميس"
                    scheduleExact(
                        context, am, 520 + dayIdx, t, KIND_SUNNAH, "",
                        "تذكير بصيام غدٍ $fastDay",
                        "تُعرض الأعمال يومي الإثنين والخميس — نوِ الصيام إن تيسّر لك",
                        NotificationHelper.CH_SUNNAH, "", null
                    )
                }
            }

            if (SunnahReminderType.WHITE_DAYS in enabledSunnah && hijri.day in 12..14) {
                val t = LocalDateTime.of(date, LocalTime.of(20, 15))
                if (t.isAfter(now)) {
                    scheduleExact(
                        context, am, 530 + dayIdx, t, KIND_SUNNAH, "",
                        "تذكير بصيام الأيام البيض",
                        "غداً ${hijri.day + 1} ${hijri.monthNameAr} — صيام 13 و14 و15 من الشهر الهجري",
                        NotificationHelper.CH_SUNNAH, "", null
                    )
                }
            }

            if (SunnahReminderType.ASHURA_ARAFAH in enabledSunnah) {
                val t = LocalDateTime.of(date, LocalTime.of(19, 45))
                if (t.isAfter(now) && hijri.month == 1 && hijri.day == 9) {
                    scheduleExact(
                        context, am, 540 + dayIdx, t, KIND_SUNNAH, "",
                        "غداً يوم عاشوراء (10 محرم)",
                        "صيامه يكفّر سنة ماضية — لا تنسَ النية",
                        NotificationHelper.CH_SUNNAH, "", null
                    )
                }
                if (t.isAfter(now) && hijri.month == 12 && hijri.day == 8) {
                    scheduleExact(
                        context, am, 550 + dayIdx, t, KIND_SUNNAH, "",
                        "غداً يوم عرفة (9 ذو الحجة)",
                        "خير يوم طلعت عليه الشمس وصيامه يكفّر سنتين",
                        NotificationHelper.CH_SUNNAH, "", null
                    )
                }
            }
        }

        // Schedule periodic refresh of Ongoing Notification & Widgets every 15 minutes
        scheduleLiveRefresh(context, am, now.plusMinutes(15))
        NotificationHelper.updateOngoingLiveNotification(context)
    }

    fun scheduleAutoSilentRestore(context: Context, durationMinutes: Int): Long {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AutoSilentRestoreReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            888,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val triggerMs = System.currentTimeMillis() + durationMinutes.coerceIn(5, 45) * 60_000L
        setExactCompat(am, triggerMs, pi)
        return triggerMs
    }

    fun scheduleLiveRefresh(context: Context, am: AlarmManager, nextTime: LocalDateTime) {
        val intent = Intent(context, LiveUpdateReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            999,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val triggerMs = nextTime.atZone(PrayerTimeCalculator.LIBYA_ZONE).toInstant().toEpochMilli()
        setExactCompat(am, triggerMs, pi)
    }

    private fun scheduleExact(
        context: Context,
        am: AlarmManager,
        requestCode: Int,
        triggerTime: LocalDateTime,
        kind: String,
        prayerName: String,
        title: String,
        body: String,
        channelId: String,
        soundType: String,
        customUri: String?
    ) {
        val intent = Intent(context, AdhanAlarmReceiver::class.java).apply {
            putExtra(AdhanAlarmReceiver.EXTRA_KIND, kind)
            putExtra(AdhanAlarmReceiver.EXTRA_PRAYER, prayerName)
            putExtra(AdhanAlarmReceiver.EXTRA_TITLE, title)
            putExtra(AdhanAlarmReceiver.EXTRA_BODY, body)
            putExtra(AdhanAlarmReceiver.EXTRA_CHANNEL_ID, channelId)
            putExtra(AdhanAlarmReceiver.EXTRA_SOUND_TYPE, soundType)
            putExtra(AdhanAlarmReceiver.EXTRA_CUSTOM_URI, customUri)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val triggerMs = triggerTime.atZone(PrayerTimeCalculator.LIBYA_ZONE).toInstant().toEpochMilli()
        setExactCompat(am, triggerMs, pi)
    }

    private fun setExactCompat(am: AlarmManager, triggerMs: Long, pi: PendingIntent) {
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            am.canScheduleExactAlarms()
        } else {
            true
        }
        runCatching {
            if (canExact) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pi)
            }
        }
    }

    private fun cancelKnownAlarms(context: Context, am: AlarmManager) {
        val baseCodes = buildList {
            add(100); add(101)
            add(360); add(361)
            for (d in 0..1) {
                for (p in 0..4) {
                    add(200 + d * 10 + p)
                    add(300 + d * 10 + p)
                    add(400 + d * 10 + p)
                    add(600 + d * 10 + p)
                }
                add(500 + d); add(510 + d); add(520 + d); add(530 + d); add(540 + d); add(550 + d)
            }
        }
        val template = Intent(context, AdhanAlarmReceiver::class.java)
        for (code in baseCodes) {
            val pi = PendingIntent.getBroadcast(
                context,
                code,
                template,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) {
                am.cancel(pi)
                pi.cancel()
            }
        }
    }
}
