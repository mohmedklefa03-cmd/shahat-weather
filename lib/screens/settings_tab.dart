import 'package:material_ui/material_ui.dart';

import '../models/app_settings.dart';
import '../models/weather_model_type.dart';
import '../services/weather_controller.dart';
import '../services/weather_service.dart';
import '../theme/weather_theme.dart';
import '../widgets/glass_card.dart';

class SettingsTab extends StatelessWidget {
  const SettingsTab({super.key, required this.controller});

  final WeatherController controller;

  @override
  Widget build(BuildContext context) {
    final settings = controller.settings;
    final bundle = controller.bundle;

    return ListView(
      physics: const BouncingScrollPhysics(),
      padding: const EdgeInsets.fromLTRB(16, 12, 16, 118),
      children: [
        const Text(
          'الإعدادات',
          style: TextStyle(
            color: Colors.white,
            fontSize: 22,
            fontWeight: FontWeight.w700,
          ),
        ),
        const SizedBox(height: 2),
        Text(
          'تخصيص الوحدات والنموذج الافتراضي وعتبات التنبيه الذكية لشحات',
          style: TextStyle(
            color: Colors.white.withValues(alpha: 0.78),
            fontSize: 12,
          ),
        ),
        const SizedBox(height: 14),
        // Units
        GlassCard(
          borderRadius: 24,
          padding: const EdgeInsets.all(16),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              const _SectionTitle(
                icon: Icons.straighten_rounded,
                title: 'وحدات القياس',
              ),
              const SizedBox(height: 12),
              Text(
                'وحدة الحرارة',
                style: TextStyle(
                  color: Colors.white.withValues(alpha: 0.80),
                  fontSize: 12,
                  fontWeight: FontWeight.w600,
                ),
              ),
              const SizedBox(height: 8),
              Row(
                children: TemperatureUnit.values.map((unit) {
                  final active = settings.temperatureUnit == unit;
                  return Expanded(
                    child: Padding(
                      padding: EdgeInsets.only(
                        left: unit == TemperatureUnit.celsius ? 8 : 0,
                      ),
                      child: _OptionPill(
                        label: unit.label,
                        selected: active,
                        onTap: () => controller.updateSettings(
                          settings.copyWith(temperatureUnit: unit),
                        ),
                      ),
                    ),
                  );
                }).toList(),
              ),
              const SizedBox(height: 14),
              Text(
                'وحدة سرعة الرياح',
                style: TextStyle(
                  color: Colors.white.withValues(alpha: 0.80),
                  fontSize: 12,
                  fontWeight: FontWeight.w600,
                ),
              ),
              const SizedBox(height: 8),
              Wrap(
                spacing: 8,
                runSpacing: 8,
                children: WindUnit.values.map((unit) {
                  final active = settings.windUnit == unit;
                  return _OptionPill(
                    label: unit.label,
                    selected: active,
                    onTap: () => controller.updateSettings(
                      settings.copyWith(windUnit: unit),
                    ),
                  );
                }).toList(),
              ),
            ],
          ),
        ),
        const SizedBox(height: 12),
        // Default model
        GlassCard(
          borderRadius: 24,
          padding: const EdgeInsets.all(16),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              const _SectionTitle(
                icon: Icons.layers_rounded,
                title: 'النموذج الافتراضي عند التشغيل',
              ),
              const SizedBox(height: 10),
              for (final source in ForecastSource.values) ...[
                _ModelRadioRow(
                  title: source.label,
                  subtitle: source.description,
                  selected: settings.defaultSource == source,
                  onTap: () => controller.updateSettings(
                    settings.copyWith(defaultSource: source),
                  ),
                ),
                if (source != ForecastSource.gfs)
                  Divider(
                    height: 1,
                    color: Colors.white.withValues(alpha: 0.10),
                  ),
              ],
            ],
          ),
        ),
        const SizedBox(height: 12),
        // Coast comparison toggle
        GlassCard(
          borderRadius: 24,
          padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 10),
          child: SwitchListTile(
            contentPadding: EdgeInsets.zero,
            value: settings.showCoastComparison,
            activeThumbColor: const Color(0xFF7DD3FC),
            activeTrackColor: const Color(0xFF38BDF8).withValues(alpha: 0.35),
            onChanged: (val) => controller.updateSettings(
              settings.copyWith(showCoastComparison: val),
            ),
            title: const Text(
              'مقارنة ساحل سوسة',
              style: TextStyle(
                color: Colors.white,
                fontWeight: FontWeight.w700,
                fontSize: 13.5,
              ),
            ),
            subtitle: Text(
              'إظهار بطاقة فرق الحرارة بين هضبة شحات (565م) وسوسة الساحلية',
              style: TextStyle(
                color: Colors.white.withValues(alpha: 0.70),
                fontSize: 11.5,
              ),
            ),
          ),
        ),
        const SizedBox(height: 12),
        // Alert thresholds
        GlassCard(
          borderRadius: 24,
          padding: const EdgeInsets.all(16),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              const _SectionTitle(
                icon: Icons.notifications_active_outlined,
                title: 'عتبات التنبيه الذكية',
              ),
              const SizedBox(height: 12),
              _ThresholdSlider(
                label: 'فرق الحرارة ونقطة الندى للضباب',
                valueLabel:
                    '≤ ${settings.fogDewSpreadThreshold.toStringAsFixed(1)} °م',
                value: settings.fogDewSpreadThreshold,
                min: 0.5,
                max: 5.0,
                divisions: 9,
                onChanged: (v) => controller.updateSettings(
                  settings.copyWith(fogDewSpreadThreshold: v),
                ),
              ),
              _ThresholdSlider(
                label: 'مدى الرؤية لتنبيه الضباب',
                valueLabel:
                    '< ${settings.fogVisibilityThresholdM.round()} متر',
                value: settings.fogVisibilityThresholdM,
                min: 400,
                max: 3000,
                divisions: 13,
                onChanged: (v) => controller.updateSettings(
                  settings.copyWith(fogVisibilityThresholdM: v),
                ),
              ),
              _ThresholdSlider(
                label: 'تنبيه هبّات الرياح',
                valueLabel: '≥ ${settings.windGustThresholdKmh.round()} كم/س',
                value: settings.windGustThresholdKmh,
                min: 25,
                max: 80,
                divisions: 11,
                onChanged: (v) => controller.updateSettings(
                  settings.copyWith(windGustThresholdKmh: v),
                ),
              ),
              _ThresholdSlider(
                label: 'تنبيه الأمطار الغزيرة (24 س)',
                valueLabel:
                    '≥ ${settings.heavyRainDailyThresholdMm.round()} مم',
                value: settings.heavyRainDailyThresholdMm,
                min: 5,
                max: 50,
                divisions: 9,
                onChanged: (v) => controller.updateSettings(
                  settings.copyWith(heavyRainDailyThresholdMm: v),
                ),
              ),
            ],
          ),
        ),
        const SizedBox(height: 12),
        // Station & cache info
        GlassCard(
          borderRadius: 24,
          padding: const EdgeInsets.all(16),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              const _SectionTitle(
                icon: Icons.storage_rounded,
                title: 'حالة المحطة والذاكرة المحلية',
              ),
              const SizedBox(height: 10),
              Text(
                'هضبة شحات: ${WeatherService.shahatLat}, ${WeatherService.shahatLon} · ارتفاع ${WeatherService.shahatElevation}م\n'
                'ساحل سوسة: ${WeatherService.susahLat}, ${WeatherService.susahLon}\n'
                'المنطقة الزمنية: ${WeatherService.timezone}\n'
                'آخر تحديث محفوظ: ${bundle != null ? WeatherFormatters.formatLastUpdated(bundle.updatedAt) : 'لا يوجد'}',
                style: TextStyle(
                  color: Colors.white.withValues(alpha: 0.78),
                  fontSize: 11.8,
                  height: 1.55,
                ),
              ),
              const SizedBox(height: 12),
              Row(
                children: [
                  Expanded(
                    child: OutlinedButton.icon(
                      style: OutlinedButton.styleFrom(
                        foregroundColor: Colors.white,
                        side: BorderSide(
                          color: Colors.white.withValues(alpha: 0.28),
                        ),
                        padding: const EdgeInsets.symmetric(vertical: 11),
                        shape: RoundedRectangleBorder(
                          borderRadius: BorderRadius.circular(14),
                        ),
                      ),
                      onPressed: controller.isRefreshing
                          ? null
                          : () => controller.refresh(),
                      icon: const Icon(Icons.refresh_rounded, size: 18),
                      label: const Text('تحديث الآن'),
                    ),
                  ),
                  const SizedBox(width: 10),
                  Expanded(
                    child: OutlinedButton.icon(
                      style: OutlinedButton.styleFrom(
                        foregroundColor: const Color(0xFFFCA5A5),
                        side: BorderSide(
                          color: const Color(0xFFFCA5A5).withValues(alpha: 0.4),
                        ),
                        padding: const EdgeInsets.symmetric(vertical: 11),
                        shape: RoundedRectangleBorder(
                          borderRadius: BorderRadius.circular(14),
                        ),
                      ),
                      onPressed: () => controller.clearCache(),
                      icon: const Icon(Icons.delete_outline_rounded, size: 18),
                      label: const Text('مسح الكاش'),
                    ),
                  ),
                ],
              ),
            ],
          ),
        ),
        const SizedBox(height: 12),
        Center(
          child: Text(
            'طقس شحات · مدعوم ببيانات Open-Meteo المجانية',
            style: TextStyle(
              color: Colors.white.withValues(alpha: 0.55),
              fontSize: 11,
            ),
          ),
        ),
      ],
    );
  }
}

