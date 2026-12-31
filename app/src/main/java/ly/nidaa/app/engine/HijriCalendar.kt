package ly.nidaa.app.engine

import ly.nidaa.app.data.model.HijriDate
import ly.nidaa.app.data.model.IslamicOccasion
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.floor

/**
 * Offline Hijri calendar converter (tabular Kuwaiti/Islamic civil algorithm)
 * with user-adjustable ±1/±2 day offset to match Libyan moon sighting,
 * plus exact lunar phase computation for the Living Sky canvas.
 */
object HijriCalendar {

    private const val ISLAMIC_EPOCH = 1948439.5

    fun fromGregorian(date: LocalDate, offsetDays: Int = 0): HijriDate {
        val adjusted = date.plusDays(offsetDays.toLong())
        val jd = gregorianToJulianDay(adjusted.year, adjusted.monthValue, adjusted.dayOfMonth)
        return julianDayToHijri(jd)
    }

    fun toGregorian(hijriYear: Int, hijriMonth: Int, hijriDay: Int, offsetDays: Int = 0): LocalDate {
        val jd = hijriToJulianDay(hijriYear, hijriMonth, hijriDay)
        val g = julianDayToGregorian(jd)
        return g.minusDays(offsetDays.toLong())
    }

    fun gregorianToJulianDay(year: Int, month: Int, day: Int): Double {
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

    private fun julianDayToGregorian(jd: Double): LocalDate {
        val z = floor(jd + 0.5).toLong()
        val a = if (z < 2299161L) z else {
            val alpha = floor((z - 1867216.25) / 36524.25).toLong()
            z + 1L + alpha - alpha / 4L
        }
        val b = a + 1524L
        val c = floor((b - 122.1) / 365.25).toLong()
        val d = floor(365.25 * c).toLong()
        val e = floor((b - d) / 30.6001).toLong()
        val day = (b - d - floor(30.6001 * e).toLong()).toInt()
        val month = if (e < 14L) (e - 1L).toInt() else (e - 13L).toInt()
        val year = if (month > 2) (c - 4716L).toInt() else (c - 4715L).toInt()
        return LocalDate.of(year, month, day)
    }

    private fun hijriToJulianDay(year: Int, month: Int, day: Int): Double {
        return day +
            kotlin.math.ceil(29.5 * (month - 1)) +
            (year - 1) * 354 +
            floor((3 + 11 * year) / 30.0) +
            ISLAMIC_EPOCH - 1
    }

    private fun julianDayToHijri(jd: Double): HijriDate {
        val jdFloor = floor(jd) + 0.5
        val year = floor((30.0 * (jdFloor - ISLAMIC_EPOCH) + 10646.0) / 10631.0).toInt()
        val month = minOf(
            12,
            kotlin.math.ceil((jdFloor - (29.0 + hijriToJulianDay(year, 1, 1))) / 29.5).toInt() + 1
        ).coerceAtLeast(1)
        val day = (jdFloor - hijriToJulianDay(year, month, 1)).toInt() + 1
        return HijriDate(year, month, day.coerceIn(1, 30))
    }

    /**
     * Returns days in a Hijri month (29 or 30).
     */
    fun daysInHijriMonth(year: Int, month: Int): Int {
        val start = hijriToJulianDay(year, month, 1)
        val nextYear = if (month == 12) year + 1 else year
        val nextMonth = if (month == 12) 1 else month + 1
        val nextStart = hijriToJulianDay(nextYear, nextMonth, 1)
        return (nextStart - start).toInt().coerceIn(29, 30)
    }

    /**
     * Returns all Gregorian dates belonging to the upcoming or current Ramadan month.
     */
    fun currentOrNextRamadanDates(today: LocalDate, offsetDays: Int = 0): Pair<Int, List<LocalDate>> {
        val hToday = fromGregorian(today, offsetDays)
        val targetYear = if (hToday.month <= 9) hToday.year else hToday.year + 1
        val days = daysInHijriMonth(targetYear, 9)
        val dates = (1..days).map { d -> toGregorian(targetYear, 9, d, offsetDays) }
        return targetYear to dates
    }

    /**
     * Computes true astronomical moon phase in [0.0, 1.0):
     * 0.00 = New Moon, 0.25 = First Quarter, 0.50 = Full Moon, 0.75 = Last Quarter.
     */
    fun moonPhaseFraction(date: LocalDate): Double {
        val jd = gregorianToJulianDay(date.year, date.monthValue, date.dayOfMonth) + 0.5
        val synodicMonth = 29.530588853
        val knownNewMoonJd = 2451550.1 // Jan 6, 2000 18:14 UTC
        val age = ((jd - knownNewMoonJd) % synodicMonth + synodicMonth) % synodicMonth
        return age / synodicMonth
    }

    fun moonPhaseArabicName(phase: Double): String = when {
        phase < 0.03 || phase > 0.97 -> "محاق"
        phase < 0.22 -> "هلال متزايد"
        phase < 0.28 -> "تربيع أول"
        phase < 0.47 -> "أحدب متزايد"
        phase < 0.53 -> "بدر مكتمل"
        phase < 0.72 -> "أحدب متناقص"
        phase < 0.78 -> "تربيع أخير"
        else -> "هلال متناقص"
    }

    /**
     * Generates upcoming Islamic occasions sorted by days remaining from today.
     */
    fun upcomingOccasions(today: LocalDate, offsetDays: Int = 0): List<IslamicOccasion> {
        val hToday = fromGregorian(today, offsetDays)
        data class Spec(val title: String, val m: Int, val d: Int, val desc: String)
        val specs = listOf(
            Spec("رأس السنة الهجرية", 1, 1, "بداية العام الهجري الجديد"),
            Spec("يوم عاشوراء", 1, 10, "صيامه يكفّر سنة ماضية ويُستحب صيام تاسوعاء معه"),
            Spec("ذكرى المولد النبوي", 3, 12, "الثاني عشر من ربيع الأول"),
            Spec("ذكرى الإسراء والمعراج", 7, 27, "السابع والعشرون من رجب"),
            Spec("ليلة النصف من شعبان", 8, 15, "الخامس عشر من شعبان"),
            Spec("بداية شهر رمضان المبارك", 9, 1, "أول أيام الصيام والقيام"),
            Spec("ليلة القدر (المحتملة)", 9, 27, "خير من ألف شهر — تُلتمس في العشر الأواخر"),
            Spec("عيد الفطر المبارك", 10, 1, "أول أيام شوال وفرحة إتمام الصيام"),
            Spec("يوم عرفة", 12, 9, "خير يوم طلعت عليه الشمس وصيامه يكفّر سنتين"),
            Spec("عيد الأضحى المبارك", 12, 10, "العاشر من ذي الحجة ويوم النحر")
        )
        return specs.map { spec ->
            var gDate = toGregorian(hToday.year, spec.m, spec.d, offsetDays)
            var hYear = hToday.year
            if (gDate.isBefore(today)) {
                hYear += 1
                gDate = toGregorian(hYear, spec.m, spec.d, offsetDays)
            }
            IslamicOccasion(
                title = spec.title,
                hijriMonth = spec.m,
                hijriDay = spec.d,
                hijriYear = hYear,
                gregorianDate = gDate,
                daysRemaining = ChronoUnit.DAYS.between(today, gDate),
                description = spec.desc
            )
        }.sortedBy { it.daysRemaining }
    }
}
