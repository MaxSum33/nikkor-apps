# 尼康 F 卡口资料库 · Prism 版（Flutter）

用 **Flutter + [prism_ui](https://github.com/chen08209/prism_ui)** 重做的第二份客户端，界面方案与 FlClash 完全同源：
同一套 iOS 风格组件、液态玻璃、连续圆角、弹性动效与单色种主题。

与之前的 Compose 版**并行存在**，互不覆盖：

| | Compose 版 | **Prism 版（本工程）** |
| --- | --- | --- |
| 技术栈 | Kotlin + Jetpack Compose | **Flutter 3.50 + prism_ui 0.1.3** |
| 应用名 | 尼康F卡口资料库 | **尼康F卡口资料库 Prism** |
| 包名 | `com.nikkor.fmount` | **`com.nikkor.fmount.prism`** |
| APK | `尼康F卡口资料库.apk` | **`尼康F卡口资料库-Prism.apk`** |
| 外观 | 站点玻璃风格 | **prism_ui / FlClash 同款** |
| 深色模式 | 无 | **有**（跟随系统 / 浅色 / 深色，持久化） |
| 许可 | 待定 | **GPL-3.0**（prism_ui 要求） |

## 功能

底部 `NavigationDock` 五页，与网站结构一致：

- **镜头**：原厂 386 / 副厂 170 / 设计师 32；搜索、筛选（世代·类型·定位·品牌·AF·VR·金圈·光圈）、排序、详情（含序列号区间与配件表）、设计师详情
- **相机**：机身表 / 时间线 / 可靠性 / 副厂三组；系列筛选、排序、详情（子型号、卡口兼容矩阵、已知问题、原厂配件、说明书/评测链接）
- **配件**：按机身（123 台）与按配件（376 种）两种视图，详情弹层
- **说明书**：相机 121 份 / 配件 122 份，点击跳官方或 Butkus
- **更多**：独立评测、一千零一夜 99 期、更新日志 64 版

数据来自与 Compose 版相同的 `assets/data/*.json`（由网站构建产物转换而来，见 `../nikkor-f-android/tools/build_assets.py`）。

## 外观与深色模式

- 主题由**单一色种**（尼康黄 `#F2C200`）经 prism_ui 的 HCT 取色生成，`ColorStyle.vivid` 风格
- 深/浅两套主题分别生成；`PrismApp.themeMode` 控制，默认跟随系统
- 右上角「外观」按钮打开选择：**跟随系统 / 浅色 / 深色**，选择写入 `SharedPreferences`
- 液态玻璃质量使用 `LiquidGlassQuality.standard`

## 构建

环境：Flutter 3.50.2（Dart 3.14.2）、JDK 17、Android SDK 37、Gradle 9.6.0。

```powershell
$env:JAVA_HOME='C:\Program Files\Java\jdk-17'
$env:ANDROID_HOME="$env:LOCALAPPDATA\Android\Sdk"
flutter pub get
flutter build apk --release
# 产物：build\app\outputs\flutter-apk\app-release.apk
```

本机把 `android/app/build.gradle.kts` 里的 `ndkVersion` 去掉了：当前依赖都是纯 Dart/Java，不需要 NDK，
避免新 Android CLI 装不上的 NDK 28.2 阻断构建。

## 许可证（重要）

本工程**整体以 GPL-3.0 发布**，因为直接依赖 GPL-3.0 的 `prism_ui`：

- `LICENSE`：GPL-3.0 全文
- `NOTICE`：prism_ui 及其内含第三方代码（Apache-2.0 / MIT / BSD-3-Clause）的版权声明、数据来源说明
- 分发 APK 时必须**同时提供完整对应源码**；`NOTICE` 里的源码地址需替换为你实际托管的仓库

如果将来要改用 MIT / Apache-2.0 发布，必须移除 `prism_ui`，见上一轮讨论的三条路线。

## 已验证

模拟器（Android 16 / API 36）实装通过：

- **浅色**：标题「尼康 F 卡口镜头全表」、搜索框、原厂/副厂/设计师分段控件、镜头列表、底部玻璃 Dock
- **深色**：右上角「外观」→ 深色，整站暗色与尼康黄强调色同步（截图见 `screenshots/02-dark.png`）
- **主题选择**：跟随系统 / 浅色 / 深色 三选一，选择持久化到 SharedPreferences
- **页面**：相机页含机身表 / 时间线 / 可靠性 / 副厂四段；镜头详情弹层（规格、序列号、配件）

![浅色](screenshots/01-light.png)
![深色](screenshots/02-dark.png)

## 踩坑记录（换机器复现时用）

1. `prism_ui` 的图标库没有从包入口导出：`Glyph` / `GlyphIcon` / `Glyphs` 要直接 `import 'package:prism_ui/icons/icons.dart'`。
2. **必须在 `PrismApp.builder` 里包 `ViewScope(size: …, isMobile: width < 600)`**，否则 `AppBar` 里 `ViewScope._of` 空指针，整页变灰。
3. Flutter 3.50 模板强制 `ndkVersion = flutter.ndkVersion`，而旧 `sdkmanager` 装不上 NDK 28.2；改用新的 `android sdk install "ndk;28.2.13676358"` 成功（2.1 GB），随后构建通过。
4. Gradle wrapper 指到 `gradle-9.6.0-bin.zip`，复用 Compose 版已缓存的发行包，避免 Java 下载卡住。
