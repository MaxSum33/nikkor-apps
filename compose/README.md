# 尼康 F 卡口资料库 · Android 原生版

把 `NikonF-源码交接.zip` 里的**整站**（5 个页面）移植成原生 Android App：数据来自网站自己的构建产物，UI 全部用 Jetpack Compose 重写，不套 WebView。

![镜头页](screenshots/01-镜头-列表.png)

## 成品

| 项目 | 值 |
| --- | --- |
| APK | `尼康F卡口资料库.apk`（33.5 MB，debug 签名，可直接安装） |
| 包名 | `com.nikkor.fmount` |
| minSdk / targetSdk | 31 / 37 |
| 技术栈 | Kotlin 2.5.0 · Compose BOM 2026.12.00 · Material 3 · AGP 9.5.3 · Gradle 9.6.0 |

```powershell
adb install -r "尼康F卡口资料库.apk"
adb shell am start -n com.nikkor.fmount/.MainActivity
```

## 对齐网站的五页结构

站点的固定导航「镜头 / 相机 / 配件 / 说明书 / 更多」原样搬到顶部深色栏（黄色胶囊为当前页），每页的二级标签也一一对应：

| 页面 | 数据量 | App 里的二级标签 / 功能 |
| --- | --- | --- |
| **镜头** | 原厂 386 · 副厂 170 · 设计师 32 | 原厂 / 副厂 / 设计师；列表 + 表格双视图；11 维筛选；排序；详情（含序列号区间、配件表、稀有度）；CSV 导出 |
| **相机** | 尼康 93 · 副厂 22 · 水下 6 · IX 2 | 机身表 / 时间线 / 可靠性 / 副厂与特殊；系列·类型·卡口·年份筛选；排序；Gantt 时间线；详情含子型号、卡口兼容矩阵、已知问题、原厂配件、说明书/评测链接 |
| **配件** | 123 台机身 · 376 种配件 | 按机身 / 按配件；系列·类型筛选；机身→按类型分组的配件清单；配件→适用机型名单 |
| **说明书** | 相机 121 · 配件 122 | 相机 / 配件；搜索；点击跳转尼康官方或 Butkus |
| **更多** | 千夜一夜 99 期 · 更新日志 64 版 | 评测链接 / 一千零一夜 / 更新日志；评测可「只看有链接」，夜话带导读与原文链接 |

## 构建流程（与网站一致的那一套）

App 的 assets 不是手写的，而是**跑网站自己的构建脚本**之后再转换，保证数据与网站同源：

```powershell
# 1. 网站构建（交接包内）
cd NikonF-源码交接\nikkor_f
python -m pip install openpyxl
python build_cams.py      # data/cam_data.json  （相机 93+22+6+2、配件树 958 条）
python build_tp.py        # data/tp_data.json    （副厂镜头 170）
python build_pages.py     # pwa/index.html cameras.html acc.html manuals.html more.html

# 2. 转成 App assets（本工程 tools/build_assets.py）
python tools/build_assets.py --site ..\NikonF-源码交接\nikkor_f

# 3. 构建 APK
$env:JAVA_HOME='C:\Program Files\Java\jdk-17'
.\gradlew.bat assembleDebug
```

转换结果（`app/src/main/assets/`）：

| 文件 | 内容 |
| --- | --- |
| `lenses.json` | 434 KB · NK 386 / TK 170 / DS 32 |
| `cameras.json` | 284 KB · 机身 + 系列色 + 卡口矩阵 + ratings |
| `acc.json` | 158 KB · 机身 123 / 配件 376 |
| `manuals.json` | 26 KB · 相机 121 / 配件 122 |
| `more.json` | 104 KB · 评测 / 夜话 99 / 日志 64 |

`build_assets.py` 里做了三件事：括号配对截取页面里的 `const DATA`、把 JS 对象字面量转成 JSON、把 HTML 片段（夜话、更新日志）正则抽成结构体。

## 视觉

与站点 `glass.css` 同源：

- 头部 `#101216` + 3px 尼康黄 `#f2c200` 分隔线；导航为白色 10% 透明胶囊，当前页黄色胶囊 + 黑字
- 正文底色 `#f4f5f7`、白色卡片、`rgba(16,24,40,.08)` 发丝线
- 相机系列色直接读 `SERIES_COLOR`：专业F系 `#1f4a73`、尼柯玛特 `#8b6f47`、手动紧凑 `#4a86c5`、自动胶片 `#2f6ba8`、数码DX `#c19a6b`、数码FX `#a8825a`
- 镜头世代色沿用 `GEN_COLOR` 11 色

## 与网站的差异（有意为之）

1. 宽表格 → 移动端列表卡片；镜头页与相机页保留可横滑的**表格/时间线**视图替代桌面宽表
2. 二级/三级抽屉 → 底部弹层（手机更顺手）；筛选侧栏 → 筛选弹层
3. 无 PWA / Service Worker（原生 App 本身可离线，数据打进 assets）
4. 站点右下角的深色模式开关**尚未移植**（这是目前唯一未对齐的站点特性）

## 工程结构

```
nikkor-f-android/
├─ 尼康F卡口资料库.apk
├─ tools/build_assets.py            # 网站构建产物 → App assets
├─ app/src/main/assets/*.json       # 5 个页面的数据
└─ app/src/main/kotlin/com/nikkor/fmount/
   ├─ MainActivity.kt               # 五页路由 + 主题
   ├─ data/Lens.kt                  # 镜头模型 / 解析
   ├─ data/SiteData.kt              # 相机 / 配件 / 说明书 / 更多 模型与解析
   └─ ui/
      ├─ SiteHeader.kt              # 深色头部 + 五页导航 + 二级标签
      ├─ LensTableScreen.kt         # 镜头页（列表/表格/统计条）
      ├─ Sheets.kt                  # 镜头筛选 / 详情 / 设计师
      ├─ CameraScreen.kt            # 相机页（四标签 + 详情）
      ├─ AccScreen.kt               # 配件页（树 / 清单）
      ├─ ManualScreen.kt            # 说明书页
      ├─ MoreScreen.kt              # 更多页（评测/夜话/日志）
      └─ CsvExport.kt               # 21 列 CSV 导出
```

## 截图

| 镜头 | 相机 · 机身表 | 相机 · 时间线 |
| --- | --- | --- |
| ![](screenshots/01-镜头-列表.png) | ![](screenshots/02-相机-机身表.png) | ![](screenshots/03-相机-时间线.png) |

| 相机 · 可靠性 | 相机 · 副厂与特殊 | 相机详情 |
| --- | --- | --- |
| ![](screenshots/04-相机-可靠性.png) | ![](screenshots/05-相机-副厂与特殊.png) | ![](screenshots/06-相机-详情.png) |

| 配件 · 按机身 | 配件 · 按配件 | 说明书 |
| --- | --- | --- |
| ![](screenshots/07-配件-按机身.png) | ![](screenshots/08-配件-按配件.png) | ![](screenshots/09-说明书.png) |

| 更多 · 评测 | 更多 · 一千零一夜 | 更多 · 更新日志 |
| --- | --- | --- |
| ![](screenshots/10-更多-评测.png) | ![](screenshots/11-更多-千夜一夜.png) | ![](screenshots/12-更多-更新日志.png) |
