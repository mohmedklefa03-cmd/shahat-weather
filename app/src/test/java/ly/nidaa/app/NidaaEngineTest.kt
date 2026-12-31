package ly.nidaa.app

import ly.nidaa.app.data.cities.LibyaCities
import ly.nidaa.app.data.model.AppSettings
import ly.nidaa.app.data.model.LibyaRegion
import ly.nidaa.app.data.model.Prayer
import ly.nidaa.app.data.model.PrayerAlertConfig
import ly.nidaa.app.engine.HijriCalendar
import ly.nidaa.app.engine.PrayerTimeCalculator
import ly.nidaa.app.sensor.QiblaSensorManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

class NidaaEngineTest {

    /**
     * Independent NOAA solar equations reference (standard Meeus / NOAA algorithm)
     * used strictly inside unit tests to verify PrayerTimeCalculator within ±2 minutes.
     */
    private fun noaaReferenceMinutes(
        date: LocalDate,
        latDeg: Double,
        lonDeg: Double,
        utcOffsetHours: Double
    ): Map<String, Double> {
        val dayOfYear = date.dayOfYear
        val gamma = 2.0 * Math.PI / 365.0 * (dayOfYear - 1)
        val eqTimeMin = 229.18 * (
            0.000075 +
                0.001868 * cos(gamma) -
                0.032077 * sin(gamma) -
                0.014615 * cos(2 * gamma) -
                0.040849 * sin(2 * gamma)
            )
        val declRad = 0.006918 -
            0.399912 * cos(gamma) +
            0.070257 * sin(gamma) -
            0.006758 * cos(2 * gamma) +
            0.000907 * sin(2 * gamma) -
            0.002697 * cos(3 * gamma) +
            0.00148 * sin(3 * gamma)

        val latRad = Math.toRadians(latDeg)
        val solarNoonMin = 720.0 - 4.0 * lonDeg - eqTimeMin + utcOffsetHours * 60.0

        fun hourAngleMin(zenithDeg: Double): Double {
            val cosHa = (cos(Math.toRadians(zenithDeg)) / (cos(latRad) * cos(declRad))) -
                tan(latRad) * tan(declRad)
            val haDeg = Math.toDegrees(acos(cosHa.coerceIn(-1.0, 1.0)))
            return haDeg * 4.0
        }

        // Standard Asr (shadow factor = 1)
        val asrAltRad = atan(1.0 / (1.0 + tan(abs(latRad - declRad))))
        val asrZenithDeg = 90.0 - Math.toDegrees(asrAltRad)

        return mapOf(
            "fajr" to (solarNoonMin - hourAngleMin(90.0 + 19.5)),
            "sunrise" to (solarNoonMin - hourAngleMin(90.0 + 0.833)),
            "dhuhr" to solarNoonMin,
            "asr" to (solarNoonMin + hourAngleMin(asrZenithDeg)),
            "maghrib" to (solarNoonMin + hourAngleMin(90.0 + 0.833)),
            "isha" to (solarNoonMin + hourAngleMin(90.0 + 17.5))
        )
    }

    private fun toMinutesOfDay(dt: LocalDateTime): Double =
        dt.hour * 60.0 + dt.minute + dt.second / 60.0

    @Test
    fun libyaCitiesCoversAllEightRegionsAndSearchWorks() {
        assertTrue("Expected at least 60 Libyan cities", LibyaCities.all.size >= 60)
        for (region in LibyaRegion.entries) {
            assertTrue("Region ${region.arabicName} must have cities", LibyaCities.byRegion(region).isNotEmpty())
        }
        assertTrue(LibyaCities.search("طرابلس").any { it.id == "tripoli" })
        assertTrue(LibyaCities.search("شحات").any { it.id == "shahat" })
        assertTrue(LibyaCities.search("بنغازي").any { it.id == "benghazi" })
        assertTrue(LibyaCities.search("سبها").any { it.id == "sabha" })
        // Alef normalization check (أجدابيا -> اجدابيا)
        assertTrue(LibyaCities.search("اجدابيا").any { it.id == "ajdabiya" })
    }

