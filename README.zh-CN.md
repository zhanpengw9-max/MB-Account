<div align="center">

<img src="docs/icon.png" width="128" alt="MB Account" />

# MB Account

**Android 多账号浏览器，账号数量无上限。**

[![Release](https://github.com/XbibzOfficial777/MB-Account/actions/workflows/release.yml/badge.svg)](https://github.com/XbibzOfficial777/MB-Account/actions/workflows/release.yml)
[![Latest Release](https://img.shields.io/github/v/release/XbibzOfficial777/MB-Account?style=flat-square&color=E1061B&label=release)](https://github.com/XbibzOfficial777/MB-Account/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/XbibzOfficial777/MB-Account/total?style=flat-square&color=17171A&label=downloads)](https://github.com/XbibzOfficial777/MB-Account/releases)
[![License: MIT](https://img.shields.io/badge/license-MIT-blue?style=flat-square)](LICENSE)
[![Stars](https://img.shields.io/github/stars/XbibzOfficial777/MB-Account?style=flat-square&color=E1061B)](https://github.com/XbibzOfficial777/MB-Account/stargazers)
[![Forks](https://img.shields.io/github/forks/XbibzOfficial777/MB-Account?style=flat-square)](https://github.com/XbibzOfficial777/MB-Account/network/members)
[![Issues](https://img.shields.io/github/issues/XbibzOfficial777/MB-Account?style=flat-square)](https://github.com/XbibzOfficial777/MB-Account/issues)
[![Last Commit](https://img.shields.io/github/last-commit/XbibzOfficial777/MB-Account?style=flat-square)](https://github.com/XbibzOfficial777/MB-Account/commits/main)

[![Kotlin](https://img.shields.io/badge/Kotlin-2.5.0-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-1.13-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Material 3 Expressive](https://img.shields.io/badge/Material%203-Expressive-E1061B?style=for-the-badge&logo=materialdesign&logoColor=white)](https://m3.material.io)
[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://www.android.com)
[![Gradle](https://img.shields.io/badge/Gradle-9.9.4-02303A?style=for-the-badge&logo=gradle&logoColor=white)](https://gradle.org)
[![GitHub Actions](https://img.shields.io/badge/CI%2FCD-GitHub%20Actions-2088FF?style=for-the-badge&logo=githubactions&logoColor=white)](https://github.com/XbibzOfficial777/MB-Account/actions)

[🇬🇧 English](README.md) · [🇮🇩 Bahasa Indonesia](README.id.md) · [🇨🇳 中文](README.zh-CN.md)

[**⬇️ 下载 APK**](https://github.com/XbibzOfficial777/MB-Account/releases/latest)

<img src="docs/social-preview.png" width="820" alt="MB Account" />

</div>

---

## 简介

**MB Account** 使用命名 WebView Profile 管理网页账号。旧浏览器绑定失败时仍可能回退到共享存储，详见[审计](docs/AUDIT.md)。请仅使用测试账号。

`feasibility/dual-account` 分支的[双账号自检](docs/FEASIBILITY-TEST.md)从六款机型预设中选用两份固定配置，要求独立目录、Profile 读回校验和文档开始注入。代理验证仅覆盖出口 IP 自检页。JS 不覆盖 TLS 和传感器，WebRTC 仍可能泄漏真实 IP，尚无 VPN/TUN 防漏层。详见[实施计划](docs/IMPLEMENTATION-PLAN.md)。

采用 **Kotlin + Jetpack Compose + Material 3 Expressive** 构建，黑红配色
取自应用图标，弹簧动画流畅，并带有动态启动屏。设计轻量：依赖极少，
发布版使用 R8 全模式压缩。

> 包名：`app.mb.account` · 开发者：**Xbibz Official Technology ID**

## 功能

### 账号
- ♾️ **数量无上限** —— 单个添加，或**批量添加**（如 `账号 1` … `账号 100`）
- 编辑、复制、置顶、标签、颜色、搜索、排序（最近打开 / 名称 / 最新）
- 列表 / 网格布局，临时账号（关闭浏览器即清除数据）
- **多选 + 全选**：批量删除、批量清缓存、批量清数据
- 导出 / 导入账号列表（JSON，绝不包含 Cookie）

### 每账号浏览器
- 🔍 **智能地址栏**，如同 Chrome/Brave：输入域名直接打开，输入文字即搜索。
  默认起始页为 **Google**
- 地址建议来自该账号自己的书签与历史记录
- 每账号标签页、书签、历史、下载、页内查找
- 文件上传、摄像头/麦克风/定位权限、全屏视频、弹窗变新标签页、
  链接与图片长按菜单
- 桌面模式、网页深色化、文字大小
- 🛡️ **内置广告拦截，默认开启** —— 最新
  [uBlock Origin](https://github.com/gorhill/uBlock) 过滤列表（uAssets）+
  EasyList/EasyPrivacy，自动更新
- 🔗 链接跳转到其他应用（Telegram、WhatsApp、Instagram 等），
  可在**设置 → 禁用自动跳转到应用**中关闭
- 不离开浏览器即可快速切换账号
- 从其他应用打开链接 → 选择目标账号

### 安全与隐私
- 🔐 每账号 WebView 配置隔离（AndroidX WebKit 多配置）
- 应用锁（指纹 / PIN）、防截屏
- 禁用云备份 —— 会话永不离开设备
- 按账号或全部账号清除缓存 / 清除数据

### 设置
跟随系统/浅色/深色主题 · 动态取色 · 搜索引擎
（Google/Bing/DuckDuckGo/Brave）· 起始页 · JavaScript · Cookie ·
第三方 Cookie 等。

## 下载

签名发布版 APK 位于
[**GitHub Releases**](https://github.com/XbibzOfficial777/MB-Account/releases/latest)。
需要 Android 8.0（API 26）或更高版本。完整的会话隔离需要支持多配置的
现代 System WebView（当前设备普遍具备）；可在
**设置 → 关于 → 会话隔离** 中查看状态。

## 技术栈

| 组件 | 版本 |
|---|---|
| Kotlin | 2.5.0 |
| Jetpack Compose | BOM 2026.12.00（UI 1.13.1） |
| Material 3 Expressive | 1.5.0 |
| Android Gradle Plugin | 9.5.3（内置 Kotlin） |
| Gradle | 9.9.4 |
| AndroidX WebKit | 1.18.0 |
| compileSdk / targetSdk / minSdk | 37.1 / 36 / 26 |
| JDK | 21 |

## 架构

单模块，无重型库。单一 `Store` 管理状态（DataStore + JSON），
`BrowserSession` 以 LRU 上限管理每标签页的 WebView，
`Profiles` 负责隔离。

```
app/src/main/java/app/mb/account/
├── MainActivity.kt          # 导航、启动屏、应用锁、链接意图
├── data/
│   ├── Models.kt            # Account、Tab、Bookmark、History、Settings
│   ├── Store.kt             # 状态 + DataStore 持久化
│   └── UrlResolver.kt       # 地址栏：网址 vs 搜索
├── browser/
│   ├── Profiles.kt          # 每账号 WebView 配置、清缓存/数据
│   ├── BrowserSession.kt    # WebView、回调、下载、弹窗
│   ├── BrowserScreen.kt     # 地址栏、工具栏、标签页、页内查找
│   ├── BrowserSheets.kt     # 标签页、菜单、书签/历史、账号切换
│   └── BrowserDialogs.kt    # JS、认证、SSL、定位对话框
└── ui/
    ├── Theme.kt             # Material 3 Expressive，黑与红
    ├── SplashScreen.kt      # 动态启动屏
    ├── AccountsScreen.kt    # 账号列表 + 批量多选
    ├── AccountEditor.kt     # 添加 / 编辑 / 批量添加
    ├── SettingsScreen.kt    # 设置 + 关于
    └── AppLock.kt           # 生物识别 / PIN
```

## 构建

需要 JDK 21 与 Android SDK Platform 37.1 + Build-Tools 36.0.0。

在本分支的仓库根目录执行。

```bash
./gradlew :app:testDebugUnitTest   # 单元测试
./gradlew :app:assembleDebug       # 调试 APK
```

正式构建在 **GitHub Actions** 上运行 —— 见
[`.github/workflows/release.yml`](.github/workflows/release.yml)。

## 签名与自动发布

每次推送到 `main` 或推送 `vX.Y.Z` 标签，GitHub Actions 都会自动构建并
发布：单元测试 → 发布构建（代码压缩 + 资源压缩 + **R8 全模式**，
已签名）→ 签名验证 → 将**分 ABI 的 APK（armeabi-v7a、arm64-v8a、x86、x86_64）+ 通用 APK + AAB + SHA-256 + 更新日志**上传到 GitHub Releases。签名使用 **V2 + V3 + V4** 方案（无 V1），构建保持**零警告**（`allWarningsAsErrors`）。

签名密钥存放在 **GitHub Secrets** 中，绝不进入仓库。需要四个 Secret：

| Secret | 内容 |
|---|---|
| `KEYSTORE_BASE64` | keystore 文件（`.jks`）的单行 base64 |
| `KEYSTORE_PASSWORD` | keystore 密码 |
| `KEY_ALIAS` | 密钥别名，如 `mbaccount` |
| `KEY_PASSWORD` | 密钥密码 |

自行创建 keystore（Linux/macOS/Termux）：

```bash
keytool -genkeypair -v -keystore mb-account.jks -alias mbaccount \
  -keyalg RSA -keysize 4096 -validity 10000 \
  -dname "CN=Xbibz Official Technology ID, O=Xbibz Official Technology ID, C=ID"

base64 -w0 mb-account.jks > keystore.b64   # KEYSTORE_BASE64 取自此文件
```

然后在本仓库的 **Settings → Secrets and variables → Actions** 中填入这四项。
请妥善保管 `mb-account.jks` 及其密码 —— 后续更新必须使用同一把密钥。

版本由 `gradle.properties`（`appVersion`、`appVersionCode`）或 `vX.Y.Z`
标签决定。发布说明取自 [`CHANGELOG.md`](CHANGELOG.md)。

## 隐私

MB Account 没有服务器、没有 MB 账号、没有统计分析。所有数据
（账号列表、书签、历史、会话）只保存在你的设备上。账号导出只包含
元数据 —— 绝不包含 Cookie 或密码。

## 贡献

请阅读 [`CONTRIBUTING.md`](CONTRIBUTING.md) 与 [`AGENTS.md`](AGENTS.md)。
Bug 与功能建议请提交到 [Issues](https://github.com/XbibzOfficial777/MB-Account/issues)。
安全报告见 [`SECURITY.md`](SECURITY.md)。

## 许可证

[MIT](LICENSE) © 2026 **Xbibz Official Technology ID**

<div align="center">

**MB Account** · `app.mb.account` · Xbibz Official Technology ID

</div>
