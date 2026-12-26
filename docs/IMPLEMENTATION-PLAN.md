# Android 多环境浏览器实施计划

2026-12-26 · 基线 `95e3f54` · `feasibility/dual-account` · 单人开发

依据[任务书](SPEC.md)、[静态审计](AUDIT.md)、[隔离设计](ISOLATION-DESIGN.md)和[双账号验证步骤](FEASIBILITY-TEST.md)。本计划取代旧排期中的同进程切换代理方案。使用 Kotlin、Compose 和系统 WebView，主要界面用简体中文。保留分支的 minSdk 26、targetSdk 36 与 A/B 构建矩阵，避免改变安装对照条件。任务书早期写的 targetSdk 34 和上游规则中的 37 均未在此分支启用。

## 排期与交付

按每周 5 个工作日，包含开发和回归，不计等待真机、测试代理和 CI 的时间。各阶段串行，估算包含本次工作。

| 阶段 | 人日 | 完成条件 |
|---|---:|---|
| 1 环境模型与指纹核心 | 4–6 | 六款预设、稳定生成器、单测、A/B 文档开始注入。CI 编译并核对自检页 |
| 2 进程槽位与代理 | 14–21 | 单写者持久化、租约、删除重试、网络隔离、凭据保护和并发故障测试 |
| 3 中文界面与浏览器 | 8–12 | 环境管理、导航与标签、桌面模式、自检、清理和安全入口收口 |
| 4 小米真机验收与修复 | 5–8 | 通过下列六项，交付脱敏证据、构建产物与三语说明 |
| **合计** | **31–47** | **约 6–10 周** |

范围限于受支持的网页流量。VPN/TUN 强制防漏另估 12–20 人日，入口认证或 ROM 限制若迫使更换架构需重估。不做 iOS、账号系统、云同步、付费、RPA、扩展或验证码、风控绕过。

## 1 · 本次代码与验证边界

