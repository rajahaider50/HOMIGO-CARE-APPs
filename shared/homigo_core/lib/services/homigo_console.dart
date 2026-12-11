import 'package:flutter/foundation.dart';

enum HomigoLogLevel { info, action, network, warn, error }

class HomigoLogEntry {
  const HomigoLogEntry({
    required this.id,
    required this.at,
    required this.level,
    required this.source,
    required this.message,
    this.details,
    this.stackTrace,
  });

  final int id;
  final DateTime at;
  final HomigoLogLevel level;
  final String source;
  final String message;
  final String? details;
  final String? stackTrace;

  String get levelLabel => level.name.toUpperCase();

  String toCopyText() {
    final StringBuffer sb = StringBuffer()
      ..writeln('[${at.toIso8601String()}] [$levelLabel] [$source] $message');
    if (details != null && details!.trim().isNotEmpty) {
      sb.writeln('Details: ${details!.trim()}');
    }
    if (stackTrace != null && stackTrace!.trim().isNotEmpty) {
      sb.writeln('StackTrace:\n${stackTrace!.trim()}');
    }
    return sb.toString().trimRight();
  }
}

/// Global in-app diagnostic console & crash buffer shared across Patient and
/// Professional apps. Keeps up to 300 structured entries and prevents silent
/// crash-to-close failures by surfacing recoverable full-screen errors.
class HomigoConsole {
  HomigoConsole._();

  static final HomigoConsole instance = HomigoConsole._();
  static const int _maxEntries = 300;
  int _nextId = 1;

  final ValueNotifier<List<HomigoLogEntry>> entriesNotifier =
      ValueNotifier<List<HomigoLogEntry>>(const <HomigoLogEntry>[]);

  final ValueNotifier<bool> panelOpenNotifier = ValueNotifier<bool>(false);
  final ValueNotifier<bool> launcherVisibleNotifier = ValueNotifier<bool>(true);
  final ValueNotifier<HomigoLogEntry?> fatalErrorNotifier =
      ValueNotifier<HomigoLogEntry?>(null);

  List<HomigoLogEntry> get entries => entriesNotifier.value;

  int get errorCount => entriesNotifier.value
      .where((HomigoLogEntry e) => e.level == HomigoLogLevel.error)
      .length;

  HomigoLogEntry? get latestError {
    for (final HomigoLogEntry entry in entriesNotifier.value) {
      if (entry.level == HomigoLogLevel.error) return entry;
    }
    return null;
  }

  void log(
    HomigoLogLevel level,
    String source,
    String message, {
    String? details,
    String? stackTrace,
  }) {
    final HomigoLogEntry entry = HomigoLogEntry(
      id: _nextId++,
      at: DateTime.now(),
      level: level,
      source: source,
      message: message,
      details: details,
      stackTrace: stackTrace,
    );
    final List<HomigoLogEntry> next = <HomigoLogEntry>[
      entry,
      ...entriesNotifier.value,
    ];
    if (next.length > _maxEntries) {
      next.removeRange(_maxEntries, next.length);
    }
    entriesNotifier.value = List<HomigoLogEntry>.unmodifiable(next);
    debugPrint('[HomigoConsole][${entry.levelLabel}][$source] $message');
  }

  void info(String source, String message, {String? details}) =>
      log(HomigoLogLevel.info, source, message, details: details);

  void action(String source, String message, {String? details}) =>
      log(HomigoLogLevel.action, source, message, details: details);

  void network(String source, String message, {String? details}) =>
      log(HomigoLogLevel.network, source, message, details: details);

  void warn(String source, String message, {String? details}) =>
      log(HomigoLogLevel.warn, source, message, details: details);

  void error(
    String source,
    Object err, {
    StackTrace? stackTrace,
    String? details,
  }) {
    log(
      HomigoLogLevel.error,
      source,
      err.toString(),
      details: details,
      stackTrace: stackTrace?.toString(),
    );
  }

  void reportFatal(
    Object err,
    StackTrace stack, {
    String source = 'UncaughtError',
    String? details,
  }) {
    final HomigoLogEntry entry = HomigoLogEntry(
      id: _nextId++,
      at: DateTime.now(),
      level: HomigoLogLevel.error,
      source: source,
      message: err.toString(),
      details: details,
      stackTrace: stack.toString(),
    );
    final List<HomigoLogEntry> next = <HomigoLogEntry>[
      entry,
      ...entriesNotifier.value,
    ];
    if (next.length > _maxEntries) {
      next.removeRange(_maxEntries, next.length);
    }
    entriesNotifier.value = List<HomigoLogEntry>.unmodifiable(next);
    fatalErrorNotifier.value = entry;
    launcherVisibleNotifier.value = true;
    debugPrint('[HomigoConsole][FATAL][$source] $err\n$stack');
  }

  void openPanel() {
    launcherVisibleNotifier.value = true;
    panelOpenNotifier.value = true;
  }

  void closePanel() {
    panelOpenNotifier.value = false;
  }

  void togglePanel() {
    panelOpenNotifier.value = !panelOpenNotifier.value;
  }

  void setLauncherVisible(bool visible) {
    launcherVisibleNotifier.value = visible;
    if (!visible) {
      panelOpenNotifier.value = false;
    }
  }

  void clearFatal() {
    fatalErrorNotifier.value = null;
  }

  void clear() {
    entriesNotifier.value = const <HomigoLogEntry>[];
    fatalErrorNotifier.value = null;
  }

  String formatAll({HomigoLogLevel? filter}) {
    final Iterable<HomigoLogEntry> items = filter == null
        ? entriesNotifier.value
        : entriesNotifier.value.where((HomigoLogEntry e) => e.level == filter);
    if (items.isEmpty) return 'No logs recorded.';
    return items.map((HomigoLogEntry e) => e.toCopyText()).join('\n---\n');
  }
}
