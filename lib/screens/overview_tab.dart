import 'package:material_ui/material_ui.dart';

import '../models/weather_data.dart';
import '../models/wmo_weather.dart';
import '../services/consensus_engine.dart';
import '../services/weather_controller.dart';
import '../theme/weather_theme.dart';
import '../widgets/alert_banners.dart';
import '../widgets/coast_comparison_card.dart';
import '../widgets/glass_card.dart';

class OverviewTab extends StatelessWidget {
  const OverviewTab({
    super.key,
    required this.controller,
    required this.scene,
    required this.onOpenModels,
  });

  final WeatherController controller;
  final WeatherScene scene;
  final VoidCallback onOpenModels;

  @override
  Widget build(BuildContext context) {
    final view = controller.view!;
    final bundle = controller.bundle!;
    final settings = controller.settings;
    final palette = paletteForScene(scene);
    final current = view.current;
    final today = view.daily.isNotEmpty ? view.daily.first : null;
    final isNight = scene == WeatherScene.clearNight;
    final wmo = describeWmoCode(current.weatherCode, isNight: isNight);

    final next24 = view.hourly
        .where(
          (p) => !p.time.isBefore(
            view.localNow.subtract(const Duration(minutes: 45)),
          ),
        )
        .take(24)
        .toList();

    final currentHour = ConsensusEngine.nearestHourlyPoint(
      view.hourly,
      view.localNow,
    );

    final fog = view.fogRisk;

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
          _HeaderBar(
            bundle: bundle,
            sceneLabel: palette.sceneLabel,
            activeSourceLabel: view.source.shortLabel,
            isRefreshing: controller.isRefreshing,
            onRefresh: () => controller.refresh(),
            onTapModel: onOpenModels,
          ),
          if (controller.errorMessage != null) ...[
            const SizedBox(height: 10),
            GlassCard(
              padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 10),
              borderRadius: 16,
              tintColor: const Color(0xFFF59E0B).withValues(alpha: 0.16),
              borderColor: const Color(0xFFFCD34D).withValues(alpha: 0.35),
              child: Row(
                children: [
                  const Icon(
                    Icons.info_outline_rounded,
                    color: Color(0xFFFCD34D),
                    size: 18,
                  ),
                  const SizedBox(width: 8),
                  Expanded(
                    child: Text(
                      controller.errorMessage!,
                      style: const TextStyle(
                        color: Colors.white,
                        fontSize: 12,
                        height: 1.35,
                      ),
                    ),
                  ),
                ],
              ),
            ),
          ],
          const SizedBox(height: 14),
          // Hero Card
          GlassCard(
            borderRadius: 30,
            padding: const EdgeInsets.fromLTRB(20, 20, 20, 18),
            tintColor: Colors.white.withValues(alpha: 0.12),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: [
                Row(
                  crossAxisAlignment: CrossAxisAlignment.center,
                  children: [
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(
                            WeatherFormatters.formatTemp(
                              current.temperature2m,
                              settings.temperatureUnit,
                            ),
                            style: const TextStyle(
                              color: Colors.white,
                              fontSize: 66,
                              fontWeight: FontWeight.w700,
                              height: 1.0,
                              letterSpacing: -2,
                            ),
                          ),
                          const SizedBox(height: 6),
                          Text(
                            wmo.label,
                            style: const TextStyle(
                              color: Colors.white,
                              fontSize: 19,
                              fontWeight: FontWeight.w600,
                            ),
                          ),
                          const SizedBox(height: 4),
                          Text(
                            'المحسوسة ${WeatherFormatters.formatTemp(current.apparentTemperature, settings.temperatureUnit)}'
                            '${today != null ? '  ·  العظمى ${WeatherFormatters.formatTemp(today.temperatureMax, settings.temperatureUnit)}  الصغرى ${WeatherFormatters.formatTemp(today.temperatureMin, settings.temperatureUnit)}' : ''}',
                            style: TextStyle(
                              color: Colors.white.withValues(alpha: 0.80),
                              fontSize: 12.5,
                            ),
                          ),
                        ],
                      ),
                    ),
                    Container(
                      width: 82,
                      height: 82,
                      decoration: BoxDecoration(
                        shape: BoxShape.circle,
                        color: palette.accent.withValues(alpha: 0.18),
                        border: Border.all(
                          color: palette.accent.withValues(alpha: 0.35),
                        ),
                      ),
                      child: Icon(wmo.icon, color: palette.accent, size: 42),
                    ),
                  ],
                ),
                const SizedBox(height: 16),
                Wrap(
                  spacing: 8,
                  runSpacing: 8,
                  children: [
                    _HeroPill(
                      icon: Icons.verified_rounded,
                      label:
                          'توافق النماذج ${view.consensus.overallPercent}% (${view.consensus.label})',
                      color: palette.accent,
                      onTap: onOpenModels,
                    ),
                    _HeroPill(
                      icon: Icons.layers_rounded,
                      label: '${bundle.models.length}/3 نماذج نشطة',
                      color: Colors.white,
                      onTap: onOpenModels,
                    ),
                  ],
                ),
              ],
            ),
          ),
          if (view.alerts.isNotEmpty) ...[
            const SizedBox(height: 12),
            AlertBanners(alerts: view.alerts),
          ],
          if (settings.showCoastComparison) ...[
            const SizedBox(height: 12),
            CoastComparisonCard(
              shahatTempC: current.temperature2m,
              coast: bundle.coast,
              tempUnit: settings.temperatureUnit,
            ),
          ],
          const SizedBox(height: 12),
          // Bento 2x2 Grid
          Row(
            children: [
              Expanded(
                child: _BentoMetricCard(
                  icon: Icons.foggy,
                  iconColor: const Color(0xFF5EEAD4),
                  title: 'مؤشر ضباب شحات',
                  value: '${fog.score}%',
                  subtitle: fog.levelLabel,
                  footer:
                      'فرق الندى ${fog.dewPointSpread != null ? '${fog.dewPointSpread!.toStringAsFixed(1)}°م' : '—'} · الرؤية ${WeatherFormatters.formatVisibility(fog.visibilityMeters)}',
                  progress: fog.score / 100.0,
                  progressColor: fog.score >= 75
                      ? const Color(0xFF5EEAD4)
                      : fog.score >= 45
                      ? const Color(0xFFFCD34D)
                      : const Color(0xFF86EFAC),
                ),
              ),
              const SizedBox(width: 12),
              Expanded(
                child: _BentoMetricCard(
                  icon: Icons.air_rounded,
                  iconColor: const Color(0xFF93C5FD),
                  title: 'الرياح والهبّات',
                  value: WeatherFormatters.formatWind(
                    current.windSpeed10m,
                    settings.windUnit,
                  ),
                  subtitle:
                      'اتجاه ${WeatherFormatters.windDirectionLabel(current.windDirection10m)}',
                  footer:
                      'هبّات حتى ${WeatherFormatters.formatWind(current.windGusts10m, settings.windUnit)}',
                ),
              ),
            ],
          ),
          const SizedBox(height: 12),
          Row(
            children: [
              Expanded(
                child: _BentoMetricCard(
                  icon: Icons.water_drop_outlined,
                  iconColor: const Color(0xFF7DD3FC),
                  title: 'الرطوبة والغيوم',
                  value: WeatherFormatters.formatPercent(
                    current.relativeHumidity2m,
                  ),
                  subtitle:
                      'نقطة الندى ${WeatherFormatters.formatTempWithUnit(fog.dewPointC, settings.temperatureUnit)}',
                  footer:
                      'الغطاء السحابي ${WeatherFormatters.formatPercent(current.cloudCover)}',
                ),
              ),
              const SizedBox(width: 12),
              Expanded(
                child: _BentoMetricCard(
                  icon: Icons.speed_rounded,
                  iconColor: const Color(0xFFC4B5FD),
                  title: 'الضغط والمطر',
                  value: current.pressureMsl != null
                      ? '${current.pressureMsl!.round()}'
                      : '—',
                  subtitle: 'هكتوباسكال (MSL)',
                  footer:
                      'احتمال المطر ${WeatherFormatters.formatPercent(currentHour?.precipitationProbability ?? today?.precipitationProbabilityMax)}',
                ),
              ),
            ],
          ),
          const SizedBox(height: 12),
          // Hourly strip
          if (next24.isNotEmpty)
            GlassCard(
              borderRadius: 24,
              padding: const EdgeInsets.fromLTRB(14, 14, 14, 14),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Row(
                    children: [
                      const Icon(
                        Icons.schedule_rounded,
                        color: Colors.white,
                        size: 18,
                      ),
                      const SizedBox(width: 8),
                      const Text(
                        'التوقعات الساعية (24 ساعة)',
                        style: TextStyle(
                          color: Colors.white,
                          fontSize: 14,
                          fontWeight: FontWeight.w700,
                        ),
                      ),
                      const Spacer(),
                      Text(
                        view.source.shortLabel,
                        style: TextStyle(
                          color: palette.accent,
                          fontSize: 11.5,
                          fontWeight: FontWeight.w600,
                        ),
                      ),
                    ],
                  ),
                  const SizedBox(height: 12),
                  SizedBox(
                    height: 118,
                    child: ListView.separated(
                      scrollDirection: Axis.horizontal,
                      physics: const BouncingScrollPhysics(),
                      itemCount: next24.length,
                      separatorBuilder: (_, _) => const SizedBox(width: 8),
                      itemBuilder: (context, index) {
                        final pt = next24[index];
                        final isFirst = index == 0;
                        final rainProb = pt.precipitationProbability ?? 0;
                        final spread = pt.dewPointSpread;
                        final foggy =
                            (spread != null &&
                                spread <= settings.fogDewSpreadThreshold) ||
                            (pt.visibility != null &&
                                pt.visibility! <
                                    settings.fogVisibilityThresholdM);

                        return Container(
                          width: 68,
                          padding: const EdgeInsets.symmetric(
                            horizontal: 6,
                            vertical: 10,
                          ),
                          decoration: BoxDecoration(
                            color: isFirst
                                ? palette.accent.withValues(alpha: 0.22)
                                : Colors.white.withValues(alpha: 0.06),
                            borderRadius: BorderRadius.circular(18),
                            border: Border.all(
                              color: isFirst
                                  ? palette.accent.withValues(alpha: 0.45)
                                  : Colors.white.withValues(alpha: 0.10),
                            ),
                          ),
                          child: Column(
                            mainAxisAlignment: MainAxisAlignment.spaceBetween,
                            children: [
                              Text(
                                isFirst
                                    ? 'الآن'
                                    : WeatherFormatters.formatHourShort(pt.time),
                                style: TextStyle(
                                  color: Colors.white.withValues(
                                    alpha: isFirst ? 1.0 : 0.78,
                                  ),
                                  fontSize: 11,
                                  fontWeight: isFirst
                                      ? FontWeight.w700
                                      : FontWeight.w500,
                                ),
                              ),
                              Icon(
                                foggy
                                    ? Icons.foggy
                                    : (pt.precipitation ?? 0) > 0.1 ||
                                          rainProb >= 40
                                    ? Icons.water_drop_rounded
                                    : (pt.cloudCover ?? 0) > 65
                                    ? Icons.cloud_rounded
                                    : (pt.time.hour >= 19 || pt.time.hour <= 6)
                                    ? Icons.nights_stay_rounded
                                    : Icons.wb_sunny_rounded,
                                size: 20,
                                color: foggy
                                    ? const Color(0xFF5EEAD4)
                                    : (pt.precipitation ?? 0) > 0.1 ||
                                          rainProb >= 40
                                    ? const Color(0xFF7DD3FC)
                                    : Colors.white.withValues(alpha: 0.92),
                              ),
                              Text(
                                WeatherFormatters.formatTemp(
                                  pt.temperature2m,
                                  settings.temperatureUnit,
                                ),
                                style: const TextStyle(
                                  color: Colors.white,
                                  fontSize: 14,
                                  fontWeight: FontWeight.w700,
                                ),
                              ),
                              Text(
                                rainProb > 0
                                    ? '${rainProb.round()}%'
                                    : (foggy ? 'ضباب' : '·'),
                                style: TextStyle(
                                  color: rainProb > 0
                                      ? const Color(0xFF7DD3FC)
                                      : foggy
                                      ? const Color(0xFF5EEAD4)
                                      : Colors.white.withValues(alpha: 0.4),
                                  fontSize: 10.5,
                                  fontWeight: FontWeight.w600,
                                ),
                              ),
                            ],
                          ),
                        );
                      },
                    ),
                  ),
                ],
              ),
            ),
          if (today != null) ...[
            const SizedBox(height: 12),
            GlassCard(
              borderRadius: 22,
              padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 14),
              child: Row(
                children: [
                  Expanded(
                    child: _SunMetric(
                      icon: Icons.wb_twilight_rounded,
                      label: 'الشروق',
                      value: today.sunrise != null
                          ? WeatherFormatters.formatHour(today.sunrise!)
                          : '—',
                      color: const Color(0xFFFDE68A),
                    ),
                  ),
                  Container(
                    width: 1,
                    height: 32,
                    color: Colors.white.withValues(alpha: 0.15),
                  ),
                  Expanded(
                    child: _SunMetric(
                      icon: Icons.nights_stay_outlined,
                      label: 'الغروب',
                      value: today.sunset != null
                          ? WeatherFormatters.formatHour(today.sunset!)
                          : '—',
                      color: const Color(0xFFFDBA74),
                    ),
                  ),
                  Container(
                    width: 1,
                    height: 32,
                    color: Colors.white.withValues(alpha: 0.15),
                  ),
                  Expanded(
                    child: _SunMetric(
                      icon: Icons.wb_sunny_outlined,
                      label: 'الأشعة UV',
                      value: today.uvIndexMax != null
                          ? today.uvIndexMax!.toStringAsFixed(1)
                          : '—',
                      color: const Color(0xFF93C5FD),
                    ),
                  ),
                ],
              ),
            ),
          ],
        ],
      ),
    );
  }
}

