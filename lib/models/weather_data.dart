import 'weather_model_type.dart';

class CurrentWeather {
  const CurrentWeather({
    required this.time,
    this.temperature2m,
    this.apparentTemperature,
    this.relativeHumidity2m,
    this.precipitation,
    this.rain,
    this.weatherCode,
    this.cloudCover,
    this.pressureMsl,
    this.windSpeed10m,
    this.windDirection10m,
    this.windGusts10m,
  });

  final DateTime time;
  final double? temperature2m;
  final double? apparentTemperature;
  final double? relativeHumidity2m;
  final double? precipitation;
  final double? rain;
  final int? weatherCode;
  final double? cloudCover;
  final double? pressureMsl;
  final double? windSpeed10m;
  final double? windDirection10m;
  final double? windGusts10m;

  factory CurrentWeather.fromJson(Map<String, dynamic> json) {
    return CurrentWeather(
      time: _parseDateTime(json['time']) ?? DateTime.now(),
      temperature2m: _toDouble(json['temperature_2m']),
      apparentTemperature: _toDouble(json['apparent_temperature']),
      relativeHumidity2m: _toDouble(json['relative_humidity_2m']),
      precipitation: _toDouble(json['precipitation']),
      rain: _toDouble(json['rain']),
      weatherCode: _toInt(json['weather_code']),
      cloudCover: _toDouble(json['cloud_cover']),
      pressureMsl: _toDouble(json['pressure_msl']),
      windSpeed10m: _toDouble(json['wind_speed_10m']),
      windDirection10m: _toDouble(json['wind_direction_10m']),
      windGusts10m: _toDouble(json['wind_gusts_10m']),
    );
  }
}

class HourlyPoint {
  const HourlyPoint({
    required this.time,
    this.temperature2m,
    this.relativeHumidity2m,
    this.dewPoint2m,
    this.precipitation,
    this.precipitationProbability,
    this.visibility,
    this.cloudCover,
    this.windSpeed10m,
    this.windGusts10m,
  });

  final DateTime time;
  final double? temperature2m;
  final double? relativeHumidity2m;
  final double? dewPoint2m;
  final double? precipitation;
  final double? precipitationProbability;
  final double? visibility;
  final double? cloudCover;
  final double? windSpeed10m;
  final double? windGusts10m;

  double? get dewPointSpread {
    final t = temperature2m;
    final dp = dewPoint2m;
    if (t == null || dp == null) return null;
    return t - dp;
  }
}

class DailyForecast {
  const DailyForecast({
    required this.date,
    this.weatherCode,
    this.temperatureMax,
    this.temperatureMin,
    this.precipitationSum,
    this.precipitationProbabilityMax,
    this.uvIndexMax,
    this.sunrise,
    this.sunset,
    this.minModelTemp,
    this.maxModelTemp,
    this.contributingModels = 1,
    this.consensusPercent,
  });

  final DateTime date;
  final int? weatherCode;
  final double? temperatureMax;
  final double? temperatureMin;
  final double? precipitationSum;
  final double? precipitationProbabilityMax;
  final double? uvIndexMax;
  final DateTime? sunrise;
  final DateTime? sunset;
  final double? minModelTemp;
  final double? maxModelTemp;
  final int contributingModels;
  final int? consensusPercent;
}

class ModelForecast {
  const ModelForecast({
    required this.modelId,
    required this.fetchedAt,
    this.elevation,
    required this.current,
    required this.hourly,
    required this.daily,
  });

  final WeatherModelId modelId;
  final DateTime fetchedAt;
  final double? elevation;
  final CurrentWeather current;
  final List<HourlyPoint> hourly;
  final List<DailyForecast> daily;

