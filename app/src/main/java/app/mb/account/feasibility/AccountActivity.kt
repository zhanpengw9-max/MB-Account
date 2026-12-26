package app.mb.account.feasibility

import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.webkit.*
import app.mb.account.MbApplication
import app.mb.account.data.ThemeMode
import app.mb.account.ui.MbTheme

private val PasswordMask = OutputTransformation {
    for (index in 0 until length) replace(index, index + 1, "•")
}

private const val REQUIRED = "并发需要 Android 9 及以上版本支持独立目录"
private const val ORIGIN = "https://probe.invalid"

fun launchPair(context: Context) {
    if (Build.VERSION.SDK_INT < 28) {
        Toast.makeText(context, REQUIRED, Toast.LENGTH_LONG).show()
        return
    }
    context.startActivity(Intent(context, AccountAActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    context.startActivity(Intent(context, AccountBActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT))
}

class AccountAActivity : AccountActivity("a")
class AccountBActivity : AccountActivity("b")

abstract class AccountActivity(private val slot: String) : ComponentActivity() {
    private val probe = Probe(slot)
    private var status by mutableStateOf("请配置代理")
    private var busy by mutableStateOf(false)
    private lateinit var container: FrameLayout
    private var browser: WebView? = null
    private var relay: Forwarder? = null
    private var generation = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        val supported = Build.VERSION.SDK_INT >= 28 && (application as MbApplication).directorySlot == slot
        container = FrameLayout(this)
        setContent {
            MbTheme(ThemeMode.SYSTEM, false) {
                Surface(Modifier.fillMaxSize()) {
                    Column(
                        Modifier.safeDrawingPadding().imePadding().verticalScroll(rememberScrollState())
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (!supported) {
                            Text(if (Build.VERSION.SDK_INT < 28) REQUIRED else "独立目录初始化失败")
                        } else {
                            Text("账号 ${slot.uppercase()} · ${Application.getProcessName()}")
                            Text("Profile ${probe.profile}")
                            Form()
                            Text(status)
                            AndroidView(factory = { container }, modifier = Modifier.fillMaxWidth().height(480.dp))
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun Form() {
        var socks by remember { mutableStateOf(false) }
        var host by remember { mutableStateOf("") }
        var port by remember { mutableStateOf("") }
        var user by remember { mutableStateOf("") }
        val password = remember { TextFieldState() }
        Row {
            FilterChip(!socks, { socks = false }, { Text("HTTP") })
            Spacer(Modifier.width(8.dp))
            FilterChip(socks, { socks = true }, { Text("SOCKS5") })
        }
        Row {
            OutlinedTextField(host, { host = it }, Modifier.weight(2f), label = { Text("主机") }, singleLine = true)
            OutlinedTextField(port, { port = it }, Modifier.weight(1f), label = { Text("端口") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
        }
        Row {
            OutlinedTextField(user, { user = it }, Modifier.weight(1f), label = { Text("用户名") }, singleLine = true)
            OutlinedTextField(
                state = password,
                modifier = Modifier.weight(1f),
                label = { Text("密码") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                outputTransformation = PasswordMask,
                lineLimits = TextFieldLineLimits.SingleLine,
            )
        }
        Button(enabled = !busy, onClick = {
            stopProbe()
            val config = runCatching {
                Upstream(socks, host.trim(), port.toInt(), user, password.text.toString())
            }.getOrNull()
            if (config == null) status = "代理配置无效" else begin(config)
        }) { Text("检测出口 IP") }
    }

    private fun begin(config: Upstream) {
        val id = generation
        busy = true
        status = "验证代理中…"
        runCatching {
            if (!WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
                fail(id, "WebView 不支持文档开始注入")
                return
            }
            check(WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE))
            check(WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE))
            val server = Forwarder(config) {
                runOnUiThread { fail(id, "代理连接或认证失败") }
            }
            relay = server
            server.start { port ->
                runOnUiThread {
                    if (generation == id) installProxy(id, port)
                }
            }
        }.onFailure { fail(id, "无法启动代理或 WebView 不支持隔离") }
    }

    private fun installProxy(id: Int, port: Int) {
        runCatching {
            val rules = ProxyConfig.Builder().addProxyRule("http://127.0.0.1:$port")
                .removeImplicitRules().build()
            ProxyController.getInstance().setProxyOverride(rules, mainExecutor) {
                if (generation == id) {
                    runCatching { openProbe(id) }
                        .onFailure { fail(id, "Profile 绑定或自检初始化失败") }
                }
            }
        }.onFailure { fail(id, "代理设置失败") }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun openProbe(id: Int) {
        ProfileStore.getInstance().getOrCreateProfile(probe.profile)
        val web = WebView(this)
        browser = web
        WebViewCompat.setProfile(web, probe.profile)
        check(WebViewCompat.getProfile(web).name == probe.profile)
        web.settings.apply {
            userAgentString = probe.agent
            javaScriptEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            cacheMode = WebSettings.LOAD_NO_CACHE
        }
        val nativeHints = WebViewFeature.isFeatureSupported(WebViewFeature.USER_AGENT_METADATA)
        if (nativeHints) with(probe.identity) {
            val brand = UserAgentMetadata.BrandVersion.Builder()
                .setBrand(browserBrand)
                .setMajorVersion(majorVersion)
                .setFullVersion(fullVersion)
                .build()
            val metadata = UserAgentMetadata.Builder()
                .setBrandVersionList(listOf(brand))
                .setFullVersion(fullVersion)
                .setPlatform("Android")
                .setPlatformVersion(platformVersion)
                .setModel(device.model)
                .setArchitecture("arm")
                .setBitness(64)
                .setMobile(true)
                .build()
            WebSettingsCompat.setUserAgentMetadata(web.settings, metadata)
        }
        WebViewCompat.addDocumentStartJavaScript(web, probe.script, setOf(ORIGIN))
        web.webViewClient = WebViewClient()
        web.webChromeClient = object : WebChromeClient() {
            override fun onReceivedTitle(view: WebView, title: String?) {
                if (title == "injection-failed") view.post { fail(id, "指纹注入校验失败") }
                if (title == "failed") view.post { fail(id, "出口检测失败，请检查代理") }
                if (title == "complete" && generation == id) {
                    if (relay?.receivedTunnel != true) {
                        view.post { fail(id, "未观察到代理隧道") }
                        return
                    }
                    generation++
                    relay?.close()
                    relay = null
                }
            }
        }
        container.addView(web)
        val hints = if (nativeHints) "原生 + JS" else "仅 JS"
        status = "Profile 已核验 · 文档开始注入 · UA-CH $hints"
        web.loadDataWithBaseURL("$ORIGIN/", probe.html, "text/html", "UTF-8", null)
        busy = false
    }

    private fun fail(id: Int, reason: String) {
        if (generation != id) return
        stopProbe()
        status = reason
    }

    private fun stopProbe() {
        generation++
        relay?.close()
        relay = null
        container.removeAllViews()
        browser?.destroy()
        browser = null
        busy = false
    }

    override fun onDestroy() {
        stopProbe()
        super.onDestroy()
    }
}
