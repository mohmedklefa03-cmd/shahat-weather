import 'dart:math' as math;

import '../models/app_settings.dart';
import '../models/weather_data.dart';
import '../models/weather_model_type.dart';
import '../models/wmo_weather.dart';

class ConsensusEngine {
  const ConsensusEngine._();

  static ResolvedForecastView buildView({
    required WeatherSnapshotBundle bundle,
    required ForecastSource source,
    required AppSettings settings,
  }) {
    final models = bundle.models;
    final consensus = computeConsensus(models);

    final selectedModelId = source.modelId;
    final ModelForecast? directModel =
        selectedModelId != null ? models[selectedModelId] : null;

    final current = directModel != null
        ? directModel.current
        : _blendCurrent(models);

    final hourly = directModel != null
        ? directModel.hourly
        : _blendHourly(models);

    final daily = directModel != null
        ? _enrichSingleModelDaily(directModel.daily, models)
        : _blendDaily(models);

    final localNow = current.time;
    final fogRisk = assessFogRisk(
      current: current,
      hourly: hourly,
      allModels: models,
      settings: settings,
      localNow: localNow,
    );

    final alerts = _buildAlerts(
      current: current,
      hourly: hourly,
      daily: daily,
      fogRisk: fogRisk,
      settings: settings,
      localNow: localNow,
    );

    return ResolvedForecastView(
      source: directModel != null ? source : ForecastSource.smart,
      current: current,
      hourly: hourly,
      daily: daily,
      consensus: consensus,
      fogRisk: fogRisk,
      alerts: alerts,
      localNow: localNow,
    );
  }

  static ModelConsensusMetrics computeConsensus(
    Map<WeatherModelId, ModelForecast> models,
  ) {
    if (models.isEmpty) {
      return const ModelConsensusMetrics(
        overallPercent: 0,
        temperaturePercent: 0,
        rainPercent: 0,
        windPercent: 0,
        label: 'لا توجد بيانات',
      );
    }

    if (models.length == 1) {
      return const ModelConsensusMetrics(
        overallPercent: 100,
        temperaturePercent: 100,
        rainPercent: 100,
        windPercent: 100,
        label: 'نموذج واحد متاح',
      );
    }

    // Current + next 24h temperature spread
    final currentTemps = models.values
        .map((m) => m.current.temperature2m)
        .whereType<double>()
        .toList();
    final tempSpread = _range(currentTemps);

    // Next 24h max precipitation spread
    final day1Rains = models.values
        .map(
          (m) => m.daily.isNotEmpty ? m.daily.first.precipitationSum : null,
        )
        .whereType<double>()
        .toList();
    final rainSpread = _range(day1Rains);

    // Current wind spread
    final currentWinds = models.values
        .map((m) => m.current.windSpeed10m)
        .whereType<double>()
        .toList();
    final windSpread = _range(currentWinds);

    // Convert spreads to intuitive 0..100 agreement scores
    final tempPercent = tempSpread == null
        ? 85
        : _clampPercent(100 - (tempSpread * 10.5));
    final rainPercent = rainSpread == null
        ? 90
        : _clampPercent(100 - (rainSpread * 5.0));
    final windPercent = windSpread == null
        ? 85
        : _clampPercent(100 - (windSpread * 3.5));

    final overall = _clampPercent(
      (tempPercent * 0.45) + (rainPercent * 0.30) + (windPercent * 0.25),
    );

    final label = overall >= 82
        ? 'توافق مرتفع'
        : overall >= 62
        ? 'توافق متوسط'
        : 'تباين ملحوظ';

    return ModelConsensusMetrics(
      overallPercent: overall,
      temperaturePercent: tempPercent,
      rainPercent: rainPercent,
      windPercent: windPercent,
      label: label,
      temperatureSpreadC: tempSpread,
      windSpreadKmh: windSpread,
      rainSpreadMm: rainSpread,
    );
  }

