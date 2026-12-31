package ly.mihwar.weather.data.engine

import ly.mihwar.weather.data.model.AiBriefTopic
import ly.mihwar.weather.data.model.ContextualAiBrief
import ly.mihwar.weather.data.model.DailyForecastItem
import ly.mihwar.weather.data.model.HourlyWeatherPoint
import ly.mihwar.weather.data.model.LibyanCity
import ly.mihwar.weather.data.model.WeatherMood
import kotlin.math.roundToInt

/**
 * 100% Free On-Device Deterministic Arabic Weather Brief Generator.
 * Produces natural, decision-focused 2-line Arabic briefs for all 3 contextual chips:
 * - الطريق الليلة (Tonight's roads, fog, ice, rain, dust)
 * - الصقيع والمزروعات (Frost, crops, humidity, wind, coastal waves)
 * - ملخص الغد (Tomorrow's actionable outlook & model confidence)
 * Acts as an instant fallback whenever no Cloudflare Worker cached brief endpoint is configured/reachable.
 */
object ArabicWeatherBriefGenerator {

    fun generate(
        city: LibyanCity,
        hourly: List<HourlyWeatherPoint>,
        daily: List<DailyForecastItem>,
        agreementPct: Int
    ): Map<AiBriefTopic, ContextualAiBrief> {
        val now = hourly.firstOrNull() ?: return emptyMap()
        val minT = hourly.minOf { it.tempC }
        val maxGust = hourly.maxOf { it.windGustsKmh }
        val maxRain = hourly.maxOf { it.rainMm }
        val totalSnow = (hourly.sumOf { it.snowfallCm } * 10.0).roundToInt() / 10.0
        val minVis = hourly.minOf { it.visibilityKm }
        val maxDust = hourly.maxOf { it.dustUgM3 }
        val peakHour = hourly.maxByOrNull { it.precipProbPct } ?: now
        val tomorrow = daily.getOrNull(1)

        // 1) الطريق الليلة
        val roadBrief = when {
            totalSnow >= 0.4 || minT <= 0 -> ContextualAiBrief(
                AiBriefTopic.ROAD_TONIGHT,
                "أنهِ تنقلاتك مبكراً؛ خطر انجماد وزخات ثلجية على طرق ${city.nameAr} مع هبوط الحرارة إلى $minT°.",
                "تتراجع الرؤية إلى $minVis كم وهبّات الرياح تصل $maxGust كم/س — تجنّب المنحدرات ليلاً."
            )
            maxDust >= 200 -> ContextualAiBrief(
                AiBriefTopic.ROAD_TONIGHT,
                "أغلق النوافذ وأجّل السفر البري؛ غبار صحراوي مرتفع ($maxDust µg/m³) يقلّص الرؤية إلى $minVis كم.",
                "رياح ${now.windDirAr} بهبّات $maxGust كم/س — يُنصح بارتداء الكمامة لمرضى الحساسية والربو."
            )
            maxRain >= 4.0 || maxGust >= 55 -> ContextualAiBrief(
                AiBriefTopic.ROAD_TONIGHT,
                "تجنّب مجاري الأودية والمنعطفات الجبلية حول ${peakHour.hourLabel} حيث تشتد الأمطار (${peakHour.precipProbPct}%).",
                "هبّات رياح نشطة تصل $maxGust كم/س ورؤية أفقية $minVis كم — خفّض السرعة عند القيادة."
            )
            minVis <= 1.2 -> ContextualAiBrief(
                AiBriefTopic.ROAD_TONIGHT,
                "استخدم مصابيح الضباب المنخفضة؛ ضباب كثيف يخفض الرؤية إلى $minVis كم على طرق ${city.nameAr}.",
                "الأسفلت رطب بسبب الرطوبة العالية (${now.humidityPct}%)؛ اترك مسافة أمان مضاعفة."
            )
            else -> ContextualAiBrief(
                AiBriefTopic.ROAD_TONIGHT,
                "طرق ${city.nameAr} سالكة ومستقرة الليلة برؤية واسعة ($minVis كم) ورياح ${now.windDirAr} معتدلة.",
                "تنخفض الحرارة تدريجياً إلى $minT° بعد منتصف الليل؛ يُنصح بملابس مناسبة للأجواء المسائية."
            )
        }

        // 2) الصقيع والمزروعات (أو الساحل والزراعة)
        val frostBrief = when {
            minT <= 2 -> ContextualAiBrief(
                AiBriefTopic.FROST_CROPS,
                "غطِّ الشتلات والبيوت المحمية قبل الغروب؛ خطر صقيع واضح بهبوط الحرارة إلى $minT° ومستوى تجمد ${now.freezingLevelMeters} م.",
                "تجنّب الري الليلي واحمِ أنابيب المياه المكشوفة في المرتفعات حتى شروق الغد."
            )
            maxDust >= 200 -> ContextualAiBrief(
                AiBriefTopic.FROST_CROPS,
                "الهواء جاف ومغبّر (رطوبة ${now.humidityPct}%، AOD ${now.aerosolOpticalDepth})؛ اروِ المزروعات فجراً لتقليل التبخر.",
                "تجنّب إشعال أي مخلفات زراعية بسبب نشاط هبّات الرياح ($maxGust كم/س)."
            )
            city.isCoastal && (now.coastalWaveMeters ?: 0.0) >= 2.0 -> ContextualAiBrief(
                AiBriefTopic.FROST_CROPS,
                "البحر هائج على ساحل ${city.nameAr} بارتفاع موج ${now.coastalWaveMeters} م — يُنصح بتأجيل الإبحار والصيد.",
                "لا خطر صقيع (الصغرى $minT°)، لكن ثبّت أغطية المشاتل ضد هبّات $maxGust كم/س."
            )
            maxRain >= 2.0 -> ContextualAiBrief(
                AiBriefTopic.FROST_CROPS,
                "لا خطر صقيع (الصغرى $minT°)؛ الأمطار القادمة نافعة للغلال — تأكّد من فتح مصارف المياه.",
                "أجّل الرش الورقي للمحاصيل حتى توقف الزخات وتراجع الرطوبة (${now.humidityPct}%)."
            )
            else -> ContextualAiBrief(
                AiBriefTopic.FROST_CROPS,
                "أجواء مستقرة وملائمة للأعمال الزراعية حول ${city.nameAr} بدون خطر صقيع (الصغرى $minT°).",
                "جودة الهواء جيدة (غبار ${now.dustUgM3} µg/m³) ورطوبة متوازنة ${now.humidityPct}%."
            )
        }

        // 3) ملخص الغد
        val tomorrowBrief = if (tomorrow != null) {
            val tSummary = when (tomorrow.mood) {
                WeatherMood.SNOW_FROST -> "استمرار الأجواء الباردة مع فرص ثلجية (${tomorrow.precipProbPct}%) وعظمى ${tomorrow.maxTempC}° / صغرى ${tomorrow.minTempC}°."
                WeatherMood.RAIN_STORM -> "أجواء ماطرة محتملة غداً (${tomorrow.precipProbPct}%) بحرارة بين ${tomorrow.minTempC}° و${tomorrow.maxTempC}° — احمل مظلة."
                WeatherMood.FOG_MIST -> "ضباب صباحي خفيف يتلاشى تدريجياً ليتحول إلى طقس لطيف بين ${tomorrow.minTempC}° و${tomorrow.maxTempC}°."
                WeatherMood.DUST_GHIBLI -> "استمرار العوالق الترابية نهار الغد مع حرارة تصل ${tomorrow.maxTempC}° وصغرى ${tomorrow.minTempC}°."
                WeatherMood.CLEAR_SUNNY -> "طقس مستقر ومشمس غداً على ${city.nameAr} بعظمى ${tomorrow.maxTempC}° وصغرى ${tomorrow.minTempC}°."
            }
            ContextualAiBrief(
                AiBriefTopic.TOMORROW_OUTLOOK,
                tSummary,
                "درجة توافق النماذج العالمية (ECMWF و${if (city.latitude >= 30.0) "ICON-EU" else "ICON"} وGFS) تبلغ $agreementPct%."
            )
        } else {
            ContextualAiBrief(
                AiBriefTopic.TOMORROW_OUTLOOK,
                "أجواء متوازنة خلال الساعات القادمة في ${city.nameAr} بدرجة توافق $agreementPct% بين النماذج.",
                "تابع المسار الساعي أعلاه لمعرفة توقيت تغيّر الرياح والهطول بدقة."
            )
        }

        return mapOf(
            AiBriefTopic.ROAD_TONIGHT to roadBrief,
            AiBriefTopic.FROST_CROPS to frostBrief,
            AiBriefTopic.TOMORROW_OUTLOOK to tomorrowBrief
        )
    }
}
