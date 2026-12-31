package ly.nidaa.app

import ly.nidaa.app.data.cities.LibyaCities
import ly.nidaa.app.data.model.AppSettings
import ly.nidaa.app.data.model.LibyaRegion
import ly.nidaa.app.engine.HijriCalendar
import ly.nidaa.app.engine.PrayerTimeCalculator
import ly.nidaa.app.sensor.QiblaSensorManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class NidaaEngineTest {

    @Test
    fun libyaCitiesCoversAllEightRegions() {
        assertTrue("Expected at least 60 Libyan cities", LibyaCities.all.size >= 60)
        for (region in LibyaRegion.entries) {
            assertTrue("Region ${region.arabicName} must have cities", LibyaCities.byRegion(region).isNotEmpty())
        }
        val searchHits = LibyaCities.search("اطرابلس")
        assertTrue(searchHits.isEmpty()) // sanity
        val tripoliHits = LibyaCities.search("طرابلس")
        assertTrue(tripoliHits.any { it.id == "tripoli" })
        val shahatHits = LibyaCities.search("شحات")
        assertTrue(shahatHits.any { it.id == "shahat" })
    }

    @Test
    fun tripoliPrayerTimesAreChronologicallyOrdered() {
        val tripoli = LibyaCities.byId("tripoli")
        val date = LocalDate.of(2026, 6, 21)
        val settings = AppSettings(selectedCityId = "tripoli", firstFajrOffsetMinutes = 20)
        val t = PrayerTimeCalculator.calculate(date, tripoli, settings)

        assertTrue(t.fajrFirstAdhan.isBefore(t.fajr))
        assertTrue(t.fajr.isBefore(t.sunrise))
        assertTrue(t.sunrise.isBefore(t.dhuhr))
        assertTrue(t.dhuhr.isBefore(t.asr))
        assertTrue(t.asr.isBefore(t.maghrib))
        assertTrue(t.maghrib.isBefore(t.isha))
        // Tripoli Fajr on summer solstice with 19.5° UTC+2 should be around 03:50–04:35
        assertTrue("Fajr hour=${t.fajr.hour}", t.fajr.hour in 3..5)
        // Tripoli Maghrib on summer solstice should be around 20:05–20:30
        assertTrue("Maghrib hour=${t.maghrib.hour}", t.maghrib.hour in 19..21)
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
    fun hijriAndRamadanDatesWorkOffline() {
        val today = LocalDate.of(2026, 12, 31)
        val hijri = HijriCalendar.fromGregorian(today, 0)
        assertEquals(1448, hijri.year)
        val (rYear, rDays) = HijriCalendar.currentOrNextRamadanDates(today, 0)
        assertTrue("Ramadan year=$rYear", rYear >= 1448)
        assertTrue("Ramadan length=${rDays.size}", rDays.size in 29..30)
    }
}
