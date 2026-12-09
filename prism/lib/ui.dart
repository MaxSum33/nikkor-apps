import 'package:flutter/widgets.dart';
import 'package:prism_ui/icons/icons.dart' as pi;
import 'package:prism_ui/prism_ui.dart' as p;
import 'package:url_launcher/url_launcher.dart';

import 'theme.dart';

/// 设计系统自带组件需要的少量文案。
class ZhUiLocalizations extends p.UiLocalizations {
  ZhUiLocalizations();

  @override
  String get back => '返回';
  @override
  String get cancel => '取消';
  @override
  String get clearSearch => '清除搜索';
  @override
  String get close => '关闭';
  @override
  String get copy => '复制';
  @override
  String get cut => '剪切';
  @override
  String get dialog => '对话框';
  @override
  String get hidePassword => '隐藏密码';
  @override
  String get more => '更多';
  @override
  String get noSearchResults => '没有匹配的结果';
  @override
  String get paste => '粘贴';
  @override
  String get reset => '重置';
  @override
  String get search => '搜索';
  @override
  String get select => '选择';
  @override
  String get selectAll => '全选';
  @override
  String get showLess => '收起';
  @override
  String get showMore => '展开';
  @override
  String get showPassword => '显示密码';
  @override
  String get sort => '排序';
  @override
  String get submit => '确定';
}

class UiL10nDelegate extends LocalizationsDelegate<p.UiLocalizations> {
  const UiL10nDelegate();

  @override
  bool isSupported(Locale locale) => true;

  @override
  Future<p.UiLocalizations> load(Locale locale) async =>
      ZhUiLocalizations();

  @override
  bool shouldReload(covariant LocalizationsDelegate<dynamic> old) => false;
}

/// 深/浅色切换按钮：显示当前外观，点开是三选一。
class ThemeModeButton extends StatelessWidget {
  const ThemeModeButton({
    super.key,
    required this.mode,
    required this.onChanged,
  });

  final p.ThemeMode mode;
  final ValueChanged<p.ThemeMode> onChanged;

  @override
  Widget build(BuildContext context) {
    final scheme = p.ColorScheme.of(context);
    return p.Card(
      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 6),
      onPressed: () => _openPicker(context),
      child: Row(
        mainAxisSize: MainAxisSize.min,
        children: [
          pi.GlyphIcon(
            pi.Glyph(const [pi.GlyphCircle(12, 12, 6)]),
            size: 14,
            color: scheme.primary,
          ),
          const SizedBox(width: 5),
          Text(
            themeModeLabel(mode),
            style: TextStyle(fontSize: 12, color: scheme.onSurface),
          ),
        ],
      ),
    );
  }

  Future<void> _openPicker(BuildContext context) async {
    await p.showSheet<void>(
      context: context,
      builder: (sheetContext) => SafeArea(
        top: false,
        child: Padding(
          padding: const EdgeInsets.fromLTRB(16, 8, 16, 20),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              Padding(
                padding: const EdgeInsets.only(left: 4, bottom: 10, top: 6),
                child: Text(
                  '外观',
                  style: TextStyle(
                    fontSize: 17,
                    fontWeight: FontWeight.w600,
                    color: p.ColorScheme.of(sheetContext).onSurface,
                  ),
                ),
              ),
              for (final option in p.ThemeMode.values)
                Padding(
                  padding: const EdgeInsets.only(bottom: 6),
                  child: p.Card(
                    onPressed: () {
                      onChanged(option);
                      Navigator.of(sheetContext).maybePop();
                    },
                    child: p.ListRow(
                      title: Text(themeModeLabel(option)),
                      trailing: option == mode
                          ? pi.GlyphIcon(
                              pi.Glyphs.check,
                              size: 18,
                              color: p.ColorScheme.of(sheetContext).primary,
                            )
                          : null,
                    ),
                  ),
                ),
            ],
          ),
        ),
      ),
    );
  }
}

/// 小圆点 + 标签，用于世代/画幅这类徽标。
class DotTag extends StatelessWidget {
  const DotTag({
    super.key,
    required this.text,
    this.color,
    this.background,
  });

  final String text;
  final Color? color;
  final Color? background;

  @override
  Widget build(BuildContext context) {
    final scheme = p.ColorScheme.of(context);
    final fg = color ?? scheme.onSurfaceVariant;
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 1.5),
      decoration: BoxDecoration(
        color: background ?? fg.withValues(alpha: 0.12),
        borderRadius: BorderRadius.circular(4),
      ),
      child: Text(
        text,
        style: TextStyle(
          fontSize: 10.5,
          fontWeight: FontWeight.w600,
          color: fg,
        ),
      ),
    );
  }
}

