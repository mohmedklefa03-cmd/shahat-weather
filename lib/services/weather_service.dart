import 'dart:convert';

import 'package:http/http.dart' as http;

import '../models/weather_data.dart';
import '../models/weather_model_type.dart';

class WeatherService {
  WeatherService({http.Client? client}) : _client = client ?? http.Client();

  static const String _baseUrl = 'https://api.open-meteo.com/v1/forecast';

  // Shahat plateau (Cyrene, Libya)
  static const double shahatLat = 32.8278;
  static const double shahatLon = 21.8622;
  static const int shahatElevation = 565;

  // Optional coastal comparison point (Susah, Libya)
  static const double susahLat = 32.8997;
  static const double susahLon = 21.9647;

  static const String timezone = 'Africa/Tripoli';

  static const String _currentParams =
      'temperature_2m,apparent_temperature,relative_humidity_2m,precipitation,'
      'rain,weather_code,cloud_cover,pressure_msl,wind_speed_10m,'
      'wind_direction_10m,wind_gusts_10m';

  static const String _hourlyParams =
      'temperature_2m,relative_humidity_2m,dew_point_2m,precipitation,'
      'precipitation_probability,visibility,cloud_cover,wind_speed_10m,'
      'wind_gusts_10m';

  static const String _dailyParams =
      'weather_code,temperature_2m_max,temperature_2m_min,precipitation_sum,'
      'precipitation_probability_max,uv_index_max,sunrise,sunset';

  final http.Client _client;

  Uri _buildModelUri(WeatherModelId modelId) {
    return Uri.parse(_baseUrl).replace(
      queryParameters: {
        'latitude': shahatLat.toString(),
        'longitude': shahatLon.toString(),
        'elevation': shahatElevation.toString(),
        'cell_selection': 'land',
        'timezone': timezone,
        'forecast_days': '10',
        'models': modelId.apiValue,
        'current': _currentParams,
        'hourly': _hourlyParams,
        'daily': _dailyParams,
      },
    );
  }

  Uri _buildCoastUri() {
    return Uri.parse(_baseUrl).replace(
      queryParameters: {
        'latitude': susahLat.toString(),
        'longitude': susahLon.toString(),
        'cell_selection': 'land',
        'timezone': timezone,
        'models': WeatherModelId.ecmwf.apiValue,
        'current': 'temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m',
      },
    );
  }

  Future<WeatherSnapshotBundle> fetchAll({bool includeCoast = true}) async {
    final now = DateTime.now();

    final modelFutures = WeatherModelId.values.map(
      (modelId) => _fetchSingleModel(modelId, now),
    );
    final coastFuture = includeCoast
        ? _fetchCoastSnapshot()
        : Future<_CoastFetchResult>.value(const _CoastFetchResult());

    final results = await Future.wait<Object?>([...modelFutures, coastFuture]);

    final models = <WeatherModelId, ModelForecast>{};
    final rawModelJson = <String, Map<String, dynamic>>{};
    final failed = <WeatherModelId>[];

    for (var i = 0; i < WeatherModelId.values.length; i++) {
      final res = results[i] as _ModelFetchResult;
      if (res.forecast != null && res.rawJson != null) {
        models[res.modelId] = res.forecast!;
        rawModelJson[res.modelId.apiValue] = res.rawJson!;
      } else {
        failed.add(res.modelId);
      }
    }

    final coastResult = results.last as _CoastFetchResult;

    return WeatherSnapshotBundle(
      models: models,
      rawModelJson: rawModelJson,
      coast: coastResult.snapshot,
      rawCoastJson: coastResult.rawJson,
      updatedAt: now,
      failedModels: failed,
    );
  }

  Future<_ModelFetchResult> _fetchSingleModel(
    WeatherModelId modelId,
    DateTime fetchedAt,
  ) async {
    try {
      final response = await _client
          .get(_buildModelUri(modelId))
          .timeout(const Duration(seconds: 12));

      if (response.statusCode != 200) {
        return _ModelFetchResult(modelId: modelId);
      }

      final decoded = jsonDecode(response.body);
      if (decoded is! Map<String, dynamic>) {
        return _ModelFetchResult(modelId: modelId);
      }

      final forecast = ModelForecast.fromOpenMeteoJson(
        modelId,
        decoded,
        fetchedAt: fetchedAt,
      );
      return _ModelFetchResult(
        modelId: modelId,
        forecast: forecast,
        rawJson: decoded,
      );
    } catch (_) {
      return _ModelFetchResult(modelId: modelId);
    }
  }

  Future<_CoastFetchResult> _fetchCoastSnapshot() async {
    try {
      final response = await _client
          .get(_buildCoastUri())
          .timeout(const Duration(seconds: 10));

      if (response.statusCode != 200) {
        return const _CoastFetchResult();
      }

      final decoded = jsonDecode(response.body);
      if (decoded is! Map<String, dynamic>) {
        return const _CoastFetchResult();
      }

      return _CoastFetchResult(
        snapshot: CoastSnapshot.fromOpenMeteoJson(decoded),
        rawJson: decoded,
      );
    } catch (_) {
      return const _CoastFetchResult();
    }
  }

  void dispose() {
    _client.close();
  }
}

class _ModelFetchResult {
  const _ModelFetchResult({required this.modelId, this.forecast, this.rawJson});

  final WeatherModelId modelId;
  final ModelForecast? forecast;
  final Map<String, dynamic>? rawJson;
}

class _CoastFetchResult {
  const _CoastFetchResult({this.snapshot, this.rawJson});

  final CoastSnapshot? snapshot;
  final Map<String, dynamic>? rawJson;
}
