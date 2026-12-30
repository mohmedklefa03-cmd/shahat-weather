import 'dart:math' as math;

import 'package:material_ui/material_ui.dart';

import '../models/app_settings.dart';
import '../models/weather_data.dart';
import '../models/wmo_weather.dart';
import '../services/weather_controller.dart';
import '../theme/weather_theme.dart';
import '../widgets/glass_card.dart';

class ForecastTab extends StatefulWidget {
  const ForecastTab({super.key, required this.controller});

  final WeatherController controller;

  @override
  State<ForecastTab> createState() => _ForecastTabState();
}

class _ForecastTabState extends State<ForecastTab> {
  int? _expandedIndex = 0;

  @override
  Widget build(BuildContext context) {
    final controller = widget.controller;
    final view = controller.view!;
    final settings = controller.settings;
    final days = view.daily;

    double globalMin = double.infinity;
    double globalMax = double.negativeInfinity;
    for (final d in days) {
      if (d.temperatureMin != null) {
        globalMin = math.min(globalMin, d.temperatureMin!);
      }
      if (d.temperatureMax != null) {
        globalMax = math.max(globalMax, d.temperatureMax!);
      }
    }
    if (!globalMin.isFinite || !globalMax.isFinite) {
      globalMin = 0;
      globalMax = 30;
    }
    final tempSpan = math.max(1.0, globalMax - globalMin);

    return RefreshIndicator(
      onRefresh: () => controller.refresh(),
      color: Colors.white,
      backgroundColor: const Color(0xFF1E293B),
      child: ListView(
        physics: const AlwaysScrollableScrollPhysics(
          parent: BouncingScrollPhysics(),
        ),
        padding: const EdgeInsets.fromLTRB(16, 12, 16, 118),
        children: [
          Row(
            children: [
              const Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      'توقعات 10 أيام',
                      style: TextStyle(
                        color: Colors.white,
                        fontSize: 22,
                        fontWeight: FontWeight.w700,
                      ),
                    ),
                    SizedBox(height: 2),
                    Text(
                      'اضغط على أي يوم لعرض التفاصيل الكاملة وتوافق النماذج',
                      style: TextStyle(color: Colors.white70, fontSize: 12),
                    ),
                  ],
                ),
              ),
              GlassCard(
                borderRadius: 14,
                padding: const EdgeInsets.symmetric(
                  horizontal: 10,
                  vertical: 6,
                ),
                child: Text(
                  view.source.shortLabel,
                  style: const TextStyle(
                    color: Colors.white,
                    fontSize: 11.5,
                    fontWeight: FontWeight.w700,
                  ),
                ),
              ),
            ],
          ),
          const SizedBox(height: 14),
          for (var i = 0; i < days.length; i++) ...[
            _ExpandableDayCard(
              day: days[i],
              referenceNow: view.localNow,
              settings: settings,
              globalMin: globalMin,
              tempSpan: tempSpan,
              expanded: _expandedIndex == i,
              onToggle: () => setState(() {
                _expandedIndex = _expandedIndex == i ? null : i;
              }),
            ),
            const SizedBox(height: 10),
          ],
        ],
      ),
    );
  }
}

class _ExpandableDayCard extends StatelessWidget {
  const _ExpandableDayCard({
    required this.day,
    required this.referenceNow,
    required this.settings,
    required this.globalMin,
    required this.tempSpan,
    required this.expanded,
    required this.onToggle,
  });

  final DailyForecast day;
  final DateTime referenceNow;
  final AppSettings settings;
  final double globalMin;
  final double tempSpan;
  final bool expanded;
  final VoidCallback onToggle;

