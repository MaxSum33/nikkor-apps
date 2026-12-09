import 'dart:async';

import 'package:flutter/widgets.dart';
import 'package:prism_ui/icons/icons.dart' as pi;
import 'package:prism_ui/prism_ui.dart' as p;
import 'package:shared_preferences/shared_preferences.dart';

import 'data.dart';
import 'lens_page.dart';
import 'pages2.dart';
import 'theme.dart';
import 'ui.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();
  final prefs = await SharedPreferences.getInstance();
  runApp(NikkorPrismApp(
    initialMode: themeModeFrom(prefs.getString('themeMode')),
    prefs: prefs,
  ));
}

class NikkorPrismApp extends StatefulWidget {
  const NikkorPrismApp({
    super.key,
    required this.initialMode,
    required this.prefs,
  });

  final p.ThemeMode initialMode;
  final SharedPreferences prefs;

  @override
  State<NikkorPrismApp> createState() => _NikkorPrismAppState();
}

class _NikkorPrismAppState extends State<NikkorPrismApp> {
  late p.ThemeMode _mode = widget.initialMode;

  void _setMode(p.ThemeMode mode) {
    setState(() => _mode = mode);
    unawaited(widget.prefs.setString('themeMode', themeModeKey(mode)));
  }

  @override
  Widget build(BuildContext context) {
    return p.PrismApp(
      title: '尼康F卡口资料库 Prism',
      debugShowCheckedModeBanner: false,
      themeMode: _mode,
      theme: prismThemeOf(Brightness.light),
      darkTheme: prismThemeOf(Brightness.dark),
      liquidGlass: p.LiquidGlassQuality.standard,
      locale: const Locale('zh', 'CN'),
      supportedLocales: const [Locale('zh', 'CN'), Locale('en', 'US')],
      localizationsDelegates: const [UiL10nDelegate()],
      builder: (context, child) {
        final size = MediaQuery.sizeOf(context);
        return p.ViewScope(
          size: size,
          isMobile: size.width < 600,
          child: child!,
        );
      },
      home: HomeShell(themeMode: _mode, onThemeModeChanged: _setMode),
    );
  }
}

class HomeShell extends StatefulWidget {
  const HomeShell({
    super.key,
    required this.themeMode,
    required this.onThemeModeChanged,
  });

  final p.ThemeMode themeMode;
  final ValueChanged<p.ThemeMode> onThemeModeChanged;

  @override
  State<HomeShell> createState() => _HomeShellState();
}

class _HomeShellState extends State<HomeShell> {
  late final Future<AppData> _data = loadAppData();
  int _index = 0;

  static final _lensGlyph = pi.Glyph([
    const pi.GlyphCircle(12, 12, 8.6),
    const pi.GlyphCircle(12, 12, 3.4),
  ]);
  static final _cameraGlyph = pi.Glyph([
    const pi.GlyphBox(2.5, 7, 21.5, 20, 3),
    const pi.GlyphCircle(12, 13.5, 4.2),
    const pi.GlyphBox(8.5, 3.4, 15.5, 6.8, 1.2),
  ]);
  static final _accGlyph = pi.Glyph([
    const pi.GlyphBox(3, 3, 10.6, 10.6, 2.6),
    const pi.GlyphBox(13.4, 3, 21, 10.6, 2.6),
    const pi.GlyphBox(3, 13.4, 10.6, 21, 2.6),
    const pi.GlyphBox(13.4, 13.4, 21, 21, 2.6),
  ]);
  static final _manualGlyph = pi.Glyph([
    const pi.GlyphBox(4, 2, 20, 22, 3),
    const pi.GlyphBox(8, 8.5, 16, 9.8, 0.6),
    const pi.GlyphBox(8, 12, 16, 13.3, 0.6),
    const pi.GlyphBox(8, 15.5, 13, 16.8, 0.6),
  ]);

  @override
  Widget build(BuildContext context) {
    final destinations = [
      p.NavigationDockDestination(glyph: _lensGlyph, label: '镜头'),
      p.NavigationDockDestination(glyph: _cameraGlyph, label: '相机'),
      p.NavigationDockDestination(glyph: _accGlyph, label: '配件'),
      p.NavigationDockDestination(glyph: _manualGlyph, label: '说明书'),
      p.NavigationDockDestination(glyph: pi.Glyphs.more, label: '更多'),
    ];

    return Stack(
      children: [
        Positioned.fill(
          child: FutureBuilder<AppData>(
            future: _data,
            builder: (context, snapshot) {
              final data = snapshot.data;
              if (data == null) {
                return const Center(child: Text('载入资料库…'));
              }
              final actions = [
                ThemeModeButton(
                  mode: widget.themeMode,
                  onChanged: widget.onThemeModeChanged,
                ),
                const SizedBox(width: 8),
              ];
              return IndexedStack(
                index: _index,
                children: [
                  LensPage(data: data, actions: actions),
                  CameraPage(data: data, actions: actions),
                  AccPage(data: data, actions: actions),
                  ManualPage(data: data, actions: actions),
                  MorePage(data: data, actions: actions),
                ],
              );
            },
          ),
        ),
        Positioned(
          left: 0,
          right: 0,
          bottom: 0,
          child: p.NavigationDock(
            destinations: destinations,
            selectedIndex: _index,
            onSelected: (value) => setState(() => _index = value),
          ),
        ),
      ],
    );
  }
}

