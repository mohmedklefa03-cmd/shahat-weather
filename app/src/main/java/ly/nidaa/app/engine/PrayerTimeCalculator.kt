package ly.nidaa.app.engine

import ly.nidaa.app.data.model.ActiveIqamaState
import ly.nidaa.app.data.model.AppSettings
import ly.nidaa.app.data.model.DayPrayerTimes
import ly.nidaa.app.data.model.HijriDate
import ly.nidaa.app.data.model.LibyanCity
import ly.nidaa.app.data.model.NextPrayerState
import ly.nidaa.app.data.model.Prayer
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.tan

/**
 * Offline astronomical prayer time engine tailored exclusively for Libya.
 * - Fixed official timezone: Africa/Tripoli (UTC+2 fixed, no DST).
 * - Fajr angle: 19.5° below horizon.
 * - Isha angle: 17.5° below horizon.
 * - Asr: Maliki / Shafi'i (shadow factor = 1).
 * - Sunrise / Sunset: 0.833° below horizon.
 */
object PrayerTimeCalculator {

    val LIBYA_ZONE: ZoneId = ZoneId.of("Africa/Tripoli")
    const val LIBYA_UTC_OFFSET_HOURS = 2.0
    const val FAJR_ANGLE = 19.5
    const val ISHA_ANGLE = 17.5
    const val SUNRISE_ANGLE = 0.833

    private data class SunPosition(val declinationRad: Double, val eqTimeMinutes: Double)

    fun nowInLibya(): LocalDateTime = LocalDateTime.now(LIBYA_ZONE)
    fun todayInLibya(): LocalDate = LocalDate.now(LIBYA_ZONE)

    fun calculate(
        date: LocalDate,
        city: LibyanCity,
        settings: AppSettings
    ): DayPrayerTimes {
        val latRad = Math.toRadians(city.latitude)
        val lng = city.longitude
        val baseJd = julianDate(date.year, date.monthValue, date.dayOfMonth) - lng / (15.0 * 24.0)

        // Two-pass iterative calculation for sub-minute precision
        var fajrH = 5.0
        var sunriseH = 6.5
        var dhuhrH = 12.5
        var asrH = 15.5
        var sunsetH = 18.0
        var ishaH = 19.5

        repeat(2) {
            dhuhrH = computeMidDay(baseJd, dhuhrH / 24.0, lng)
            fajrH = computeTimeForAngle(baseJd, fajrH / 24.0, latRad, lng, FAJR_ANGLE, beforeNoon = true)
            sunriseH = computeTimeForAngle(baseJd, sunriseH / 24.0, latRad, lng, SUNRISE_ANGLE, beforeNoon = true)
            asrH = computeAsrTime(baseJd, asrH / 24.0, latRad, lng, shadowFactor = 1.0)
            sunsetH = computeTimeForAngle(baseJd, sunsetH / 24.0, latRad, lng, SUNRISE_ANGLE, beforeNoon = false)
            ishaH = computeTimeForAngle(baseJd, ishaH / 24.0, latRad, lng, ISHA_ANGLE, beforeNoon = false)
        }

        val fajr = toLocalDateTime(date, fajrH)
            .plusMinutes(settings.configFor(Prayer.FAJR).manualOffsetMinutes.toLong())
        val sunrise = toLocalDateTime(date, sunriseH)
            .plusMinutes(settings.configFor(Prayer.SUNRISE).manualOffsetMinutes.toLong())
        val dhuhr = toLocalDateTime(date, dhuhrH)
            .plusMinutes(settings.configFor(Prayer.DHUHR).manualOffsetMinutes.toLong())
        val asr = toLocalDateTime(date, asrH)
            .plusMinutes(settings.configFor(Prayer.ASR).manualOffsetMinutes.toLong())
        val maghrib = toLocalDateTime(date, sunsetH)
            .plusMinutes(settings.configFor(Prayer.MAGHRIB).manualOffsetMinutes.toLong())
        val isha = toLocalDateTime(date, ishaH)
            .plusMinutes(settings.configFor(Prayer.ISHA).manualOffsetMinutes.toLong())

        // Mandatory: First Fajr Adhan is always computed relative to manually adjusted Fajr
        val firstAdhanOffset = settings.firstFajrOffsetMinutes.coerceIn(5, 60).toLong()
        val fajrFirst = fajr.minusMinutes(firstAdhanOffset)

        return DayPrayerTimes(
            date = date,
            fajrFirstAdhan = fajrFirst,
            fajr = fajr,
            sunrise = sunrise,
            dhuhr = dhuhr,
            asr = asr,
            maghrib = maghrib,
            isha = isha
        )
    }

