import 'dart:math' as math;

import 'package:fl_chart/fl_chart.dart';
import 'package:material_ui/material_ui.dart';

import '../models/app_settings.dart';
import '../models/weather_data.dart';
import '../models/weather_model_type.dart';
import '../models/wmo_weather.dart';
import '../services/weather_controller.dart';
import '../theme/weather_theme.dart';
import '../widgets/glass_card.dart';

enum ComparisonMetric {
  temperature('الحرارة', Icons.thermostat_rounded),
  rain('الأمطار', Icons.water_drop_rounded),
  wind('الرياح', Icons.air_rounded);

  const ComparisonMetric(this.label, this.icon);
  final String label;
  final IconData icon;
}

class ModelsComparisonTab extends StatefulWidget {
  const ModelsComparisonTab({super.key, required this.controller});

  final WeatherController controller;

  @override
  State<ModelsComparisonTab> createState() => _ModelsComparisonTabState();
}

class _ModelsComparisonTabState extends State<ModelsComparisonTab> {
  ComparisonMetric _metric = ComparisonMetric.temperature;
  int _horizonHours = 48;

  @override
  Widget build(BuildContext context) {
    final controller = widget.controller;
    final bundle = controller.bundle!;
    final view = controller.view!;
    final settings = controller.settings;
    final consensus = view.consensus;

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
          const Text(
            'مقارنة النماذج العالمية',
            style: TextStyle(
              color: Colors.white,
              fontSize: 22,
              fontWeight: FontWeight.w700,
            ),
          ),
          const SizedBox(height: 3),
          Text(
            'اختر النموذج المعتمد في التطبيق وقارن بين ECMWF وICON وGFS',
            style: TextStyle(
              color: Colors.white.withValues(alpha: 0.78),
              fontSize: 12.5,
            ),
          ),
          const SizedBox(height: 14),
          // Active source selector
          GlassCard(
            borderRadius: 22,
            padding: const EdgeInsets.all(14),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                const Text(
                  'النموذج المعتمد للعرض',
                  style: TextStyle(
                    color: Colors.white,
                    fontWeight: FontWeight.w700,
                    fontSize: 13.5,
                  ),
                ),
                const SizedBox(height: 10),
                Wrap(
                  spacing: 8,
                  runSpacing: 8,
                  children: ForecastSource.values.map((source) {
                    final available =
                        source == ForecastSource.smart ||
                        bundle.models.containsKey(source.modelId);
                    final selected = controller.activeSource == source;
                    final chipColor = source.modelId?.color ??
                        const Color(0xFF7DD3FC);

                    return InkWell(
                      borderRadius: BorderRadius.circular(14),
                      onTap: available
                          ? () => controller.setActiveSource(source)
                          : null,
                      child: AnimatedContainer(
                        duration: const Duration(milliseconds: 220),
                        padding: const EdgeInsets.symmetric(
                          horizontal: 12,
                          vertical: 8,
                        ),
                        decoration: BoxDecoration(
                          color: selected
                              ? chipColor.withValues(alpha: 0.28)
                              : Colors.white.withValues(alpha: 0.07),
                          borderRadius: BorderRadius.circular(14),
                          border: Border.all(
                            color: selected
                                ? chipColor
                                : Colors.white.withValues(alpha: 0.14),
                            width: selected ? 1.4 : 1.0,
                          ),
                        ),
                        child: Text(
                          source.shortLabel,
                          style: TextStyle(
                            color: available
                                ? Colors.white
                                : Colors.white.withValues(alpha: 0.35),
                            fontWeight: selected
                                ? FontWeight.w700
                                : FontWeight.w500,
                            fontSize: 12.5,
                          ),
                        ),
                      ),
                    );
                  }).toList(),
                ),
                const SizedBox(height: 8),
                Text(
                  controller.activeSource.description,
                  style: TextStyle(
                    color: Colors.white.withValues(alpha: 0.72),
                    fontSize: 11.5,
                  ),
                ),
              ],
            ),
          ),
          const SizedBox(height: 12),
          // Chart Card
          GlassCard(
            borderRadius: 26,
            padding: const EdgeInsets.all(16),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                // Metric toggle
                Row(
                  children: ComparisonMetric.values.map((m) {
                    final active = _metric == m;
                    return Expanded(
                      child: Padding(
                        padding: EdgeInsets.only(
                          left: m == ComparisonMetric.wind ? 0 : 6,
                        ),
                        child: InkWell(
                          borderRadius: BorderRadius.circular(13),
                          onTap: () => setState(() => _metric = m),
                          child: AnimatedContainer(
                            duration: const Duration(milliseconds: 200),
                            padding: const EdgeInsets.symmetric(vertical: 8),
                            decoration: BoxDecoration(
                              color: active
                                  ? Colors.white.withValues(alpha: 0.20)
                                  : Colors.white.withValues(alpha: 0.05),
                              borderRadius: BorderRadius.circular(13),
                              border: Border.all(
                                color: active
                                    ? Colors.white.withValues(alpha: 0.45)
                                    : Colors.white.withValues(alpha: 0.10),
                              ),
                            ),
                            child: Row(
                              mainAxisAlignment: MainAxisAlignment.center,
                              children: [
                                Icon(m.icon, size: 15, color: Colors.white),
                                const SizedBox(width: 5),
                                Text(
                                  m.label,
                                  style: TextStyle(
                                    color: Colors.white,
                                    fontSize: 12,
                                    fontWeight: active
                                        ? FontWeight.w700
                                        : FontWeight.w500,
                                  ),
                                ),
                              ],
                            ),
                          ),
                        ),
                      ),
                    );
                  }).toList(),
                ),
                const SizedBox(height: 12),
                // Horizon selector + legend
                Row(
                  children: [
                    _HorizonButton(
                      label: '24 س',
                      selected: _horizonHours == 24,
                      onTap: () => setState(() => _horizonHours = 24),
                    ),
                    const SizedBox(width: 6),
                    _HorizonButton(
                      label: '48 س',
                      selected: _horizonHours == 48,
                      onTap: () => setState(() => _horizonHours = 48),
                    ),
                    const SizedBox(width: 6),
                    _HorizonButton(
                      label: '5 أيام',
                      selected: _horizonHours == 120,
                      onTap: () => setState(() => _horizonHours = 120),
                    ),
                    const Spacer(),
                    Text(
                      _unitHint(settings),
                      style: TextStyle(
                        color: Colors.white.withValues(alpha: 0.65),
                        fontSize: 11,
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 16),
                Directionality(
                  textDirection: TextDirection.ltr,
                  child: SizedBox(
                    height: 235,
                    child: _buildComparisonChart(
                      bundle: bundle,
                      settings: settings,
                      referenceNow: view.localNow,
                    ),
                  ),
                ),
                const SizedBox(height: 12),
                Wrap(
                  spacing: 14,
                  runSpacing: 6,
                  children: WeatherModelId.values.map((modelId) {
                    final available = bundle.models.containsKey(modelId);
                    return Row(
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        Container(
                          width: 10,
                          height: 10,
                          decoration: BoxDecoration(
                            color: available
                                ? modelId.color
                                : modelId.color.withValues(alpha: 0.25),
                            shape: BoxShape.circle,
                          ),
                        ),
                        const SizedBox(width: 5),
                        Text(
                          available
                              ? modelId.shortLabel
                              : '${modelId.shortLabel} (غير متاح)',
                          style: TextStyle(
                            color: Colors.white.withValues(
                              alpha: available ? 0.90 : 0.45,
                            ),
                            fontSize: 11.5,
                            fontWeight: FontWeight.w600,
                          ),
                        ),
                      ],
                    );
                  }).toList(),
                ),
              ],
            ),
          ),
          const SizedBox(height: 12),
          // Consensus breakdown card
          GlassCard(
            borderRadius: 24,
            padding: const EdgeInsets.all(16),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  children: [
                    const Icon(
                      Icons.verified_rounded,
                      color: Color(0xFF7DD3FC),
                      size: 20,
                    ),
                    const SizedBox(width: 8),
                    const Expanded(
                      child: Text(
                        'مؤشر اتفاق النماذج الثلاثة',
                        style: TextStyle(
                          color: Colors.white,
                          fontWeight: FontWeight.w700,
                          fontSize: 14,
                        ),
                      ),
                    ),
                    Container(
                      padding: const EdgeInsets.symmetric(
                        horizontal: 10,
                        vertical: 4,
                      ),
                      decoration: BoxDecoration(
                        color: const Color(0xFF7DD3FC).withValues(alpha: 0.18),
                        borderRadius: BorderRadius.circular(999),
                      ),
                      child: Text(
                        '${consensus.overallPercent}% · ${consensus.label}',
                        style: const TextStyle(
                          color: Color(0xFF7DD3FC),
                          fontSize: 11.5,
                          fontWeight: FontWeight.w700,
                        ),
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 14),
                _ConsensusBar(
                  label: 'الحرارة',
                  percent: consensus.temperaturePercent,
                  detail: consensus.temperatureSpreadC != null
                      ? 'فرق ${WeatherFormatters.formatTempDelta(consensus.temperatureSpreadC!, settings.temperatureUnit).replaceAll('+', '')}'
                      : 'متطابق',
                  color: const Color(0xFF38BDF8),
                ),
                const SizedBox(height: 10),
                _ConsensusBar(
                  label: 'الأمطار (24 س)',
                  percent: consensus.rainPercent,
                  detail: consensus.rainSpreadMm != null
                      ? 'فرق ${consensus.rainSpreadMm!.toStringAsFixed(1)} مم'
                      : 'متطابق',
                  color: const Color(0xFF34D399),
                ),
                const SizedBox(height: 10),
                _ConsensusBar(
                  label: 'الرياح',
                  percent: consensus.windPercent,
                  detail: consensus.windSpreadKmh != null
                      ? 'فرق ${WeatherFormatters.formatWind(consensus.windSpreadKmh, settings.windUnit)}'
                      : 'متطابق',
                  color: const Color(0xFFFBBF24),
                ),
              ],
            ),
          ),
          const SizedBox(height: 12),
          // Individual model snapshot cards
          for (final modelId in WeatherModelId.values) ...[
            _ModelSnapshotCard(
              modelId: modelId,
              forecast: bundle.models[modelId],
              settings: settings,
              isSelected: controller.activeSource.modelId == modelId,
              onSelect: bundle.models.containsKey(modelId)
                  ? () => controller.setActiveSource(switch (modelId) {
                      WeatherModelId.ecmwf => ForecastSource.ecmwf,
                      WeatherModelId.icon => ForecastSource.icon,
                      WeatherModelId.gfs => ForecastSource.gfs,
                    })
                  : null,
            ),
            const SizedBox(height: 10),
          ],
        ],
      ),
    );
  }

  String _unitHint(AppSettings settings) {
    return switch (_metric) {
      ComparisonMetric.temperature => settings.temperatureUnit.symbol,
      ComparisonMetric.rain => 'مم/س',
      ComparisonMetric.wind => settings.windUnit.symbol,
    };
  }

  Widget _buildComparisonChart({
    required WeatherSnapshotBundle bundle,
    required AppSettings settings,
    required DateTime referenceNow,
  }) {
    final startCutoff = referenceNow.subtract(const Duration(minutes: 45));
    final step = _horizonHours >= 120 ? 3 : 1;

    final lineBars = <LineChartBarData>[];
    final chartModelOrder = <WeatherModelId>[];
    final timeLabels = <int, DateTime>{};
    double minY = double.infinity;
    double maxY = double.negativeInfinity;
    var maxX = 0.0;

    for (final modelId in WeatherModelId.values) {
      final forecast = bundle.models[modelId];
      if (forecast == null) continue;

      final upcoming = forecast.hourly
          .where((p) => !p.time.isBefore(startCutoff))
          .take(_horizonHours)
          .toList();

      final spots = <FlSpot>[];
      for (var i = 0; i < upcoming.length; i += step) {
        final pt = upcoming[i];
        final raw = switch (_metric) {
          ComparisonMetric.temperature => pt.temperature2m != null
              ? settings.temperatureUnit.convert(pt.temperature2m!)
              : null,
          ComparisonMetric.rain => pt.precipitation,
          ComparisonMetric.wind => pt.windSpeed10m != null
              ? settings.windUnit.convertFromKmh(pt.windSpeed10m!)
              : null,
        };
        if (raw == null || !raw.isFinite) continue;
        final x = i.toDouble();
        spots.add(FlSpot(x, double.parse(raw.toStringAsFixed(1))));
        timeLabels[i] = pt.time;
        minY = math.min(minY, raw);
        maxY = math.max(maxY, raw);
        maxX = math.max(maxX, x);
      }

      if (spots.isEmpty) continue;

      chartModelOrder.add(modelId);
      lineBars.add(
        LineChartBarData(
          spots: spots,
          isCurved: true,
          curveSmoothness: 0.28,
          preventCurveOverShooting: true,
          color: modelId.color,
          barWidth: 2.6,
          isStrokeCapRound: true,
          dotData: const FlDotData(show: false),
          belowBarData: _metric == ComparisonMetric.rain
              ? BarAreaData(
                  show: true,
                  color: modelId.color.withValues(alpha: 0.12),
                )
              : BarAreaData(show: false),
        ),
      );
    }

    if (lineBars.isEmpty || !minY.isFinite || !maxY.isFinite) {
      return Center(
        child: Text(
          'لا توجد بيانات مقارنة كافية لهذا المؤشر حالياً',
          style: TextStyle(color: Colors.white.withValues(alpha: 0.72)),
        ),
      );
    }

    final span = (maxY - minY).abs();
    final pad = _metric == ComparisonMetric.rain
        ? math.max(1.0, span * 0.2)
        : math.max(1.5, span * 0.18);
    final chartMinY = _metric == ComparisonMetric.rain
        ? 0.0
        : (minY - pad).floorToDouble();
    final chartMaxY = (maxY + pad).ceilToDouble();
    final yInterval = math.max(1.0, ((chartMaxY - chartMinY) / 4).ceilToDouble());
    final xInterval = math.max(1.0, (_horizonHours / 4).roundToDouble());

    return LineChart(
      LineChartData(
        minX: 0,
        maxX: math.max(1, maxX),
        minY: chartMinY,
        maxY: math.max(chartMinY + 2, chartMaxY),
        gridData: FlGridData(
          show: true,
          drawVerticalLine: false,
          horizontalInterval: yInterval,
          getDrawingHorizontalLine: (_) => FlLine(
            color: Colors.white.withValues(alpha: 0.10),
            strokeWidth: 1,
          ),
        ),
        borderData: FlBorderData(show: false),
        titlesData: FlTitlesData(
          topTitles: const AxisTitles(
            sideTitles: SideTitles(showTitles: false),
          ),
          rightTitles: const AxisTitles(
            sideTitles: SideTitles(showTitles: false),
          ),
          leftTitles: AxisTitles(
            sideTitles: SideTitles(
              showTitles: true,
              reservedSize: 34,
              interval: yInterval,
              getTitlesWidget: (value, meta) => Text(
                value.round().toString(),
                style: TextStyle(
                  color: Colors.white.withValues(alpha: 0.65),
                  fontSize: 10.5,
                ),
              ),
            ),
          ),
          bottomTitles: AxisTitles(
            sideTitles: SideTitles(
              showTitles: true,
              reservedSize: 28,
              interval: xInterval,
              getTitlesWidget: (value, meta) {
                final idx = value.round();
                final dt = timeLabels[idx];
                if (dt == null) return const SizedBox.shrink();
                final label = _horizonHours >= 120
                    ? '${dt.day}/${dt.month}'
                    : WeatherFormatters.formatHourShort(dt);
                return Padding(
                  padding: const EdgeInsets.only(top: 6),
                  child: Text(
                    label,
                    style: TextStyle(
                      color: Colors.white.withValues(alpha: 0.70),
                      fontSize: 10,
                    ),
                  ),
                );
              },
            ),
          ),
        ),
        lineTouchData: LineTouchData(
          touchTooltipData: LineTouchTooltipData(
            getTooltipColor: (_) => const Color(0xE60F172A),
            tooltipBorderRadius: BorderRadius.circular(12),
            fitInsideHorizontally: true,
            fitInsideVertically: true,
            getTooltipItems: (touchedSpots) {
              return touchedSpots.map((spot) {
                final barIndex = spot.barIndex;
                final modelId = barIndex >= 0 && barIndex < chartModelOrder.length
                    ? chartModelOrder[barIndex]
                    : WeatherModelId.ecmwf;
                final unit = _unitHint(settings);
                return LineTooltipItem(
                  '${modelId.shortLabel}: ${spot.y.toStringAsFixed(1)} $unit',
                  TextStyle(
                    color: modelId.color,
                    fontWeight: FontWeight.w700,
                    fontSize: 11.5,
                  ),
                );
              }).toList();
            },
          ),
        ),
        lineBarsData: lineBars,
      ),
    );
  }
}