class KvRow extends StatelessWidget {
  const KvRow({super.key, required this.label, required this.value});

  final String label;
  final String value;

  @override
  Widget build(BuildContext context) {
    if (value.isEmpty || value == '—') return const SizedBox.shrink();
    final scheme = p.ColorScheme.of(context);
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 4),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          SizedBox(
            width: 96,
            child: Text(
              label,
              style: TextStyle(fontSize: 12.5, color: scheme.onSurfaceVariant),
            ),
          ),
          Expanded(
            child: Text(
              value,
              style: TextStyle(fontSize: 12.5, color: scheme.onSurface),
            ),
          ),
        ],
      ),
    );
  }
}

class SectionTitle extends StatelessWidget {
  const SectionTitle(this.text, {super.key});

  final String text;

  @override
  Widget build(BuildContext context) {
    final scheme = p.ColorScheme.of(context);
    return Padding(
      padding: const EdgeInsets.fromLTRB(4, 16, 4, 6),
      child: Text(
        text,
        style: TextStyle(
          fontSize: 11,
          fontWeight: FontWeight.w700,
          letterSpacing: 0.8,
          color: scheme.onSurfaceVariant,
        ),
      ),
    );
  }
}

/// 详情/筛选这类弹层的外壳。
class SheetBody extends StatelessWidget {
  const SheetBody({
    super.key,
    required this.title,
    required this.child,
    this.subtitle,
  });

  final String title;
  final String? subtitle;
  final Widget child;

  @override
  Widget build(BuildContext context) {
    final scheme = p.ColorScheme.of(context);
    return SafeArea(
      top: false,
      child: ConstrainedBox(
        constraints: BoxConstraints(
          maxHeight: MediaQuery.sizeOf(context).height * 0.82,
        ),
        child: Padding(
          padding: const EdgeInsets.fromLTRB(18, 6, 18, 18),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(
                title,
                style: TextStyle(
                  fontSize: 18,
                  fontWeight: FontWeight.w700,
                  color: scheme.onSurface,
                ),
              ),
              if (subtitle != null)
                Padding(
                  padding: const EdgeInsets.only(top: 3),
                  child: Text(
                    subtitle!,
                    style: TextStyle(
                      fontSize: 12,
                      color: scheme.onSurfaceVariant,
                    ),
                  ),
                ),
              const SizedBox(height: 10),
              Flexible(child: SingleChildScrollView(child: child)),
            ],
          ),
        ),
      ),
    );
  }
}

Widget kvList(List<Widget> rows) => Column(
  crossAxisAlignment: CrossAxisAlignment.start,
  children: rows,
);

String stars(int count, [int max = 5]) =>
    '★' * count.clamp(0, max) + '☆' * (max - count).clamp(0, max);

Future<void> openUrl(String url) async {
  if (url.isEmpty) return;
  final uri = Uri.tryParse(url);
  if (uri == null) return;
  await launchUrl(uri, mode: LaunchMode.externalApplication);
}


/// 页面外壳：顶栏 + 内容 + 为底部 Dock 预留空间。
class PageFrame extends StatelessWidget {
  const PageFrame({
    super.key,
    required this.title,
    required this.child,
    this.actions = const [],
  });

  final String title;
  final Widget child;
  final List<Widget> actions;

  @override
  Widget build(BuildContext context) {
    final scheme = p.ColorScheme.of(context);
    return p.Surface(
      color: scheme.surface,
      child: Column(
        children: [
          SafeArea(
            bottom: false,
            child: p.AppBar(title: Text(title), actions: actions),
          ),
          Expanded(child: child),
          SizedBox(height: p.NavigationDock.insetOf(context)),
        ],
      ),
    );
  }
}

/// 列表里的一行：Card 包 ListRow。
class ListRowCard extends StatelessWidget {
  const ListRowCard({
    super.key,
    required this.title,
    this.subtitle,
    this.trailing,
    this.onPressed,
    this.leading,
  });

  final Widget title;
  final Widget? subtitle;
  final Widget? trailing;
  final Widget? leading;
  final VoidCallback? onPressed;

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 4),
      child: p.Card(
        padding: EdgeInsets.zero,
        onPressed: onPressed,
        child: p.ListRow(
          title: title,
          subtitle: subtitle,
          trailing: trailing,
          leading: leading,
        ),
      ),
    );
  }
}

