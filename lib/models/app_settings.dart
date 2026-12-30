import 'weather_model_type.dart';

enum TemperatureUnit {
  celsius('c', '°م', 'مئوية (°C)'),
  fahrenheit('f', '°ف', 'فهرنهايت (°F)');

  const TemperatureUnit(this.storageKey, this.symbol, this.label);
  final String storageKey;
  final String symbol;
  final String label;

  double convert(double celsius) =>
      this == TemperatureUnit.fahrenheit ? (celsius * 9 / 5) + 32 : celsius;

  static TemperatureUnit fromKey(String? key) =>
      key == 'f' ? TemperatureUnit.fahrenheit : TemperatureUnit.celsius;
}

enum WindUnit {
  kmh('kmh', 'كم/س', 'كيلومتر/ساعة (km/h)'),
  ms('ms', 'م/ث', 'متر/ثانية (m/s)'),
  knots('kn', 'عقدة', 'عقدة (kn)');

  const WindUnit(this.storageKey, this.symbol, this.label);
  final String storageKey;
  final String symbol;
  final String label;

  double convertFromKmh(double kmh) => switch (this) {
    WindUnit.kmh => kmh,
    WindUnit.ms => kmh / 3.6,
    WindUnit.knots => kmh / 1.852,
  };

  static WindUnit fromKey(String? key) {
    for (final unit in WindUnit.values) {
      if (unit.storageKey == key) return unit;
    }
    return WindUnit.kmh;
  }
}

class AppSettings {
  const AppSettings({
    this.temperatureUnit = TemperatureUnit.celsius,
    this.windUnit = WindUnit.kmh,
    this.defaultSource = ForecastSource.smart,
    this.showCoastComparison = true,
    this.fogDewSpreadThreshold = 2.0,
    this.fogVisibilityThresholdM = 1000.0,
    this.windGustThresholdKmh = 45.0,
    this.heavyRainDailyThresholdMm = 15.0,
  });

  final TemperatureUnit temperatureUnit;
  final WindUnit windUnit;
  final ForecastSource defaultSource;
  final bool showCoastComparison;
  final double fogDewSpreadThreshold;
  final double fogVisibilityThresholdM;
  final double windGustThresholdKmh;
  final double heavyRainDailyThresholdMm;

  AppSettings copyWith({
    TemperatureUnit? temperatureUnit,
    WindUnit? windUnit,
    ForecastSource? defaultSource,
    bool? showCoastComparison,
    double? fogDewSpreadThreshold,
    double? fogVisibilityThresholdM,
    double? windGustThresholdKmh,
    double? heavyRainDailyThresholdMm,
  }) {
    return AppSettings(
      temperatureUnit: temperatureUnit ?? this.temperatureUnit,
      windUnit: windUnit ?? this.windUnit,
      defaultSource: defaultSource ?? this.defaultSource,
      showCoastComparison: showCoastComparison ?? this.showCoastComparison,
      fogDewSpreadThreshold:
          fogDewSpreadThreshold ?? this.fogDewSpreadThreshold,
      fogVisibilityThresholdM:
          fogVisibilityThresholdM ?? this.fogVisibilityThresholdM,
      windGustThresholdKmh: windGustThresholdKmh ?? this.windGustThresholdKmh,
      heavyRainDailyThresholdMm:
          heavyRainDailyThresholdMm ?? this.heavyRainDailyThresholdMm,
    );
  }

  Map<String, dynamic> toJson() => {
    'temperatureUnit': temperatureUnit.storageKey,
    'windUnit': windUnit.storageKey,
    'defaultSource': defaultSource.storageKey,
    'showCoastComparison': showCoastComparison,
    'fogDewSpreadThreshold': fogDewSpreadThreshold,
    'fogVisibilityThresholdM': fogVisibilityThresholdM,
    'windGustThresholdKmh': windGustThresholdKmh,
    'heavyRainDailyThresholdMm': heavyRainDailyThresholdMm,
  };

  factory AppSettings.fromJson(Map<String, dynamic> json) {
    return AppSettings(
      temperatureUnit: TemperatureUnit.fromKey(
        json['temperatureUnit'] as String?,
      ),
      windUnit: WindUnit.fromKey(json['windUnit'] as String?),
      defaultSource: ForecastSource.fromKey(json['defaultSource'] as String?),
      showCoastComparison: (json['showCoastComparison'] as bool?) ?? true,
      fogDewSpreadThreshold:
          (json['fogDewSpreadThreshold'] as num?)?.toDouble() ?? 2.0,
      fogVisibilityThresholdM:
          (json['fogVisibilityThresholdM'] as num?)?.toDouble() ?? 1000.0,
      windGustThresholdKmh:
          (json['windGustThresholdKmh'] as num?)?.toDouble() ?? 45.0,
      heavyRainDailyThresholdMm:
          (json['heavyRainDailyThresholdMm'] as num?)?.toDouble() ?? 15.0,
    );
  }
}