  @override
  Widget build(BuildContext context) {
    final wmo = describeWmoCode(day.weatherCode);
    final prob = day.precipitationProbabilityMax ?? 0;
    final lowFrac = day.temperatureMin != null
        ? ((day.temperatureMin! - globalMin) / tempSpan).clamp(0.0, 1.0)
        : 0.0;
    final highFrac = day.temperatureMax != null
        ? ((day.temperatureMax! - globalMin) / tempSpan).clamp(lowFrac, 1.0)
        : 1.0;

    return GlassCard(
      onTap: onToggle,
      borderRadius: 22,
      padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 13),
      tintColor: expanded
          ? Colors.white.withValues(alpha: 0.16)
          : Colors.white.withValues(alpha: 0.10),
      borderColor: expanded
          ? Colors.white.withValues(alpha: 0.30)
          : Colors.white.withValues(alpha: 0.16),
      child: Column(
        children: [
          Row(
            children: [
              SizedBox(
                width: 78,
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      WeatherFormatters.formatWeekday(day.date, referenceNow),
                      style: const TextStyle(
                        color: Colors.white,
                        fontWeight: FontWeight.w700,
                        fontSize: 13.5,
                      ),
                    ),
                    Text(
                      WeatherFormatters.formatShortDate(day.date),
                      style: TextStyle(
                        color: Colors.white.withValues(alpha: 0.65),
                        fontSize: 10.5,
                      ),
                    ),
                  ],
                ),
              ),
              Icon(
                wmo.icon,
                color: wmo.isRain
                    ? const Color(0xFF7DD3FC)
                    : wmo.isFog
                    ? const Color(0xFF5EEAD4)
                    : const Color(0xFFFDE68A),
                size: 22,
              ),
              const SizedBox(width: 8),
              SizedBox(
                width: 34,
                child: Text(
                  prob > 0 ? '${prob.round()}%' : '',
                  textAlign: TextAlign.center,
                  style: const TextStyle(
                    color: Color(0xFF7DD3FC),
                    fontSize: 11,
                    fontWeight: FontWeight.w700,
                  ),
                ),
              ),
              const SizedBox(width: 4),
              Text(
                WeatherFormatters.formatTemp(
                  day.temperatureMin,
                  settings.temperatureUnit,
                ),
                style: TextStyle(
                  color: Colors.white.withValues(alpha: 0.72),
                  fontSize: 13,
                  fontWeight: FontWeight.w600,
                ),
              ),
              const SizedBox(width: 8),
              Expanded(
                child: LayoutBuilder(
                  builder: (context, constraints) {
                    final w = constraints.maxWidth;
                    final start = w * lowFrac;
                    final barW = math.max(8.0, w * (highFrac - lowFrac));
                    return Container(
                      height: 6,
                      decoration: BoxDecoration(
                        color: Colors.white.withValues(alpha: 0.12),
                        borderRadius: BorderRadius.circular(999),
                      ),
                      child: Stack(
                        children: [
                          Positioned(
                            right: start,
                            width: math.min(w - start, barW),
                            top: 0,
                            bottom: 0,
                            child: Container(
                              decoration: BoxDecoration(
                                borderRadius: BorderRadius.circular(999),
                                gradient: const LinearGradient(
                                  colors: [
                                    Color(0xFF38BDF8),
                                    Color(0xFFFBBF24),
                                  ],
                                ),
                              ),
                            ),
                          ),
                        ],
                      ),
                    );
                  },
                ),
              ),
              const SizedBox(width: 8),
              Text(
                WeatherFormatters.formatTemp(
                  day.temperatureMax,
                  settings.temperatureUnit,
                ),
                style: const TextStyle(
                  color: Colors.white,
                  fontSize: 13.5,
                  fontWeight: FontWeight.w700,
                ),
              ),
              const SizedBox(width: 4),
              Icon(
                expanded
                    ? Icons.keyboard_arrow_up_rounded
                    : Icons.keyboard_arrow_down_rounded,
                color: Colors.white.withValues(alpha: 0.70),
                size: 20,
              ),
            ],
          ),
          AnimatedCrossFade(
            duration: const Duration(milliseconds: 240),
            crossFadeState: expanded
                ? CrossFadeState.showSecond
                : CrossFadeState.showFirst,
            firstChild: const SizedBox.shrink(),
            secondChild: Padding(
              padding: const EdgeInsets.only(top: 12),
              child: Container(
                padding: const EdgeInsets.all(12),
                decoration: BoxDecoration(
                  color: Colors.black.withValues(alpha: 0.14),
                  borderRadius: BorderRadius.circular(16),
                ),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Row(
                      children: [
                        Text(
                          wmo.label,
                          style: const TextStyle(
                            color: Colors.white,
                            fontWeight: FontWeight.w700,
                            fontSize: 12.5,
                          ),
                        ),
                        const Spacer(),
                        if (day.consensusPercent != null)
                          Text(
                            'توافق ${day.consensusPercent}% (${day.contributingModels} نماذج)',
                            style: const TextStyle(
                              color: Color(0xFF7DD3FC),
                              fontSize: 11,
                              fontWeight: FontWeight.w600,
                            ),
                          ),
                      ],
                    ),
                    const SizedBox(height: 10),
                    Row(
                      children: [
                        Expanded(
                          child: _DetailChip(
                            icon: Icons.water_drop_outlined,
                            label: 'كمية المطر',
                            value: WeatherFormatters.formatMm(
                              day.precipitationSum,
                            ),
                          ),
                        ),
                        const SizedBox(width: 8),
                        Expanded(
                          child: _DetailChip(
                            icon: Icons.wb_sunny_outlined,
                            label: 'الأشعة UV',
                            value: day.uvIndexMax != null
                                ? '${day.uvIndexMax!.toStringAsFixed(1)} (${WeatherFormatters.uvLabel(day.uvIndexMax)})'
                                : 'غير متاح',
                          ),
                        ),
                      ],
                    ),
                    const SizedBox(height: 8),
                    Row(
                      children: [
                        Expanded(
                          child: _DetailChip(
                            icon: Icons.wb_twilight_rounded,
                            label: 'الشروق / الغروب',
                            value:
                                '${day.sunrise != null ? WeatherFormatters.formatHour(day.sunrise!) : '—'} · ${day.sunset != null ? WeatherFormatters.formatHour(day.sunset!) : '—'}',
                          ),
                        ),
                        const SizedBox(width: 8),
                        Expanded(
                          child: _DetailChip(
                            icon: Icons.analytics_outlined,
                            label: 'مدى النماذج',
                            value:
                                '${WeatherFormatters.formatTemp(day.minModelTemp, settings.temperatureUnit)} — ${WeatherFormatters.formatTemp(day.maxModelTemp, settings.temperatureUnit)}',
                          ),
                        ),
                      ],
                    ),
                  ],
                ),
              ),
            ),
          ),
        ],
      ),
    );
  }
}

class _DetailChip extends StatelessWidget {
  const _DetailChip({
    required this.icon,
    required this.label,
    required this.value,
  });

  final IconData icon;
  final String label;
  final String value;

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 8),
      decoration: BoxDecoration(
        color: Colors.white.withValues(alpha: 0.06),
        borderRadius: BorderRadius.circular(12),
      ),
      child: Row(
        children: [
          Icon(icon, size: 15, color: Colors.white70),
          const SizedBox(width: 6),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  label,
                  style: TextStyle(
                    color: Colors.white.withValues(alpha: 0.62),
                    fontSize: 10,
                  ),
                ),
                Text(
                  value,
                  style: const TextStyle(
                    color: Colors.white,
                    fontSize: 11.5,
                    fontWeight: FontWeight.w600,
                  ),
                  overflow: TextOverflow.ellipsis,
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }
}
