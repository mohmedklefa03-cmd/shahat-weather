import 'package:material_ui/material_ui.dart';

enum WeatherScene {
  clearDay,
  sunset,
  clearNight,
  cloudy,
  fog,
  rain,
  storm,
}

class WmoWeatherInfo {
  const WmoWeatherInfo({
    required this.label,
    required this.shortLabel,
    required this.icon,
    required this.severity,
    this.isFog = false,
    this.isRain = false,
    this.isStorm = false,
  });

  final String label;
  final String shortLabel;
  final IconData icon;
  final int severity;
  final bool isFog;
  final bool isRain;
  final bool isStorm;
}

WmoWeatherInfo describeWmoCode(int? code, {bool isNight = false}) {
  switch (code) {
    case 0:
      return WmoWeatherInfo(
        label: isNight ? 'سماء صافية' : 'مشمس وصافٍ',
        shortLabel: 'صافٍ',
        icon: isNight ? Icons.nights_stay_rounded : Icons.wb_sunny_rounded,
        severity: 0,
      );
    case 1:
      return WmoWeatherInfo(
        label: isNight ? 'صافٍ غالباً' : 'مشمس غالباً',
        shortLabel: 'صافٍ غالباً',
        icon: isNight ? Icons.nights_stay_rounded : Icons.wb_sunny_rounded,
        severity: 1,
      );
    case 2:
      return WmoWeatherInfo(
        label: 'غائم جزئياً',
        shortLabel: 'غائم جزئياً',
        icon: isNight ? Icons.cloudy_snowing : Icons.wb_cloudy_rounded,
        severity: 2,
      );
    case 3:
      return const WmoWeatherInfo(
        label: 'غائم كلياً',
        shortLabel: 'غائم',
        icon: Icons.cloud_rounded,
        severity: 3,
      );
    case 45:
    case 48:
      return WmoWeatherInfo(
        label: code == 48 ? 'ضباب متجمّد' : 'ضباب كثيف',
        shortLabel: 'ضباب',
        icon: Icons.foggy,
        severity: 4,
        isFog: true,
      );
    case 51:
    case 53:
    case 55:
      return const WmoWeatherInfo(
        label: 'رذاذ خفيف',
        shortLabel: 'رذاذ',
        icon: Icons.grain_rounded,
        severity: 5,
        isRain: true,
      );
    case 56:
    case 57:
      return const WmoWeatherInfo(
        label: 'رذاذ متجمّد',
        shortLabel: 'رذاذ بارد',
        icon: Icons.grain_rounded,
        severity: 6,
        isRain: true,
      );
    case 61:
      return const WmoWeatherInfo(
        label: 'أمطار خفيفة',
        shortLabel: 'مطر خفيف',
        icon: Icons.water_drop_rounded,
        severity: 6,
        isRain: true,
      );
    case 63:
      return const WmoWeatherInfo(
        label: 'أمطار متوسطة',
        shortLabel: 'مطر',
        icon: Icons.water_drop_rounded,
        severity: 7,
        isRain: true,
      );
    case 65:
      return const WmoWeatherInfo(
        label: 'أمطار غزيرة',
        shortLabel: 'مطر غزير',
        icon: Icons.umbrella_rounded,
        severity: 8,
        isRain: true,
      );
    case 66:
    case 67:
      return const WmoWeatherInfo(
        label: 'أمطار متجمّدة',
        shortLabel: 'مطر متجمّد',
        icon: Icons.ac_unit_rounded,
        severity: 8,
        isRain: true,
      );
    case 71:
    case 73:
    case 75:
    case 77:
      return const WmoWeatherInfo(
        label: 'تساقط ثلوج',
        shortLabel: 'ثلوج',
        icon: Icons.ac_unit_rounded,
        severity: 8,
      );
    case 80:
      return const WmoWeatherInfo(
        label: 'زخّات مطر خفيفة',
        shortLabel: 'زخّات',
        icon: Icons.water_drop_rounded,
        severity: 6,
        isRain: true,
      );
    case 81:
      return const WmoWeatherInfo(
        label: 'زخّات مطر متوسطة',
        shortLabel: 'زخّات مطر',
        icon: Icons.water_drop_rounded,
        severity: 7,
        isRain: true,
      );
    case 82:
      return const WmoWeatherInfo(
        label: 'زخّات مطر عنيفة',
        shortLabel: 'زخّات غزيرة',
        icon: Icons.umbrella_rounded,
        severity: 9,
        isRain: true,
      );
    case 85:
    case 86:
      return const WmoWeatherInfo(
        label: 'زخّات ثلجية',
        shortLabel: 'ثلوج',
        icon: Icons.ac_unit_rounded,
        severity: 8,
      );
    case 95:
      return const WmoWeatherInfo(
        label: 'عاصفة رعدية',
        shortLabel: 'رعدي',
        icon: Icons.thunderstorm_rounded,
        severity: 9,
        isRain: true,
        isStorm: true,
      );
    case 96:
    case 99:
      return const WmoWeatherInfo(
        label: 'عاصفة رعدية مع بَرَد',
        shortLabel: 'عاصفة وبَرَد',
        icon: Icons.thunderstorm_rounded,
        severity: 10,
        isRain: true,
        isStorm: true,
      );
    default:
      return const WmoWeatherInfo(
        label: 'بيانات غير متوفرة',
        shortLabel: 'غير متوفر',
        icon: Icons.cloud_queue_rounded,
        severity: 0,
      );
  }
}

WeatherScene resolveWeatherScene({
  required int? weatherCode,
  required DateTime localTime,
  DateTime? sunrise,
  DateTime? sunset,
  bool fogAlertActive = false,
  int? cloudCover,
}) {
  final info = describeWmoCode(weatherCode);
  if (info.isStorm) return WeatherScene.storm;
  if (info.isRain) return WeatherScene.rain;
  if (info.isFog || fogAlertActive) return WeatherScene.fog;

  final hour = localTime.hour + (localTime.minute / 60.0);
  final sunriseHour = sunrise != null
      ? sunrise.hour + sunrise.minute / 60.0
      : 6.75;
  final sunsetHour = sunset != null
      ? sunset.hour + sunset.minute / 60.0
      : 17.75;

  final isNight = hour < sunriseHour - 0.35 || hour > sunsetHour + 0.5;
  final isSunset =
      (hour >= sunsetHour - 0.85 && hour <= sunsetHour + 0.5) ||
      (hour >= sunriseHour - 0.35 && hour <= sunriseHour + 0.5);

  if (isSunset) return WeatherScene.sunset;
  if (isNight) return WeatherScene.clearNight;
  if ((cloudCover ?? 0) >= 70 || (weatherCode ?? 0) >= 3) {
    return WeatherScene.cloudy;
  }
  return WeatherScene.clearDay;
}
