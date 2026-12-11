import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:lucide_icons_flutter/lucide_icons.dart';

import '../design/homigo_colors.dart';
import '../design/homigo_spacing.dart';
import '../design/homigo_typography.dart';
import '../services/homigo_console.dart';

/// Full-screen recoverable crash/error display so the app never exits silently.
class HomigoCrashScreen extends StatefulWidget {
  const HomigoCrashScreen({
    super.key,
    required this.title,
    required this.message,
    this.details,
    this.stackTrace,
    this.onRetry,
    this.onOpenConsole,
  });

  final String title;
  final String message;
  final String? details;
  final String? stackTrace;
  final VoidCallback? onRetry;
  final VoidCallback? onOpenConsole;

  @override
  State<HomigoCrashScreen> createState() => _HomigoCrashScreenState();
}

class _HomigoCrashScreenState extends State<HomigoCrashScreen> {
  bool _copied = false;

  String get _fullReport {
    final StringBuffer sb = StringBuffer()
      ..writeln(widget.title)
      ..writeln('Message: ${widget.message}');
    if (widget.details != null && widget.details!.trim().isNotEmpty) {
      sb.writeln('Details: ${widget.details!.trim()}');
    }
    if (widget.stackTrace != null && widget.stackTrace!.trim().isNotEmpty) {
      sb.writeln('StackTrace:\n${widget.stackTrace!.trim()}');
    }
    return sb.toString().trimRight();
  }

  Future<void> _copyReport() async {
    await Clipboard.setData(ClipboardData(text: _fullReport));
    if (!mounted) return;
    setState(() => _copied = true);
    Future<void>.delayed(const Duration(seconds: 2), () {
      if (mounted) setState(() => _copied = false);
    });
  }

  @override
  Widget build(BuildContext context) {
    return Material(
      color: HomigoColors.bg,
      child: SafeArea(
        child: Padding(
          padding: const EdgeInsets.all(20),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: <Widget>[
              Container(
                padding: const EdgeInsets.all(16),
                decoration: BoxDecoration(
                  color: HomigoColors.errorTint,
                  borderRadius: BorderRadius.circular(20),
                  border: Border.all(
                    color: HomigoColors.error.withValues(alpha: 0.35),
                  ),
                ),
                child: Row(
                  children: <Widget>[
                    const Icon(
                      LucideIcons.triangleAlert,
                      size: 28,
                      color: HomigoColors.error,
                    ),
                    const SizedBox(width: 12),
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: <Widget>[
                          Text(
                            widget.title,
                            style: const TextStyle(
                              fontSize: 17,
                              fontWeight: FontWeight.w700,
                              color: HomigoColors.ink,
                            ),
                          ),
                          const SizedBox(height: 4),
                          const Text(
                            'The app caught this error so it did not close. Copy the details below to diagnose or share with support.',
                            style: TextStyle(
                              fontSize: 12.5,
                              color: HomigoColors.slate,
                            ),
                          ),
                        ],
                      ),
                    ),
                  ],
                ),
              ),
              const SizedBox(height: 14),
              Expanded(
                child: Container(
                  padding: const EdgeInsets.all(14),
                  decoration: BoxDecoration(
                    color: HomigoColors.surface,
                    borderRadius: BorderRadius.circular(18),
                    border: Border.all(color: HomigoColors.line),
                  ),
                  child: SingleChildScrollView(
                    child: SelectableText(
                      _fullReport,
                      style: HomigoTypography.tabular.copyWith(
                        fontSize: 12.5,
                        color: HomigoColors.ink,
                        height: 1.45,
                      ),
                    ),
                  ),
                ),
              ),
              const SizedBox(height: 14),
              Wrap(
                spacing: 10,
                runSpacing: 10,
                children: <Widget>[
                  SizedBox(
                    height: 48,
                    child: FilledButton.icon(
                      onPressed: _copyReport,
                      icon: Icon(
                        _copied ? LucideIcons.check : LucideIcons.copy,
                        size: 18,
                      ),
                      label: Text(_copied ? 'Copied!' : 'Copy Error'),
                      style: FilledButton.styleFrom(
                        backgroundColor: HomigoColors.primary,
                        foregroundColor: Colors.white,
                      ),
                    ),
                  ),
                  if (widget.onOpenConsole != null)
                    SizedBox(
                      height: 48,
                      child: OutlinedButton.icon(
                        onPressed: widget.onOpenConsole,
                        icon: const Icon(LucideIcons.terminal, size: 18),
                        label: const Text('Open Console'),
                      ),
                    ),
                  if (widget.onRetry != null)
                    SizedBox(
                      height: 48,
                      child: OutlinedButton.icon(
                        onPressed: widget.onRetry,
                        icon: const Icon(LucideIcons.refreshCw, size: 18),
                        label: const Text('Dismiss / Retry'),
                      ),
                    ),
                ],
              ),
            ],
          ),
        ),
      ),
    );
  }
}

