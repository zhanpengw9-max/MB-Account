# 手机版指纹浏览器（安卓原型）— 任务书

> 用途：自用原型。目标是在安卓手机上管理多个隔离的浏览器环境，每个环境有独立的 Cookie/存储、固定的设备指纹、可绑定的代理。
> 构建者：Devin（写代码）｜验收：saif｜实测：用户小米手机

## 1. 技术路线（已定，不要改）
- 平台：Android 原生，Kotlin，minSdk 26，targetSdk 34
- 内核：系统 WebView（原型阶段不用 GeckoView/Chromium fork）
- 环境隔离：每个环境一个独立的 WebView 数据目录（WebView.setDataDirectorySuffix，API 28+）
- 指纹伪装：页面加载前注入 JS，按环境种子生成稳定指纹
- 代理：每环境可绑定 HTTP/SOCKS5 代理（androidx.webkit ProxyController）

## 2. 原型功能范围（MVP）
环境管理：新建/重命名/删除/复制环境，显示名称、机型、代理状态。
指纹：机型预设库至少 6 款；UA 与 UA-CH 一致；Canvas 种子噪声；WebGL vendor/renderer；时区、语言；hardwareConcurrency/deviceMemory；触控点数、屏幕宽高一致。
浏览器界面：地址栏、后退/前进、刷新、多标签；桌面/移动 UA 切换；清除该环境数据。
代理：每环境 HTTP/SOCKS5（地址、端口、账号、密码）；连通性测试显示出口 IP；不填直连。
验证页：内置「指纹自检」打开 browserleaks.com / creepjs。
界面全部简体中文。

## 3. 明确不做
不做 iOS、账号系统、云同步、付费、自动化/RPA、扩展；不绕过登录验证。

## 4. 验收标准
1. 装到小米手机正常打开，debug APK 即可
2. 两环境同站两账号不串号，重开登录态保留
3. 两环境指纹不同、同环境两次一致
4. 绑代理环境出口 IP 为代理 IP，其他不受影响
5. 删除环境数据清除、其他不受影响
6. 源码在 GitHub，README 中文写清构建方法

## 5. 交付物
GitHub 完整源码、debug APK、中文 README（功能/构建/已知限制）。

## 6. 已知限制
JS 层注入不覆盖 TLS/传感器深度检测；WebRTC 默认禁用防 IP 泄露；WebView 版本随手机更新。

## 7. 开源原型调研（2026-12-26）
MB Account（MIT）隔离已完整实现，缺指纹与代理，选为底座 fork。HaizhuBrowser（GPL-3.0）仅技术参考。其余安卓 antidetect 仓库多为空。桌面 ShardBrowser/Moltskin 机型数据可借鉴。
