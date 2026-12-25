<div align="center">

<img src="docs/icon.png" width="112" alt="二课助手图标">

# 二课助手 · Miuix / COUI 双界面版

山东科技大学「第二课堂」平台的第三方 Android 客户端
Jetpack Compose 重写，Miuix（HyperOS）与 COUI（ColorOS 17）双界面可切换

[![Release](https://img.shields.io/github/v/release/ZZJZY/sdust-secondlesson-miuix?label=release&color=0B8F6A)](https://github.com/ZZJZY/sdust-secondlesson-miuix/releases)
[![Stars](https://img.shields.io/github/stars/ZZJZY/sdust-secondlesson-miuix?label=stars&color=0B8F6A)](https://github.com/ZZJZY/sdust-secondlesson-miuix/stargazers)
[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.5.0-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Miuix](https://img.shields.io/badge/Miuix-0.9.5--rc06-FF6900)](https://github.com/compose-miuix-ui/miuix)
[![COUI](https://img.shields.io/badge/COUI-2.3.0-FF6A00)](https://github.com/suqi8/COUI)
[![License](https://img.shields.io/github/license/ZZJZY/sdust-secondlesson-miuix?label=license)](LICENSE)

[下载 3.1.1](https://github.com/ZZJZY/sdust-secondlesson-miuix/releases/tag/v3.1.1) · [给它点个 Star](https://github.com/ZZJZY/sdust-secondlesson-miuix/stargazers) · [与原版的区别](#与原版的区别) · [构建](#构建) · [自定义脚本](docs/SCRIPTS.md)

</div>

> 本项目为个人学习与便利性项目，与山东科技大学官方无关，未获官方授权。请遵守学校平台使用规定，仅用于本人账号。

## 简介

二课助手用于查询和报名山东科技大学「第二课堂」活动，并提供签到码、学时统计、活动收藏等便捷功能。

本项目在 Miuix 版基础上加入 **COUI 2.3.0（ColorOS 17 风格）**：同一个 APK 内置 Miuix 与 COUI 两套组件库，可在设置中切换，重启生效。3.x 双界面版为当前正式主线，从 `main` 分支发布。

应用包名为 `com.sdust.erke.miuix`，可与原版二课助手同时安装。

## 界面风格

| 模式 | 说明 |
| --- | --- |
| 自动 | OPPO / realme / 一加默认 COUI，其他厂商默认 MIUIX |
| MIUIX | Miuix 0.9.5，HyperOS 风格，保留 OS4 液态玻璃 |
| COUI | COUI 2.3.0，ColorOS 17 风格，使用材质模糊替代玻璃 |

入口：设置 → 外观与主题 → 界面风格（切换后重启应用生效）。

## 功能

**账号与网络**
- CAS 统一身份认证登录，账号密码本地保存
- 校外/流量环境下的 webVPN 登录、Cookie 同步与到期前静默续期
- 活动附件在 webVPN 模式下自动改写地址并携带会话，校外也可预览、下载

**活动**
- 活动广场：关键词、种类、状态、学院、学时、时间范围筛选与排序；单选「思想政治与道德修养」时可过滤限定到班级的团日活动/团课（置灰并排到列表末尾）
- 活动详情：完整信息、报名/活动时间倒计时、刷新、附件预览与下载
- 报名、取消报名（可填原因），报名结果通知与应用内消息中心
- 本地收藏活动，收藏列表随账号保存在本机
- 一键创建系统日历日程：报名开始与活动开始提醒

**签到与统计**
- 出示本人签到/签退二维码，每 8 秒刷新，使用服务器时间生成
- 未签到 / 已签到 / 已签退状态实时提示，可手动刷新回执
- 我的学时总览与各类别「已获 / 要求」明细

**外观与体验**
- Miuix / COUI 双界面，按机型自动选择，也可手动切换
- 深色模式与四种强调色
- MIUIX：OS4 液态玻璃，作用于悬浮底栏、对话框与设置面板（Android 13+，可关闭）
- COUI：ColorOS 17 材质模糊，作用于对话框、底部面板与悬浮底栏（Android 13+）
- 外观与主题页：界面风格、深色模式、主题色、悬浮底栏、背景模糊与材质效果
- 后台保活引导、调试与崩溃日志查看

**实用工具**
- 关于页手动检查更新：从 GitHub Release 获取最新版本，展示更新日志并下载 APK
- 开发者选项：关于页连点版本号 7 次解锁，可启用自定义 JavaScript 脚本（详见 [docs/SCRIPTS.md](docs/SCRIPTS.md)），并可将活动广场全部活动与详情导出为 JSON 文件

## 与原版的区别

本项目 fork 自 [a1544676809/sdust-secondlesson](https://github.com/a1544676809/sdust-secondlesson)。

| 维度 | 上游原版 | 本分支 |
| --- | --- | --- |
| 界面实现 | Android View / XML | Jetpack Compose，全部界面 Kotlin 重写 |
| 设计语言 | Material 组件 | Miuix 0.9.5 + COUI 2.3.0 双风格，可切换 |
| 材质效果 | 无 | MIUIX 用 OS4 玻璃，COUI 用 ColorOS 17 材质模糊 |
| 包名 | `com.sdust.erke` | `com.sdust.erke.miuix`，可与原版共存 |
| 业务逻辑 | Java | 保留 Java，按 Compose 结构重新组织 |
| 构建工具链 | AGP 8.4.1 / Gradle 8 / compileSdk 34 | AGP 9.5.3 / Kotlin 2.5.0 / Gradle 9.9.4 / compileSdk 37.2 |
| webVPN 附件 | 附件按直连地址加载，校外不可用 | 附件地址自动改写为 webVPN 路径，校外可用 |
| 检查更新 | 无 | 关于页手动检查 GitHub Release，可查看日志并下载 |
| 开发者工具 | 无 | 开发者选项与自定义 JavaScript 脚本 |
| 附加功能 | — | 活动收藏、系统日历日程、调试日志、关于与开源致谢页 |
| 发布方式 | 源码构建 | GitHub Release 提供签名 APK |

原 UI（XML）版本仍保留在 [`main-legacy`](https://github.com/ZZJZY/sdust-secondlesson-miuix/tree/main-legacy) 分支。

## 修复的上游问题

在保留上游业务逻辑的基础上，修复了以下从上游继承的问题：

- **校外首次登录重试失败**：CAS 已有登录态时，GET 登录页会直接 302 并带上 ticket；上游只从 POST 响应取 ticket，导致先登录 webVPN 再重试时必然失败。现改为先从 302 Location 或页面中提取 ticket，再回退到账号密码登录。
- **webVPN 下活动附件无法预览/下载**：上游附件使用直连地址，校外经 webVPN 访问时无法加载。现按网瑞达规则把附件地址改写为 webVPN 路径（AES-128-CFB 编码 host），并在预览/下载时携带 webVPN Cookie 与 Referer。
- **打卡记录时间显示为原始时间戳**：服务器返回的秒/毫秒时间戳或格式化字符串，现统一显示为 `yyyy-MM-dd HH:mm`，不再直接显示数字。

## 下载

- **3.1.1 正式版**：[v3.1.1](https://github.com/ZZJZY/sdust-secondlesson-miuix/releases/tag/v3.1.1)，资产 `erke-miuix-3.1.1-release.apk`
- 2.x、3.0.x 及 3.1.0 历史版本见 [Releases](https://github.com/ZZJZY/sdust-secondlesson-miuix/releases)
- versionCode 53，可直接覆盖 2.x 与 3.0.x / 3.1.0 安装（使用同一 release 签名）
- 材质模糊需要 Android 13+ 且支持 Runtime Shader，不支持的设备自动回退为不透明样式
- 若曾安装 debug 签名版本，需要先卸载

## 构建

环境要求：

- JDK 17
- Android SDK Platform 37.2（配合 `compileSdkMinor 2`）与 Build-Tools 37.0.0
- Gradle 9.6 及以上（本项目使用 9.9.4）

```bash
# Debug
gradle assembleDebug      # app/build/outputs/apk/debug/app-debug.apk

# Release（需本地签名配置）
gradle assembleRelease    # app/build/outputs/apk/release/app-release.apk
```

项目通过 `android.builtInKotlin=false` + `android.newDsl=false` 使用外部 Kotlin Gradle 插件 2.5.0（AGP 9 内置 Kotlin 版本较旧，无法读取 Miuix/COUI 的 2.4+ 字节码）。

COUI 2.3.0 与 Miuix 0.9.5-rc06 均依赖 `material-color-utilities` 6.1.0，已不再需要强制固定 5.0.0。

### Release 签名

仓库不包含签名密钥。在项目根目录创建 `keystore.properties`（已被 `.gitignore` 忽略）：

```properties
storeFile=keystore/release.jks
storePassword=你的store密码
keyAlias=你的别名
keyPassword=你的key密码
```

并放置对应的 `.jks` 文件。没有该文件时 `assembleRelease` 会产出未签名包。

## 分支说明

| 分支 | 内容 |
| --- | --- |
| `main` | 3.x 双界面（Miuix / COUI）正式线 |
| `feat/coui-adaptation` | 3.x 双界面开发分支，已合并入 `main` |
| `main-legacy` | 原 UI 版本（AGP 8 / XML）的最后一版，仅保留 |
| `miuix-refactor` | Miuix 重构开发分支 |

## 技术栈

- Kotlin 2.5.0、Jetpack Compose（Compose 1.13.0）
- Miuix 0.9.5-rc06：HyperOS 风格组件、Symbol 图标、Blur 与 Glass 材质
- COUI 2.3.0：ColorOS 17 风格组件、图标与材质模糊
- material-color-utilities 6.1.0
- ZXing 3.5.4：签到二维码生成
- Rhino 1.9.3：开发者选项中的 JavaScript 脚本引擎
- AGP 9.5.3、Gradle 9.9.4、compileSdk 37.2、minSdk 26

## 开源致谢

二课助手的诞生离不开 [sdust-secondlesson](https://github.com/a1544676809/sdust-secondlesson) 开放源代码项目以及其他开放源代码软件：

- [Miuix](https://github.com/compose-miuix-ui/miuix) — Apache-2.0
- [COUI](https://github.com/suqi8/COUI) — Apache-2.0
- [material-color-utilities](https://github.com/material-foundation/material-color-utilities) — Apache-2.0
- [Jetpack Compose / Compose Multiplatform](https://www.jetbrains.com/compose-multiplatform/) — Apache-2.0
- [AndroidX](https://developer.android.com/jetpack/androidx) — Apache-2.0
- [Kotlin / kotlinx.coroutines](https://kotlinlang.org) — Apache-2.0
- [ZXing](https://github.com/zxing/zxing) — Apache-2.0
- [Rhino](https://github.com/mozilla/rhino) — MPL-2.0
