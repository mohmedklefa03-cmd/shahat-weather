import 'package:material_ui/material_ui.dart';

import '../models/weather_data.dart';
import 'glass_card.dart';

class AlertBanners extends StatelessWidget {
  const AlertBanners({super.key, required this.alerts});

  final List<WeatherAlert> alerts;

  @override
  Widget build(BuildContext context) {
    if (alerts.isEmpty) return const SizedBox.shrink();

    return Column(
      children: [
        for (var i = 0; i < alerts.length; i++) ...[
          _AlertTile(alert: alerts[i]),
          if (i != alerts.length - 1) const SizedBox(height: 10),
        ],
      ],
    );
  }
}

class _AlertTile extends StatelessWidget {
  const _AlertTile({required this.alert});

  final WeatherAlert alert;

  @override
  Widget build(BuildContext context) {
    final isDanger = alert.severity == AlertSeverity.danger;
    final accent = switch (alert.kind) {
      WeatherAlertKind.fog => const Color(0xFF5EEAD4),
      WeatherAlertKind.wind => isDanger
          ? const Color(0xFFFCA5A5)
          : const Color(0xFFFCD34D),
      WeatherAlertKind.rain => const Color(0xFF7DD3FC),
    };

    final icon = switch (alert.kind) {
      WeatherAlertKind.fog => Icons.foggy,
      WeatherAlertKind.wind => Icons.air_rounded,
      WeatherAlertKind.rain => Icons.water_drop_rounded,
    };

    return GlassCard(
      padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 12),
      borderRadius: 20,
      tintColor: accent.withValues(alpha: 0.16),
      borderColor: accent.withValues(alpha: 0.42),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Container(
            width: 38,
            height: 38,
            decoration: BoxDecoration(
              color: accent.withValues(alpha: 0.22),
              borderRadius: BorderRadius.circular(12),
            ),
            child: Icon(icon, color: accent, size: 20),
          ),
          const SizedBox(width: 12),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  children: [
                    Expanded(
                      child: Text(
                        alert.title,
                        style: const TextStyle(
                          color: Colors.white,
                          fontWeight: FontWeight.w700,
                          fontSize: 13.5,
                        ),
                      ),
                    ),
                    if (alert.metricBadge != null)
                      Container(
                        padding: const EdgeInsets.symmetric(
                          horizontal: 8,
                          vertical: 3,
                        ),
                        decoration: BoxDecoration(
                          color: accent.withValues(alpha: 0.22),
                          borderRadius: BorderRadius.circular(999),
                        ),
                        child: Text(
                          alert.metricBadge!,
                          style: TextStyle(
                            color: accent,
                            fontSize: 11,
                            fontWeight: FontWeight.w700,
                          ),
                        ),
                      ),
                  ],
                ),
                const SizedBox(height: 3),
                Text(
                  alert.message,
                  style: TextStyle(
                    color: Colors.white.withValues(alpha: 0.88),
                    fontSize: 12,
                    height: 1.4,
                  ),
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }
}
