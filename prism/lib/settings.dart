import 'package:flutter/foundation.dart';
import 'package:prism_ui/prism_ui.dart' as p;
import 'package:shared_preferences/shared_preferences.dart';

class AppSettings {
  const AppSettings({
    this.mode = p.ThemeMode.system,
    this.style = p.ColorStyle.vivid,
    this.glass = p.LiquidGlassQuality.standard,
  });

  final p.ThemeMode mode;
  final p.ColorStyle style;

  /// null 表示关闭液态玻璃。
  final p.LiquidGlassQuality? glass;

  AppSettings copyWith({
    p.ThemeMode? mode,
    p.ColorStyle? style,
    p.LiquidGlassQuality? glass,
    bool glassOff = false,
  }) => AppSettings(
    mode: mode ?? this.mode,
    style: style ?? this.style,
    glass: glassOff ? null : (glass ?? this.glass),
  );
}

final settingsNotifier = ValueNotifier<AppSettings>(const AppSettings());

String modeString(p.ThemeMode mode) => switch (mode) {
  p.ThemeMode.light => 'light',
  p.ThemeMode.dark => 'dark',
  p.ThemeMode.system => 'system',
};

String glassString(p.LiquidGlassQuality? quality) => switch (quality) {
  null => 'none',
  p.LiquidGlassQuality.ultra => 'ultra',
  p.LiquidGlassQuality.standard => 'standard',
};

Future<void> loadSettings() async {
  final prefs = await SharedPreferences.getInstance();
  final mode = switch (prefs.getString('themeMode')) {
    'light' => p.ThemeMode.light,
    'dark' => p.ThemeMode.dark,
    _ => p.ThemeMode.system,
  };
  final style = p.ColorStyle.values.firstWhere(
    (value) => value.name == prefs.getString('themeStyle'),
    orElse: () => p.ColorStyle.vivid,
  );
  final glass = switch (prefs.getString('liquidGlass')) {
    'none' => null,
    'ultra' => p.LiquidGlassQuality.ultra,
    _ => p.LiquidGlassQuality.standard,
  };
  settingsNotifier.value = AppSettings(mode: mode, style: style, glass: glass);
}

Future<void> persistSettings() async {
  final prefs = await SharedPreferences.getInstance();
  final settings = settingsNotifier.value;
  await prefs.setString('themeMode', modeString(settings.mode));
  await prefs.setString('themeStyle', settings.style.name);
  await prefs.setString('liquidGlass', glassString(settings.glass));
}

void updateSettings(AppSettings settings) {
  settingsNotifier.value = settings;
  persistSettings();
}

const styleLabels = <p.ColorStyle, String>{
  p.ColorStyle.vivid: '鲜明',
  p.ColorStyle.tinted: '着色',
  p.ColorStyle.soft: '柔和',
  p.ColorStyle.monochrome: '单色',
};

/// 关闭档用 null 表示。
const glassOptions = <(p.LiquidGlassQuality?, String)>[
  (null, '关闭'),
  (p.LiquidGlassQuality.standard, '标准'),
  (p.LiquidGlassQuality.ultra, '极致'),
];

String modeLabel(p.ThemeMode mode) => switch (mode) {
  p.ThemeMode.light => '浅色',
  p.ThemeMode.dark => '深色',
  p.ThemeMode.system => '跟随系统',
};