  static FogRiskAssessment assessFogRisk({
    required CurrentWeather current,
    required List<HourlyPoint> hourly,
    required Map<WeatherModelId, ModelForecast> allModels,
    required AppSettings settings,
    required DateTime localNow,
  }) {
    final activeHour = nearestHourlyPoint(hourly, localNow);
    double? dewSpread = activeHour?.dewPointSpread;
    double? dewPoint = activeHour?.dewPoint2m;
    double? visibility = activeHour?.visibility;

    // Fallback across other models if visibility or dew point is null (e.g., ICON visibility is null)
    if (visibility == null) {
      final fallbackVis = <double>[];
      for (final model in allModels.values) {
        final pt = nearestHourlyPoint(model.hourly, localNow);
        if (pt?.visibility != null) fallbackVis.add(pt!.visibility!);
      }
      if (fallbackVis.isNotEmpty) {
        visibility = fallbackVis.reduce((a, b) => a + b) / fallbackVis.length;
      }
    }

    if (dewPoint == null || dewSpread == null) {
      final fallbackSpread = <double>[];
      final fallbackDew = <double>[];
      for (final model in allModels.values) {
        final pt = nearestHourlyPoint(model.hourly, localNow);
        if (pt?.dewPoint2m != null) fallbackDew.add(pt!.dewPoint2m!);
        if (pt?.dewPointSpread != null) {
          fallbackSpread.add(pt!.dewPointSpread!);
        }
      }
      if (dewPoint == null && fallbackDew.isNotEmpty) {
        dewPoint = fallbackDew.reduce((a, b) => a + b) / fallbackDew.length;
      }
      if (dewSpread == null && fallbackSpread.isNotEmpty) {
        dewSpread =
            fallbackSpread.reduce((a, b) => a + b) / fallbackSpread.length;
      }
    }

    // Also use temperature - dew_point from current if available
    if (dewSpread == null &&
        current.temperature2m != null &&
        dewPoint != null) {
      dewSpread = current.temperature2m! - dewPoint;
    }

    final isFogCode = current.weatherCode == 45 || current.weatherCode == 48;
    final lowSpread =
        dewSpread != null && dewSpread <= settings.fogDewSpreadThreshold;
    final lowVis =
        visibility != null && visibility < settings.fogVisibilityThresholdM;

    var score = 10;
    if (dewSpread != null) {
      if (dewSpread <= 0.8) {
        score = math.max(score, 90);
      } else if (dewSpread <= settings.fogDewSpreadThreshold) {
        score = math.max(score, 74);
      } else if (dewSpread <= settings.fogDewSpreadThreshold + 1.5) {
        score = math.max(score, 48);
      } else if (dewSpread <= settings.fogDewSpreadThreshold + 3.0) {
        score = math.max(score, 28);
      }
    }

    if (visibility != null) {
      if (visibility < 400) {
        score = math.max(score, 96);
      } else if (visibility < settings.fogVisibilityThresholdM) {
        score = math.max(score, 85);
      } else if (visibility < 3000) {
        score = math.max(score, 52);
      }
    }

    if (isFogCode) {
      score = math.max(score, 92);
    }

    final humidity = current.relativeHumidity2m;
    if (humidity != null && humidity >= 92) {
      score = math.min(100, score + 8);
    }

    final isAlert = lowSpread || lowVis || isFogCode;

    final reasons = <String>[];
    if (isFogCode) {
      reasons.add('الراصد الجوي يشير إلى ضباب نشط حالياً');
    }
    if (lowSpread) {
      reasons.add(
        'فرق الحرارة ونقطة الندى منخفض جداً (${dewSpread.toStringAsFixed(1)}°م)',
      );
    }
    if (lowVis) {
      reasons.add('مدى الرؤية متدنٍ (${visibility.round()} م)');
    }
    if (reasons.isEmpty) {
      if (dewSpread != null &&
          dewSpread <= settings.fogDewSpreadThreshold + 1.5) {
        reasons.add(
          'رطوبة هضبة شحات مرتفعة؛ يُنصح بمراقبة الضباب خلال الساعات القادمة',
        );
      } else {
        reasons.add('الرؤية مستقرة حالياً ولا يوجد خطر وشيك لضباب شحات');
      }
    }

    final levelLabel = score >= 75
        ? 'خطر مرتفع'
        : score >= 45
        ? 'احتمال متوسط'
        : 'خطر منخفض';

    return FogRiskAssessment(
      score: score.clamp(0, 100),
      levelLabel: levelLabel,
      isAlert: isAlert,
      reason: reasons.join(' • '),
      dewPointSpread: dewSpread,
      visibilityMeters: visibility,
      dewPointC: dewPoint,
    );
  }

  static HourlyPoint? nearestHourlyPoint(
    List<HourlyPoint> hourly,
    DateTime target,
  ) {
    if (hourly.isEmpty) return null;
    HourlyPoint best = hourly.first;
    var bestDiff = best.time.difference(target).inMinutes.abs();
    for (var i = 1; i < hourly.length; i++) {
      final diff = hourly[i].time.difference(target).inMinutes.abs();
      if (diff < bestDiff) {
        best = hourly[i];
        bestDiff = diff;
      }
    }
    return best;
  }

