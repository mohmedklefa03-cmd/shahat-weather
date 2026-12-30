import 'package:material_ui/material_ui.dart';

/// Weather model sources fetched in parallel from Open-Meteo.
enum WeatherModelId {
  ecmwf(
    apiValue: 'ecmwf_ifs',
    shortLabel: 'ECMWF',
    arabicName: 'الأوروبي ECMWF',
    subtitle: 'ECMWF IFS · دقة عالية لحوض المتوسط',
    defaultWeight: 0.45,
    color: Color(0xFF38BDF8),
  ),
  icon(
    apiValue: 'icon_global',
    shortLabel: 'ICON',
    arabicName: 'الألماني ICON',
    subtitle: 'DWD ICON Global · استجابة ممتازة للتضاريس',
    defaultWeight: 0.30,
    color: Color(0xFF34D399),
  ),
  gfs(
    apiValue: 'gfs_global',
    shortLabel: 'GFS',
    arabicName: 'الأمريكي GFS',
    subtitle: 'NOAA GFS · تغطية كاملة لـ 10 أيام',
    defaultWeight: 0.25,
    color: Color(0xFFFBBF24),
  );

  const WeatherModelId({
    required this.apiValue,
    required this.shortLabel,
    required this.arabicName,
    required this.subtitle,
    required this.defaultWeight,
    required this.color,
  });

  final String apiValue;
  final String shortLabel;
  final String arabicName;
  final String subtitle;
  final double defaultWeight;
  final Color color;
}

/// Active forecast source selectable by the user.
enum ForecastSource {
  smart(
    storageKey: 'smart',
    label: 'المتوسط الذكي',
    shortLabel: 'ذكي',
    description: 'دمج مرجّح للنماذج الثلاثة المتوفرة',
  ),
  ecmwf(
    storageKey: 'ecmwf',
    label: 'الأوروبي ECMWF',
    shortLabel: 'ECMWF',
    description: 'اعتماد نموذج ECMWF IFS مباشرة',
  ),
  icon(
    storageKey: 'icon',
    label: 'الألماني ICON',
    shortLabel: 'ICON',
    description: 'اعتماد نموذج DWD ICON Global مباشرة',
  ),
  gfs(
    storageKey: 'gfs',
    label: 'الأمريكي GFS',
    shortLabel: 'GFS',
    description: 'اعتماد نموذج NOAA GFS مباشرة',
  );

  const ForecastSource({
    required this.storageKey,
    required this.label,
    required this.shortLabel,
    required this.description,
  });

  final String storageKey;
  final String label;
  final String shortLabel;
  final String description;

  WeatherModelId? get modelId => switch (this) {
    ForecastSource.smart => null,
    ForecastSource.ecmwf => WeatherModelId.ecmwf,
    ForecastSource.icon => WeatherModelId.icon,
    ForecastSource.gfs => WeatherModelId.gfs,
  };

  static ForecastSource fromKey(String? key) {
    for (final item in ForecastSource.values) {
      if (item.storageKey == key) return item;
    }
    return ForecastSource.smart;
  }
}