  factory ModelForecast.fromOpenMeteoJson(
    WeatherModelId modelId,
    Map<String, dynamic> json, {
    DateTime? fetchedAt,
  }) {
    final currentMap =
        (json['current'] as Map<String, dynamic>?) ?? const <String, dynamic>{};
    final hourlyMap =
        (json['hourly'] as Map<String, dynamic>?) ?? const <String, dynamic>{};
    final dailyMap =
        (json['daily'] as Map<String, dynamic>?) ?? const <String, dynamic>{};

    final hTimes = (hourlyMap['time'] as List<dynamic>?) ?? const [];
    final hTemp = (hourlyMap['temperature_2m'] as List<dynamic>?) ?? const [];
    final hHum =
        (hourlyMap['relative_humidity_2m'] as List<dynamic>?) ?? const [];
    final hDew = (hourlyMap['dew_point_2m'] as List<dynamic>?) ?? const [];
    final hPrecip = (hourlyMap['precipitation'] as List<dynamic>?) ?? const [];
    final hProb =
        (hourlyMap['precipitation_probability'] as List<dynamic>?) ?? const [];
    final hVis = (hourlyMap['visibility'] as List<dynamic>?) ?? const [];
    final hCloud = (hourlyMap['cloud_cover'] as List<dynamic>?) ?? const [];
    final hWind = (hourlyMap['wind_speed_10m'] as List<dynamic>?) ?? const [];
    final hGust = (hourlyMap['wind_gusts_10m'] as List<dynamic>?) ?? const [];

    final hourly = <HourlyPoint>[];
    for (var i = 0; i < hTimes.length; i++) {
      final dt = _parseDateTime(hTimes[i]);
      if (dt == null) continue;
      hourly.add(
        HourlyPoint(
          time: dt,
          temperature2m: _listDouble(hTemp, i),
          relativeHumidity2m: _listDouble(hHum, i),
          dewPoint2m: _listDouble(hDew, i),
          precipitation: _listDouble(hPrecip, i),
          precipitationProbability: _listDouble(hProb, i),
          visibility: _listDouble(hVis, i),
          cloudCover: _listDouble(hCloud, i),
          windSpeed10m: _listDouble(hWind, i),
          windGusts10m: _listDouble(hGust, i),
        ),
      );
    }

    final dTimes = (dailyMap['time'] as List<dynamic>?) ?? const [];
    final dCode = (dailyMap['weather_code'] as List<dynamic>?) ?? const [];
    final dMax =
        (dailyMap['temperature_2m_max'] as List<dynamic>?) ?? const [];
    final dMin =
        (dailyMap['temperature_2m_min'] as List<dynamic>?) ?? const [];
    final dPrecip =
        (dailyMap['precipitation_sum'] as List<dynamic>?) ?? const [];
    final dProb =
        (dailyMap['precipitation_probability_max'] as List<dynamic>?) ??
        const [];
    final dUv = (dailyMap['uv_index_max'] as List<dynamic>?) ?? const [];
    final dRise = (dailyMap['sunrise'] as List<dynamic>?) ?? const [];
    final dSet = (dailyMap['sunset'] as List<dynamic>?) ?? const [];

    final daily = <DailyForecast>[];
    for (var i = 0; i < dTimes.length; i++) {
      final dt = _parseDateTime(dTimes[i]);
      if (dt == null) continue;
      daily.add(
        DailyForecast(
          date: dt,
          weatherCode: _listInt(dCode, i),
          temperatureMax: _listDouble(dMax, i),
          temperatureMin: _listDouble(dMin, i),
          precipitationSum: _listDouble(dPrecip, i),
          precipitationProbabilityMax: _listDouble(dProb, i),
          uvIndexMax: _listDouble(dUv, i),
          sunrise: _listDateTime(dRise, i),
          sunset: _listDateTime(dSet, i),
        ),
      );
    }

    return ModelForecast(
      modelId: modelId,
      fetchedAt: fetchedAt ?? DateTime.now(),
      elevation: _toDouble(json['elevation']),
      current: CurrentWeather.fromJson(currentMap),
      hourly: hourly,
      daily: daily,
    );
  }
}

class CoastSnapshot {
  const CoastSnapshot({
    this.temperature2m,
    this.relativeHumidity2m,
    this.weatherCode,
    this.windSpeed10m,
    this.elevation,
    this.time,
  });

  final double? temperature2m;
  final double? relativeHumidity2m;
  final int? weatherCode;
  final double? windSpeed10m;
  final double? elevation;
  final DateTime? time;