  static List<WeatherAlert> _buildAlerts({
    required CurrentWeather current,
    required List<HourlyPoint> hourly,
    required List<DailyForecast> daily,
    required FogRiskAssessment fogRisk,
    required AppSettings settings,
    required DateTime localNow,
  }) {
    final alerts = <WeatherAlert>[];

    if (fogRisk.isAlert) {
      alerts.add(
        WeatherAlert(
          kind: WeatherAlertKind.fog,
          severity: fogRisk.score >= 85
              ? AlertSeverity.danger
              : AlertSeverity.caution,
          title: 'تنبيه ضباب شحات',
          message: fogRisk.reason,
          metricBadge: fogRisk.visibilityMeters != null
              ? '${fogRisk.visibilityMeters!.round()} م'
              : fogRisk.dewPointSpread != null
              ? 'Δ ${fogRisk.dewPointSpread!.toStringAsFixed(1)}°م'
              : '${fogRisk.score}%',
        ),
      );
    }

    // Wind gusts alert (check current and next 12 hours)
    final upcoming = _nextHours(hourly, localNow, hours: 12);
    double maxGust = current.windGusts10m ?? 0;
    for (final pt in upcoming) {
      if ((pt.windGusts10m ?? 0) > maxGust) {
        maxGust = pt.windGusts10m!;
      }
    }
    if (maxGust >= settings.windGustThresholdKmh) {
      alerts.add(
        WeatherAlert(
          kind: WeatherAlertKind.wind,
          severity: maxGust >= 65
              ? AlertSeverity.danger
              : AlertSeverity.caution,
          title: 'تنبيه هبّات رياح قوية',
          message:
              'هبّات متوقعة تصل إلى ${maxGust.round()} كم/س خلال الـ 12 ساعة القادمة.',
          metricBadge: '${maxGust.round()} كم/س',
        ),
      );
    }

    // Heavy rain alert (check next 24h sum or peak hourly rain >= 5mm)
    final next24 = _nextHours(hourly, localNow, hours: 24);
    var rain24 = 0.0;
    var peakHourlyRain = current.precipitation ?? 0.0;
    for (final pt in next24) {
      final p = pt.precipitation ?? 0.0;
      rain24 += p;
      if (p > peakHourlyRain) peakHourlyRain = p;
    }
    final dailyMaxRain = daily.isNotEmpty
        ? (daily.first.precipitationSum ?? 0.0)
        : 0.0;
    final totalRainRef = math.max(rain24, dailyMaxRain);

    if (totalRainRef >= settings.heavyRainDailyThresholdMm ||
        peakHourlyRain >= 5.0) {
      alerts.add(
        WeatherAlert(
          kind: WeatherAlertKind.rain,
          severity: totalRainRef >= settings.heavyRainDailyThresholdMm * 1.6
              ? AlertSeverity.danger
              : AlertSeverity.caution,
          title: 'تنبيه أمطار غزيرة',
          message:
              'تراكم مطري متوقع حوالي ${totalRainRef.toStringAsFixed(1)} مم خلال 24 ساعة.',
          metricBadge: '${totalRainRef.toStringAsFixed(1)} مم',
        ),
      );
    }

    return alerts;
  }

  static List<HourlyPoint> _nextHours(
    List<HourlyPoint> hourly,
    DateTime from, {
    required int hours,
  }) {
    final startCutoff = from.subtract(const Duration(minutes: 45));
    return hourly
        .where((p) => !p.time.isBefore(startCutoff))
        .take(hours)
        .toList();
  }

  static CurrentWeather _blendCurrent(
    Map<WeatherModelId, ModelForecast> models,
  ) {
    if (models.isEmpty) {
      return CurrentWeather(time: DateTime.now());
    }
    final entries = models.entries.toList();
    final refTime =
        models[WeatherModelId.ecmwf]?.current.time ?? entries.first.value.current.time;

    return CurrentWeather(
      time: refTime,
      temperature2m: _weightedAvg(entries, (m) => m.current.temperature2m),
      apparentTemperature: _weightedAvg(
        entries,
        (m) => m.current.apparentTemperature,
      ),
      relativeHumidity2m: _weightedAvg(
        entries,
        (m) => m.current.relativeHumidity2m,
      ),
      precipitation: _weightedAvg(entries, (m) => m.current.precipitation),
      rain: _weightedAvg(entries, (m) => m.current.rain),
      weatherCode: _pickConsensusCode(
        entries.map((e) => (e.key, e.value.current.weatherCode)).toList(),
      ),
      cloudCover: _weightedAvg(entries, (m) => m.current.cloudCover),
      pressureMsl: _weightedAvg(entries, (m) => m.current.pressureMsl),
      windSpeed10m: _weightedAvg(entries, (m) => m.current.windSpeed10m),
      windDirection10m: _weightedCircularAvg(
        entries,
        (m) => m.current.windDirection10m,
      ),
      windGusts10m: _weightedAvg(entries, (m) => m.current.windGusts10m),
    );
  }

