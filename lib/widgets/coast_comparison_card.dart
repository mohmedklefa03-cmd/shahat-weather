import 'package:material_ui/material_ui.dart';

import '../models/app_settings.dart';
import '../models/weather_data.dart';
import '../theme/weather_theme.dart';
import 'glass_card.dart';

class CoastComparisonCard extends StatelessWidget {
  const CoastComparisonCard({
    super.key,
    required this.shahatTempC,
    required this.coast,
    required this.tempUnit,
  });

  final double? shahatTempC;
  final CoastSnapshot? coast;
  final TemperatureUnit tempUnit;

  @override
  Widget build(BuildContext context) {
    final coastTemp = coast?.temperature2m;
    final hasBoth = shahatTempC != null && coastTemp != null;
    final diffC = hasBoth ? coastTemp - shahatTempC! : null;

    final statusText = !hasBoth
        ? 'بيانات الساحل غير متوفرة مؤقتاً'
        : diffC!.abs() < 0.3
        ? 'حرارة متقاربة بين الهضبة والساحل'
        : diffC > 0
        ? 'الهضبة أبرد من الساحل بـ ${WeatherFormatters.formatTempDelta(diffC, tempUnit).replaceAll('+', '')}'
        : 'الهضبة أدفأ من الساحل بـ ${WeatherFormatters.formatTempDelta(diffC.abs(), tempUnit).replaceAll('+', '')}';

    return GlassCard(
      padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 13),
      borderRadius: 22,
      child: Row(
        children: [
          Container(
            width: 40,
            height: 40,
            decoration: BoxDecoration(
              color: const Color(0xFF38BDF8).withValues(alpha: 0.18),
              borderRadius: BorderRadius.circular(13),
            ),
            child: const Icon(
              Icons.terrain_rounded,
              color: Color(0xFF7DD3FC),
              size: 22,
            ),
          ),
          const SizedBox(width: 12),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                const Text(
                  'مقارنة الهضبة والساحل',
                  style: TextStyle(
                    color: Colors.white,
                    fontWeight: FontWeight.w700,
                    fontSize: 13,
                  ),
                ),
                const SizedBox(height: 2),
                Text(
                  statusText,
                  style: TextStyle(
                    color: Colors.white.withValues(alpha: 0.78),
                    fontSize: 11.5,
                  ),
                ),
              ],
            ),
          ),
          const SizedBox(width: 10),
          Row(
            children: [
              _PointChip(
                label: 'شحات',
                elevation: '565م',
                temp: WeatherFormatters.formatTemp(shahatTempC, tempUnit),
              ),
              Padding(
                padding: const EdgeInsets.symmetric(horizontal: 6),
                child: Icon(
                  Icons.compare_arrows_rounded,
                  size: 16,
                  color: Colors.white.withValues(alpha: 0.55),
                ),
              ),
              _PointChip(
                label: 'سوسة',
                elevation: '${(coast?.elevation ?? 5).round()}م',
                temp: WeatherFormatters.formatTemp(coastTemp, tempUnit),
                accent: const Color(0xFF7DD3FC),
              ),
            ],
          ),
        ],
      ),
    );
  }
}

class _PointChip extends StatelessWidget {
  const _PointChip({
    required this.label,
    required this.elevation,
    required this.temp,
    this.accent,
  });

  final String label;
  final String elevation;
  final String temp;
  final Color? accent;

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 9, vertical: 6),
      decoration: BoxDecoration(
        color: Colors.white.withValues(alpha: 0.08),
        borderRadius: BorderRadius.circular(12),
        border: Border.all(
          color: (accent ?? Colors.white).withValues(alpha: 0.22),
        ),
      ),
      child: Column(
        children: [
          Text(
            temp,
            style: TextStyle(
              color: accent ?? Colors.white,
              fontWeight: FontWeight.w700,
              fontSize: 13.5,
              height: 1.0,
            ),
          ),
          const SizedBox(height: 2),
          Text(
            '$label · $elevation',
            style: TextStyle(
              color: Colors.white.withValues(alpha: 0.65),
              fontSize: 9.5,
            ),
          ),
        ],
      ),
    );
  }
}
