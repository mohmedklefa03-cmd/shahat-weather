package ly.mihwar.weather.data.mock

import ly.mihwar.weather.data.cities.LibyanCities
import ly.mihwar.weather.data.model.AiBriefTopic
import ly.mihwar.weather.data.model.ContextualAiBrief
import ly.mihwar.weather.data.model.DailyForecastItem
import ly.mihwar.weather.data.model.HourlyWeatherPoint
import ly.mihwar.weather.data.model.LibyanCity
import ly.mihwar.weather.data.model.ModelSnapshot
import ly.mihwar.weather.data.model.WeatherMood
import ly.mihwar.weather.data.model.WeatherScenario

/**
 * Realistic Milestone 1 scenarios for Shahat (621 m, Jabal Akhdar) and other Libyan cities
 * featuring actionable 3-topic cached AI briefs and 7-day outlook across all 5 atmospheric moods.
 */
object ShahatMockRepository {

    fun scenarioFor(city: LibyanCity, mood: WeatherMood): WeatherScenario {
        val coastalWave = if (city.isCoastal) {
            when (mood) {
                WeatherMood.RAIN_STORM -> 2.8
                WeatherMood.SNOW_FROST -> 2.4
                WeatherMood.DUST_GHIBLI -> 1.9
                WeatherMood.FOG_MIST -> 1.1
                WeatherMood.CLEAR_SUNNY -> 0.6
            }
        } else null

        val iconLabel = if (city.latitude >= 30.0) "ICON-EU (6.5 كم)" else "ICON-Global"

        return when (mood) {
            WeatherMood.SNOW_FROST -> WeatherScenario(
                city = city,
                defaultMood = WeatherMood.SNOW_FROST,
                hiTempC = 4,
                loTempC = -1,
                modelAgreementPct = 88,
                hazardBadgeAr = "تنبيه صقيع وثلوج — مرتفعات ${city.nameAr}",
                aiBriefs = mapOf(
                    AiBriefTopic.ROAD_TONIGHT to ContextualAiBrief(
                        AiBriefTopic.ROAD_TONIGHT,
                        "أنهِ تنقلاتك قبل 21:00؛ انجماد متوقع على طريق ${city.nameAr}–البيضاء مع هبوط الحرارة للصفر.",
                        "تجنّب المنحدرات الجبلية بعد منتصف الليل حيث تتراجع الرؤية إلى 600 م بسبب الضباب المتجمد."
                    ),
                    AiBriefTopic.FROST_CROPS to ContextualAiBrief(
                        AiBriefTopic.FROST_CROPS,
                        "غطِّ الشتلات والبيوت المحمية قبل الغروب؛ ذروة الصقيع (-1°) تمتد بين 00:00 و05:00 فجراً.",
                        "أوقف الري الليلي وأحكم إغلاق أنابيب المياه المكشوفة لحمايتها من التجمد المبكر."
                    ),
                    AiBriefTopic.TOMORROW_OUTLOOK to ContextualAiBrief(
                        AiBriefTopic.TOMORROW_OUTLOOK,
                        "ينحسر التساقط الثلجي صباحاً وتتحسن الطرق تدريجياً بدءاً من 09:30 مع سطوع شمس بارد.",
                        "أجواء مستقرة نهاراً حول 6°، مع بقاء البرودة القاسية ليلاً وفرصة ندى متجمد خفيف."
                    )
                ),
                sunriseTime = "07:42",
                sunsetTime = "17:48",
                moonPhaseAr = "هلال متزايد",
                hourlyPoints = listOf(
                    HourlyWeatherPoint("الآن", WeatherMood.SNOW_FROST, 2, -2, "زخات ثلجية خفيفة", 82, 2.4, 1.8, 3.0, 580, 34, 58, "شمالي غربي", 91, 1, 1008, 1.6, 95, 1, 14, 18, 8, 0.08, coastalWave),
                    HourlyWeatherPoint("18:00", WeatherMood.SNOW_FROST, 1, -3, "ثلوج متقطعة", 88, 1.9, 2.6, 4.5, 520, 38, 62, "شمالي غربي", 93, 0, 1007, 1.1, 100, 0, 11, 15, 7, 0.07, coastalWave),
                    HourlyWeatherPoint("21:00", WeatherMood.SNOW_FROST, 0, -4, "صقيع وثلج خفيف", 76, 1.0, 1.9, 6.0, 480, 32, 54, "شمالي", 95, -1, 1009, 0.9, 92, 0, 10, 14, 6, 0.06, coastalWave),
                    HourlyWeatherPoint("00:00", WeatherMood.SNOW_FROST, -1, -5, "انجماد على الطرق", 60, 0.4, 0.8, 6.5, 430, 26, 46, "شمالي", 94, -2, 1011, 1.4, 80, 0, 9, 12, 5, 0.06, coastalWave),
                    HourlyWeatherPoint("03:00", WeatherMood.FOG_MIST, 0, -4, "ضباب بارد وصقيع", 40, 0.2, 0.2, 6.0, 500, 20, 36, "شمالي غربي", 96, -1, 1013, 0.6, 85, 0, 10, 13, 6, 0.07, coastalWave),
                    HourlyWeatherPoint("06:00", WeatherMood.FOG_MIST, 1, -2, "ضباب جبلي كثيف", 30, 0.0, 0.0, 5.0, 650, 18, 30, "غربي", 92, 0, 1015, 0.8, 72, 0, 12, 16, 7, 0.08, coastalWave),
                    HourlyWeatherPoint("09:00", WeatherMood.CLEAR_SUNNY, 4, 1, "انفراج جزئي بارد", 18, 0.0, 0.0, 3.0, 920, 16, 28, "غربي", 78, 1, 1017, 9.5, 42, 3, 15, 19, 8, 0.10, coastalWave),
                    HourlyWeatherPoint("12:00", WeatherMood.CLEAR_SUNNY, 6, 3, "غائم جزئياً وبارد", 12, 0.0, 0.0, 1.0, 1150, 14, 24, "غربي", 68, 1, 1018, 14.0, 35, 4, 16, 21, 9, 0.11, coastalWave)
                ),
                dailyOutlook = listOf(
                    DailyForecastItem("اليوم", WeatherMood.SNOW_FROST, 85, true, -1, 4),
                    DailyForecastItem("الجمعة", WeatherMood.FOG_MIST, 28, false, 1, 8),
                    DailyForecastItem("السبت", WeatherMood.CLEAR_SUNNY, 10, false, 3, 11),
                    DailyForecastItem("الأحد", WeatherMood.RAIN_STORM, 68, false, 4, 10),
                    DailyForecastItem("الإثنين", WeatherMood.RAIN_STORM, 52, false, 3, 9),
                    DailyForecastItem("الثلاثاء", WeatherMood.FOG_MIST, 18, false, 4, 12),
                    DailyForecastItem("الأربعاء", WeatherMood.CLEAR_SUNNY, 5, false, 6, 15)
                ),
                models = listOf(
                    ModelSnapshot(modelNameAr = "ECMWF الأوروبي", modelCode = "ecmwf_ifs025", tempC = 2, feelsLikeC = -2, precipProbPct = 82, precipMm = 11.4, snowCm = 4.2, windSpeedKmh = 34, windGustKmh = 58),
                    ModelSnapshot(modelNameAr = iconLabel, modelCode = city.preferredIconModel, tempC = 1, feelsLikeC = -3, precipProbPct = 88, precipMm = 13.0, snowCm = 5.1, windSpeedKmh = 38, windGustKmh = 61),
                    ModelSnapshot(modelNameAr = "GFS الأمريكي", modelCode = "gfs_seamless", tempC = 2, feelsLikeC = -1, precipProbPct = 76, precipMm = 9.8, snowCm = 3.4, windSpeedKmh = 31, windGustKmh = 55)
                ),
                hourlyPrecipBars = listOf(
                    ly.mihwar.weather.data.model.HourlyPrecipBar("الآن", 82, 2.4, 1.8),
                    ly.mihwar.weather.data.model.HourlyPrecipBar("18", 88, 1.9, 2.6),
                    ly.mihwar.weather.data.model.HourlyPrecipBar("20", 80, 1.4, 2.1),
                    ly.mihwar.weather.data.model.HourlyPrecipBar("22", 74, 1.0, 1.8),
                    ly.mihwar.weather.data.model.HourlyPrecipBar("00", 60, 0.4, 0.8),
                    ly.mihwar.weather.data.model.HourlyPrecipBar("02", 45, 0.2, 0.3),
                    ly.mihwar.weather.data.model.HourlyPrecipBar("04", 35, 0.1, 0.1),
                    ly.mihwar.weather.data.model.HourlyPrecipBar("06", 28, 0.0, 0.0),
                    ly.mihwar.weather.data.model.HourlyPrecipBar("08", 20, 0.0, 0.0),
                    ly.mihwar.weather.data.model.HourlyPrecipBar("10", 14, 0.0, 0.0)
                )
            )

            WeatherMood.RAIN_STORM -> WeatherScenario(
                city = city,
                defaultMood = WeatherMood.RAIN_STORM,
                hiTempC = 11,
                loTempC = 6,
                modelAgreementPct = 84,
                hazardBadgeAr = "أمطار غزيرة وهبّات 72 كم/س",
                aiBriefs = mapOf(
                    AiBriefTopic.ROAD_TONIGHT to ContextualAiBrief(
                        AiBriefTopic.ROAD_TONIGHT,
                        "تجنّب مجاري الأودية والمنعطفات الجبلية بين 18:00 و21:00 أثناء ذروة الهطول (22 مم).",
                        "هبّات غربية نشطة تصل 72 كم/س على المرتفعات المكشوفة؛ خفّض السرعة عند القيادة."
                    ),
                    AiBriefTopic.FROST_CROPS to ContextualAiBrief(
                        AiBriefTopic.FROST_CROPS,
                        "لا خطر صقيع الليلة (الصغرى 6°)، لكن يُنصح بتثبيت أغطية البيوت البلاستيكية ضد الرياح القوية.",
                        "الأمطار وفيرة ونافعة لأشجار الزيتون والغلال؛ تأكّد من فتح مصارف المياه حول الحقول."
                    ),
                    AiBriefTopic.TOMORROW_OUTLOOK to ContextualAiBrief(
                        AiBriefTopic.TOMORROW_OUTLOOK,
                        "تتوقف الزخات بعد الفجر ويبدأ التحسن الواضح من 09:00 صباحاً مع تراجع الرياح إلى 16 كم/س.",
                        "نهار غائم جزئياً ومعتدل (12°) مناسب لإنجاز المشاوير والأنشطة الخارجية بأمان."
                    )
                ),
                sunriseTime = "07:40",
                sunsetTime = "17:50",
                moonPhaseAr = "تربيع أول",
                hourlyPoints = listOf(
                    HourlyWeatherPoint("الآن", WeatherMood.RAIN_STORM, 9, 6, "أمطار رعدية غزيرة", 92, 8.6, 0.0, 0.0, 1450, 42, 66, "غربي", 90, 7, 1004, 3.2, 100, 1, 18, 22, 10, 0.12, coastalWave),
                    HourlyWeatherPoint("18:00", WeatherMood.RAIN_STORM, 8, 5, "زخات غزيرة وعاصفة", 95, 11.2, 0.0, 0.0, 1380, 46, 72, "شمالي غربي", 93, 7, 1002, 2.4, 100, 0, 15, 19, 8, 0.10, coastalWave),
                    HourlyWeatherPoint("21:00", WeatherMood.RAIN_STORM, 7, 4, "أمطار متوسطة متواصلة", 84, 5.4, 0.0, 0.0, 1300, 36, 58, "شمالي غربي", 91, 6, 1005, 4.0, 96, 0, 14, 18, 8, 0.09, coastalWave),
                    HourlyWeatherPoint("00:00", WeatherMood.RAIN_STORM, 7, 4, "زخات متفرقة", 68, 2.1, 0.0, 0.0, 1280, 28, 46, "غربي", 89, 5, 1008, 6.0, 88, 0, 13, 17, 7, 0.09, coastalWave),
                    HourlyWeatherPoint("03:00", WeatherMood.FOG_MIST, 6, 4, "رذاذ وضباب خفيف", 45, 0.6, 0.0, 0.0, 1350, 22, 36, "غربي", 92, 5, 1011, 2.8, 82, 0, 12, 16, 7, 0.09, coastalWave),
                    HourlyWeatherPoint("06:00", WeatherMood.FOG_MIST, 7, 5, "غيوم منخفضة رطبة", 34, 0.2, 0.0, 0.0, 1420, 18, 30, "غربي", 88, 5, 1013, 5.2, 75, 0, 14, 18, 8, 0.10, coastalWave),
                    HourlyWeatherPoint("09:00", WeatherMood.CLEAR_SUNNY, 10, 9, "غائم جزئياً", 20, 0.0, 0.0, 0.0, 1600, 16, 26, "جنوبي غربي", 74, 6, 1016, 12.0, 48, 4, 16, 20, 9, 0.12, coastalWave),
                    HourlyWeatherPoint("12:00", WeatherMood.CLEAR_SUNNY, 12, 11, "صحو مائل للبرودة", 10, 0.0, 0.0, 0.0, 1750, 14, 22, "غربي", 64, 5, 1017, 16.0, 28, 5, 18, 22, 10, 0.13, coastalWave)
                ),
                dailyOutlook = listOf(
                    DailyForecastItem("اليوم", WeatherMood.RAIN_STORM, 92, false, 6, 11),
                    DailyForecastItem("الجمعة", WeatherMood.CLEAR_SUNNY, 18, false, 7, 14),
                    DailyForecastItem("السبت", WeatherMood.CLEAR_SUNNY, 8, false, 8, 16),
                    DailyForecastItem("الأحد", WeatherMood.FOG_MIST, 22, false, 9, 15),
                    DailyForecastItem("الإثنين", WeatherMood.RAIN_STORM, 74, false, 7, 12),
                    DailyForecastItem("الثلاثاء", WeatherMood.RAIN_STORM, 45, false, 6, 11),
                    DailyForecastItem("الأربعاء", WeatherMood.CLEAR_SUNNY, 10, false, 8, 15)
                ),
                models = listOf(
                    ModelSnapshot(modelNameAr = "ECMWF الأوروبي", modelCode = "ecmwf_ifs025", tempC = 9, feelsLikeC = 6, precipProbPct = 90, precipMm = 24.5, snowCm = 0.0, windSpeedKmh = 42, windGustKmh = 68),
                    ModelSnapshot(modelNameAr = iconLabel, modelCode = city.preferredIconModel, tempC = 8, feelsLikeC = 5, precipProbPct = 94, precipMm = 26.8, snowCm = 0.0, windSpeedKmh = 46, windGustKmh = 72),
                    ModelSnapshot(modelNameAr = "GFS الأمريكي", modelCode = "gfs_seamless", tempC = 10, feelsLikeC = 7, precipProbPct = 82, precipMm = 19.2, snowCm = 0.0, windSpeedKmh = 38, windGustKmh = 61)
                )
            )

            WeatherMood.FOG_MIST -> WeatherScenario(
                city = city,
                defaultMood = WeatherMood.FOG_MIST,
                hiTempC = 14,
                loTempC = 7,
                modelAgreementPct = 91,
                hazardBadgeAr = "ضباب جبلي كثيف — رؤية 400 م",
                aiBriefs = mapOf(
                    AiBriefTopic.ROAD_TONIGHT to ContextualAiBrief(
                        AiBriefTopic.ROAD_TONIGHT,
                        "استخدم مصابيح الضباب المنخفضة؛ تنخفض الرؤية إلى 300 م على طرق ${city.nameAr} بين 18:00 و02:00.",
                        "الأسفلت رطب وزلق بسبب الندى الكثيف؛ اترك مسافة أمان مضاعفة عند المنحدرات."
                    ),
                    AiBriefTopic.FROST_CROPS to ContextualAiBrief(
                        AiBriefTopic.FROST_CROPS,
                        "رطوبة مرتفعة (98%) مع هواء نقي تماماً من الغبار؛ لا خطر صقيع مع حرارة مستقرة حول 7°.",
                        "تجنّب رش المبيدات أو الأسمدة الورقية مساءً بسبب تكثّف الندى الكثيف على الأوراق."
                    ),
                    AiBriefTopic.TOMORROW_OUTLOOK to ContextualAiBrief(
                        AiBriefTopic.TOMORROW_OUTLOOK,
                        "يتلاشى الضباب سريعاً بعد 08:30 صباحاً ليتحول الطقس إلى مشمس ومعتدل (14°) حتى الغروب.",
                        "فرصة ممتازة للقيادة والسفر البري نهار الغد مع رؤية أفقية تتجاوز 18 كم."
                    )
                ),
                sunriseTime = "07:36",
                sunsetTime = "17:54",
                moonPhaseAr = "بدر مكتمل",
                hourlyPoints = listOf(
                    HourlyWeatherPoint("الآن", WeatherMood.FOG_MIST, 10, 9, "ضباب مسائي كثيف", 18, 0.0, 0.0, 0.0, 1950, 11, 18, "شمالي شرقي", 97, 9, 1020, 0.4, 92, 0, 16, 20, 9, 0.11, coastalWave),
                    HourlyWeatherPoint("18:00", WeatherMood.FOG_MIST, 9, 8, "ضباب وشبورة كثيفة", 20, 0.1, 0.0, 0.0, 1900, 9, 15, "شرقي", 98, 9, 1021, 0.3, 95, 0, 15, 19, 8, 0.10, coastalWave),
                    HourlyWeatherPoint("21:00", WeatherMood.FOG_MIST, 8, 7, "ضباب مستقر ورطوبة عالية", 15, 0.0, 0.0, 0.0, 1860, 8, 13, "شمالي شرقي", 98, 8, 1021, 0.35, 94, 0, 14, 18, 8, 0.10, coastalWave),
                    HourlyWeatherPoint("00:00", WeatherMood.FOG_MIST, 8, 7, "ضباب ليلي بارد", 12, 0.0, 0.0, 0.0, 1820, 7, 12, "شمالي", 97, 7, 1022, 0.5, 88, 0, 13, 17, 7, 0.09, coastalWave),
                    HourlyWeatherPoint("03:00", WeatherMood.FOG_MIST, 7, 6, "ندى كثيف وشبورة", 10, 0.0, 0.0, 0.0, 1800, 8, 14, "شمالي", 96, 6, 1022, 0.7, 82, 0, 13, 17, 7, 0.09, coastalWave),
                    HourlyWeatherPoint("06:00", WeatherMood.FOG_MIST, 8, 7, "ضباب صباحي يتلاشى", 8, 0.0, 0.0, 0.0, 1880, 10, 16, "شمالي شرقي", 91, 7, 1023, 1.8, 66, 1, 14, 18, 8, 0.10, coastalWave),
                    HourlyWeatherPoint("09:00", WeatherMood.CLEAR_SUNNY, 12, 12, "صفاء مشرق ولطيف", 5, 0.0, 0.0, 0.0, 2100, 12, 20, "شمالي شرقي", 72, 7, 1023, 14.0, 24, 4, 16, 20, 9, 0.12, coastalWave),
                    HourlyWeatherPoint("12:00", WeatherMood.CLEAR_SUNNY, 14, 14, "مشمس ومعتدل", 4, 0.0, 0.0, 0.0, 2250, 14, 22, "شمالي", 60, 6, 1022, 18.0, 15, 6, 17, 21, 9, 0.13, coastalWave)
                ),
                dailyOutlook = listOf(
                    DailyForecastItem("اليوم", WeatherMood.FOG_MIST, 18, false, 7, 14),
                    DailyForecastItem("الجمعة", WeatherMood.CLEAR_SUNNY, 5, false, 8, 16),
                    DailyForecastItem("السبت", WeatherMood.CLEAR_SUNNY, 4, false, 9, 17),
                    DailyForecastItem("الأحد", WeatherMood.FOG_MIST, 12, false, 8, 15),
                    DailyForecastItem("الإثنين", WeatherMood.CLEAR_SUNNY, 6, false, 9, 18),
                    DailyForecastItem("الثلاثاء", WeatherMood.RAIN_STORM, 48, false, 7, 13),
                    DailyForecastItem("الأربعاء", WeatherMood.CLEAR_SUNNY, 10, false, 8, 15)
                ),
                models = listOf(
                    ModelSnapshot(modelNameAr = "ECMWF الأوروبي", modelCode = "ecmwf_ifs025", tempC = 10, feelsLikeC = 9, precipProbPct = 15, precipMm = 0.0, snowCm = 0.0, windSpeedKmh = 11, windGustKmh = 18),
                    ModelSnapshot(modelNameAr = iconLabel, modelCode = city.preferredIconModel, tempC = 10, feelsLikeC = 9, precipProbPct = 18, precipMm = 0.2, snowCm = 0.0, windSpeedKmh = 12, windGustKmh = 19),
                    ModelSnapshot(modelNameAr = "GFS الأمريكي", modelCode = "gfs_seamless", tempC = 11, feelsLikeC = 10, precipProbPct = 12, precipMm = 0.0, snowCm = 0.0, windSpeedKmh = 10, windGustKmh = 17)
                )
            )

            WeatherMood.DUST_GHIBLI -> WeatherScenario(
                city = city,
                defaultMood = WeatherMood.DUST_GHIBLI,
                hiTempC = 29,
                loTempC = 18,
                modelAgreementPct = 86,
                hazardBadgeAr = "موجة قبلي وغبار CAMS مرتفع",
                aiBriefs = mapOf(
                    AiBriefTopic.ROAD_TONIGHT to ContextualAiBrief(
                        AiBriefTopic.ROAD_TONIGHT,
                        "أغلق النوافذ وأجّل السفر على الطرق المفتوحة حتى 23:00؛ تدني الرؤية إلى 1.5 كم مع هبّات 64 كم/س.",
                        "مؤشر الغبار CAMS في ذروته الآن (440 µg/m³) — يُنصح بارتداء الكمامة لمرضى الربو والحساسية."
                    ),
                    AiBriefTopic.FROST_CROPS to ContextualAiBrief(
                        AiBriefTopic.FROST_CROPS,
                        "الرياح الجنوبية الجافة (رطوبة 22%) ترفع التبخر سريعاً؛ اروِ المحاصيل في ساعات الفجر الهادئة.",
                        "تجنّب إشعال أي نيران زراعية نهائياً بسبب سرعة هبّات القبلي وجفاف الأعشاب."
                    ),
                    AiBriefTopic.TOMORROW_OUTLOOK to ContextualAiBrief(
                        AiBriefTopic.TOMORROW_OUTLOOK,
                        "ينكسر القبلي فجر الغد وتدخل رياح شمالية غربية بحرية تنقّي الأجواء وتخفض الحرارة إلى 22°.",
                        "يمكنك تهوية المنزل بعد 08:30 صباحاً مع هبوط الغبار لأقل من 65 µg/m³."
                    )
                ),
                sunriseTime = "06:34",
                sunsetTime = "19:08",
                moonPhaseAr = "أحدب متناقص",
                hourlyPoints = listOf(
                    HourlyWeatherPoint("الآن", WeatherMood.DUST_GHIBLI, 27, 28, "رياح قبليّة وغبار كثيف", 4, 0.0, 0.0, 0.0, 3600, 39, 64, "جنوبي", 22, 4, 1007, 1.8, 45, 7, 440, 295, 78, 1.18, coastalWave),
                    HourlyWeatherPoint("18:00", WeatherMood.DUST_GHIBLI, 26, 27, "أجواء مغبّرة وجافة", 5, 0.0, 0.0, 0.0, 3500, 36, 59, "جنوبي", 24, 5, 1006, 1.5, 52, 2, 485, 320, 86, 1.28, coastalWave),
                    HourlyWeatherPoint("21:00", WeatherMood.DUST_GHIBLI, 23, 23, "عوالق ترابية مستمرة", 6, 0.0, 0.0, 0.0, 3300, 30, 50, "جنوبي غربي", 30, 5, 1008, 2.2, 40, 0, 390, 260, 70, 1.05, coastalWave),
                    HourlyWeatherPoint("00:00", WeatherMood.DUST_GHIBLI, 20, 20, "تراجع تدريجي للقبلي", 8, 0.0, 0.0, 0.0, 3100, 24, 40, "جنوبي غربي", 38, 6, 1010, 3.5, 35, 0, 280, 190, 52, 0.78, coastalWave),
                    HourlyWeatherPoint("03:00", WeatherMood.DUST_GHIBLI, 18, 18, "غبار عالق خفيف", 10, 0.0, 0.0, 0.0, 2950, 18, 30, "غربي", 48, 7, 1012, 5.4, 30, 0, 190, 130, 36, 0.54, coastalWave),
                    HourlyWeatherPoint("06:00", WeatherMood.CLEAR_SUNNY, 19, 19, "تحسّن في نقاء الهواء", 8, 0.0, 0.0, 0.0, 2900, 16, 26, "شمالي غربي", 56, 10, 1014, 9.0, 22, 1, 110, 78, 24, 0.34, coastalWave),
                    HourlyWeatherPoint("09:00", WeatherMood.CLEAR_SUNNY, 22, 22, "نسيم بحري منعش", 5, 0.0, 0.0, 0.0, 2850, 18, 28, "شمالي غربي", 58, 13, 1016, 14.0, 16, 5, 65, 48, 16, 0.22, coastalWave),
                    HourlyWeatherPoint("12:00", WeatherMood.CLEAR_SUNNY, 24, 24, "صحو ومعتدل", 4, 0.0, 0.0, 0.0, 2900, 20, 30, "شمالي", 52, 13, 1017, 17.0, 12, 8, 45, 35, 12, 0.18, coastalWave)
                ),
                dailyOutlook = listOf(
                    DailyForecastItem("اليوم", WeatherMood.DUST_GHIBLI, 4, false, 18, 29),
                    DailyForecastItem("الجمعة", WeatherMood.CLEAR_SUNNY, 5, false, 15, 24),
                    DailyForecastItem("السبت", WeatherMood.CLEAR_SUNNY, 3, false, 14, 23),
                    DailyForecastItem("الأحد", WeatherMood.CLEAR_SUNNY, 2, false, 14, 25),
                    DailyForecastItem("الإثنين", WeatherMood.DUST_GHIBLI, 6, false, 17, 28),
                    DailyForecastItem("الثلاثاء", WeatherMood.CLEAR_SUNNY, 8, false, 15, 22),
                    DailyForecastItem("الأربعاء", WeatherMood.CLEAR_SUNNY, 4, false, 13, 21)
                ),
                models = listOf(
                    ModelSnapshot(modelNameAr = "ECMWF الأوروبي", modelCode = "ecmwf_ifs025", tempC = 27, feelsLikeC = 28, precipProbPct = 4, precipMm = 0.0, snowCm = 0.0, windSpeedKmh = 39, windGustKmh = 62),
                    ModelSnapshot(modelNameAr = iconLabel, modelCode = city.preferredIconModel, tempC = 28, feelsLikeC = 29, precipProbPct = 5, precipMm = 0.0, snowCm = 0.0, windSpeedKmh = 41, windGustKmh = 66),
                    ModelSnapshot(modelNameAr = "GFS الأمريكي", modelCode = "gfs_seamless", tempC = 26, feelsLikeC = 27, precipProbPct = 6, precipMm = 0.0, snowCm = 0.0, windSpeedKmh = 36, windGustKmh = 58)
                )
            )

            WeatherMood.CLEAR_SUNNY -> WeatherScenario(
                city = city,
                defaultMood = WeatherMood.CLEAR_SUNNY,
                hiTempC = 22,
                loTempC = 13,
                modelAgreementPct = 94,
                hazardBadgeAr = null,
                aiBriefs = mapOf(
                    AiBriefTopic.ROAD_TONIGHT to ContextualAiBrief(
                        AiBriefTopic.ROAD_TONIGHT,
                        "طرق ${city.nameAr} سالكة تماماً الليلة برؤية تتجاوز 18 كم ورياح شمالية خفيفة.",
                        "تنخفض الحرارة إلى 13° بعد منتصف الليل؛ يُنصح بسترة خفيفة للجلسات المسائية في الجبل."
                    ),
                    AiBriefTopic.FROST_CROPS to ContextualAiBrief(
                        AiBriefTopic.FROST_CROPS,
                        "ظروف زراعية مثالية للرش أو الحصاد حتى 17:00 مع رياح هادئة ورطوبة متوازنة (54%).",
                        "هواء نقي ومؤشر غبار منخفض جداً (18 µg/m³) بدون أي تقلبات مفاجئة."
                    ),
                    AiBriefTopic.TOMORROW_OUTLOOK to ContextualAiBrief(
                        AiBriefTopic.TOMORROW_OUTLOOK,
                        "يستمر الصحو الربيعي غداً حول 23° مع نسيم بحري لطيف وتوافق 94% بين النماذج الثلاثة.",
                        "مؤشر الأشعة فوق البنفسجية يبلغ 7 ظهراً؛ يُنصح بالظل بين 12:00 و15:00."
                    )
                ),
                sunriseTime = "06:18",
                sunsetTime = "19:22",
                moonPhaseAr = "هلال رقيق",
                hourlyPoints = listOf(
                    HourlyWeatherPoint("الآن", WeatherMood.CLEAR_SUNNY, 21, 21, "صحو ونسيم جبلي لطيف", 5, 0.0, 0.0, 0.0, 3200, 15, 23, "شمالي غربي", 54, 11, 1019, 20.0, 8, 6, 18, 22, 9, 0.12, coastalWave),
                    HourlyWeatherPoint("18:00", WeatherMood.CLEAR_SUNNY, 19, 19, "مساء صافٍ ومعتدل", 4, 0.0, 0.0, 0.0, 3150, 13, 20, "شمالي", 60, 11, 1019, 19.0, 10, 1, 16, 20, 8, 0.11, coastalWave),
                    HourlyWeatherPoint("21:00", WeatherMood.CLEAR_SUNNY, 16, 16, "سماء صافية وهادئة", 3, 0.0, 0.0, 0.0, 3050, 10, 16, "شمالي", 68, 10, 1020, 18.0, 6, 0, 15, 19, 8, 0.10, coastalWave),
                    HourlyWeatherPoint("00:00", WeatherMood.CLEAR_SUNNY, 14, 14, "ليل منعش وصافٍ", 3, 0.0, 0.0, 0.0, 2980, 9, 14, "شمالي شرقي", 74, 9, 1020, 17.0, 5, 0, 14, 18, 7, 0.10, coastalWave),
                    HourlyWeatherPoint("03:00", WeatherMood.CLEAR_SUNNY, 13, 13, "فجر هادئ ولطيف", 4, 0.0, 0.0, 0.0, 2950, 8, 13, "شمالي شرقي", 78, 9, 1020, 16.0, 8, 0, 14, 18, 7, 0.10, coastalWave),
                    HourlyWeatherPoint("06:00", WeatherMood.CLEAR_SUNNY, 14, 14, "إشراق صافٍ", 4, 0.0, 0.0, 0.0, 3000, 10, 15, "شمالي", 72, 9, 1021, 18.0, 10, 1, 15, 19, 8, 0.11, coastalWave),
                    HourlyWeatherPoint("09:00", WeatherMood.CLEAR_SUNNY, 18, 18, "مشمس ومشرق", 3, 0.0, 0.0, 0.0, 3150, 13, 19, "شمالي غربي", 58, 10, 1021, 20.0, 8, 5, 16, 20, 8, 0.12, coastalWave),
                    HourlyWeatherPoint("12:00", WeatherMood.CLEAR_SUNNY, 22, 22, "مشمس ربيعي", 2, 0.0, 0.0, 0.0, 3300, 16, 24, "شمالي غربي", 48, 10, 1020, 20.0, 5, 7, 17, 21, 9, 0.12, coastalWave)
                ),
                dailyOutlook = listOf(
                    DailyForecastItem("اليوم", WeatherMood.CLEAR_SUNNY, 5, false, 13, 22),
                    DailyForecastItem("الجمعة", WeatherMood.CLEAR_SUNNY, 3, false, 14, 23),
                    DailyForecastItem("السبت", WeatherMood.CLEAR_SUNNY, 4, false, 14, 24),
                    DailyForecastItem("الأحد", WeatherMood.FOG_MIST, 12, false, 12, 20),
                    DailyForecastItem("الإثنين", WeatherMood.CLEAR_SUNNY, 6, false, 13, 21),
                    DailyForecastItem("الثلاثاء", WeatherMood.CLEAR_SUNNY, 4, false, 14, 23),
                    DailyForecastItem("الأربعاء", WeatherMood.CLEAR_SUNNY, 2, false, 15, 25)
                ),
                models = listOf(
                    ModelSnapshot(modelNameAr = "ECMWF الأوروبي", modelCode = "ecmwf_ifs025", tempC = 21, feelsLikeC = 21, precipProbPct = 5, precipMm = 0.0, snowCm = 0.0, windSpeedKmh = 15, windGustKmh = 23),
                    ModelSnapshot(modelNameAr = iconLabel, modelCode = city.preferredIconModel, tempC = 21, feelsLikeC = 21, precipProbPct = 4, precipMm = 0.0, snowCm = 0.0, windSpeedKmh = 16, windGustKmh = 24),
                    ModelSnapshot(modelNameAr = "GFS الأمريكي", modelCode = "gfs_seamless", tempC = 22, feelsLikeC = 22, precipProbPct = 6, precipMm = 0.0, snowCm = 0.0, windSpeedKmh = 14, windGustKmh = 22)
                )
            )
        }
    }

    fun defaultShahatScenario(): WeatherScenario =
        scenarioFor(LibyanCities.defaultCity, WeatherMood.SNOW_FROST)
}
