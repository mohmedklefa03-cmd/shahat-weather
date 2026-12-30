import 'package:material_ui/material_ui.dart';

import '../models/wmo_weather.dart';
import '../theme/weather_theme.dart';

class DynamicBackground extends StatelessWidget {
  const DynamicBackground({
    super.key,
    required this.scene,
    required this.child,
  });

  final WeatherScene scene;
  final Widget child;

  @override
  Widget build(BuildContext context) {
    final palette = paletteForScene(scene);

    return AnimatedContainer(
      duration: const Duration(milliseconds: 900),
      curve: Curves.easeInOutCubic,
      decoration: BoxDecoration(
        gradient: LinearGradient(
          begin: Alignment.topRight,
          end: Alignment.bottomLeft,
          colors: palette.gradient,
        ),
      ),
      child: Stack(
        fit: StackFit.expand,
        children: [
          Positioned(
            top: -110,
            left: -80,
            child: IgnorePointer(
              child: AnimatedContainer(
                duration: const Duration(milliseconds: 900),
                width: 320,
                height: 320,
                decoration: BoxDecoration(
                  shape: BoxShape.circle,
                  gradient: RadialGradient(
                    colors: [
                      palette.orbPrimary,
                      palette.orbPrimary.withValues(alpha: 0),
                    ],
                  ),
                ),
              ),
            ),
          ),
          Positioned(
            bottom: 80,
            right: -120,
            child: IgnorePointer(
              child: AnimatedContainer(
                duration: const Duration(milliseconds: 900),
                width: 300,
                height: 300,
                decoration: BoxDecoration(
                  shape: BoxShape.circle,
                  gradient: RadialGradient(
                    colors: [
                      palette.orbSecondary,
                      palette.orbSecondary.withValues(alpha: 0),
                    ],
                  ),
                ),
              ),
            ),
          ),
          child,
        ],
      ),
    );
  }
}
