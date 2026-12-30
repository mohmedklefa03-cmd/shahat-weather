import 'package:flutter_test/flutter_test.dart';
import 'package:material_ui/material_ui.dart';
import 'package:shared_preferences/shared_preferences.dart';

import 'package:shahat_weather/main.dart';
import 'package:shahat_weather/models/app_settings.dart';
import 'package:shahat_weather/models/weather_data.dart';
import 'package:shahat_weather/models/weather_model_type.dart';
import 'package:shahat_weather/services/consensus_engine.dart';
import 'package:shahat_weather/services/storage_service.dart';
import 'package:shahat_weather/services/weather_controller.dart';
import 'package:shahat_weather/services/weather_service.dart';

void main() {
  test('ConsensusEngine handles partial null fields and computes Shahat fog risk', () {
    final now = DateTime(2026, 12, 30, 23, 0);

    final ecmwf = ModelForecast(
      modelId: WeatherModelId.ecmwf,
      fetchedAt: now,
      elevation: 565,
      current: CurrentWeather(
        time: now,
        temperature2m: 5.0,
        apparentTemperature: 3.0,
        relativeHumidity2m: 98,
        precipitation: 0.0,
        weatherCode: 45,
        cloudCover: 95,
        pressureMsl: 1026,
        windSpeed10m: 6,
        windDirection10m: 180,
        windGusts10m: 50,
      ),
      hourly: [
        HourlyPoint(
          time: now,
          temperature2m: 5.0,
          dewPoint2m: 4.5,
          visibility: 700,
          precipitation: 0.0,
          precipitationProbability: 10,
          windSpeed10m: 6,
          windGusts10m: 50,
        ),
      ],
      daily: [
        DailyForecast(
          date: now,
          weatherCode: 45,
          temperatureMax: 14,
          temperatureMin: 5,
          precipitationSum: 0,
          precipitationProbabilityMax: 10,
          uvIndexMax: null, // Real ECMWF null case
          sunrise: DateTime(2026, 12, 30, 7, 34),
          sunset: DateTime(2026, 12, 30, 17, 35),
        ),
      ],
    );

    final icon = ModelForecast(
      modelId: WeatherModelId.icon,
      fetchedAt: now,
      elevation: 565,
      current: CurrentWeather(
        time: now,
        temperature2m: 6.0,
        relativeHumidity2m: 90,
        weatherCode: 3,
        windSpeed10m: 8,
        windGusts10m: 42,
      ),
      hourly: [
        HourlyPoint(
          time: now,
          temperature2m: 6.0,
          dewPoint2m: 4.8,
          visibility: null, // Real ICON null case
          precipitation: 0.0,
          windSpeed10m: 8,
          windGusts10m: 42,
        ),
      ],
      daily: [
        DailyForecast(
          date: now,
          weatherCode: 3,
          temperatureMax: 13.5,
          temperatureMin: 6.0,
          uvIndexMax: null,
        ),
      ],
    );

    final bundle = WeatherSnapshotBundle(
      models: {
        WeatherModelId.ecmwf: ecmwf,
        WeatherModelId.icon: icon,
      },
      rawModelJson: const {},
      coast: CoastSnapshot(temperature2m: 9.2, elevation: 5),
      updatedAt: now,
    );

    final view = ConsensusEngine.buildView(
      bundle: bundle,
      source: ForecastSource.smart,
      settings: const AppSettings(),
    );

    expect(view.fogRisk.isAlert, isTrue);
    expect(view.alerts.any((a) => a.kind == WeatherAlertKind.fog), isTrue);
    expect(view.alerts.any((a) => a.kind == WeatherAlertKind.wind), isTrue);
    expect(view.consensus.overallPercent, inInclusiveRange(0, 100));
    expect(view.current.temperature2m, closeTo(5.4, 0.05));
    expect(view.daily.first.uvIndexMax, isNull);
  });

  testWidgets('ShahatWeatherApp renders RTL Arabic shell with 4 navigation tabs', (
    WidgetTester tester,
  ) async {
    SharedPreferences.setMockInitialValues({});
    final now = DateTime(2026, 12, 30, 15, 0);
    final fakeBundle = WeatherSnapshotBundle(
      models: {
        WeatherModelId.ecmwf: ModelForecast(
          modelId: WeatherModelId.ecmwf,
          fetchedAt: now,
          elevation: 565,
          current: CurrentWeather(
            time: now,
            temperature2m: 12.5,
            apparentTemperature: 11.0,
            relativeHumidity2m: 68,
            precipitation: 0.0,
            weatherCode: 1,
            cloudCover: 20,
            pressureMsl: 1022,
            windSpeed10m: 14,
            windDirection10m: 310,
            windGusts10m: 22,
          ),
          hourly: [
            HourlyPoint(
              time: now,
              temperature2m: 12.5,
              dewPoint2m: 6.5,
              visibility: 10000,
              precipitation: 0.0,
              precipitationProbability: 5,
              windSpeed10m: 14,
              windGusts10m: 22,
            ),
          ],
          daily: [
            DailyForecast(
              date: now,
              weatherCode: 1,
              temperatureMax: 15,
              temperatureMin: 7,
              precipitationSum: 0,
              precipitationProbabilityMax: 5,
              uvIndexMax: 4.0,
              sunrise: DateTime(2026, 12, 30, 7, 34),
              sunset: DateTime(2026, 12, 30, 17, 35),
            ),
          ],
        ),
      },
      rawModelJson: const {},
      coast: CoastSnapshot(temperature2m: 16.0, elevation: 5),
      updatedAt: now,
    );

    final controller = WeatherController(
      weatherService: _FakeWeatherService(fakeBundle),
      storageService: StorageService(),
    );
    await controller.initialize();

    await tester.pumpWidget(ShahatWeatherApp(controller: controller));
    await tester.pumpAndSettle();

    expect(find.text('طقس شحات'), findsOneWidget);
    expect(find.text('الرئيسية'), findsOneWidget);
    expect(find.text('النماذج'), findsOneWidget);
    expect(find.text('التوقعات'), findsOneWidget);
    expect(find.text('الإعدادات'), findsOneWidget);
    expect(
      Directionality.of(tester.element(find.text('طقس شحات'))),
      TextDirection.rtl,
    );
  });
}

class _FakeWeatherService extends WeatherService {
  _FakeWeatherService(this.bundle);
  final WeatherSnapshotBundle bundle;

  @override
  Future<WeatherSnapshotBundle> fetchAll({bool includeCoast = true}) async =>
      bundle;
}
