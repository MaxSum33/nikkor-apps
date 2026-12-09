/// 应用自身的版本信息。
///
/// 发布新版本时同步修改这里、`pubspec.yaml` 的 `version`，并在 [appChangelog]
/// 顶部插入一条记录。
const String appVersion = '1.0.0';
const int appBuild = 1;
const String appReleaseDate = '2026-12-09';

class AppChange {
  const AppChange({
    required this.version,
    required this.date,
    required this.title,
    required this.items,
    this.current = false,
  });

  final String version;
  final String date;
  final String title;
  final List<String> items;
  final bool current;
}

/// 应用更新日志（与网站 beta 版更新日志并列显示）。
const List<AppChange> appChangelog = [
  AppChange(
    version: '1.0.0',
    date: appReleaseDate,
    current: true,
    title: 'Prism 版首发：Flutter + prism_ui 重做界面',
    items: [
      '界面改用 FlClash 同源的 prism_ui 设计系统：液态玻璃、连续圆角、NavigationDock',
      '新增深色模式：跟随系统 / 浅色 / 深色，选择持久化',
      '五页结构对齐网站：镜头 / 相机 / 配件 / 说明书 / 更多',
      '镜头页完整筛选：世代、类型、定位、品牌、AF、VR、金圈、光圈精确值、焦距区间、重量区间、滤镜口径区间、发布年份区间',
      '相机页含机身表、时间线、可靠性、副厂四段与详情抽屉',
      '配件页支持按机身与按配件两种视图',
      '说明书、评测、一千零一夜、更新日志全部接入',
    ],
  ),
];
