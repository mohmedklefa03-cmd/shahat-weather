import 'dart:convert';

import 'package:shared_preferences/shared_preferences.dart';

import '../models/app_settings.dart';
import '../models/weather_data.dart';
import '../models/weather_model_type.dart';

class StorageService {
  static const String _cacheKey = 'shahat_weather_snapshot_v1';
  static const String _settingsKey = 'shahat_weather_settings_v1';

  Future<AppSettings> loadSettings() async {
    try {
      final prefs = await SharedPreferences.getInstance();
      final raw = prefs.getString(_settingsKey);
      if (raw == null || raw.isEmpty) return const AppSettings();
      final decoded = jsonDecode(raw);
      if (decoded is Map<String, dynamic>) {
        return AppSettings.fromJson(decoded);
      }
    } catch (_) {
      // Fallback to defaults on corrupted storage.
    }
    return const AppSettings();
  }

  Future<void> saveSettings(AppSettings settings) async {
    final prefs = await SharedPreferences.getInstance();
    await prefs.setString(_settingsKey, jsonEncode(settings.toJson()));
  }

  Future<void> saveSnapshot(WeatherSnapshotBundle bundle) async {
    final prefs = await SharedPreferences.getInstance();
    final payload = {
      'updatedAt': bundle.updatedAt.toIso8601String(),
      'models': bundle.rawModelJson,
      'coast': bundle.rawCoastJson,
    };
    await prefs.setString(_cacheKey, jsonEncode(payload));
  }

  Future<WeatherSnapshotBundle?> loadSnapshot() async {
    try {
      final prefs = await SharedPreferences.getInstance();
      final raw = prefs.getString(_cacheKey);
      if (raw == null || raw.isEmpty) return null;

      final decoded = jsonDecode(raw);
      if (decoded is! Map<String, dynamic>) return null;

      final updatedAt =
          DateTime.tryParse(decoded['updatedAt']?.toString() ?? '') ??
          DateTime.now();

      final modelsMap = <WeatherModelId, ModelForecast>{};
      final rawModelsMap = <String, Map<String, dynamic>>{};
      final storedModels = decoded['models'];
      if (storedModels is Map<String, dynamic>) {
        for (final modelId in WeatherModelId.values) {
          final entry = storedModels[modelId.apiValue];
          if (entry is Map<String, dynamic>) {
            rawModelsMap[modelId.apiValue] = entry;
            modelsMap[modelId] = ModelForecast.fromOpenMeteoJson(
              modelId,
              entry,
              fetchedAt: updatedAt,
            );
          }
        }
      }

      if (modelsMap.isEmpty) return null;

      CoastSnapshot? coast;
      Map<String, dynamic>? rawCoast;
      final storedCoast = decoded['coast'];
      if (storedCoast is Map<String, dynamic>) {
        rawCoast = storedCoast;
        coast = CoastSnapshot.fromOpenMeteoJson(storedCoast);
      }

      return WeatherSnapshotBundle(
        models: modelsMap,
        rawModelJson: rawModelsMap,
        coast: coast,
        rawCoastJson: rawCoast,
        updatedAt: updatedAt,
        fromCache: true,
      );
    } catch (_) {
      return null;
    }
  }

  Future<void> clearCache() async {
    final prefs = await SharedPreferences.getInstance();
    await prefs.remove(_cacheKey);
  }
}
