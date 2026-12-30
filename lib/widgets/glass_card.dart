import 'dart:ui';

import 'package:material_ui/material_ui.dart';

class GlassCard extends StatelessWidget {
  const GlassCard({
    super.key,
    required this.child,
    this.padding = const EdgeInsets.all(16),
    this.borderRadius = 24,
    this.tintColor,
    this.borderColor,
    this.blurSigma = 14,
    this.onTap,
  });

  final Widget child;
  final EdgeInsetsGeometry padding;
  final double borderRadius;
  final Color? tintColor;
  final Color? borderColor;
  final double blurSigma;
  final VoidCallback? onTap;

  @override
  Widget build(BuildContext context) {
    final radius = BorderRadius.circular(borderRadius);
    final fill = tintColor ?? Colors.white.withValues(alpha: 0.11);
    final border = borderColor ?? Colors.white.withValues(alpha: 0.18);

    final inner = Material(
      type: MaterialType.transparency,
      child: Padding(
        padding: padding,
        child: child,
      ),
    );

    final content = DecoratedBox(
      decoration: BoxDecoration(
        color: fill,
        borderRadius: radius,
        border: Border.all(color: border, width: 1.0),
      ),
      child: onTap == null
          ? inner
          : Material(
              type: MaterialType.transparency,
              child: InkWell(
                borderRadius: radius,
                onTap: onTap,
                splashColor: Colors.white.withValues(alpha: 0.10),
                highlightColor: Colors.white.withValues(alpha: 0.05),
                child: Padding(
                  padding: padding,
                  child: child,
                ),
              ),
            ),
    );

    return ClipRRect(
      borderRadius: radius,
      child: BackdropFilter(
        filter: ImageFilter.blur(sigmaX: blurSigma, sigmaY: blurSigma),
        child: content,
      ),
    );
  }
}
