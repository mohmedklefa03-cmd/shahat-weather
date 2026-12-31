package ly.mihwar.weather.data.model

enum class WeatherMood(val arabicLabel: String) {
    SNOW_FROST("ثلج وصقيع"),
    RAIN_STORM("أمطار وعواصف"),
    FOG_MIST("ضباب الجبل"),
    DUST_GHIBLI("قبلي وغبار"),
    CLEAR_SUNNY("صحو مشمس")
}

enum class AiBriefTopic(val chipLabelAr: String) {
    ROAD_TONIGHT("الطريق الليلة"),
    FROST_CROPS("الصقيع والمزروعات"),
    TOMORROW_OUTLOOK("ملخص الغد")
}

data class ContextualAiBrief(
    val topic: AiBriefTopic,
    val decisionLine1: String,
    val decisionLine2: String
)

data class DailyForecastItem(
    val dayNameAr: String,
    val mood: WeatherMood,
    val precipProbPct: Int,
    val isSnow: Boolean,
    val minTempC: Int,
    val maxTempC: Int
)

data class LibyanCity(
    val id: String,
    val nameAr: String,
    val regionAr: String,
    val latitude: Double,
    val longitude: Double,
    val elevationMeters: Int,
    val isCoastal: Boolean
) {
    /** Automatically uses ICON-EU (~6.5 km) for northern Libya (>= 30°N), ICON-Global for south. */
    val preferredIconModel: String
        get() = if (latitude >= 30.0) "icon_eu" else "icon_global"

    val preferredIconLabelAr: String
        get() = if (latitude >= 30.0) "ICON-EU (6.5 كم)" else "ICON-Global"
}

data class HourlyWeatherPoint(
    val hourLabel: String,
    val mood: WeatherMood,
    val tempC: Int,
    val feelsLikeC: Int,
    val conditionAr: String,
    val precipProbPct: Int,
    val rainMm: Double,
    val snowfallCm: Double,
    val snowDepthCm: Double,
    val freezingLevelMeters: Int,
    val windSpeedKmh: Int,
    val windGustsKmh: Int,
    val windDirAr: String,
    val humidityPct: Int,
    val dewPointC: Int,
    val pressureHpa: Int,
    val visibilityKm: Double,
    val cloudCoverPct: Int,
    val uvIndex: Int,
    val dustUgM3: Int,
    val pm10UgM3: Int,
    val pm25UgM3: Int,
    val aerosolOpticalDepth: Double,
    val coastalWaveMeters: Double? = null
)

data class ModelSnapshot(
    val modelNameAr: String,
    val modelCode: String,
    val tempC: Int,
    val precipProbPct: Int,
    val precipMm: Double,
    val snowCm: Double,
    val windGustKmh: Int,
    val available: Boolean = true
)

data class HourlyPrecipBar(
    val hourLabel: String,
    val precipProbPct: Int,
    val rainMm: Double,
    val snowCm: Double
) {
    val isSnow: Boolean get() = snowCm > 0.05
}

data class WeatherScenario(
    val city: LibyanCity,
    val defaultMood: WeatherMood,
    val hiTempC: Int,
    val loTempC: Int,
    val modelAgreementPct: Int,
    val modelSpreadTempC: Double = 1.0,
    val modelAgreementVerdictAr: String = "توافق مرتفع بين النماذج",
    /** Compact hazard badge shown above hero temp only during active hazards. */
    val hazardBadgeAr: String?,
    /** Pre-cached / deterministic contextual AI briefs (switched instantaneously, zero per-user API calls). */
    val aiBriefs: Map<AiBriefTopic, ContextualAiBrief>,
    val sunriseTime: String,
    val sunsetTime: String,
    val moonPhaseAr: String,
    val hourlyPoints: List<HourlyWeatherPoint>,
    val dailyOutlook: List<DailyForecastItem>,
    val models: List<ModelSnapshot>,
    val hourlyPrecipBars: List<HourlyPrecipBar> = emptyList(),
    val fetchedAtEpochMs: Long = 0L,
    val isFromCache: Boolean = false
) {
    fun briefFor(topic: AiBriefTopic): ContextualAiBrief =
        aiBriefs[topic] ?: aiBriefs.values.first()
}
