import 'package:material_ui/material_ui.dart';

import '../models/wmo_weather.dart';
import '../services/weather_controller.dart';
import '../widgets/dynamic_background.dart';
import '../widgets/glass_card.dart';
import '../widgets/shimmer_dashboard.dart';
import 'forecast_tab.dart';
import 'models_comparison_tab.dart';
import 'overview_tab.dart';
import 'settings_tab.dart';

class HomeShell extends StatefulWidget {
  const HomeShell({super.key, required this.controller});

  final WeatherController controller;

  @override
  State<HomeShell> createState() => _HomeShellState();
}

class _HomeShellState extends State<HomeShell> {
  int _selectedIndex = 0;

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: widget.controller,
      builder: (context, _) {
        final controller = widget.controller;
        final scene = _resolveCurrentScene(controller);

        return Scaffold(
          backgroundColor: const Color(0xFF0A1424),
          body: DynamicBackground(
            scene: scene,
            child: SafeArea(
              bottom: false,
              child: Stack(
                children: [
                  _buildBody(controller, scene),
                  Positioned(
                    left: 16,
                    right: 16,
                    bottom: 16,
                    child: SafeArea(
                      top: false,
                      child: _FloatingNavBar(
                        selectedIndex: _selectedIndex,
                        onSelect: (idx) => setState(() => _selectedIndex = idx),
                      ),
                    ),
                  ),
                ],
              ),
            ),
          ),
        );
      },
    );
  }

  WeatherScene _resolveCurrentScene(WeatherController controller) {
    final view = controller.view;
    if (view == null) return WeatherScene.clearNight;
    final today = view.daily.isNotEmpty ? view.daily.first : null;
    return resolveWeatherScene(
      weatherCode: view.current.weatherCode,
      localTime: view.localNow,
      sunrise: today?.sunrise,
      sunset: today?.sunset,
      fogAlertActive: view.fogRisk.isAlert,
      cloudCover: view.current.cloudCover?.round(),
    );
  }

  Widget _buildBody(WeatherController controller, WeatherScene scene) {
    if (controller.isLoading && !controller.hasData) {
      return const ShimmerDashboard();
    }

    if (!controller.hasData) {
      if (_selectedIndex == 3) {
        return SettingsTab(controller: controller);
      }
      return Center(
        child: Padding(
          padding: const EdgeInsets.all(24),
          child: GlassCard(
            borderRadius: 28,
            padding: const EdgeInsets.all(24),
            child: Column(
              mainAxisSize: MainAxisSize.min,
              children: [
                const Icon(
                  Icons.cloud_off_rounded,
                  color: Colors.white70,
                  size: 48,
                ),
                const SizedBox(height: 14),
                const Text(
                  'تعذّر تحميل بيانات طقس شحات',
                  style: TextStyle(
                    color: Colors.white,
                    fontSize: 17,
                    fontWeight: FontWeight.w700,
                  ),
                  textAlign: TextAlign.center,
                ),
                const SizedBox(height: 8),
                Text(
                  controller.errorMessage ??
                      'تأكد من اتصالك بالإنترنت ثم حاول مرة أخرى.',
                  style: TextStyle(
                    color: Colors.white.withValues(alpha: 0.78),
                    fontSize: 13,
                  ),
                  textAlign: TextAlign.center,
                ),
                const SizedBox(height: 18),
                FilledButton.icon(
                  style: FilledButton.styleFrom(
                    backgroundColor: const Color(0xFF38BDF8),
                    foregroundColor: const Color(0xFF082F49),
                    padding: const EdgeInsets.symmetric(
                      horizontal: 22,
                      vertical: 12,
                    ),
                    shape: RoundedRectangleBorder(
                      borderRadius: BorderRadius.circular(14),
                    ),
                  ),
                  onPressed: () => controller.refresh(),
                  icon: const Icon(Icons.refresh_rounded),
                  label: const Text(
                    'إعادة المحاولة',
                    style: TextStyle(fontWeight: FontWeight.w700),
                  ),
                ),
              ],
            ),
          ),
        ),
      );
    }

    return IndexedStack(
      index: _selectedIndex,
      children: [
        OverviewTab(
          controller: controller,
          scene: scene,
          onOpenModels: () => setState(() => _selectedIndex = 1),
        ),
        ModelsComparisonTab(controller: controller),
        ForecastTab(controller: controller),
        SettingsTab(controller: controller),
      ],
    );
  }
}

class _FloatingNavBar extends StatelessWidget {
  const _FloatingNavBar({
    required this.selectedIndex,
    required this.onSelect,
  });

  final int selectedIndex;
  final ValueChanged<int> onSelect;

  static const List<(String, IconData)> _items = [
    ('الرئيسية', Icons.home_rounded),
    ('النماذج', Icons.stacked_line_chart_rounded),
    ('التوقعات', Icons.calendar_month_rounded),
    ('الإعدادات', Icons.tune_rounded),
  ];

  @override
  Widget build(BuildContext context) {
    return GlassCard(
      borderRadius: 28,
      blurSigma: 20,
      padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 6),
      tintColor: const Color(0xFF0B1324).withValues(alpha: 0.62),
      borderColor: Colors.white.withValues(alpha: 0.22),
      child: Row(
        children: List.generate(_items.length, (i) {
          final (label, icon) = _items[i];
          final selected = selectedIndex == i;
          return Expanded(
            child: InkWell(
              borderRadius: BorderRadius.circular(22),
              onTap: () => onSelect(i),
              child: AnimatedContainer(
                duration: const Duration(milliseconds: 220),
                padding: const EdgeInsets.symmetric(vertical: 8),
                decoration: BoxDecoration(
                  color: selected
                      ? Colors.white.withValues(alpha: 0.16)
                      : Colors.transparent,
                  borderRadius: BorderRadius.circular(22),
                ),
                child: Column(
                  mainAxisSize: MainAxisSize.min,
                  children: [
                    Icon(
                      icon,
                      size: 21,
                      color: selected
                          ? const Color(0xFF7DD3FC)
                          : Colors.white.withValues(alpha: 0.66),
                    ),
                    const SizedBox(height: 2),
                    Text(
                      label,
                      style: TextStyle(
                        color: selected
                            ? Colors.white
                            : Colors.white.withValues(alpha: 0.64),
                        fontSize: 10.5,
                        fontWeight: selected
                            ? FontWeight.w700
                            : FontWeight.w500,
                      ),
                    ),
                  ],
                ),
              ),
            ),
          );
        }),
      ),
    );
  }
}
