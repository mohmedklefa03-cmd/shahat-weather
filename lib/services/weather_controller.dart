import 'package:material_ui/material_ui.dart';

import '../models/app_settings.dart';
import '../models/weather_data.dart';
import '../models/weather_model_type.dart';
import 'consensus_engine.dart';
import 'storage_service.dart';
import 'weather_service.dart';

class WeatherController extends ChangeNotifier {
  WeatherController({
    WeatherService? weatherService,
    StorageService? storageService,
  }) : _weatherService = weatherService ?? WeatherService(),
       _storageService = storageService ?? StorageService();

  final WeatherService _weatherService;
  final StorageService _storageService;

  AppSettings _settings = const AppSettings();
  ForecastSource _activeSource = ForecastSource.smart;
  WeatherSnapshotBundle? _bundle;
  ResolvedForecastView? _view;
  bool _isLoading = true;
  bool _isRefreshing = false;
  String? _errorMessage;

  AppSettings get settings => _settings;
  ForecastSource get activeSource => _activeSource;
  WeatherSnapshotBundle? get bundle => _bundle;
  ResolvedForecastView? get view => _view;
  bool get isLoading => _isLoading;
  bool get isRefreshing => _isRefreshing;
  String? get errorMessage => _errorMessage;
  bool get hasData => _view != null && (_bundle?.hasAnyModel ?? false);

  Future<void> initialize() async {
    _isLoading = true;
    notifyListeners();

    _settings = await _storageService.loadSettings();
    _activeSource = _settings.defaultSource;

    final cached = await _storageService.loadSnapshot();
    if (cached != null && cached.hasAnyModel) {
      _bundle = cached;
      _rebuildView();
      _isLoading = false;
      notifyListeners();
    }

    await refresh(silent: cached != null);
  }

  Future<void> refresh({bool silent = false}) async {
    if (_isRefreshing) return;
    _isRefreshing = true;
    if (!silent && !hasData) {
      _isLoading = true;
    }
    _errorMessage = null;
    notifyListeners();

    try {
      final fresh = await _weatherService.fetchAll(
        includeCoast: _settings.showCoastComparison,
      );

      if (fresh.hasAnyModel) {
        _bundle = fresh;
        _rebuildView();
        await _storageService.saveSnapshot(fresh);
        if (fresh.failedModels.isNotEmpty) {
          final names = fresh.failedModels.map((m) => m.shortLabel).join('، ');
          _errorMessage =
              'تعذّر تحديث ($names) مؤقتاً؛ يتم عرض البيانات من النماذج المتاحة.';
        }
      } else {
        if (hasData) {
          _errorMessage =
              'تعذّر الاتصال بخادم الطقس؛ يتم عرض آخر قراءة محفوظة محلياً.';
        } else {
          _errorMessage =
              'تعذّر جلب بيانات الطقس الآن. تأكد من الاتصال بالإنترنت وأعد المحاولة.';
        }
      }
    } catch (_) {
      _errorMessage = hasData
          ? 'حدث خطأ أثناء التحديث؛ يتم عرض آخر نسخة محفوظة.'
          : 'تعذّر الاتصال بخادم Open-Meteo. اسحب للتحديث لاحقاً.';
    } finally {
      _isLoading = false;
      _isRefreshing = false;
      notifyListeners();
    }
  }

  void setActiveSource(ForecastSource source) {
    if (_activeSource == source) return;
    _activeSource = source;
    _rebuildView();
    notifyListeners();
  }

  Future<void> updateSettings(AppSettings updated) async {
    final prevDefault = _settings.defaultSource;
    final prevCoast = _settings.showCoastComparison;
    _settings = updated;

    if (updated.defaultSource != prevDefault) {
      _activeSource = updated.defaultSource;
    }

    await _storageService.saveSettings(updated);
    _rebuildView();
    notifyListeners();

    if (updated.showCoastComparison && !prevCoast) {
      await refresh(silent: true);
    }
  }

  Future<void> clearCache() async {
    await _storageService.clearCache();
    _bundle = null;
    _view = null;
    _errorMessage = null;
    notifyListeners();
    await refresh();
  }

  void _rebuildView() {
    final currentBundle = _bundle;
    if (currentBundle == null || !currentBundle.hasAnyModel) {
      _view = null;
      return;
    }
    _view = ConsensusEngine.buildView(
      bundle: currentBundle,
      source: _activeSource,
      settings: _settings,
    );
  }

  @override
  void dispose() {
    _weatherService.dispose();
    super.dispose();
  }
}