class _SectionTitle extends StatelessWidget {
  const _SectionTitle({required this.icon, required this.title});

  final IconData icon;
  final String title;

  @override
  Widget build(BuildContext context) {
    return Row(
      children: [
        Icon(icon, size: 18, color: const Color(0xFF7DD3FC)),
        const SizedBox(width: 8),
        Text(
          title,
          style: const TextStyle(
            color: Colors.white,
            fontSize: 14,
            fontWeight: FontWeight.w700,
          ),
        ),
      ],
    );
  }
}

class _OptionPill extends StatelessWidget {
  const _OptionPill({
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
      borderRadius: BorderRadius.circular(13),
      onTap: onTap,
      child: AnimatedContainer(
        duration: const Duration(milliseconds: 200),
        padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 9),
        decoration: BoxDecoration(
          color: selected
              ? const Color(0xFF38BDF8).withValues(alpha: 0.28)
              : Colors.white.withValues(alpha: 0.06),
          borderRadius: BorderRadius.circular(13),
          border: Border.all(
            color: selected
                ? const Color(0xFF7DD3FC)
                : Colors.white.withValues(alpha: 0.14),
          ),
        ),
        child: Text(
          label,
          textAlign: TextAlign.center,
          style: TextStyle(
            color: Colors.white,
            fontSize: 12,
            fontWeight: selected ? FontWeight.w700 : FontWeight.w500,
          ),
        ),
      ),
    );
  }
}