/// Global overlay providing:
/// 1) Full-screen copyable crash view when [HomigoConsole.fatalErrorNotifier] is set,
/// 2) Unobtrusive, collapsible & completely hideable Console pill + drawer.
class HomigoConsoleOverlay extends StatelessWidget {
  const HomigoConsoleOverlay({
    super.key,
    required this.appLabel,
    required this.child,
  });

  final String appLabel;
  final Widget child;

  @override
  Widget build(BuildContext context) {
    final HomigoConsole console = HomigoConsole.instance;

    return Stack(
      children: <Widget>[
        child,
        // Collapsible Console Drawer
        ValueListenableBuilder<bool>(
          valueListenable: console.panelOpenNotifier,
          builder: (BuildContext ctx, bool isOpen, _) {
            if (!isOpen) return const SizedBox.shrink();
            return _ConsoleDrawer(appLabel: appLabel, console: console);
          },
        ),
        // Unobtrusive floating launcher pill (hideable completely)
        ValueListenableBuilder<bool>(
          valueListenable: console.launcherVisibleNotifier,
          builder: (BuildContext ctx, bool visible, _) {
            if (!visible) return const SizedBox.shrink();
            return ValueListenableBuilder<bool>(
              valueListenable: console.panelOpenNotifier,
              builder: (BuildContext ctx2, bool open, _) {
                if (open) return const SizedBox.shrink();
                return ValueListenableBuilder<List<HomigoLogEntry>>(
                  valueListenable: console.entriesNotifier,
                  builder: (BuildContext ctx3, List<HomigoLogEntry> entries, _) {
                    final int errors = entries
                        .where((HomigoLogEntry e) => e.level == HomigoLogLevel.error)
                        .length;
                    final double bottomSafe =
                        MediaQuery.of(ctx3).padding.bottom;
                    return PositionedDirectional(
                      end: 12,
                      bottom: bottomSafe + 86,
                      child: Material(
                        color: Colors.transparent,
                        child: InkWell(
                          onTap: console.openPanel,
                          onLongPress: () => console.setLauncherVisible(false),
                          borderRadius: BorderRadius.circular(99),
                          child: Container(
                            height: 36,
                            padding: const EdgeInsets.symmetric(horizontal: 10),
                            decoration: BoxDecoration(
                              color: errors > 0
                                  ? HomigoColors.error
                                  : HomigoColors.ink.withValues(alpha: 0.78),
                              borderRadius: BorderRadius.circular(99),
                              border: Border.all(
                                color: Colors.white.withValues(alpha: 0.35),
                              ),
                              boxShadow: HomigoSpacing.shadowSm,
                            ),
                            child: Row(
                              mainAxisSize: MainAxisSize.min,
                              children: <Widget>[
                                const Icon(
                                  LucideIcons.terminal,
                                  size: 15,
                                  color: Colors.white,
                                ),
                                if (errors > 0) ...<Widget>[
                                  const SizedBox(width: 5),
                                  Text(
                                    '$errors',
                                    style: const TextStyle(
                                      color: Colors.white,
                                      fontSize: 11,
                                      fontWeight: FontWeight.w700,
                                    ),
                                  ),
                                ],
                              ],
                            ),
                          ),
                        ),
                      ),
                    );
                  },
                );
              },
            );
          },
        ),
        // Full-screen fatal crash guard (highest z-index)
        ValueListenableBuilder<HomigoLogEntry?>(
          valueListenable: console.fatalErrorNotifier,
          builder: (BuildContext ctx, HomigoLogEntry? fatal, _) {
            if (fatal == null) return const SizedBox.shrink();
            return Positioned.fill(
              child: HomigoCrashScreen(
                title: '$appLabel · Error Caught (${fatal.source})',
                message: fatal.message,
                details: fatal.details,
                stackTrace: fatal.stackTrace,
                onOpenConsole: () {
                  console.clearFatal();
                  console.openPanel();
                },
                onRetry: console.clearFatal,
              ),
            );
          },
        ),
      ],
    );
  }
}

