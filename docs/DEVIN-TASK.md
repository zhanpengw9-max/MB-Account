# Devin 任务：审计 MB Account 并加指纹+代理（安卓指纹浏览器原型）

## 背景
我要一个自用的安卓手机版指纹浏览器原型。底座选定开源项目 MB Account（MIT，Kotlin + Jetpack Compose + AndroidX WebKit multi-profile）。它已实现多账号 WebView 隔离，缺指纹伪装和每环境代理。

## 第一步：先审计，不要直接写代码
审计这个仓库，输出审计报告（AUDIT.md 提交到仓库或在会话里给出全文）：
1. 代码结构与质量：隔离实现是否可靠（Profiles.kt 等核心文件逐个看）
2. 安全问题：有没有数据外发、后门、可疑网络请求、权限滥用
3. 依赖风险：第三方库清单、版本、已知漏洞
4. 可扩展性：在它基础上加「指纹注入」和「每环境代理」，改动点在哪、难度多大、有没有架构障碍
5. 结论：适合做底座 / 不适合及原因；若适合，给出实施计划
审计结论出来后停下等我确认，再进入第二步。

## 第二步：实现（审计通过后，等我确认再做）
A. 指纹伪装（每账号一套，种子固定）：机型预设库至少 6 款真实机型；页面加载前注入 JS（document-start），覆盖 UA 与 UA-CH 一致、Canvas 种子噪声、WebGL vendor/renderer、时区、语言、hardwareConcurrency、deviceMemory、屏幕宽高、触控点数；同一账号指纹一致、不同账号不同；默认禁用 WebRTC 防真实 IP 泄露。
B. 每账号代理：HTTP/SOCKS5（地址、端口、账号、密码），androidx.webkit ProxyController 按账号切换，代理连通性测试显示出口 IP，不填直连，切换不串。
C. 指纹自检入口：账号菜单加「指纹自检」打开 browserleaks.com。
D. 中文版：App 界面全部简体中文，README 用中文。

## 验收标准
1. ./gradlew assembleDebug 构建成功，产出 debug APK
2. 两账号同站不串号，重开登录态保留
3. 两账号指纹不同、同账号一致
4. 代理账号出口 IP 为代理 IP，其他账号不受影响
5. 原有功能不回归
6. README 更新：新功能、构建方法、已知限制

## 约束
保持 MIT 与原作者署名；不加账号系统、云同步、付费、自动化/RPA；不绕过登录验证；提交用 PR 或分支并说明改动与测试。