  static List<HourlyPoint> _blendHourly(
    Map<WeatherModelId, ModelForecast> models,
  ) {
    if (models.isEmpty) return const [];

    final buckets = <String, List<MapEntry<WeatherModelId, HourlyPoint>>>{};
    final timeByKey = <String, DateTime>{};

    for (final entry in models.entries) {
      for (final point in entry.value.hourly) {
        final key =
            '${point.time.year}-${point.time.month}-${point.time.day}-${point.time.hour}';
        timeByKey[key] = point.time;
        buckets.putIfAbsent(key, () => []).add(MapEntry(entry.key, point));
      }
    }

    final keys = timeByKey.keys.toList()
      ..sort((a, b) => timeByKey[a]!.compareTo(timeByKey[b]!));

    return keys.map((key) {
      final list = buckets[key]!;
      return HourlyPoint(
        time: timeByKey[key]!,
        temperature2m: _weightedAvgGeneric(list, (p) => p.temperature2m),
        relativeHumidity2m: _weightedAvgGeneric(
          list,
          (p) => p.relativeHumidity2m,
        ),
        dewPoint2m: _weightedAvgGeneric(list, (p) => p.dewPoint2m),
        precipitation: _weightedAvgGeneric(list, (p) => p.precipitation),
        precipitationProbability: _weightedAvgGeneric(
          list,
          (p) => p.precipitationProbability,
        ),
        visibility: _weightedAvgGeneric(list, (p) => p.visibility),
        cloudCover: _weightedAvgGeneric(list, (p) => p.cloudCover),
        windSpeed10m: _weightedAvgGeneric(list, (p) => p.windSpeed10m),
        windGusts10m: _weightedAvgGeneric(list, (p) => p.windGusts10m),
      );
    }).toList();
  }

  static List<DailyForecast> _blendDaily(
    Map<WeatherModelId, ModelForecast> models,
  ) {
    if (models.isEmpty) return const [];

    final buckets = <String, List<MapEntry<WeatherModelId, DailyForecast>>>{};
    final dateByKey = <String, DateTime>{};

    for (final entry in models.entries) {
      for (final day in entry.value.daily) {
        final key =
            '${day.date.year}-${day.date.month.toString().padLeft(2, '0')}-${day.date.day.toString().padLeft(2, '0')}';
        dateByKey[key] = day.date;
        buckets.putIfAbsent(key, () => []).add(MapEntry(entry.key, day));
      }
    }

    final keys = dateByKey.keys.toList()..sort();

    return keys.take(10).map((key) {
      final list = buckets[key]!;
      final maxTemps = list
          .map((e) => e.value.temperatureMax)
          .whereType<double>()
          .toList();
      final minTemps = list
          .map((e) => e.value.temperatureMin)
          .whereType<double>()
          .toList();
      final maxSpread = _range(maxTemps);
      final dayConsensus = maxSpread == null
          ? null
          : _clampPercent(100 - (maxSpread * 9.0));

      DateTime? sunrise;
      DateTime? sunset;
      for (final e in list) {
        sunrise ??= e.value.sunrise;
        sunset ??= e.value.sunset;
      }

      return DailyForecast(
        date: dateByKey[key]!,
        weatherCode: _pickConsensusCode(
          list.map((e) => (e.key, e.value.weatherCode)).toList(),
        ),
        temperatureMax: _weightedAvgGeneric(list, (d) => d.temperatureMax),
        temperatureMin: _weightedAvgGeneric(list, (d) => d.temperatureMin),
        precipitationSum: _weightedAvgGeneric(list, (d) => d.precipitationSum),
        precipitationProbabilityMax: _weightedAvgGeneric(
          list,
          (d) => d.precipitationProbabilityMax,
        ),
        uvIndexMax: _weightedAvgGeneric(list, (d) => d.uvIndexMax),
        sunrise: sunrise,
        sunset: sunset,
        minModelTemp: minTemps.isEmpty ? null : minTemps.reduce(math.min),
        maxModelTemp: maxTemps.isEmpty ? null : maxTemps.reduce(math.max),
        contributingModels: list.length,
        consensusPercent: dayConsensus,
      );
    }).toList();
  }

