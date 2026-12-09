/// 应用自身的版本信息。
///
/// 发布新版本时同步修改这里、`pubspec.yaml` 的 `version`，并在 [appChangelog]
/// 顶部插入一条记录。**每次改动都必须补一条。**
const String appVersion = '1.2.0';
const int appBuild = 6;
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
    version: '1.2.0',
    date: '2026-12-09',
    current: true,
    title: '线上数据同步',
    items: [
      '启动时检查远端 version.json，有新版本则下载全部数据并校验后写入本地缓存',
      '无网络、404、数据不合法时静默回退：缓存优先，其次 APK 内置数据',
      '设置页显示当前数据版本（内置 / 远端版本号）',
      '数据源地址可配置：--dart-define=DATA_BASE_URL=... 覆盖默认 jsDelivr 地址',
    ],
  ),
  AppChange(
    version: '1.1.1',
    date: '2026-12-09',
    title: 'UI 层级优化',
    items: [
      '页头增加副标题：数据量、当前页签、排序方式与已筛选数量',
      '筛选条件以可删除芯片显示在页头下方，可逐项清除',
      '列表按世代/系列分组并显示组内数量；行内信息分主/次/元三档字号',
      '详情弹层顶部增加关键参数摘要（焦段/光圈/重量）',
      '空结果显示原因并提供「清空搜索与筛选」按钮；首屏改为骨架屏',
      '列表进场淡入错峰；时间线每行加系列色圆点',
      '说明书与更多页增加统计副标题',
    ],
  ),
  AppChange(
    version: '1.1.0',
    date: '2026-12-09',
    title: '所有表格默认按时间排序',
    items: [
      '镜头表默认按发布年份升序，排序下拉把「发布」提到首位',
      '相机机身表默认按推出年份升序；副厂、水下、IX 列表同样按推出年份排序',
      '配件「按机身」列表按机身推出年份排序；评测列表按机身推出/镜头发布年份排序',
      '时间线保持按发布年份升序，并新增「颜色 = 机身系列」图例',
    ],
  ),
  AppChange(
    version: '1.0.3',
    date: '2026-12-09',
    title: '更多页新增主题设置',
    items: [
      '更多 → 设置：外观模式（跟随系统/浅色/深色）',
      '配色风格：鲜明 / 着色 / 柔和 / 单色',
      '液态玻璃：关闭 / 标准 / 极致',
      '设置写入 SharedPreferences，重启保持；右上角「外观」按钮共用同一份设置',
    ],
  ),
  AppChange(
    version: '1.0.2',
    date: '2026-12-09',
    title: '布局与导航修正',
    items: [
      '列表延伸到屏幕底边，底部 Dock 叠加在上方，不再截断',
      '二级弹层标题下移，不再贴屏幕顶',
      '应用图标与 Compose 版统一（黄色底镜头矢量），minSdk 提到 31',
      '三级菜单：相机详情 → 配件详情 → 适用机型',
      '跨页跳转：配件 → 相机详情、镜头 → 设计师、设计师 → 镜头详情',
    ],
  ),
  AppChange(
    version: '1.0.1',
    date: '2026-12-09',
    title: '镜头完整筛选',
    items: [
      '新增数值区间筛选：焦距、重量、滤镜口径、发布年份',
      '最大光圈支持精确输入 + 预设芯片',
      '筛选弹层顶部实时显示匹配数量，底部按钮同步显示结果数',
      '重置按钮清空全部条件',
    ],
  ),
  AppChange(
    version: '1.0.0',
    date: '2026-12-09',
    title: 'Prism 版首发：Flutter + prism_ui 重做界面',
    items: [
      '界面改用 FlClash 同源的 prism_ui 设计系统：液态玻璃、连续圆角、NavigationDock',
      '新增深色模式：跟随系统 / 浅色 / 深色，选择持久化',
      '五页结构对齐网站：镜头 / 相机 / 配件 / 说明书 / 更多',
      '相机页含机身表、时间线、可靠性、副厂四段与详情抽屉',
      '配件页支持按机身与按配件两种视图',
      '说明书、评测、一千零一夜、更新日志全部接入',
    ],
  ),
];
