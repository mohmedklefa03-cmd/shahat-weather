import 'package:material_ui/material_ui.dart';

import '../models/app_settings.dart';
import '../models/wmo_weather.dart';

class ScenePalette {
  const ScenePalette({
    required this.gradient,
    required this.accent,
    required this.orbPrimary,
    required this.orbSecondary,
    required this.sceneLabel,
  });

  final List<Color> gradient;
  final Color accent;
  final Color orbPrimary;
  final Color orbSecondary;
  final String sceneLabel;
}

ScenePalette paletteForScene(WeatherScene scene) {
  switch (scene) {
    case WeatherScene.clearDay:
      return const ScenePalette(
        gradient: [Color(0xFF0B3C6D), Color(0xFF1363A6), Color(0xFF2889C8)],
        accent: Color(0xFF7DD3FC),
        orbPrimary: Color(0x55FDE68A),
        orbSecondary: Color(0x3338BDF8),
        sceneLabel: 'نهار صافٍ',
      );
    case WeatherScene.sunset:
      return const ScenePalette(
        gradient: [Color(0xFF1F1C3E), Color(0xFF6B2D5C), Color(0xFFD97757)],
        accent: Color(0xFFFDBA74),
        orbPrimary: Color(0x55FB923C),
        orbSecondary: Color(0x33C084FC),
        sceneLabel: 'وقت الغروب',
      );
    case WeatherScene.clearNight:
      return const ScenePalette(
        gradient: [Color(0xFF060B19), Color(0xFF0E1B36), Color(0xFF172C52)],
        accent: Color(0xFF93C5FD),
        orbPrimary: Color(0x3360A5FA),
        orbSecondary: Color(0x28818CF8),
        sceneLabel: 'ليل هادئ',
      );
    case WeatherScene.cloudy:
      return const ScenePalette(
        gradient: [Color(0xFF1E293B), Color(0xFF334155), Color(0xFF475569)],
        accent: Color(0xFFCBD5E1),
        orbPrimary: Color(0x3094A3B8),
        orbSecondary: Color(0x2564748B),
        sceneLabel: 'أجواء غائمة',
      );
    case WeatherScene.fog:
      return const ScenePalette(
        gradient: [Color(0xFF1A2A32), Color(0xFF314852), Color(0xFF516D78)],
        accent: Color(0xFF99F6E4),
        orbPrimary: Color(0x40A7F3D0),
        orbSecondary: Color(0x3394A3B8),
        sceneLabel: 'أجواء ضبابية',
      );
    case WeatherScene.rain:
      return const ScenePalette(
        gradient: [Color(0xFF0B192C), Color(0xFF16324F), Color(0xFF234E70)],
        accent: Color(0xFF7DD3FC),
        orbPrimary: Color(0x3838BDF8),
        orbSecondary: Color(0x286366F1),
        sceneLabel: 'أجواء ماطرة',
      );
    case WeatherScene.storm:
      return const ScenePalette(
        gradient: [Color(0xFF0A0F1F), Color(0xFF1D2240), Color(0xFF2E3859)],
        accent: Color(0xFFC4B5FD),
        orbPrimary: Color(0x388B5CF6),
        orbSecondary: Color(0x3038BDF8),
        sceneLabel: 'أجواء عاصفة',
      );
  }
}

class WeatherFormatters {
  const WeatherFormatters._();

  static const List<String> _weekdays = [
    'الاثنين',
    'الثلاثاء',
    'الأربعاء',
    'الخميس',
    'الجمعة',
    'السبت',
    'الأحد',
  ];

  static const List<String> _months = [
    'يناير',
    'فبراير',
    'مارس',
    'أبريل',
    'مايو',
    'يونيو',
    'يوليو',
    'أغسطس',
    'سبتمبر',
    'أكتوبر',
    'نوفمبر',
    'ديسمبر',
  ];

  static String formatTemp(
    double? celsius,
    TemperatureUnit unit, {
    int decimals = 0,
    bool showUnit = true,
  }) {
    if (celsius == null || !celsius.isFinite) return '—';
    final val = unit.convert(celsius);
    final numStr = val.toStringAsFixed(decimals);
    return showUnit ? '$numStr°' : numStr;
  }