    @Test
    fun tripoliAndBenghaziMatchStandardAstronomicalEquationsWithinTwoMinutes() {
        val tripoli = LibyaCities.byId("tripoli")
        val benghazi = LibyaCities.byId("benghazi")
        val settings = AppSettings(firstFajrOffsetMinutes = 20)

        // Include vernal equinox (Mar 21), summer solstice (Jun 21), autumn equinox (Sep 22), winter solstice (Dec 21)
        val referenceDates = listOf(
            LocalDate.of(2026, 3, 21),
            LocalDate.of(2026, 6, 21),
            LocalDate.of(2026, 9, 22),
            LocalDate.of(2026, 12, 21)
        )

        for (city in listOf(tripoli, benghazi)) {
            for (date in referenceDates) {
                val calc = PrayerTimeCalculator.calculate(date, city, settings)
                val ref = noaaReferenceMinutes(date, city.latitude, city.longitude, 2.0)

                // Verify strict astronomical chronological ordering
                assertTrue(calc.fajrFirstAdhan.isBefore(calc.fajr))
                assertTrue(calc.fajr.isBefore(calc.sunrise))
                assertTrue(calc.sunrise.isBefore(calc.dhuhr))
                assertTrue(calc.dhuhr.isBefore(calc.asr))
                assertTrue(calc.asr.isBefore(calc.maghrib))
                assertTrue(calc.maghrib.isBefore(calc.isha))
                assertTrue(calc.maghrib.isBefore(calc.islamicMidnight))
                assertTrue(calc.islamicMidnight.isBefore(calc.lastThirdOfNight))

                // Verify ±2 minute tolerance against standard NOAA solar equations (19.5° / 17.5°)
                val checks = listOf(
                    "fajr" to toMinutesOfDay(calc.fajr),
                    "sunrise" to toMinutesOfDay(calc.sunrise),
                    "dhuhr" to toMinutesOfDay(calc.dhuhr),
                    "asr" to toMinutesOfDay(calc.asr),
                    "maghrib" to toMinutesOfDay(calc.maghrib),
                    "isha" to toMinutesOfDay(calc.isha)
                )
                for ((name, actualMin) in checks) {
                    val expectedMin = ref.getValue(name)
                    val diff = abs(actualMin - expectedMin)
                    assertTrue(
                        "${city.nameAr} $date $name diff=${"%.2f".format(diff)} min (actual=$actualMin, expected=$expectedMin)",
                        diff <= 2.0
                    )
                }
            }
        }
    }

    @Test
    fun longitudeSignCheckBenghaziIsEarlierThanTripoli() {
        val tripoli = LibyaCities.byId("tripoli")
        val benghazi = LibyaCities.byId("benghazi")
        val date = LocalDate.of(2026, 6, 21)
        val settings = AppSettings()

        val tTripoli = PrayerTimeCalculator.calculate(date, tripoli, settings)
        val tBenghazi = PrayerTimeCalculator.calculate(date, benghazi, settings)

        // Benghazi (~20.09°E) is ~6.90° east of Tripoli (~13.19°E) -> ~27.6 minutes earlier solar noon
        val dhuhrDiffMinutes = Duration.between(tBenghazi.dhuhr, tTripoli.dhuhr).toMinutes()
        assertTrue(
            "Benghazi Dhuhr must be 25..30 min earlier than Tripoli, got $dhuhrDiffMinutes min",
            dhuhrDiffMinutes in 25L..30L
        )
    }