class _HorizonButton extends StatelessWidget {
  const _HorizonButton({
    required this.label,
    required this.selected,
    required this.onTap,
  });

  final String label;
  final bool selected;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    return InkWell(
      borderRadius: BorderRadius.circular(10),
      onTap: onTap,
      child: Container(
        padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 5),
        decoration: BoxDecoration(
          color: selected
              ? const Color(0xFF38BDF8).withValues(alpha: 0.25)
              : Colors.white.withValues(alpha: 0.06),
          borderRadius: BorderRadius.circular(10),
          border: Border.all(
            color: selected
                ? const Color(0xFF7DD3FC).withValues(alpha: 0.65)
                : Colors.white.withValues(alpha: 0.10),
          ),
        ),
        child: Text(
          label,
          style: TextStyle(
            color: Colors.white.withValues(alpha: selected ? 1.0 : 0.72),
            fontSize: 11,
            fontWeight: selected ? FontWeight.w700 : FontWeight.w500,
          ),
        ),
      ),
    );
  }
}

class _ConsensusBar extends StatelessWidget {
  const _ConsensusBar({
    required this.label,
    required this.percent,
    required this.detail,
    required this.color,
  });

  final String label;
  final int percent;
  final String detail;
  final Color color;

  @override
  Widget build(BuildContext context) {
    return Column(
      children: [
        Row(
          children: [
            Text(
              label,
              style: const TextStyle(
                color: Colors.white,
                fontSize: 12,
                fontWeight: FontWeight.w600,
              ),
            ),
            const Spacer(),
            Text(
              '$detail  ·  $percent%',
              style: TextStyle(
                color: Colors.white.withValues(alpha: 0.80),
                fontSize: 11.5,
              ),
            ),
          ],
        ),
        const SizedBox(height: 5),
        ClipRRect(
          borderRadius: BorderRadius.circular(999),
          child: LinearProgressIndicator(
            value: (percent / 100.0).clamp(0.0, 1.0),
            minHeight: 6,
            backgroundColor: Colors.white.withValues(alpha: 0.12),
            valueColor: AlwaysStoppedAnimation<Color>(color),
          ),
        ),
      ],
    );
  }
}