class _HeaderBar extends StatelessWidget {
  const _HeaderBar({
    required this.bundle,
    required this.sceneLabel,
    required this.activeSourceLabel,
    required this.isRefreshing,
    required this.onRefresh,
    required this.onTapModel,
  });

  final WeatherSnapshotBundle bundle;
  final String sceneLabel;
  final String activeSourceLabel;
  final bool isRefreshing;
  final VoidCallback onRefresh;
  final VoidCallback onTapModel;

  @override
  Widget build(BuildContext context) {
    return Row(
      children: [
        Expanded(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Row(
                children: [
                  const Text(
                    'طقس شحات',
                    style: TextStyle(
                      color: Colors.white,
                      fontSize: 24,
                      fontWeight: FontWeight.w700,
                    ),
                  ),
                  const SizedBox(width: 8),
                  Container(
                    padding: const EdgeInsets.symmetric(
                      horizontal: 8,
                      vertical: 3,
                    ),
                    decoration: BoxDecoration(
                      color: Colors.white.withValues(alpha: 0.14),
                      borderRadius: BorderRadius.circular(999),
                    ),
                    child: Text(
                      sceneLabel,
                      style: const TextStyle(
                        color: Colors.white,
                        fontSize: 10.5,
                        fontWeight: FontWeight.w600,
                      ),
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 2),
              Row(
                children: [
                  Icon(
                    bundle.fromCache
                        ? Icons.offline_pin_rounded
                        : Icons.location_on_outlined,
                    size: 13.5,
                    color: Colors.white.withValues(alpha: 0.78),
                  ),
                  const SizedBox(width: 4),
                  Flexible(
                    child: Text(
                      'هضبة شحات 565م · آخر تحديث ${WeatherFormatters.formatLastUpdated(bundle.updatedAt)}${bundle.fromCache ? ' (محفوظ)' : ''}',
                      style: TextStyle(
                        color: Colors.white.withValues(alpha: 0.78),
                        fontSize: 11.5,
                      ),
                      overflow: TextOverflow.ellipsis,
                    ),
                  ),
                ],
              ),
            ],
          ),
        ),
        const SizedBox(width: 8),
        GlassCard(
          onTap: onTapModel,
          padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 7),
          borderRadius: 14,
          child: Text(
            activeSourceLabel,
            style: const TextStyle(
              color: Colors.white,
              fontSize: 11.5,
              fontWeight: FontWeight.w700,
            ),
          ),
        ),
        const SizedBox(width: 6),
        GlassCard(
          onTap: isRefreshing ? null : onRefresh,
          padding: const EdgeInsets.all(8),
          borderRadius: 14,
          child: isRefreshing
              ? const SizedBox(
                  width: 18,
                  height: 18,
                  child: CircularProgressIndicator(
                    strokeWidth: 2,
                    color: Colors.white,
                  ),
                )
              : const Icon(
                  Icons.refresh_rounded,
                  color: Colors.white,
                  size: 18,
                ),
        ),
      ],
    );
  }
}