  static String formatTempWithUnit(
    double? celsius,
    TemperatureUnit unit, {
    int decimals = 1,
  }) {
    if (celsius == null || !celsius.isFinite) return '—';
    final val = unit.convert(celsius);
    return '${val.toStringAsFixed(decimals)} ${unit.symbol}';
  }

  static String formatTempDelta(double deltaCelsius, TemperatureUnit unit) {
    final scaled = unit == TemperatureUnit.fahrenheit
        ? deltaCelsius * 9 / 5
        : deltaCelsius;
    final sign = scaled > 0.05 ? '+' : '';
    return '$sign${scaled.toStringAsFixed(1)}°';
  }

  static String formatWind(
    double? kmh,
    WindUnit unit, {
    bool showUnit = true,
    int decimals = 0,
  }) {
    if (kmh == null || !kmh.isFinite) return '—';
    final converted = unit.convertFromKmh(kmh);
    final numStr = converted.toStringAsFixed(decimals);
    return showUnit ? '$numStr ${unit.symbol}' : numStr;
  }

  static String formatPercent(double? value) {
    if (value == null || !value.isFinite) return '—';
    return '${value.round()}%';
  }

  static String formatMm(double? mm, {int decimals = 1}) {
    if (mm == null || !mm.isFinite) return '—';
    return '${mm.toStringAsFixed(decimals)} مم';
  }

  static String formatPressure(double? hpa) {
    if (hpa == null || !hpa.isFinite) return '—';
    return '${hpa.round()} هكتوباسكال';
  }

  static String formatVisibility(double? meters) {
    if (meters == null || !meters.isFinite) return '—';
    if (meters < 1000) return '${meters.round()} م';
    final km = meters / 1000.0;
    return '${km.toStringAsFixed(km >= 10 ? 0 : 1)} كم';
  }

  static String windDirectionLabel(double? degrees) {
    if (degrees == null || !degrees.isFinite) return 'غير محدد';
    final normalized = (degrees % 360 + 360) % 360;
    const directions = [
      'شمال',
      'شمال شرق',
      'شرق',
      'جنوب شرق',
      'جنوب',
      'جنوب غرب',
      'غرب',
      'شمال غرب',
    ];
    final idx = ((normalized + 22.5) ~/ 45) % 8;
    return directions[idx];
  }

  static String formatHour(DateTime dt) {
    final h = dt.hour.toString().padLeft(2, '0');
    final m = dt.minute.toString().padLeft(2, '0');
    return '$h:$m';
  }

  static String formatHourShort(DateTime dt) {
    final h24 = dt.hour;
    if (h24 == 0) return '12 ص';
    if (h24 == 12) return '12 م';
    if (h24 < 12) return '$h24 ص';
    return '${h24 - 12} م';
  }

  static String formatWeekday(DateTime date, DateTime referenceNow) {
    if (date.year == referenceNow.year &&
        date.month == referenceNow.month &&
        date.day == referenceNow.day) {
      return 'اليوم';
    }
    final tomorrow = referenceNow.add(const Duration(days: 1));
    if (date.year == tomorrow.year &&
        date.month == tomorrow.month &&
        date.day == tomorrow.day) {
      return 'غداً';
    }
    return _weekdays[(date.weekday - 1) % 7];
  }

  static String formatShortDate(DateTime date) {
    return '${date.day} ${_months[(date.month - 1) % 12]}';
  }

  static String formatLastUpdated(DateTime updatedAt) {
    final now = DateTime.now();
    final diff = now.difference(updatedAt);
    if (diff.inSeconds < 60) return 'الآن';
    if (diff.inMinutes < 60) return 'منذ ${diff.inMinutes} دقيقة';
    return 'الساعة ${formatHour(updatedAt)}';
  }

  static String uvLabel(double? uv) {
    if (uv == null || !uv.isFinite) return 'غير متاح';
    if (uv < 3) return 'منخفض';
    if (uv < 6) return 'متوسط';
    if (uv < 8) return 'مرتفع';
    if (uv < 11) return 'مرتفع جداً';
    return 'خطير';
  }
}