  factory CoastSnapshot.fromOpenMeteoJson(Map<String, dynamic> json) {
    final c =
        (json['current'] as Map<String, dynamic>?) ?? const <String, dynamic>{};
    return CoastSnapshot(
      temperature2m: _toDouble(c['temperature_2m']),
      relativeHumidity2m: _toDouble(c['relative_humidity_2m']),
      weatherCode: _toInt(c['weather_code']),
      windSpeed10m: _toDouble(c['wind_speed_10m']),
      elevation: _toDouble(json['elevation']),
      time: _parseDateTime(c['time']),
    );
  }
}

enum AlertSeverity { info, caution, danger }

enum WeatherAlertKind { fog, wind, rain }

class WeatherAlert {
  const WeatherAlert({
    required this.kind,
    required this.severity,
    required this.title,
    required this.message,
    this.metricBadge,
  });

  final WeatherAlertKind kind;
  final AlertSeverity severity;
  final String title;
  final String message;
  final String? metricBadge;
}

class FogRiskAssessment {
  const FogRiskAssessment({
    required this.levelLabel,
    required this.score,
    required this.isAlert,
    required this.reason,
    this.dewPointSpread,
    this.visibilityMeters,
    this.dewPointC,
  });

  /// 0..100 risk percentage.
  final int score;
  final String levelLabel;
  final bool isAlert;
  final String reason;
  final double? dewPointSpread;
  final double? visibilityMeters;
  final double? dewPointC;
}

class ModelConsensusMetrics {
  const ModelConsensusMetrics({
    required this.overallPercent,
    required this.temperaturePercent,
    required this.rainPercent,
    required this.windPercent,
    required this.label,
    this.temperatureSpreadC,
    this.windSpreadKmh,
    this.rainSpreadMm,
  });

  final int overallPercent;
  final int temperaturePercent;
  final int rainPercent;
  final int windPercent;
  final String label;
  final double? temperatureSpreadC;
  final double? windSpreadKmh;
  final double? rainSpreadMm;
}

class WeatherSnapshotBundle {
  const WeatherSnapshotBundle({
    required this.models,
    required this.rawModelJson,
    this.coast,
    this.rawCoastJson,
    required this.updatedAt,
    this.fromCache = false,
    this.failedModels = const [],
  });

  final Map<WeatherModelId, ModelForecast> models;
  final Map<String, Map<String, dynamic>> rawModelJson;
  final CoastSnapshot? coast;
  final Map<String, dynamic>? rawCoastJson;
  final DateTime updatedAt;
  final bool fromCache;
  final List<WeatherModelId> failedModels;

  bool get hasAnyModel => models.isNotEmpty;
}

class ResolvedForecastView {
  const ResolvedForecastView({
    required this.source,
    required this.current,
    required this.hourly,
    required this.daily,
    required this.consensus,
    required this.fogRisk,
    required this.alerts,
    required this.localNow,
  });

  final ForecastSource source;
  final CurrentWeather current;
  final List<HourlyPoint> hourly;
  final List<DailyForecast> daily;
  final ModelConsensusMetrics consensus;
  final FogRiskAssessment fogRisk;
  final List<WeatherAlert> alerts;
  final DateTime localNow;
}

double? _toDouble(dynamic value) {
  if (value == null) return null;
  if (value is double) return value.isFinite ? value : null;
  if (value is int) return value.toDouble();
  if (value is num) return value.toDouble().isFinite ? value.toDouble() : null;
  return double.tryParse(value.toString());
}

int? _toInt(dynamic value) {
  if (value == null) return null;
  if (value is int) return value;
  if (value is num) return value.round();
  return int.tryParse(value.toString());
}

DateTime? _parseDateTime(dynamic value) {
  if (value == null) return null;
  return DateTime.tryParse(value.toString());
}

double? _listDouble(List<dynamic> list, int index) {
  if (index < 0 || index >= list.length) return null;
  return _toDouble(list[index]);
}

int? _listInt(List<dynamic> list, int index) {
  if (index < 0 || index >= list.length) return null;
  return _toInt(list[index]);
}

DateTime? _listDateTime(List<dynamic> list, int index) {
  if (index < 0 || index >= list.length) return null;
  return _parseDateTime(list[index]);
}
