package ly.mihwar.weather

import ly.mihwar.weather.data.cache.ScenarioJsonCodec
import ly.mihwar.weather.data.cities.LibyanCities
import ly.mihwar.weather.data.engine.ArabicWeatherBriefGenerator
import ly.mihwar.weather.data.engine.ModelAgreementCalculator
import ly.mihwar.weather.data.mock.ShahatMockRepository
import ly.mihwar.weather.data.model.AiBriefTopic
import ly.mihwar.weather.data.model.ModelSnapshot
import ly.mihwar.weather.data.model.TempUnit
import ly.mihwar.weather.data.model.UnitFormatter
import ly.mihwar.weather.data.model.WeatherMood
import ly.mihwar.weather.data.model.WindUnit
import ly.mihwar.weather.data.remote.OpenMeteoClient
import ly.mihwar.weather.data.remote.RainViewerClient
import ly.mihwar.weather.ui.screens.ModelDivergenceEvaluator
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class MihwarEngineTest {

    @Test
    fun northernLibyaUsesIconEuAndSouthernFallsBackToIconGlobal() {
        val shahat = LibyanCities.byId("shahat")
        val tripoli = LibyanCities.byId("tripoli")
        val benghazi = LibyanCities.byId("benghazi")
        val sebha = LibyanCities.byId("sebha")
        val kufrah = LibyanCities.byId("al_kufrah")
        val ghat = LibyanCities.byId("ghat")

        assertEquals("icon_eu", shahat.preferredIconModel)
        assertEquals("icon_eu", tripoli.preferredIconModel)
        assertEquals("icon_eu", benghazi.preferredIconModel)

        assertEquals("icon_global", sebha.preferredIconModel)
        assertEquals("icon_global", kufrah.preferredIconModel)
        assertEquals("icon_global", ghat.preferredIconModel)
    }

    @Test
    fun modelAgreementReflectsConvergenceAndDivergence() {
        val tight = listOf(
            ModelSnapshot(modelNameAr = "ECMWF", modelCode = "ecmwf_ifs025", tempC = 10, feelsLikeC = 8, precipProbPct = 20, precipMm = 1.0, snowCm = 0.0, windSpeedKmh = 18, windGustKmh = 24),
            ModelSnapshot(modelNameAr = "ICON-EU", modelCode = "icon_eu", tempC = 10, feelsLikeC = 8, precipProbPct = 25, precipMm = 1.2, snowCm = 0.0, windSpeedKmh = 19, windGustKmh = 25),
            ModelSnapshot(modelNameAr = "GFS", modelCode = "gfs_seamless", tempC = 11, feelsLikeC = 9, precipProbPct = 20, precipMm = 0.8, snowCm = 0.0, windSpeedKmh = 17, windGustKmh = 23)
        )
        val tightRes = ModelAgreementCalculator.compute(tight)
        assertTrue("Expected >= 88%, got ${tightRes.confidencePct}", tightRes.confidencePct >= 88)

        val divergent = listOf(
            ModelSnapshot(modelNameAr = "ECMWF", modelCode = "ecmwf_ifs025", tempC = 2, feelsLikeC = -2, precipProbPct = 90, precipMm = 18.0, snowCm = 4.5, windSpeedKmh = 42, windGustKmh = 65),
            ModelSnapshot(modelNameAr = "ICON-EU", modelCode = "icon_eu", tempC = 7, feelsLikeC = 4, precipProbPct = 30, precipMm = 2.0, snowCm = 0.0, windSpeedKmh = 24, windGustKmh = 35),
            ModelSnapshot(modelNameAr = "GFS", modelCode = "gfs_seamless", tempC = 10, feelsLikeC = 9, precipProbPct = 10, precipMm = 0.0, snowCm = 0.0, windSpeedKmh = 14, windGustKmh = 22)
        )
        val divRes = ModelAgreementCalculator.compute(divergent)
        assertTrue("Expected < 65%, got ${divRes.confidencePct}", divRes.confidencePct < 65)
    }

    @Test
    fun openMeteoFusionParserCombinesAllModelsCamsAndMarine() {
        val susa = LibyanCities.byId("susa") // coastal northern city
        fun buildForecast(tempOffset: Double, snowVal: Double): JSONObject {
            val times = JSONArray()
            val temps = JSONArray()
            val feels = JSONArray()
            val probs = JSONArray()
            val rain = JSONArray()
            val snow = JSONArray()
            val depth = JSONArray()
            val wmo = JSONArray()
            val prs = JSONArray()
            val clouds = JSONArray()
            val vis = JSONArray()
            val wind = JSONArray()
            val gusts = JSONArray()
            val dir = JSONArray()
            val hum = JSONArray()
            val dew = JSONArray()
            val uv = JSONArray()
            val frz = JSONArray()

            val start = LocalDateTime.of(2026, 12, 31, 0, 0)
            for (h in 0 until 48) {
                times.put(start.plusHours(h.toLong()).toString().take(16))
                temps.put(8.0 + tempOffset)
                feels.put(5.5 + tempOffset)
                probs.put(75)
                rain.put(3.2)
                snow.put(snowVal)
                depth.put(0.0)
                wmo.put(63)
                prs.put(1008.0)
                clouds.put(92)
                vis.put(4200.0)
                wind.put(34.0)
                gusts.put(56.0)
                dir.put(310.0)
                hum.put(88)
                dew.put(6.0)
                uv.put(1.0)
                frz.put(1400.0)
            }

            val dTimes = JSONArray()
            val dWmo = JSONArray()
            val dMax = JSONArray()
            val dMin = JSONArray()
            val dProb = JSONArray()
            val dRain = JSONArray()
            val dSnow = JSONArray()
            val dRise = JSONArray()
            val dSet = JSONArray()
            for (d in 0 until 7) {
                dTimes.put(start.toLocalDate().plusDays(d.toLong()).toString())
                dWmo.put(63)
                dMax.put(13.0 + d)
                dMin.put(6.0 + d)
                dProb.put(70)
                dRain.put(12.0)
                dSnow.put(0.0)
                dRise.put("2026-12-31T07:38")
                dSet.put("2026-12-31T17:46")
            }

            return JSONObject()
                .put(
                    "hourly",
                    JSONObject()
                        .put("time", times)
                        .put("temperature_2m", temps)
                        .put("apparent_temperature", feels)
                        .put("precipitation_probability", probs)
                        .put("precipitation", rain)
                        .put("rain", rain)
                        .put("snowfall", snow)
                        .put("snow_depth", depth)
                        .put("weather_code", wmo)
                        .put("surface_pressure", prs)
                        .put("cloud_cover", clouds)
                        .put("visibility", vis)
                        .put("wind_speed_10m", wind)
                        .put("wind_gusts_10m", gusts)
                        .put("wind_direction_10m", dir)
                        .put("relative_humidity_2m", hum)
                        .put("dew_point_2m", dew)
                        .put("uv_index", uv)
                        .put("freezing_level_height", frz)
                )
                .put(
                    "daily",
                    JSONObject()
                        .put("time", dTimes)
                        .put("weather_code", dWmo)
                        .put("temperature_2m_max", dMax)
                        .put("temperature_2m_min", dMin)
                        .put("precipitation_probability_max", dProb)
                        .put("precipitation_sum", dRain)
                        .put("snowfall_sum", dSnow)
                        .put("sunrise", dRise)
                        .put("sunset", dSet)
                )
        }

        val camsArr = JSONArray().apply { repeat(48) { put(24.0) } }
        val aodArr = JSONArray().apply { repeat(48) { put(0.14) } }
        val cams = JSONObject().put(
            "hourly",
            JSONObject()
                .put("dust", camsArr)
                .put("pm10", camsArr)
                .put("pm2_5", camsArr)
                .put("aerosol_optical_depth", aodArr)
        )
        val marine = JSONObject().put(
            "hourly",
            JSONObject().put("wave_height", JSONArray().apply { repeat(48) { put(2.3) } })
        )

        val scenario = OpenMeteoClient.parseCombinedScenario(
            city = susa,
            ecmwfJson = buildForecast(0.0, 0.0),
            iconJson = buildForecast(-0.5, 0.0),
            gfsJson = buildForecast(0.5, 0.0),
            camsJson = cams,
            marineJson = marine,
            nowLibya = LocalDateTime.of(2026, 12, 31, 14, 0),
            fetchedAtMs = 1_700_000_000_000L
        )

        assertEquals(8, scenario.hourlyPoints.size)
        assertEquals(7, scenario.dailyOutlook.size)
        assertEquals(3, scenario.models.size)
        assertEquals(12, scenario.hourlyPrecipBars.size)
        assertEquals(WeatherMood.RAIN_STORM, scenario.defaultMood)
        assertEquals(2.3, scenario.hourlyPoints.first().coastalWaveMeters!!, 0.05)
        assertEquals(24, scenario.hourlyPoints.first().dustUgM3)
        assertEquals(3, scenario.aiBriefs.size)

        // Verify offline DataStore JSON codec round-trip
        val encoded = ScenarioJsonCodec.encode(scenario)
        val decoded = ScenarioJsonCodec.decode(encoded)
        assertNotNull(decoded)
        assertEquals(scenario.city.id, decoded!!.city.id)
        assertEquals(scenario.modelAgreementPct, decoded.modelAgreementPct)
        assertEquals(scenario.dailyOutlook.size, decoded.dailyOutlook.size)
        assertEquals(scenario.hourlyPoints.first().coastalWaveMeters, decoded.hourlyPoints.first().coastalWaveMeters)
    }

    @Test
    fun deterministicArabicBriefCoversAllThreeTopicsAcrossMoods() {
        val shahat = LibyanCities.byId("shahat")
        for (mood in WeatherMood.entries) {
            val mock = ShahatMockRepository.scenarioFor(shahat, mood)
            val generated = ArabicWeatherBriefGenerator.generate(
                city = shahat,
                hourly = mock.hourlyPoints,
                daily = mock.dailyOutlook,
                agreementPct = mock.modelAgreementPct
            )
            for (topic in AiBriefTopic.entries) {
                val brief = generated[topic]
                assertNotNull("Missing brief for $mood / $topic", brief)
                assertTrue(brief!!.decisionLine1.isNotBlank())
                assertTrue(brief.decisionLine2.isNotBlank())
            }
        }
    }

    @Test
    fun unitFormatterConvertsTemperatureAndWindAccurately() {
        assertEquals("0°", UnitFormatter.formatTemp(0, TempUnit.CELSIUS))
        assertEquals("32°", UnitFormatter.formatTemp(0, TempUnit.FAHRENHEIT))
        assertEquals("68°", UnitFormatter.formatTemp(20, TempUnit.FAHRENHEIT))

        assertEquals("50 كم/س", UnitFormatter.formatWind(50, WindUnit.KMH))
        assertEquals("27 عقدة", UnitFormatter.formatWind(50, WindUnit.KNOTS))
    }

    @Test
    fun modelDivergenceEvaluatorDetectsThresholds() {
        assertFalse(ModelDivergenceEvaluator.isIntDivergent(listOf(10, 11, 10), 2))
        assertTrue(ModelDivergenceEvaluator.isIntDivergent(listOf(10, 12, 11), 2))
        assertFalse(ModelDivergenceEvaluator.isDoubleDivergent(listOf(1.0, 2.5, 3.0), 5.0))
        assertTrue(ModelDivergenceEvaluator.isDoubleDivergent(listOf(1.0, 7.5, 3.0), 5.0))
    }

    @Test
    fun rainViewerManifestParserBuildsLiveSatelliteAndRainUrls() {
        val sample = """
        {
          "host": "https://tilecache.rainviewer.com",
          "radar": {
            "past": [{"time": 1735660800, "path": "/v2/radar/1735660800"}],
            "nowcast": [{"time": 1735661400, "path": "/v2/radar/1735661400"}]
          },
          "satellite": {
            "infrared": [{"time": 1735660800, "path": "/v2/satellite/1735660800"}]
          }
        }
        """.trimIndent()
        val manifest = RainViewerClient.parseManifestJson(sample)
        assertEquals(1, manifest.satelliteFrames.size)
        assertEquals(2, manifest.rainFrames.size)
        assertTrue(manifest.satelliteFrames.first().second.contains("/v2/satellite/1735660800/256/{z}/{x}/{y}/0/0_0.png"))
        assertTrue(manifest.rainFrames.last().second.contains("/v2/radar/1735661400/256/{z}/{x}/{y}/2/1_1.png"))
    }
}