class _ConsoleDrawer extends StatefulWidget {
  const _ConsoleDrawer({
    required this.appLabel,
    required this.console,
  });

  final String appLabel;
  final HomigoConsole console;

  @override
  State<_ConsoleDrawer> createState() => _ConsoleDrawerState();
}

class _ConsoleDrawerState extends State<_ConsoleDrawer> {
  HomigoLogLevel? _filter;
  bool _minimized = false;
  String _copiedTag = '';

  Future<void> _copyText(String text, String tag) async {
    await Clipboard.setData(ClipboardData(text: text));
    if (!mounted) return;
    setState(() => _copiedTag = tag);
    Future<void>.delayed(const Duration(seconds: 2), () {
      if (mounted) setState(() => _copiedTag = '');
    });
  }

  @override
  Widget build(BuildContext context) {
    return Positioned.fill(
      child: Material(
        color: Colors.black.withValues(alpha: _minimized ? 0.0 : 0.35),
        child: Align(
          alignment: Alignment.bottomCenter,
          child: SafeArea(
            top: !_minimized,
            child: Container(
              height: _minimized
                  ? 56
                  : MediaQuery.of(context).size.height * 0.72,
              margin: const EdgeInsets.all(8),
              decoration: BoxDecoration(
                color: const Color(0xFF0E1722),
                borderRadius: BorderRadius.circular(20),
                border: Border.all(
                  color: Colors.white.withValues(alpha: 0.14),
                ),
                boxShadow: HomigoSpacing.shadowMd,
              ),
              child: Column(
                children: <Widget>[
                  // Header bar
                  Padding(
                    padding: const EdgeInsets.fromLTRB(12, 8, 6, 8),
                    child: Row(
                      children: <Widget>[
                        const Icon(
                          LucideIcons.terminal,
                          size: 16,
                          color: HomigoColors.secondary,
                        ),
                        const SizedBox(width: 8),
                        Expanded(
                          child: ValueListenableBuilder<List<HomigoLogEntry>>(
                            valueListenable: widget.console.entriesNotifier,
                            builder: (_, List<HomigoLogEntry> list, __) {
                              final int errs = list
                                  .where((e) => e.level == HomigoLogLevel.error)
                                  .length;
                              return Text(
                                '${widget.appLabel} Console (${list.length} · $errs err)',
                                maxLines: 1,
                                overflow: TextOverflow.ellipsis,
                                style: const TextStyle(
                                  color: Colors.white,
                                  fontSize: 13,
                                  fontWeight: FontWeight.w700,
                                ),
                              );
                            },
                          ),
                        ),
                        IconButton(
                          tooltip: _minimized ? 'Expand' : 'Minimize',
                          onPressed: () =>
                              setState(() => _minimized = !_minimized),
                          icon: Icon(
                            _minimized
                                ? LucideIcons.chevronUp
                                : LucideIcons.chevronDown,
                            size: 18,
                            color: Colors.white70,
                          ),
                        ),
                        IconButton(
                          tooltip: 'Hide Console Pill',
                          onPressed: () =>
                              widget.console.setLauncherVisible(false),
                          icon: const Icon(
                            LucideIcons.eyeOff,
                            size: 17,
                            color: Colors.white70,
                          ),
                        ),
                        IconButton(
                          tooltip: 'Close',
                          onPressed: widget.console.closePanel,
                          icon: const Icon(
                            LucideIcons.x,
                            size: 18,
                            color: Colors.white70,
                          ),
                        ),
                      ],
                    ),
                  ),
                  if (!_minimized) ...<Widget>[
                    // Controls + filters
                    SingleChildScrollView(
                      scrollDirection: Axis.horizontal,
                      padding: const EdgeInsets.symmetric(horizontal: 12),
                      child: Row(
                        children: <Widget>[
                          _FilterChipDark(
                            label: 'All',
                            selected: _filter == null,
                            onTap: () => setState(() => _filter = null),
                          ),
                          const SizedBox(width: 6),
                          _FilterChipDark(
                            label: 'Errors',
                            selected: _filter == HomigoLogLevel.error,
                            onTap: () =>
                                setState(() => _filter = HomigoLogLevel.error),
                          ),
                          const SizedBox(width: 6),
                          _FilterChipDark(
                            label: 'Network',
                            selected: _filter == HomigoLogLevel.network,
                            onTap: () => setState(
                                () => _filter = HomigoLogLevel.network),
                          ),
                          const SizedBox(width: 6),
                          _FilterChipDark(
                            label: 'Actions',
                            selected: _filter == HomigoLogLevel.action,
                            onTap: () =>
                                setState(() => _filter = HomigoLogLevel.action),
                          ),
                          const SizedBox(width: 10),
                          TextButton.icon(
                            onPressed: () => _copyText(
                              widget.console.formatAll(filter: _filter),
                              'all',
                            ),
                            icon: Icon(
                              _copiedTag == 'all'
                                  ? LucideIcons.check
                                  : LucideIcons.copy,
                              size: 14,
                              color: HomigoColors.secondary,
                            ),
                            label: Text(
                              _copiedTag == 'all' ? 'Copied' : 'Copy Logs',
                              style: const TextStyle(
                                color: HomigoColors.secondary,
                                fontSize: 12,
                              ),
                            ),
                          ),
                          TextButton.icon(
                            onPressed: widget.console.clear,
                            icon: const Icon(
                              LucideIcons.trash2,
                              size: 14,
                              color: Colors.white70,
                            ),
                            label: const Text(
                              'Clear',
                              style: TextStyle(
                                color: Colors.white70,
                                fontSize: 12,
                              ),
                            ),
                          ),
                        ],
                      ),
                    ),
                    const Divider(color: Colors.white12, height: 1),
                    Expanded(
                      child: ValueListenableBuilder<List<HomigoLogEntry>>(
                        valueListenable: widget.console.entriesNotifier,
                        builder: (BuildContext ctx,
                            List<HomigoLogEntry> entries, _) {
                          final List<HomigoLogEntry> filtered = _filter == null
                              ? entries
                              : entries
                                  .where((HomigoLogEntry e) =>
                                      e.level == _filter)
                                  .toList();
                          if (filtered.isEmpty) {
                            return const Center(
                              child: Text(
                                'No logs recorded yet.',
                                style: TextStyle(
                                  color: Colors.white54,
                                  fontSize: 13,
                                ),
                              ),
                            );
                          }
                          return ListView.separated(
                            padding: const EdgeInsets.all(10),
                            itemCount: filtered.length,
                            separatorBuilder: (_, __) =>
                                const Divider(color: Colors.white10, height: 10),
                            itemBuilder: (BuildContext ctx, int idx) {
                              final HomigoLogEntry item = filtered[idx];
                              final Color levelColor = switch (item.level) {
                                HomigoLogLevel.error => const Color(0xFFFF6B6B),
                                HomigoLogLevel.warn => const Color(0xFFFFC857),
                                HomigoLogLevel.network =>
                                  const Color(0xFF4CC9F0),
                                HomigoLogLevel.action =>
                                  const Color(0xFF80ED99),
                                HomigoLogLevel.info => Colors.white70,
                              };
                              final String hh =
                                  item.at.hour.toString().padLeft(2, '0');
                              final String mm =
                                  item.at.minute.toString().padLeft(2, '0');
                              final String ss =
                                  item.at.second.toString().padLeft(2, '0');

                              return Container(
                                padding: const EdgeInsets.all(8),
                                decoration: BoxDecoration(
                                  color: Colors.white.withValues(alpha: 0.04),
                                  borderRadius: BorderRadius.circular(10),
                                ),
                                child: Column(
                                  crossAxisAlignment: CrossAxisAlignment.start,
                                  children: <Widget>[
                                    Row(
                                      children: <Widget>[
                                        Text(
                                          '$hh:$mm:$ss',
                                          style: const TextStyle(
                                            color: Colors.white54,
                                            fontSize: 11,
                                          ),
                                        ),
                                        const SizedBox(width: 6),
                                        Container(
                                          padding: const EdgeInsets.symmetric(
                                            horizontal: 6,
                                            vertical: 2,
                                          ),
                                          decoration: BoxDecoration(
                                            color: levelColor.withValues(
                                                alpha: 0.16),
                                            borderRadius:
                                                BorderRadius.circular(6),
                                          ),
                                          child: Text(
                                            item.levelLabel,
                                            style: TextStyle(
                                              color: levelColor,
                                              fontSize: 10,
                                              fontWeight: FontWeight.w700,
                                            ),
                                          ),
                                        ),
                                        const SizedBox(width: 6),
                                        Expanded(
                                          child: Text(
                                            item.source,
                                            maxLines: 1,
                                            overflow: TextOverflow.ellipsis,
                                            style: const TextStyle(
                                              color: Colors.white70,
                                              fontSize: 11.5,
                                              fontWeight: FontWeight.w600,
                                            ),
                                          ),
                                        ),
                                        InkWell(
                                          onTap: () => _copyText(
                                            item.toCopyText(),
                                            'entry_${item.id}',
                                          ),
                                          child: Padding(
                                            padding: const EdgeInsets.all(4),
                                            child: Icon(
                                              _copiedTag == 'entry_${item.id}'
                                                  ? LucideIcons.check
                                                  : LucideIcons.copy,
                                              size: 14,
                                              color: Colors.white70,
                                            ),
                                          ),
                                        ),
                                      ],
                                    ),
                                    const SizedBox(height: 4),
                                    SelectableText(
                                      item.message,
                                      style: const TextStyle(
                                        color: Colors.white,
                                        fontSize: 12,
                                      ),
                                    ),
                                    if (item.details != null &&
                                        item.details!
                                            .trim()
                                            .isNotEmpty) ...<Widget>[
                                      const SizedBox(height: 3),
                                      SelectableText(
                                        item.details!,
                                        style: const TextStyle(
                                          color: Colors.white70,
                                          fontSize: 11,
                                        ),
                                      ),
                                    ],
                                    if (item.stackTrace != null &&
                                        item.stackTrace!
                                            .trim()
                                            .isNotEmpty) ...<Widget>[
                                      const SizedBox(height: 4),
                                      SelectableText(
                                        item.stackTrace!,
                                        maxLines: 6,
                                        style: const TextStyle(
                                          color: Color(0xFFFFA8A8),
                                          fontSize: 10.5,
                                        ),
                                      ),
                                    ],
                                  ],
                                ),
                              );
                            },
                          );
                        },
                      ),
                    ),
                  ],
                ],
              ),
            ),
          ),
        ),
      ),
    );
  }
}

class _FilterChipDark extends StatelessWidget {
  const _FilterChipDark({
    required this.label,
    required this.selected,
    required this.onTap,
  });

  final String label;
  final bool selected;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    return GestureDetector(
      onTap: onTap,
      child: Container(
        padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 5),
        decoration: BoxDecoration(
          color: selected
              ? HomigoColors.primary
              : Colors.white.withValues(alpha: 0.08),
          borderRadius: BorderRadius.circular(99),
        ),
        child: Text(
          label,
          style: TextStyle(
            color: selected ? Colors.white : Colors.white70,
            fontSize: 11.5,
            fontWeight: FontWeight.w600,
          ),
        ),
      ),
    );
  }
}