    fun calculateMonth(
        year: Int,
        month: Int,
        city: LibyanCity,
        settings: AppSettings
    ): List<DayPrayerTimes> {
        val first = LocalDate.of(year, month, 1)
        val count = first.lengthOfMonth()
        return (0 until count).map { i -> calculate(first.plusDays(i.toLong()), city, settings) }
    }

    /**
     * Checks if we are currently inside an active Iqamah window (from Adhan until Iqamah time).
     * Respects skipFridayIqama on Fridays for Dhuhr/Jumuah.
     */
    fun activeIqama(
        now: LocalDateTime,
        todayTimes: DayPrayerTimes,
        settings: AppSettings
    ): ActiveIqamaState? {
        for (prayer in Prayer.fivePrayers) {
            val adhanTime = todayTimes.timeOf(prayer)
            val iqamaTime = todayTimes.iqamaTimeOf(prayer, settings) ?: continue
            if (!now.isBefore(adhanTime) && now.isBefore(iqamaTime)) {
                val totalMs = Duration.between(adhanTime, iqamaTime).toMillis().coerceAtLeast(1L)
                val elapsedMs = Duration.between(adhanTime, now).toMillis().coerceIn(0L, totalMs)
                val remainingMs = Duration.between(now, iqamaTime).toMillis().coerceAtLeast(0L)
                return ActiveIqamaState(
                    prayer = prayer,
                    label = prayer.displayNameFor(todayTimes.date),
                    adhanTime = adhanTime,
                    iqamaTime = iqamaTime,
                    remainingMillis = remainingMs,
                    progressFraction = elapsedMs.toFloat() / totalMs.toFloat()
                )
            }
        }
        return null
    }

    fun nextPrayer(
        now: LocalDateTime,
        todayTimes: DayPrayerTimes,
        tomorrowTimes: DayPrayerTimes
    ): NextPrayerState {
        val fard = Prayer.fivePrayers
        for (i in fard.indices) {
            val prayer = fard[i]
            val target = todayTimes.timeOf(prayer)
            if (target.isAfter(now)) {
                val prev = if (i == 0) {
                    todayTimes.isha.minusDays(1)
                } else {
                    todayTimes.timeOf(fard[i - 1])
                }
                val totalMs = Duration.between(prev, target).toMillis().coerceAtLeast(1L)
                val elapsedMs = Duration.between(prev, now).toMillis().coerceIn(0L, totalMs)
                return NextPrayerState(
                    prayer = prayer,
                    targetTime = target,
                    previousTime = prev,
                    isTomorrow = false,
                    label = prayer.displayNameFor(todayTimes.date),
                    remainingMillis = Duration.between(now, target).toMillis().coerceAtLeast(0L),
                    progressFraction = elapsedMs.toFloat() / totalMs.toFloat()
                )
            }
        }
        // After Isha -> next prayer is tomorrow's Fajr
        val target = tomorrowTimes.fajr
        val prev = todayTimes.isha
        val totalMs = Duration.between(prev, target).toMillis().coerceAtLeast(1L)
        val elapsedMs = Duration.between(prev, now).toMillis().coerceIn(0L, totalMs)
        return NextPrayerState(
            prayer = Prayer.FAJR,
            targetTime = target,
            previousTime = prev,
            isTomorrow = true,
            label = Prayer.FAJR.displayNameFor(tomorrowTimes.date),
            remainingMillis = Duration.between(now, target).toMillis().coerceAtLeast(0L),
            progressFraction = elapsedMs.toFloat() / totalMs.toFloat()
        )
    }

