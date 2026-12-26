# MB Account 静态审计

2026-12-26 · 基线 cd8b6cc · 阶段 1

**有条件保留底座，当前不通过隔离验收。** 账号模型、标签管理和正常路径的命名 Profile 可以复用。绑定失败仍放行、删除前主动加载 Profile、网站继承应用级媒体授权，均足以阻止真实账号试用。当前没有账号代理，也没有实现 SPEC 所述默认关闭 WebRTC。不能根据页面显示的“隔离已启用”判定安全。

先读 SPEC、PLAN、DEVIN-TASK，按实际实现审查主源码、清单与资源、测试、构建及 GitHub 工作流。下文 Kotlin 路径相对 `app/src/main/java/app/mb/account/`，清单和资源相对 `app/src/main/`。高指可能串号、敏感数据残留、越权或破坏目标网络边界，中指有条件的隐私、完整性或可用性风险，低指防御加固。未构建、反编译二进制、抓包或操作小米真机。代码路径与平台契约可确认，实际泄漏、设备兼容性和漏洞命中须另测。

## 账号边界

- **正常路径**　`data/Models.kt:5-22` 以 UUID 生成 mb_ 前缀名称，`data/Store.kt:188-204` 导入重建 ID。会话按账号、视图按标签缓存，普通页先绑定再配置并首载，弹窗复用同一创建路径（`browser/BrowserSession.kt:120-147,463-475,751-771`）。成功时依赖 [Profile](https://developer.android.com/reference/androidx/webkit/Profile) 分区 Cookie、站点存储、Service Worker 和定位授权。DOM 存储开启，第三方 Cookie 默认关闭（同文件 503-545，`data/Models.kt:111-113`）。标签、历史和书签共用同一份 DataStore 状态，靠账号 ID 过滤（`data/Store.kt:66-74,94-152`，`browser/BrowserScreen.kt:1237-1247`）。没有独立 UID 或进程。实际 min/target 为 26/37（`app/build.gradle.kts:19-29`），未采用 SPEC 的目录后缀。
- **H1 高｜失败仍加载**　`browser/Profiles.kt:24-62,154-166` 将不支持和异常转为 false/null，浏览会话 136 行丢弃返回值，146 行照常加载。多个失败账号可共享默认 Cookie、IndexedDB 等。即使 Profile 创建成功，绑定也可能失败，此时重新查到的 CookieManager 和实际页面可能属于不同分区。管理器还会回退全局，临时清理视图也忽略失败。仅不支持时有警告，状态取能力位（`ui/AccountsScreen.kt:346-357`，`browser/DevToolsSheet.kt:433`）。所有入口须验证实际绑定，失败销毁并停用，禁止全局回退。
- **H2 高｜删除可能只删列表**　`ui/AccountsScreen.kt:169-179` 遍历选中账号，先销毁再删除的顺序正确，但无条件移除元数据并提示成功。`browser/Profiles.kt:65-74` 先 getProfile 再 deleteProfile，恰好触发 [ProfileStore 删除限制](https://developer.android.com/reference/androidx/webkit/ProfileStore#deleteProfile(java.lang.String))。通过 getProfile/getOrCreateProfile 加载进内存的配置可能引发 IllegalStateException，异常被吞。持久化待删队列，在未加载目标的冷启动阶段直接按名删除，逐个核对名称列表，失败保留重试。返回成功也允许异步落盘。
- **H3 高｜清除和临时账号缺乏完成保证**　`browser/Profiles.kt:82-129` 未等 Cookie 回调，忽略异常，以 Profile 存在代表成功。未证明清掉 Cache Storage、Worker 注册及活动页内存，活页可回写。`browser/BrowserScreen.kt:399-409,1115-1127,1173-1186` 退出时仍可保留会话，无活页还会提前返回。`browser/BrowserSession.kt:297-300` 照常记录历史和最后 URL。应停止全部任务，销毁视图，轮换存储代号并按 H2 回收旧数据，临时账号禁止持久化浏览轨迹，异常退出也要补清。
- **M1 中｜持久化及过滤**　`data/Store.kt:35-53,209-222` 分协程写整份快照，失败静默，旧快照可能后写。改为单写者顺序提交，删除先持久化意图。`browser/AdBlocker.kt:277-315` 只装一次全局 Worker 客户端，不能证明覆盖命名 Profile。`browser/BrowserSession.kt:241-261` 在拦截回调读取视图 URL，异常即放行。按 Profile 注册支持的接口，主线程维护 URL 快照，勿把广告过滤当防火墙。

## 权限、页面与传输

- **H4 高｜摄像头和麦克风**　`AndroidManifest.xml:5-14`，`browser/BrowserSession.kt:448-451`，`browser/BrowserScreen.kt:210-222,376-394`。没有逐来源确认，Android 权限已有时直接 grant 全部资源，未知资源也可能获批。单个 pending 槽不能安全处理并发。默认拒绝，按账号、标签、HTTPS 来源和资源逐次确认，导航或取消即失效，只授予明确子集。见 [PermissionRequest](https://developer.android.com/reference/android/webkit/PermissionRequest)。
- **H5 高｜网络隐私目标未实现**　`browser/BrowserSession.kt:286-309,503-545` 没有代理、ICE 或 UDP 强制策略。拒绝媒体仍可能建立数据通道，STUN 可能暴露公网出口。定位开启，但另有来源弹窗和系统权限，回调不持久记忆（`browser/BrowserDialogs.kt:179-201`，`browser/BrowserScreen.kt:225-235,1145-1162`）。严格模式禁定位，网络层阻断旁路，详见设计。
- **H6 高｜下载越界**　网页下载与长按分别见 `browser/BrowserSession.kt:491-493,589-615` 和 `browser/BrowserScreen.kt:741,1342-1360`。均取 URL 的 Cookie 交给系统 DownloadManager，前者另带 UA，写公共 Downloads 并通知。任务可脱离会话继续，WebView 代理不控制它。跨域跳转是否沿用敏感头取决于系统实现，未证实已泄露。统一账号下载器，逐跳重算授权，默认私有目录，删除时取消。
- **H7 高｜证书错误可继续**　`browser/BrowserSession.kt:335-342` 无回调时取消，有回调则允许弹窗继续（`browser/BrowserDialogs.kt:152-176`）。地址栏按字符串判断 HTTPS（`browser/BrowserScreen.kt:517`）。一律按 [WebViewClient 指引](https://developer.android.com/reference/android/webkit/WebViewClient) 取消，禁止错误页显示可信锁。
- **M2 中｜明文与导航**　`AndroidManifest.xml:55,58-83` 允许明文并导出入口。`data/UrlResolver.kt:28-70` 放过任意 scheme://，IPv4 和 localhost 前缀默认 HTTP，IPv6 被冒号截断可能送搜索引擎。`browser/BrowserSession.kt:528-533` 开启安全浏览、禁文件访问，但允许 content、兼容混合内容和自动弹窗。默认 HTTPS，禁混合内容，限制内部协议与弹窗。
- **H8 高｜外部 Intent 信任过宽**　`MainActivity.kt:184-203,297-313` 接收原始地址，空库直接建号，否则选账号。显式调用仍需校验协议。`data/Models.kt:121` 默认允许跳出，`browser/BrowserSession.kt:209-238,624-668` 可直接转发解析所得 Intent，失败回退到首个标签。存在意外启动组件、URL 外传和脱离账号网络的风险。仅接受校验过的网页地址，外跳要求主框架手势、明确确认并重建受限 Intent，严格模式关闭。
- **M3 中｜本机保护**　`ui/AppLock.kt:21-63` 系统凭据 Intent 为空即成功，`MainActivity.kt:154-164,217-219` 未见后台重锁。改为失败锁定并超时重验。`AndroidManifest.xml:5-14,45-48,85-93` 禁备份，生物识别用于锁，安装权限用于更新，网络访问符合浏览用途，未见主动使用网络状态和通知权限的必要路径。移除冗余声明。`res/xml/file_paths.xml:3-4` 范围含整个 files，虽未导出也应缩至更新目录。

## 外发、更新与依赖

未发现内置统计 SDK、静默上传账号库或 Cookie、远控后门或原生 JS 桥的直接证据。以下流量和用户导入代码仍须纳入信任边界。

- **M4 中｜独立联网**　`MainActivity.kt:83,168-181`、`data/Models.kt:126`、`data/Updater.kt:66-84,116-145,323-361` 默认启动及约每分钟查 GitHub，回退读取发布跳转和原仓库 changelog。`ui/SettingsScreen.kt:147-173` 设置页轮询作者资料与头像。`browser/AdBlocker.kt:51-55,85-117,159-178` 初始化按缓存年龄拉取 raw.githubusercontent.com 和 easylist.to 规则，未先检查拦截开关，按文本解析。这些请求暴露连接 IP、时间和客户端信息，独立于账号。改为显式选择、降频、限制响应大小，严格模式暂停。网页搜索提交给所选引擎，本地建议见 BrowserScreen 1237-1247。
- **M5 中｜本地敏感数据**　`MainActivity.kt:72-80` 保留崩溃栈，`browser/BrowserSession.kt:356-375` 保留控制台且 debug 写日志，`browser/DevToolsSheet.kt:250-294,344-392` 可读写及复制含 HttpOnly 的 Cookie。`data/Store.kt:164-185` 导出名称、起始 URL 等元数据，不含 Cookie，URL 仍可能带令牌。建议脱敏、限制复制及留存。模拟器脚本访问 muse.ai、chat.z.ai 并保存截图和日志（`.github/scripts/emulator-test.sh:14-38`，`.github/workflows/emulator.yml:61-68`），勿使用真实会话。
- **H9 高｜导入扩展跨账号执行**　`ui/SettingsScreen.kt:111-132,1225-1282` 读取脚本或整包解压，`data/Models.kt:97-103,127` 默认启用导入项，初始列表为空。`browser/BrowserSession.kt:557-586` 全局匹配使用子串或通配，脚本可读取页面并联网。风险以用户安装为前提。默认禁用，按账号和精确来源授权，限制包大小、条目及解压总量。
- **M6 中｜更新信任错位**　Updater 66、91-110、152-189、238-285、309-320 行仍指向 XbibzOfficial777/MB-Account，按 ABI 选择，支持续传和跳转，仅核可用长度、包名及版本名，未验可信摘要、签名身份、递增版本码或分段一致性。debug 去掉包名后缀可能引导另装正式包（`app/build.gradle.kts:63-66`）。用户触发后交系统安装（`ui/SettingsScreen.kt:1057-1087`），[Android 签名检查](https://developer.android.com/studio/publish/app-signing) 仍限制异签覆盖。分支先禁用安装，再绑定自有源、可信签名清单、证书及轮换链，逐跳限 HTTPS，校验 Range 和最终文件，安装前复验。
- **M7 中｜供应链，漏洞状态未定**　`gradle/libs.versions.toml:2-25`、`app/build.gradle.kts:109-136` 声明 core-ktx 1.20.0、activity-compose 1.13.1、Compose BOM 2026.12.00（UI、graphics、Material3、扩展图标）、[WebKit 1.18.0](https://developer.android.com/jetpack/androidx/releases/webkit)、DataStore Preferences 1.3.0、测试 JUnit 4.13.2、AGP 9.5.3、Kotlin/Compose 插件 2.5.0。Gradle 9.9.4 配发行包 SHA-256（`gradle/wrapper/gradle-wrapper.properties:3-4`）。Release lint 未强制，跳过 Kotlin 元数据版本检查。`.github/workflows/release.yml:12-37,136,183-190` 写权限任务用可变 Action 标签，发布摘要未由客户端验证。固定 Action 提交、分离签名权限、启用依赖校验和 lint。未取得解析后的传递依赖、Wrapper JAR 来源验证或手机 WebView 包版本，不能判定零 CVE。发布前导出 releaseRuntimeClasspath 和构建插件清单，用 [OSV](https://osv.dev/) 核对版本及可达性，另按设备提供商安全公告核查实际内核（`browser/Profiles.kt:149-151`），WebKit 库版本不代表 Chromium 补丁。

## 复核门槛

现有 `app/src/test/java/app/mb/account/` 四组测试覆盖 Cookie 解析、下拉、选择与地址解析，缺少真实 Profile 生命周期验证。逐项执行[设计中的修复清单与验收](ISOLATION-DESIGN.md)。确认前仅限测试数据。按 PLAN 停在审计阶段。

## Devin 审计结论核实表（Codex 独立核实）
| 结论 | 核实 | 证据 |
|---|---|---|
| ProxyController 应用级，做不到多账号同时各走各代理 | 成立 | BrowserSession.kt:120-147,751-771 按账号建会话，Profiles.kt:46-53 仅绑定 Profile；主源码未调用 ProxyController；AndroidX 契约规定代理覆盖应用内所有 WebView |
| Profile 绑定失败回退共享 | 成立，高风险 | Profiles.kt:46-62 失败返回 false，BrowserSession.kt:136,146 忽略结果照常首载，多账号可共享默认分区 |
| 摄像头麦克风缺逐站授权 | 成立 | AndroidManifest.xml:8-9；BrowserScreen.kt:210-222,376-394 系统已授权即授予全部资源 |
| 下载绕代理 | 部分成立 | BrowserSession.kt:491-493,589-615 与 BrowserScreen.kt:741,1342-1360 交系统 DownloadManager 脱离 WebView 代理；当前未接账号代理，未证实已直连 |

Codex 另发现（Devin 未提）：删除残留 Profile（H2）、临时账号清理无保证（H3）、WebRTC 未防漏（H5）、证书错误可继续（H7）、外部 Intent 过宽（H8）、导入脚本默认启用跨账号执行（H9）、异步持久化旧快照覆盖（M1）、应用锁失败放行（M3）、更新/头像/规则独立联网（M4）、更新仍信任原仓库缺签名校验（M6）。