class _ModelSnapshotCard extends StatelessWidget {
  const _ModelSnapshotCard({
    required this.modelId,
    required this.forecast,
    required this.settings,
    required this.isSelected,
    this.onSelect,
  });

  final WeatherModelId modelId;
  final ModelForecast? forecast;
  final AppSettings settings;
  final bool isSelected;
  final VoidCallback? onSelect;

  @override
  Widget build(BuildContext context) {
    final current = forecast?.current;
    final wmo = describeWmoCode(current?.weatherCode);

    return GlassCard(
      onTap: onSelect,
      borderRadius: 22,
      padding: const EdgeInsets.all(14),
      borderColor: isSelected
          ? modelId.color.withValues(alpha: 0.70)
          : Colors.white.withValues(alpha: 0.16),
      tintColor: isSelected
          ? modelId.color.withValues(alpha: 0.12)
          : Colors.white.withValues(alpha: 0.09),
      child: Row(
        children: [
          Container(
            width: 4,
            height: 46,
            decoration: BoxDecoration(
              color: forecast != null
                  ? modelId.color
                  : Colors.white.withValues(alpha: 0.2),
              borderRadius: BorderRadius.circular(999),
            ),
          ),
          const SizedBox(width: 12),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  children: [
                    Text(
                      modelId.arabicName,
                      style: const TextStyle(
                        color: Colors.white,
                        fontWeight: FontWeight.w700,
                        fontSize: 13.5,
                      ),
                    ),
                    if (isSelected) ...[
                      const SizedBox(width: 6),
                      Container(
                        padding: const EdgeInsets.symmetric(
                          horizontal: 7,
                          vertical: 2,
                        ),
                        decoration: BoxDecoration(
                          color: modelId.color.withValues(alpha: 0.25),
                          borderRadius: BorderRadius.circular(999),
                        ),
                        child: const Text(
                          'معتمد',
                          style: TextStyle(
                            color: Colors.white,
                            fontSize: 9.5,
                            fontWeight: FontWeight.w700,
                          ),
                        ),
                      ),
                    ],
                  ],
                ),
                const SizedBox(height: 2),
                Text(
                  forecast == null
                      ? 'تعذّر جلب بيانات هذا النموذج حالياً'
                      : '${wmo.label} · تغطية ${forecast!.daily.length} أيام · وزن ${(modelId.defaultWeight * 100).round()}%',
                  style: TextStyle(
                    color: Colors.white.withValues(alpha: 0.72),
                    fontSize: 11,
                  ),
                ),
              ],
            ),
          ),
          if (current != null) ...[
            const SizedBox(width: 8),
            Column(
              crossAxisAlignment: CrossAxisAlignment.end,
              children: [
                Text(
                  WeatherFormatters.formatTemp(
                    current.temperature2m,
                    settings.temperatureUnit,
                    decimals: 1,
                  ),
                  style: const TextStyle(
                    color: Colors.white,
                    fontSize: 18,
                    fontWeight: FontWeight.w700,
                  ),
                ),
                Text(
                  'رياح ${WeatherFormatters.formatWind(current.windSpeed10m, settings.windUnit)} · مطر ${WeatherFormatters.formatMm(forecast!.daily.isNotEmpty ? forecast!.daily.first.precipitationSum : current.precipitation)}',
                  style: TextStyle(
                    color: Colors.white.withValues(alpha: 0.70),
                    fontSize: 10.2,
                  ),
                ),
              ],
            ),
          ],
        ],
      ),
    );
  }
}