    /**
     * Generates a neatly formatted Arabic text of today's prayer times ready to share via WhatsApp/Telegram.
     */
    fun buildShareText(
        city: LibyanCity,
        times: DayPrayerTimes,
        hijri: HijriDate,
        settings: AppSettings
    ): String {
        val gregFmt = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale("ar", "LY"))
        val fmt24 = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)
        val fmt12 = DateTimeFormatter.ofPattern("hh:mm", Locale.ENGLISH)
        fun fmt(dt: LocalDateTime): String = if (settings.use24HourFormat) {
            dt.format(fmt24)
        } else {
            val sfx = if (dt.hour < 12) "ص" else "م"
            "${dt.format(fmt12)} $sfx"
        }

        val dhuhrLabel = Prayer.DHUHR.displayNameFor(times.date)
        return buildString {
            appendLine("🕌 مواقيت الصلاة اليوم — ${city.nameAr} (ليبيا)")
            appendLine("📅 ${hijri.formatted()} | ${times.date.format(gregFmt)}")
            appendLine("────────────────────")
            if (settings.firstFajrEnabled) {
                appendLine("• الأذان الأول للفجر: ${fmt(times.fajrFirstAdhan)}")
            }
            appendLine("• الفجر: ${fmt(times.fajr)}")
            appendLine("• الشروق: ${fmt(times.sunrise)}")
            appendLine("• $dhuhrLabel: ${fmt(times.dhuhr)}")
            appendLine("• العصر: ${fmt(times.asr)}")
            appendLine("• المغرب: ${fmt(times.maghrib)}")
            appendLine("• العشاء: ${fmt(times.isha)}")
            appendLine("────────────────────")
            appendLine("• منتصف الليل الشرعي: ${fmt(times.islamicMidnight)}")
            appendLine("• ثلث الليل الأخير: ${fmt(times.lastThirdOfNight)}")
            append("تطبيق نداء — ليبيا")
        }
    }

    /**
     * Returns a smart offline brief comparing today vs yesterday and checking remaining current prayer window.
     */
    data class SmartDayBrief(
        val diffLine: String,
        val tonightFirstAdhanTime: LocalDateTime,
        val windowWarning: String?
    )

    fun smartBrief(
        now: LocalDateTime,
        city: LibyanCity,
        settings: AppSettings
    ): SmartDayBrief {
        val today = now.toLocalDate()
        val yesterdayTimes = calculate(today.minusDays(1), city, settings)
        val todayTimes = calculate(today, city, settings)
        val tomorrowTimes = calculate(today.plusDays(1), city, settings)

        val fajrDiffMin = Duration.between(
            yesterdayTimes.fajr.toLocalTime(),
            todayTimes.fajr.toLocalTime()
        ).toMinutes()
        val maghribDiffMin = Duration.between(
            yesterdayTimes.maghrib.toLocalTime(),
            todayTimes.maghrib.toLocalTime()
        ).toMinutes()

        val diffParts = mutableListOf<String>()
        if (fajrDiffMin != 0L) {
            val dir = if (fajrDiffMin > 0) "يتأخر" else "يبكّر"
            diffParts += "الفجر $dir ${abs(fajrDiffMin)} د"
        }
        if (maghribDiffMin != 0L) {
            val dir = if (maghribDiffMin > 0) "يتأخر" else "يبكّر"
            diffParts += "المغرب $dir ${abs(maghribDiffMin)} د"
        }
        val diffLine = if (diffParts.isEmpty()) {
            "المواقيت مستقرة تقريباً مقارنة بالأمس"
        } else {
            "مقارنة بالأمس: " + diffParts.joinToString(" • ")
        }

        val tonightFirstAdhan = if (now.isBefore(todayTimes.fajrFirstAdhan)) {
            todayTimes.fajrFirstAdhan
        } else {
            tomorrowTimes.fajrFirstAdhan
        }

        val windowWarning: String? = when {
            now.isAfter(todayTimes.fajr) && now.isBefore(todayTimes.sunrise) -> {
                val left = Duration.between(now, todayTimes.sunrise).toMinutes()
                if (left in 1..45) "تبقى $left دقيقة على شروق الشمس وخروج وقت الفجر" else null
            }
            now.isAfter(todayTimes.dhuhr) && now.isBefore(todayTimes.asr) -> {
                val left = Duration.between(now, todayTimes.asr).toMinutes()
                val label = if (today.dayOfWeek == DayOfWeek.FRIDAY) "الجمعة" else "الظهر"
                if (left in 1..25) "تبقى $left دقيقة على العصر وخروج وقت $label" else null
            }
            now.isAfter(todayTimes.asr) && now.isBefore(todayTimes.maghrib) -> {
                val left = Duration.between(now, todayTimes.maghrib).toMinutes()
                if (left in 1..35) "تبقى $left دقيقة على المغرب — بادر بأداء العصر" else null
            }
            now.isAfter(todayTimes.maghrib) && now.isBefore(todayTimes.isha) -> {
                val left = Duration.between(now, todayTimes.isha).toMinutes()
                if (left in 1..25) "تبقى $left دقيقة على العشاء وخروج وقت المغرب" else null
            }
            else -> null
        }

        return SmartDayBrief(
            diffLine = diffLine,
            tonightFirstAdhanTime = tonightFirstAdhan,
            windowWarning = windowWarning
        )
    }

    enum class SkyPhase(val arabicLabel: String) {
        FAJR_DAWN("كحلي الفجر"),
        SUNRISE_GOLD("إشراق ذهبي"),
        DHUHR_CLEAR("صفاء الظهر"),
        ASR_WARM("دفء العصر"),
        MAGHRIB_DUSK("غسق المغرب"),
        NIGHT_STARS("سكون الليل")
    }

    fun skyPhase(now: LocalDateTime, times: DayPrayerTimes): SkyPhase {
        return when {
            now.isBefore(times.fajrFirstAdhan) -> SkyPhase.NIGHT_STARS
            now.isBefore(times.sunrise) -> SkyPhase.FAJR_DAWN
            now.isBefore(times.sunrise.plusMinutes(90)) -> SkyPhase.SUNRISE_GOLD
            now.isBefore(times.asr.minusMinutes(20)) -> SkyPhase.DHUHR_CLEAR
            now.isBefore(times.maghrib.minusMinutes(25)) -> SkyPhase.ASR_WARM
            now.isBefore(times.isha) -> SkyPhase.MAGHRIB_DUSK
            else -> SkyPhase.NIGHT_STARS
        }
    }

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun sunPosition(jd: Double): SunPosition {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sinDeg(g) + 0.020 * sinDeg(2 * g))
        val e = 23.439 - 0.00000036 * d
        val raHours = Math.toDegrees(atan2(cosDeg(e) * sinDeg(l), cosDeg(l))) / 15.0
        val raNorm = fixHour(raHours)
        // Properly normalize equation of time across the 0h/24h vernal equinox wraparound
        var eqHours = q / 15.0 - raNorm
        if (eqHours > 12.0) eqHours -= 24.0
        if (eqHours < -12.0) eqHours += 24.0
        val eqTimeMinutes = eqHours * 60.0
        val decl = asin(sinDeg(e) * sinDeg(l))
        return SunPosition(decl, eqTimeMinutes)
    }

    private fun computeMidDay(baseJd: Double, dayFraction: Double, lng: Double): Double {
        val sp = sunPosition(baseJd + dayFraction)
        return fixHour(12.0 + LIBYA_UTC_OFFSET_HOURS - lng / 15.0 - sp.eqTimeMinutes / 60.0)
    }

    private fun computeTimeForAngle(
        baseJd: Double,
        dayFraction: Double,
        latRad: Double,
        lng: Double,
        angleBelowHorizonDeg: Double,
        beforeNoon: Boolean
    ): Double {
        val sp = sunPosition(baseJd + dayFraction)
        val noon = fixHour(12.0 + LIBYA_UTC_OFFSET_HOURS - lng / 15.0 - sp.eqTimeMinutes / 60.0)
        val numerator = -sinDeg(angleBelowHorizonDeg) - sin(latRad) * sin(sp.declinationRad)
        val denominator = cos(latRad) * cos(sp.declinationRad)
        val cosH = (numerator / denominator).coerceIn(-1.0, 1.0)
        val hourAngle = Math.toDegrees(acos(cosH)) / 15.0
        return if (beforeNoon) noon - hourAngle else noon + hourAngle
    }

    private fun computeAsrTime(
        baseJd: Double,
        dayFraction: Double,
        latRad: Double,
        lng: Double,
        shadowFactor: Double
    ): Double {
        val sp = sunPosition(baseJd + dayFraction)
        val noon = fixHour(12.0 + LIBYA_UTC_OFFSET_HOURS - lng / 15.0 - sp.eqTimeMinutes / 60.0)
        val cotAlt = shadowFactor + tan(abs(latRad - sp.declinationRad))
        val altRad = atan(1.0 / cotAlt)
        val numerator = sin(altRad) - sin(latRad) * sin(sp.declinationRad)
        val denominator = cos(latRad) * cos(sp.declinationRad)
        val cosH = (numerator / denominator).coerceIn(-1.0, 1.0)
        val hourAngle = Math.toDegrees(acos(cosH)) / 15.0
        return noon + hourAngle
    }

    private fun toLocalDateTime(date: LocalDate, rawHours: Double): LocalDateTime {
        val totalMinutes = (fixHour(rawHours) * 60.0).roundToLong()
        val wrapped = ((totalMinutes % 1440L) + 1440L) % 1440L
        val h = (wrapped / 60L).toInt()
        val m = (wrapped % 60L).toInt()
        return LocalDateTime.of(date, LocalTime.of(h, m))
    }

    private fun fixAngle(a: Double): Double = ((a % 360.0) + 360.0) % 360.0
    private fun fixHour(h: Double): Double = ((h % 24.0) + 24.0) % 24.0
    private fun sinDeg(deg: Double): Double = sin(Math.toRadians(deg))
    private fun cosDeg(deg: Double): Double = cos(Math.toRadians(deg))
}
