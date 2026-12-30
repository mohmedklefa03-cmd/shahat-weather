import 'package:material_ui/material_ui.dart';
import 'package:shimmer/shimmer.dart';

class ShimmerDashboard extends StatelessWidget {
  const ShimmerDashboard({super.key});

  Widget _box({double height = 100, double radius = 24}) {
    return Container(
      height: height,
      decoration: BoxDecoration(
        color: Colors.white.withValues(alpha: 0.24),
        borderRadius: BorderRadius.circular(radius),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    return Shimmer.fromColors(
      baseColor: Colors.white.withValues(alpha: 0.10),
      highlightColor: Colors.white.withValues(alpha: 0.24),
      child: ListView(
        padding: const EdgeInsets.fromLTRB(16, 12, 16, 110),
        physics: const NeverScrollableScrollPhysics(),
        children: [
          Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              SizedBox(width: 140, child: _box(height: 28, radius: 14)),
              SizedBox(width: 90, child: _box(height: 28, radius: 14)),
            ],
          ),
          const SizedBox(height: 18),
          _box(height: 210, radius: 30),
          const SizedBox(height: 12),
          _box(height: 76, radius: 22),
          const SizedBox(height: 12),
          Row(
            children: [
              Expanded(child: _box(height: 124)),
              const SizedBox(width: 12),
              Expanded(child: _box(height: 124)),
            ],
          ),
          const SizedBox(height: 12),
          Row(
            children: [
              Expanded(child: _box(height: 124)),
              const SizedBox(width: 12),
              Expanded(child: _box(height: 124)),
            ],
          ),
          const SizedBox(height: 12),
          _box(height: 120),
        ],
      ),
    );
  }
}
