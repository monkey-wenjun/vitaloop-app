import 'dart:async';

import 'package:flutter/foundation.dart';

import '../../../data/api.dart';
import '../../../src/rust/api/types.dart';
import 'sleep_data.dart';

class SleepController extends ChangeNotifier {
  SleepController({int? day, int? todayEpochDay})
    : _requestedDay = day,
      todayEpochDay = todayEpochDay ?? VitaloopApi.today() {
    final requested = _requestedDay;
    if (requested != null && requested > 0) {
      _currentDay = requested.clamp(firstDay, this.todayEpochDay);
    }
  }

  /// 日视图最多回看 30 天（含今天）。
  static const windowDays = 30;

  final int? _requestedDay;
  final int todayEpochDay;

  /// 窗口最早可看的那一天；最新睡眠早于 30 天时，保证当前这天仍可停留。
  int get firstDay {
    final base = todayEpochDay - (windowDays - 1);
    final current = _currentDay;
    return current != null && current < base ? current : base;
  }

  int? _currentDay;

  /// 当前展示的是哪一晚（按醒来那天计）。
  int get currentDay => _currentDay ?? todayEpochDay;
  bool get hasDay => _currentDay != null;
  bool get canGoPrevious => hasDay && currentDay > firstDay;
  bool get canGoNext => hasDay && currentDay < todayEpochDay;

  NightSleepData? night;
  SleepPeriodData? period;
  List<ApneaRecord> apnea = const [];
  int rangeIndex = 0;
  bool loadingNight = true;
  bool loadingPeriod = false;
  bool loadingApnea = false;
  String? error;

  bool get disposed => _disposed;
  bool _disposed = false;

  /// 快速连续切换时只认最后一次请求，避免旧结果覆盖新一天。
  int _loadSeq = 0;

  final Map<int, NightSleepData?> _nightCache = {};
  final Map<int, List<ApneaRecord>> _apneaCache = {};

  Future<void> load() async {
    final requested = _requestedDay;
    await _loadNight(requested == null || requested == 0 ? null : _currentDay);
  }

  /// 切换到前后一天；超出 30 天窗口或不在日视图时返回 false。
  Future<bool> shiftDay(int delta) async {
    if (delta == 0 || rangeIndex != 0) return false;
    if (!hasDay) return false;
    final target = currentDay + delta;
    if (target < firstDay || target > todayEpochDay) return false;
    await _loadNight(target);
    return true;
  }

  Future<void> _loadNight(int? day) async {
    final seq = ++_loadSeq;
    error = null;
    if (day != null) {
      _currentDay = day;
      if (_nightCache.containsKey(day)) {
        night = _nightCache[day];
        apnea = _apneaCache[day] ?? const [];
        loadingNight = false;
        loadingApnea = false;
        _notify();
        return;
      }
      night = null;
    }
    apnea = const [];
    loadingApnea = false;
    loadingNight = true;
    _notify();
    try {
      final detail = await VitaloopApi.sleepDetail(day: day ?? 0);
      if (_disposed || seq != _loadSeq) return;
      final data = detail == null ? null : NightSleepData.fromDetail(detail);
      night = data;
      if (detail != null) {
        final resolved = detail.summary.dateEpochDay.toInt();
        if (day == null) _currentDay = resolved;
        _nightCache[resolved] = data;
        unawaited(_loadApnea(resolved, seq));
      } else if (day != null) {
        _nightCache[day] = null;
        _apneaCache[day] = const [];
      }
    } catch (e) {
      if (!_disposed && seq == _loadSeq) error = e.toString();
    } finally {
      if (!_disposed && seq == _loadSeq) {
        loadingNight = false;
        _notify();
      }
    }
  }

  Future<void> setRange(int index) async {
    if (index == rangeIndex || loadingPeriod) return;
    rangeIndex = index;
    period = null;
    if (index == 0) {
      _notify();
      return;
    }
    loadingPeriod = true;
    error = null;
    _notify();
    try {
      final days = index == 1 ? 7 : 30;
      final results = await Future.wait([
        VitaloopApi.metricSeries('sleep', days),
        VitaloopApi.metricSeries('deep_sleep', days),
        VitaloopApi.metricSeries('rem_sleep', days),
        VitaloopApi.metricSeries('awake', days),
      ]);
      if (_disposed) return;
      period = SleepPeriodData.fromSeries(
        rangeIndex: index,
        total: results[0],
        deep: results[1],
        rem: results[2],
        awake: results[3],
      );
    } catch (e) {
      if (!_disposed) error = e.toString();
    } finally {
      if (!_disposed) {
        loadingPeriod = false;
        _notify();
      }
    }
  }

  Future<void> _loadApnea(int epochDay, int seq) async {
    final cached = _apneaCache[epochDay];
    if (cached != null) {
      apnea = cached;
      loadingApnea = false;
      _notify();
      return;
    }
    loadingApnea = true;
    _notify();
    try {
      final records = await VitaloopApi.apneaForDay(epochDay);
      if (_disposed || seq != _loadSeq) return;
      _apneaCache[epochDay] = records;
      apnea = records;
    } catch (_) {
      if (_disposed || seq != _loadSeq) return;
      apnea = const [];
    } finally {
      if (!_disposed && seq == _loadSeq) {
        loadingApnea = false;
        _notify();
      }
    }
  }

  void _notify() {
    if (!_disposed) notifyListeners();
  }

  @override
  void dispose() {
    _disposed = true;
    super.dispose();
  }
}