class _ModelRadioRow extends StatelessWidget {
  const _ModelRadioRow({
    required this.title,
    required this.subtitle,
    required this.selected,
    required this.onTap,
  });

  final String title;
  final String subtitle;
  final bool selected;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    return InkWell(
      onTap: onTap,
      child: Padding(
        padding: const EdgeInsets.symmetric(vertical: 10),
        child: Row(
          children: [
            Icon(
              selected
                  ? Icons.radio_button_checked_rounded
                  : Icons.radio_button_off_rounded,
              color: selected ? const Color(0xFF7DD3FC) : Colors.white54,
              size: 20,
            ),
            const SizedBox(width: 10),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    title,
                    style: const TextStyle(
                      color: Colors.white,
                      fontWeight: FontWeight.w600,
                      fontSize: 13,
                    ),
                  ),
                  Text(
                    subtitle,
                    style: TextStyle(
                      color: Colors.white.withValues(alpha: 0.65),
                      fontSize: 11,
                    ),
                  ),
                ],
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _ThresholdSlider extends StatelessWidget {
  const _ThresholdSlider({
    required this.label,
    required this.valueLabel,
    required this.value,
    required this.min,
    required this.max,
    required this.divisions,
    required this.onChanged,
  });

  final String label;
  final String valueLabel;
  final double value;
  final double min;
  final double max;
  final int divisions;
  final ValueChanged<double> onChanged;

  @override
  Widget build(BuildContext context) {
    final clamped = value.clamp(min, max);
    return Column(
      children: [
        Row(
          children: [
            Expanded(
              child: Text(
                label,
                style: TextStyle(
                  color: Colors.white.withValues(alpha: 0.85),
                  fontSize: 12,
                ),
              ),
            ),
            Text(
              valueLabel,
              style: const TextStyle(
                color: Color(0xFF7DD3FC),
                fontSize: 12,
                fontWeight: FontWeight.w700,
              ),
            ),
          ],
        ),
        SliderTheme(
          data: SliderTheme.of(context).copyWith(
            activeTrackColor: const Color(0xFF38BDF8),
            inactiveTrackColor: Colors.white.withValues(alpha: 0.16),
            thumbColor: Colors.white,
            overlayColor: const Color(0x3338BDF8),
            trackHeight: 4,
          ),
          child: Slider(
            value: clamped,
            min: min,
            max: max,
            divisions: divisions,
            onChanged: onChanged,
          ),
        ),
      ],
    );
  }
}
