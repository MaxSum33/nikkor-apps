# Changelog · 尼康F卡口资料库 Prism（Flutter）

本文件记录 **Prism 版应用**的版本变化；网站数据（镜头/相机/配件等）的 beta 版本记录仍在应用内「更多 → 更新日志」中与网站历史一起展示。

## 1.0.0 — 2026-12-09（当前）

首次公开发布（GPL-3.0）。

- 界面改用 prism_ui 设计系统：液态玻璃、连续圆角、NavigationDock、iOS 风格弹层
- 深色模式：跟随系统 / 浅色 / 深色，选择写入 SharedPreferences
- 五页结构：镜头 / 相机 / 配件 / 说明书 / 更多
- 镜头完整筛选：世代、类型、定位、品牌、AF/VR/金圈、光圈精确值、焦距区间、重量区间、滤镜口径区间、发布年份区间
- 相机：机身表 / 时间线 / 可靠性 / 副厂，详情含子型号、卡口兼容矩阵、已知问题、原厂配件
- 配件：按机身 123 台 / 按配件 376 种
- 说明书：相机 121 份 / 配件 122 份，外链打开
- 更多：独立评测、一千零一夜 99 期、网站更新日志 64 版
- 数据与 Compose 版同源（网站构建产物转换）

## 版本号规则

- 语义化版本 `MAJOR.MINOR.PATCH`，Android versionCode 用 `+N`（Flutter `version` 字段）
- 每次发布：更新 `pubspec.yaml` 的 `version`、`lib/version.dart` 的 `appVersion/appBuild/appReleaseDate`，并在 `lib/version.dart` 的 `appChangelog` 顶部插入一条