  static List<DailyForecast> _enrichSingleModelDaily(
    List<DailyForecast> selectedDaily,
    Map<WeatherModelId, ModelForecast> allModels,
  ) {
    final blended = {
      for (final d in _blendDaily(allModels))
        '${d.date.year}-${d.date.month}-${d.date.day}': d,
    };

    return selectedDaily.map((d) {
      final key = '${d.date.year}-${d.date.month}-${d.date.day}';
      final b = blended[key];
      return DailyForecast(
        date: d.date,
        weatherCode: d.weatherCode ?? b?.weatherCode,
        temperatureMax: d.temperatureMax,
        temperatureMin: d.temperatureMin,
        precipitationSum: d.precipitationSum,
        precipitationProbabilityMax: d.precipitationProbabilityMax,
        // Graceful fallback for models without UV index (ECMWF/ICON)
        uvIndexMax: d.uvIndexMax ?? b?.uvIndexMax,
        sunrise: d.sunrise ?? b?.sunrise,
        sunset: d.sunset ?? b?.sunset,
        minModelTemp: b?.minModelTemp ?? d.temperatureMin,
        maxModelTemp: b?.maxModelTemp ?? d.temperatureMax,
        contributingModels: b?.contributingModels ?? 1,
        consensusPercent: b?.consensusPercent,
      );
    }).toList();
  }

  static double? _weightedAvg(
    List<MapEntry<WeatherModelId, ModelForecast>> entries,
    double? Function(ModelForecast m) selector,
  ) {
    return _weightedAvgGeneric(entries, selector);
  }

  static double? _weightedAvgGeneric<T>(
    List<MapEntry<WeatherModelId, T>> entries,
    double? Function(T item) selector,
  ) {
    var weightedSum = 0.0;
    var totalWeight = 0.0;
    for (final entry in entries) {
      final val = selector(entry.value);
      if (val == null || !val.isFinite) continue;
      final w = entry.key.defaultWeight;
      weightedSum += val * w;
      totalWeight += w;
    }
    if (totalWeight <= 0) return null;
    return weightedSum / totalWeight;
  }

  static double? _weightedCircularAvg(
    List<MapEntry<WeatherModelId, ModelForecast>> entries,
    double? Function(ModelForecast m) selector,
  ) {
    var sinSum = 0.0;
    var cosSum = 0.0;
    var totalWeight = 0.0;
    for (final entry in entries) {
      final deg = selector(entry.value);
      if (deg == null || !deg.isFinite) continue;
      final rad = deg * math.pi / 180.0;
      final w = entry.key.defaultWeight;
      sinSum += math.sin(rad) * w;
      cosSum += math.cos(rad) * w;
      totalWeight += w;
    }
    if (totalWeight <= 0) return null;
    final angle = math.atan2(sinSum, cosSum) * 180.0 / math.pi;
    return (angle + 360.0) % 360.0;
  }

  static int? _pickConsensusCode(List<(WeatherModelId, int?)> codes) {
    final valid = codes.where((c) => c.$2 != null).toList();
    if (valid.isEmpty) return null;

    final weightByCode = <int, double>{};
    for (final (model, code) in valid) {
      weightByCode[code!] = (weightByCode[code] ?? 0) + model.defaultWeight;
    }

    // Prefer highest total weight; break ties toward more noticeable weather
    int bestCode = valid.first.$2!;
    double bestWeight = -1;
    int bestSeverity = -1;

    for (final entry in weightByCode.entries) {
      final sev = describeWmoCode(entry.key).severity;
      if (entry.value > bestWeight ||
          (entry.value == bestWeight && sev > bestSeverity)) {
        bestCode = entry.key;
        bestWeight = entry.value;
        bestSeverity = sev;
      }
    }
    return bestCode;
  }

  static double? _range(List<double> values) {
    if (values.length < 2) return null;
    final minVal = values.reduce(math.min);
    final maxVal = values.reduce(math.max);
    return maxVal - minVal;
  }

  static int _clampPercent(double value) => value.round().clamp(0, 100);
}
