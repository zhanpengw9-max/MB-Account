# 双账号并发验证

仅使用受控网络和临时测试凭据。HTTP Basic 和 SOCKS5 密码在上游链路上没有加密。输入保留在窗口内存中，应用不保存、不记录凭据。建议使用可信键盘。关闭窗口后重新输入。

## 构建

推送到 `feasibility/dual-account` 自动触发。默认分支已有工作流时，也可在 Actions → Dual account release A/B → Run workflow 选择实验分支。下载并解压 `dual-account-release-arm64-ab`，在解压目录执行 `sha256sum -c SHA256SUMS`。

| 安装包 | applicationId | 测试条件 |
|---|---|---|
| B · `app-feas-release-suffix.apk` | `app.mb.account.feas` | 优先测试，可与原版并存 |
| A · `app-feas-release.apk` | `app.mb.account` | 与原版同名，建议用没有原版的测试机 |

两包均为 arm64-v8a 独立 APK，继承 release 的 R8、资源压缩和不可调试设置，使用同一轮 CI 的 debug 签名。验签下限设为 API 23 以检查 v1 和 v2，安装最低 API 仍为 26，targetSdk 为 36。预期比 21 MB、10 dex 的 debug 包小，目标单 dex，实际字节数和 dex 数以 CI 日志为准。

**不要直接在有重要数据的原版上测试 A。** [Android 更新要求签名兼容](https://developer.android.com/studio/publish/app-signing)，A 使用不同证书，无法直接覆盖正式版。不同 CI 运行的 debug 证书也可能不同。卸载会清除本地数据。

## 小米安装排查

[Android Activity 文档](https://developer.android.com/guide/topics/manifest/activity-element)允许冒号开头的私有进程和自定义任务亲和性。`:acct_a`、`:acct_b` 与按包名展开的 `taskAffinity` 符合该模型。CI 检查两包最终清单。两包都保留多进程，无法单靠这组对照排除 ROM 特有问题，也无法从 (33) packageInfo is null 确认根因。

1. 记录 ROM、`adb shell getprop ro.build.version.sdk` 和 `adb shell getprop ro.product.cpu.abilist`。先用系统文件管理器打开校验通过的 B，失败后执行 `adb install -r app-feas-release-suffix.apk`，保存完整结果。
2. 若 ADB 成功，优先对比系统安装器、浏览器下载入口和文件读取权限。若失败，记录具体 INSTALL 错误及同期 PackageManager 日志。UPDATE_INCOMPATIBLE 应先核对已装包证书与 CI 输出。
3. 在无同名应用的相同环境复测 A。仅 A 失败时检查同名残留及包名相关策略。若两包均成功，只能说明这组压缩构建可装，不能单独归因于 dex 数或体积。

## 真机步骤

1. 记录设备、ROM、Android、WebView 版本及网络。准备出口已知且不同的两个测试代理，并在网关观察手机出站连接。记录无代理出口作为对照。代理主机建议填 IP，填域名会在设备解析代理地址。
2. 实验包账号列表点「双账号验证」。Android 8 应提示缺少独立目录能力。Android 9+ 在最近任务确认 A、B 两张卡，若系统没有自动分屏，手动选择分屏。核对进程后缀 :acct_a、:acct_b 和 mb_feas_a、mb_feas_b。系统不支持并排时记录限制。
3. 空配置点击「检测出口 IP」应报错且无页面。A 选 HTTP，B 选 SOCKS5，分别填主机、端口、用户名和密码。无认证时两项都留空。尽量同时点击检测，核对已核验状态及注入模式。每次检测先预连，再由页面通过独立连接 fetch ipify。代理日志需看到各自的预连和实际隧道，时间重叠才算验证并发。结果应各自匹配预期出口。交换代理重测，IP 应随配置交换。
4. 比较 UA、UA-CH、Canvas 哈希、WebGL 和屏幕，A/B 应不同。A 为小米 13（2211133G，360 × 800，DPR 3，上海，zh-CN），B 为 Pixel 7 Pro（411 × 891，DPR 3.5，洛杉矶，en-US）。交替重复 A → B → A → B，重开窗口再测，同槽值应稳定。两页共用 https://probe.invalid 本地文档来源，首次干净安装上次 Cookie 为空，之后上次和当前均应只含自己的 slot=a 或 slot=b。空值、写入失败、WebGL 不可用或注入失败都不能判通过。不支持文档开始注入时应在预连前停止。脚本校验失败时应无出口 fetch。记录 UA-CH 显示「原生 + JS」还是「仅 JS」，页面读数不能证明服务器实际收到了相同的请求头。
5. 保持 B 正常，断开 A 上游并重测，再分别测试错密码、不可达端口和预连后断流。每次新检测须清旧页，失败应报错且无新结果，B 重测出口不变。每轮成功后转发器关闭，屏幕保留上次结果，断网后需再次点击。网关核对没有设备直连 ipify 或切到另一代理。仅凭 IP 文本无法排除旁路。保留脱敏时间线，禁止记录认证头。

## 范围

只验证自检页，回环随机端口未认证，目标限制为 api.ipify.org 的 CONNECT 443 和普通 HTTP GET/HEAD（根路径或 ?format=json）。Canvas 覆盖普通 2D getImageData、toDataURL 和 toBlob，自检哈希只测 getImageData。WebGL 只改 getParameter。未覆盖通用浏览、长期保活、Worker、RTC、UDP、DNS 防漏、系统服务或主进程更新流量。没有 VPN/TUN 强制阻断。若内核忽略代理，隧道观测检查只能事后报错，不能阻止首包。主流程审计问题仍见 AUDIT.md。
