import 'package:flutter/widgets.dart';
import 'package:prism_ui/prism_ui.dart' as p;

/// 尼康黄作为唯一色种，vivid 风格最接近站点强调色。
const Color kSeed = Color(0xFFF2C200);

p.ThemeData prismThemeOf(
  Brightness brightness, {
  p.ColorStyle style = p.ColorStyle.vivid,
}) => p.ThemeData(
  colorScheme: p.ColorScheme.fromSeed(
    seedColor: kSeed,
    brightness: brightness,
    style: style,
  ),
);

p.ThemeMode themeModeFrom(String? value) => switch (value) {
  'light' => p.ThemeMode.light,
  'dark' => p.ThemeMode.dark,
  _ => p.ThemeMode.system,
};

String themeModeKey(p.ThemeMode mode) => switch (mode) {
  p.ThemeMode.light => 'light',
  p.ThemeMode.dark => 'dark',
  p.ThemeMode.system => 'system',
};

String themeModeLabel(p.ThemeMode mode) => switch (mode) {
  p.ThemeMode.light => '浅色',
  p.ThemeMode.dark => '深色',
  p.ThemeMode.system => '跟随系统',
};
