# 尼康 F 卡口资料库 · 两个客户端

同一套站点数据，两种原生实现，分别放在两个分支：

| 分支 | 应用 | 技术栈 | 包名 | 许可 |
| --- | --- | --- | --- | --- |
| `compose` | 尼康F卡口资料库 | Kotlin + Jetpack Compose | `com.nikkor.fmount` | 待定 |
| `prism` | 尼康F卡口资料库 Prism | Flutter + prism_ui | `com.nikkor.fmount.prism` | GPL-3.0 |

切换：`git checkout compose` / `git checkout prism`。

两个分支共享：同一份 `assets/data/*.json`（由网站构建产物转换）、同样的五页结构与更新日志规范。