- `environment/Environment.kt` 定义 UUID、创建时间、名称、桌面偏好、指纹和显式路由。新建时生成一次种子，恢复时必须给回原值。代理只存类型、主机、端口和可选凭据 ID。本次没有把用户环境或凭据写入磁盘。
- 六个预设取自小米 13、Galaxy S23、Pixel 7/7 Pro、一加 11/12。型号和屏幕参考[小米](https://www.gsmchoice.com/en/catalogue/xiaomi/13/)、[三星规格表](https://www.acp-gruppe.com/hubfs/Galaxy%20S23%20Serie_Datenblatt.pdf)、[Google](https://support.google.com/pixelphone/answer/7158570?hl=en-GB)、[一加 11](https://techbuz.net/specs/oneplus-11)与[一加 12](https://store.uniqbe.com/product/oneplus-12-cph2581-dual-sim-5g/)。系统版本、DPR、GPU 字符串、触控和可见内存为模拟配置，未经逐机采样。竖屏 CSS 宽高由面板像素除以 DPR 取整，可用尺寸取相同值。
- `FingerprintScript.kt` 为纯 Kotlin。沿用原型的 Chromium 130 测试版本，UA 与 JS UA-CH 共用版本及型号。支持 [USER_AGENT_METADATA](https://developer.android.com/reference/androidx/webkit/WebSettingsCompat) 时同时设置原生元数据，否则标注「仅 JS」。服务端实际收到的 Client Hints、Accept-Language 还需回显核对。
- 覆盖常规 2D Canvas 读取和导出、WebGL 1/2 参数、语言、默认 Intl 日期格式与时差、并发数、设备内存、触控和屏幕。相同输入和种子应可重复，换机型才改变对应硬件值。相同 GPU 机型可能返回相同 WebGL 值。不同种子不保证任意图像的哈希都不同。
- 仅接入 `AccountActivity` 的 `https://probe.invalid` 本地页。保留 `:acct_a/b`、`mb_feas_a/b` 和代理目标白名单，固定 A/B 两份测试配置。目录、能力、代理回调、Profile 读回、脚本注册均须成功才首载。取消 `onPageStarted` 降级。页面校验失败不发起出口 fetch，代理预连早于页面校验。
- 现有 `BrowserSession` 忽略 Profile 绑定失败，`Profiles` 仍有全局管理器回退，普通账号入口不具备新环境的保证。接入前必须先完成阶段 2。当前只用临时测试数据。
- 本次本地无 Java/Android SDK。静态核对与模拟脚本测试无法证明 Kotlin 编译、R8、真实 WebView 注入或网络路径。待运行 `./gradlew :app:testDebugUnitTest :app:assembleFeasibilityRelease :app:assembleFeasibilitySuffixRelease`，按[现有 CI](../.github/workflows/feasibility.yml)核对清单、签名和 ABI。

## 2 · 进程池、持久化与网络

1. 先在小米设备复核现有双进程，互换代理并交叉观察代理、站点与网关记录。任一进程改变另一环境出口、入口可被其他环境借用或断线后直连，阻止开放通用浏览。
2. 主进程独占 DataStore，顺序写入带版本的环境记录、租约和待删队列。种子按十进制字符串无损保存。未知预设、损坏路由、缺凭据均拒绝启动。新建未填代理时明确保存 Direct，旧记录解析失败不得当作 Direct。旧单目录账号保留原数据，迁移需提示重新登录。
3. 清单先预声明 4 个未导出的私有宿主 `:env_0` 至 `:env_3`，根据内存实测调并发数。环境和标签数量不设上限。一个槽同一时间只租给一个环境，同一环境重复打开复用原宿主。槽满排队并显示等待或关闭选项，禁止抢占活动宿主。
4. 启动前原子写入槽号、环境 UUID、代次、目录代号与动作。子进程在 `Application.attachBaseContext` 核对进程名和租约，早于 Provider、WebKit 探测和任何 WebView 调用设置 [setDataDirectorySuffix](https://developer.android.com/reference/android/webkit/WebView#setDataDirectorySuffix(java.lang.String))。目录随环境走，换槽不换目录。API 26–27、租约不符或设置失败均停用环境。通过私有 Binder 二次核对代次。系统重建不得复用过期 Intent。
5. 先解密凭据、启动独占转发器并预连上游。检查 WebKit 能力，设置唯一代理规则、移除隐式绕行、禁用 DIRECT 后备。等覆盖回调，再创建视图、绑定 `mb_<uuid>` 并读回名称。统一所有首载、恢复、新标签和弹窗路径，绑定失败销毁视图，禁用全局 Cookie/Storage 回退。旧代次回调一律丢弃。换代理或换槽先断流、销毁全部视图、结束宿主，确认进程退出才重租。状态不明时冻结槽位。
6. 扩展 Forwarder 前先验证回环入口认证与跨槽拒绝。随机端口不足以鉴权，无法证明时保留目标白名单，评估独立 UID 或受控网关。HTTP/CONNECT 和 SOCKS5 支持可选账密、目标域名交上游解析，认证头只给代理。Android Keystore 保护密钥，使用 AES-GCM 加密用户名和密码，绑定环境 ID 和代理地址，排除日志、备份与导出。普通 HTTP Basic 和 SOCKS5 账密在上游链路可能明文传输。解密、鉴权、连接或重连失败立即停流，绝不自动直连。出口检测必须来自该环境 WebView。
7. 删除先落盘待删意图，撤销租约并停止下载、Worker 及视图。在相同目录的冷启动清理宿主中直接按名调用 [deleteProfile](https://developer.android.com/reference/androidx/webkit/ProfileStore#deleteProfile(java.lang.String))，不得预先加载目标 Profile。核对名称消失再清理凭据、历史与文件。批量和全选逐项处理，失败保留记录，强杀重启可重试。清当前环境时保留配置，轮换目录代号并回收旧数据。

## 3 · 中文界面与浏览器

- 环境列表显示名称、机型、代理状态、创建时间。支持新建、重命名、删除、全选与复制。复制生成新 UUID、种子和空 Profile。需要认证时重新绑定凭据，完成前阻止联网。
- 点击环境进入对应宿主。保留地址/搜索解析和新环境默认 Google 主页，补齐前进、后退、刷新、新建及切换标签、按环境保存桌面/移动 UA 与清除当前数据。各模式同步 UA、UA-CH 和脚本，禁止旧设置覆盖。
- 「指纹自检」从本环境打开 BrowserLeaks 或 CreepJS，「检测出口 IP」显示本环境实测出口。继续使用黑红白轻量主题。
- 关闭证书错误放行、混合内容、自动外跳、无手势弹窗、扩展和独立更新等外联。禁用绕开代理的系统下载，未完成按环境安全下载前拒绝下载。默认拒绝媒体和定位，限制网页 RTC 接口，测 iframe、Worker、数据通道与 STUN。

## 4 · 真机验收清单（对应任务书第 4 节）

以下均待验证。记录 APK 哈希、机型、ROM、Android/WebView 版本、网络与脱敏时间线。未观测到的路径标为未验证。

- [ ] **1 安装**　小米 Android 13+ 安装并冷启动，核对 A/B 包名、签名、ABI 和进程。保留 ADB 结果，验证不支持能力时拒绝启动环境。
- [ ] **2 会话**　同站两测试账号并发登录，交叉核对 Cookie、DOM、IndexedDB、缓存、Worker，重启和换槽后仍保留各自登录。槽满、强杀与读回失败不串号、不用默认 Profile。
- [ ] **3 指纹**　选不同 GPU、尺寸和种子的两机型，重复打开检测站并重启。对比 Canvas、WebGL、UA/UA-CH、屏幕、硬件、时区与语言，保存页面和请求头证据。
- [ ] **4 代理**　A 绑代理、B 直连或另一代理。核对各自实际出口，再交换并测错密、断线、网络切换、IPv4/IPv6、DNS、WebSocket。失败环境无未授权直连，另一环境不受影响。
- [ ] **5 清理**　验证单删、全选、清当前数据、清理中强杀及失败重试。重开核对 Profile 名称、站点数据、历史与凭据。未选账号登录不变。
- [ ] **6 交付**　获准发布后核对 GitHub 源码和构建产物对应同一提交，三语 README 写清功能、限制、`./gradlew :app:assembleDebug` 和测试命令。本轮仅本地提交，不推送、不发布。

**边界**　JS 注入不能覆盖 TLS、传感器、全部 Date 接口、CSS 布局、Worker、OffscreenCanvas 或底层驱动。WebView 更新后需复测。各私有进程仍共享应用 UID。即使拒绝媒体权限，WebRTC 数据通道、DNS、UDP、QUIC、系统服务仍有泄漏真实 IP 的风险。未实现并验证 VPN/TUN 默认阻断前，代理承诺仅限已验证的网页流量，不能承诺零真实 IP 泄漏。
