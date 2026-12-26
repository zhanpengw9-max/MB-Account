# 双账号并发验证

仅使用受控网络和临时测试凭据。HTTP Basic 和 SOCKS5 密码在上游链路上没有加密。输入保留在窗口内存中，应用不保存、不记录凭据。建议使用可信键盘。关闭窗口后重新输入。

## 构建

工作流文件在默认分支可用后，在 Actions → Dual account debug → Run workflow 选择实验分支，下载 dual-account-debug，解压安装 APK。只有手动触发，无需发布签名。等价命令为 JDK 21、Android SDK 37.1、Build Tools 37.0.0 下运行
`./gradlew -PabiSplits=false :app:testDebugUnitTest :app:assembleDebug`。

## 安装排查

解压后对 `app-debug.apk` 运行 `sha256sum app-debug.apk`，与 Verify standalone debug APK 日志中的 APK 哈希比对。不要使用外层 ZIP 的哈希。CI 验签时指定 API 23 以覆盖 v1，应用最低版本仍为 API 26。

连接测试机后运行 `adb shell getprop ro.build.version.sdk` 和 `adb install -r app-debug.apk`，保留完整安装结果。若提示 UPDATE_INCOMPATIBLE，检查旧 debug 包与本次 CI 的证书 SHA-256。不同 runner 可能生成不同调试密钥，卸载旧包会清除其数据。若 ADB 成功，另用系统文件管理器打开同一 APK，对比浏览器入口。

## 真机步骤

1. 记录设备、ROM、Android、WebView 版本及网络。准备出口已知且不同的两个测试代理，并在网关观察手机出站连接。记录无代理出口作为对照。代理主机建议填 IP，填域名会在设备解析代理地址。
2. Debug 账号列表点「双账号验证」。Android 8 应提示缺少独立目录能力。Android 9+ 在最近任务确认 A、B 两张卡，若系统没有自动分屏，手动选择分屏。核对进程后缀 :acct_a、:acct_b 和 mb_feas_a、mb_feas_b。系统不支持并排时记录限制。
3. 空配置点击「检测出口 IP」应报错且无页面。A 选 HTTP，B 选 SOCKS5，分别填主机、端口、用户名和密码。无认证时两项都留空。尽量同时点击检测，核对已核验状态及注入模式。每次检测先预连，再由页面通过独立连接 fetch ipify。代理日志需看到各自的预连和实际隧道，时间重叠才算验证并发。结果应各自匹配预期出口。交换代理重测，IP 应随配置交换。
4. 比较 UA、Canvas 哈希、WebGL 两项，A/B 应不同。交替重复 A → B → A → B，重开窗口再测，同槽值应稳定。两页共用 https://probe.invalid 本地文档来源，首次干净安装上次 Cookie 为空，之后上次和当前均应只含自己的 slot=a 或 slot=b。空值、写入失败、WebGL 不可用或注入失败都不能判通过。降级注入另记，无法保证先于网页脚本。
5. 保持 B 正常，断开 A 上游并重测，再分别测试错密码、不可达端口和预连后断流。每次新检测须清旧页，失败应报错且无新结果，B 重测出口不变。每轮成功后转发器关闭，屏幕保留上次结果，断网后需再次点击。网关核对没有设备直连 ipify 或切到另一代理。仅凭 IP 文本无法排除旁路。保留脱敏时间线，禁止记录认证头。

## 范围

只验证自检页，回环随机端口未认证，目标限制为 api.ipify.org 的 CONNECT 443 和普通 HTTP GET/HEAD（根路径或 ?format=json）。Canvas 只改 getImageData，WebGL 只改 getParameter。未覆盖通用浏览、长期保活、Worker、RTC、UDP、DNS 防漏、系统服务或主进程更新流量。没有 VPN/TUN 强制阻断。若内核忽略代理，隧道观测检查只能事后报错，不能阻止首包。主流程审计问题仍见 AUDIT.md。