class _HeroPill extends StatelessWidget {
  const _HeroPill({
    required this.icon,
    required this.label,
    required this.color,
    this.onTap,
  });

  final IconData icon;
  final String label;
  final Color color;
  final VoidCallback? onTap;

  @override
  Widget build(BuildContext context) {
    return InkWell(
      onTap: onTap,
      borderRadius: BorderRadius.circular(999),
      child: Container(
        padding: const EdgeInsets.symmetric(horizontal: 11, vertical: 6),
        decoration: BoxDecoration(
          color: color.withValues(alpha: 0.14),
          borderRadius: BorderRadius.circular(999),
          border: Border.all(color: color.withValues(alpha: 0.30)),
        ),
        child: Row(
          mainAxisSize: MainAxisSize.min,
          children: [
            Icon(icon, size: 14, color: color),
            const SizedBox(width: 6),
            Text(
              label,
              style: TextStyle(
                color: Colors.white.withValues(alpha: 0.94),
                fontSize: 11.5,
                fontWeight: FontWeight.w600,
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _BentoMetricCard extends StatelessWidget {
  const _BentoMetricCard({
    required this.icon,
    required this.iconColor,
    required this.title,
    required this.value,
    required this.subtitle,
    required this.footer,
    this.progress,
    this.progressColor,
  });

  final IconData icon;
  final Color iconColor;
  final String title;
  final String value;
  final String subtitle;
  final String footer;
  final double? progress;
  final Color? progressColor;

  @override
  Widget build(BuildContext context) {
    return GlassCard(
      padding: const EdgeInsets.all(14),
      borderRadius: 24,
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Icon(icon, color: iconColor, size: 18),
              const SizedBox(width: 6),
              Expanded(
                child: Text(
                  title,
                  style: TextStyle(
                    color: Colors.white.withValues(alpha: 0.80),
                    fontSize: 11.5,
                    fontWeight: FontWeight.w600,
                  ),
                  overflow: TextOverflow.ellipsis,
                ),
              ),
            ],
          ),
          const SizedBox(height: 10),
          Text(
            value,
            style: const TextStyle(
              color: Colors.white,
              fontSize: 24,
              fontWeight: FontWeight.w700,
              height: 1.05,
            ),
          ),
          const SizedBox(height: 4),
          Text(
            subtitle,
            style: TextStyle(
              color: Colors.white.withValues(alpha: 0.85),
              fontSize: 11.5,
              fontWeight: FontWeight.w500,
            ),
            overflow: TextOverflow.ellipsis,
          ),
          if (progress != null) ...[
            const SizedBox(height: 8),
            ClipRRect(
              borderRadius: BorderRadius.circular(999),
              child: LinearProgressIndicator(
                value: progress!.clamp(0.0, 1.0),
                minHeight: 5,
                backgroundColor: Colors.white.withValues(alpha: 0.14),
                valueColor: AlwaysStoppedAnimation<Color>(
                  progressColor ?? iconColor,
                ),
              ),
            ),
          ],
          const SizedBox(height: 8),
          Text(
            footer,
            style: TextStyle(
              color: Colors.white.withValues(alpha: 0.68),
              fontSize: 10.5,
            ),
            maxLines: 2,
            overflow: TextOverflow.ellipsis,
          ),
        ],
      ),
    );
  }
}

class _SunMetric extends StatelessWidget {
  const _SunMetric({
    required this.icon,
    required this.label,
    required this.value,
    required this.color,
  });

  final IconData icon;
  final String label;
  final String value;
  final Color color;

  @override
  Widget build(BuildContext context) {
    return Column(
      children: [
        Icon(icon, color: color, size: 19),
        const SizedBox(height: 4),
        Text(
          value,
          style: const TextStyle(
            color: Colors.white,
            fontWeight: FontWeight.w700,
            fontSize: 14,
          ),
        ),
        Text(
          label,
          style: TextStyle(
            color: Colors.white.withValues(alpha: 0.70),
            fontSize: 10.5,
          ),
        ),
      ],
    );
  }
}