    @Test
    fun firstFajrAdhanMovesAutomaticallyWithManualFajrOffset() {
        val tripoli = LibyaCities.byId("tripoli")
        val date = LocalDate.of(2026, 4, 15)

        val baseSettings = AppSettings(firstFajrOffsetMinutes = 20)
        val shiftedSettings = baseSettings.copy(
            prayerConfigs = baseSettings.prayerConfigs + (
                Prayer.FAJR to PrayerAlertConfig(manualOffsetMinutes = 5, iqamaMinutes = 20)
                )
        )

        val baseTimes = PrayerTimeCalculator.calculate(date, tripoli, baseSettings)
        val shiftedTimes = PrayerTimeCalculator.calculate(date, tripoli, shiftedSettings)

        assertEquals(5L, Duration.between(baseTimes.fajr, shiftedTimes.fajr).toMinutes())
        assertEquals(5L, Duration.between(baseTimes.fajrFirstAdhan, shiftedTimes.fajrFirstAdhan).toMinutes())
        assertEquals(20L, Duration.between(shiftedTimes.fajrFirstAdhan, shiftedTimes.fajr).toMinutes())
    }

    @Test
    fun fridayLabelAndIqamahBehaviorAreAccurate() {
        val tripoli = LibyaCities.byId("tripoli")
        val friday = LocalDate.of(2026, 1, 2) // Friday
        val saturday = LocalDate.of(2026, 1, 3) // Saturday

        assertEquals("الجمعة", Prayer.DHUHR.displayNameFor(friday))
        assertEquals("الظهر", Prayer.DHUHR.displayNameFor(saturday))

        val settingsSkip = AppSettings(skipFridayIqama = true)
        val fridayTimes = PrayerTimeCalculator.calculate(friday, tripoli, settingsSkip)
        assertNull(fridayTimes.iqamaTimeOf(Prayer.DHUHR, settingsSkip))
        assertNotNull(fridayTimes.iqamaTimeOf(Prayer.ASR, settingsSkip))

        // Active Iqamah countdown right after Asr Adhan
        val duringAsrIqama = fridayTimes.asr.plusMinutes(5)
        val activeIqama = PrayerTimeCalculator.activeIqama(duringAsrIqama, fridayTimes, settingsSkip)
        assertNotNull(activeIqama)
        assertEquals(Prayer.ASR, activeIqama!!.prayer)
        assertEquals(10L * 60_000L, activeIqama.remainingMillis)

        // Friday Dhuhr should NOT trigger active Iqamah when skipFridayIqama=true
        val duringFridayDhuhr = fridayTimes.dhuhr.plusMinutes(5)
        assertNull(PrayerTimeCalculator.activeIqama(duringFridayDhuhr, fridayTimes, settingsSkip))
    }

    @Test
    fun qiblaBearingForTripoliAndBenghaziIsSoutheast() {
        val tripoli = LibyaCities.byId("tripoli")
        val bearingT = QiblaSensorManager.calculateQiblaBearing(tripoli.latitude, tripoli.longitude)
        assertTrue("Tripoli qibla=$bearingT", bearingT in 105.0..115.0)

        val benghazi = LibyaCities.byId("benghazi")
        val bearingB = QiblaSensorManager.calculateQiblaBearing(benghazi.latitude, benghazi.longitude)
        assertTrue("Benghazi qibla=$bearingB", bearingB in 115.0..126.0)
    }

    @Test
    fun hijriRoundTripAndRamadanDatesWorkOffline() {
        val today = LocalDate.of(2026, 12, 31)
        val hijri = HijriCalendar.fromGregorian(today, 0)
        assertEquals(1448, hijri.year)

        val backToGreg = HijriCalendar.toGregorian(hijri.year, hijri.month, hijri.day, 0)
        assertEquals(today, backToGreg)

        val (rYear, rDays) = HijriCalendar.currentOrNextRamadanDates(today, 0)
        assertTrue("Ramadan year=$rYear", rYear >= 1448)
        assertTrue("Ramadan length=${rDays.size}", rDays.size in 29..30)
    }
}
