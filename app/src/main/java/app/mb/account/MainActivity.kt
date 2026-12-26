package app.mb.account

import android.app.Application
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import app.mb.account.browser.AccountSwitcherSheet
import app.mb.account.browser.BrowserScreen
import app.mb.account.browser.SessionRegistry
import app.mb.account.data.Account
import app.mb.account.data.Store
import app.mb.account.data.TabItem
import app.mb.account.data.ThemeMode
import app.mb.account.data.UrlResolver
import app.mb.account.ui.AccountsScreen
import app.mb.account.ui.AppLock
import app.mb.account.ui.MbTheme
import app.mb.account.data.UpdateCheck
import app.mb.account.data.UpdateInfo
import app.mb.account.data.ignoreFailure
import app.mb.account.data.Updater
import app.mb.account.ui.SettingsScreen
import app.mb.account.ui.UpdateDialog
import app.mb.account.ui.SplashScreen

class MbApplication : Application() {
    var directorySlot: String? = null
        private set
    private var testProcess = false

    override fun attachBaseContext(base: android.content.Context) {
        super.attachBaseContext(base)
        if (android.os.Build.VERSION.SDK_INT < 28) return
        val slot = when (Application.getProcessName()) {
            "$packageName:acct_a" -> "a"
            "$packageName:acct_b" -> "b"
            else -> return
        }
        testProcess = true
        // Before providers, feature probes and any WebView construction.
        runCatching { android.webkit.WebView.setDataDirectorySuffix("acct_$slot") }
            .onSuccess { directorySlot = slot }
    }

    override fun onCreate() {
        super.onCreate()
        if (testProcess) return
        // Keep the last crash on device so it can be reported from
        // Settings > Tentang instead of vanishing with the process.
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            ignoreFailure {
                java.io.File(filesDir, "last-crash.txt").writeText(
                    android.util.Log.getStackTraceString(error),
                )
            }
            previous?.uncaughtException(thread, error)
        }
        app.mb.account.browser.AdBlocker.init(this)
    }
}

private sealed interface Screen {
    data object Accounts : Screen
    data class Browser(val accountId: String) : Screen
    data class Settings(val returnTo: Screen) : Screen
}

class MainActivity : ComponentActivity() {

    private var intentState = mutableStateOf<Intent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        intentState.value = intent
        val store = Store(applicationContext)
        if (BuildConfig.DEBUG) {
            app.mb.account.browser.RenderOverrides.disableAdBlock =
                intent?.getBooleanExtra("disable_adblock", false) ?: false
            app.mb.account.browser.RenderOverrides.disableInject =
                intent?.getBooleanExtra("disable_inject", false) ?: false
        }
        app.mb.account.data.Updater.cleanupInstalled(this)
        setContent {
            MbApp(store = store, intent = intentState.value)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intentState.value = intent
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (!AppLock.onActivityResult(requestCode, resultCode)) {
            @Suppress("DEPRECATION")
            super.onActivityResult(requestCode, resultCode, data)
        }
    }

    override fun onDestroy() {
        if (isFinishing) SessionRegistry.destroyAll()
        super.onDestroy()
    }
}

@Composable
private fun MbApp(store: Store, intent: Intent?) {
    val state by store.state.collectAsState()
    val settings = state.settings
    val context = LocalContext.current
    val activity = context as? ComponentActivity

    val systemDark = isSystemInDarkTheme()
    val dark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    SideEffect {
        val window = activity?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
        }
        if (settings.secureScreen) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    var splashDone by remember { mutableStateOf(false) }
    var unlocked by remember { mutableStateOf(false) }
    var screen by remember { mutableStateOf<Screen>(Screen.Accounts) }
    var pendingUrl by remember { mutableStateOf<String?>(null) }
    var updateInfo by remember { mutableStateOf<UpdateInfo?>(null) }
    var dismissedUpdate by remember { mutableStateOf<String?>(null) }

    // Realtime auto-update sync: check on launch, then every minute
    // while the app stays open. The prompt appears in-app, no refresh.
    LaunchedEffect(settings.autoUpdate, state.loaded) {
        if (!state.loaded || !settings.autoUpdate) return@LaunchedEffect
        while (true) {
            val result = Updater.checkForUpdate()
            if (result is UpdateCheck.Available &&
                result.info.version != dismissedUpdate
            ) {
                updateInfo = result.info
            }
            // Aggressive realtime sync while the app is open.
            kotlinx.coroutines.delay(60 * 1000L)
        }
    }

    // External link / web search intent: ask which account opens it.
    LaunchedEffect(intent, state.loaded) {
        if (!state.loaded || intent == null) return@LaunchedEffect
        val url = when (intent.action) {
            Intent.ACTION_VIEW -> intent.dataString
            Intent.ACTION_WEB_SEARCH ->
                intent.getStringExtra("query")?.let {
                    UrlResolver.resolve(it, settings.searchEngine)
                }
            else -> null
        }
        if (!url.isNullOrBlank()) {
            if (state.accounts.isEmpty()) {
                val account = Account(name = "Akun 1", startUrl = url)
                store.addAccount(account)
                screen = Screen.Browser(account.id)
            } else {
                pendingUrl = url
            }
        }
    }

    MbTheme(themeMode = settings.themeMode, dynamicColor = settings.dynamicColor) {
        Box(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            when {
                !splashDone || !state.loaded -> SplashScreen(
                    onFinished = { splashDone = true },
                )

                settings.appLock && !unlocked -> LockScreen(
                    onUnlock = { unlocked = true },
                )

                else -> {
                    AnimatedContent(
                        targetState = screen,
                        transitionSpec = {
                            val forward = targetState !is Screen.Accounts
                            val enter = fadeIn(spring(stiffness = 320f)) +
                                slideInHorizontally(spring(stiffness = 320f)) {
                                    if (forward) it / 5 else -it / 5
                                } +
                                scaleIn(
                                    initialScale = 0.985f,
                                    animationSpec = spring(stiffness = 320f),
                                )
                            val exit = fadeOut(spring(stiffness = 320f)) +
                                slideOutHorizontally(spring(stiffness = 320f)) {
                                    if (forward) -it / 8 else it / 8
                                }
                            enter togetherWith exit
                        },
                        label = "screen",
                    ) { current ->
                        when (current) {
                            Screen.Accounts -> AccountsScreen(
                                state = state,
                                store = store,
                                onOpenAccount = { account ->
                                    screen = Screen.Browser(account.id)
                                },
                                onOpenSettings = {
                                    screen = Screen.Settings(Screen.Accounts)
                                },
                            )

                            is Screen.Browser -> {
                                val account = state.accounts
                                    .firstOrNull { it.id == current.accountId }
                                if (account == null) {
                                    LaunchedEffect(current.accountId) {
                                        screen = Screen.Accounts
                                    }
                                    Box(Modifier.fillMaxSize())
                                } else {
                                    BrowserScreen(
                                        account = account,
                                        state = state,
                                        store = store,
                                        dark = dark,
                                        onExit = { screen = Screen.Accounts },
                                        onSwitchAccount = { picked ->
                                            screen = Screen.Browser(picked.id)
                                        },
                                        onOpenSettings = {
                                            screen = Screen.Settings(current)
                                        },
                                    )
                                }
                            }

                            is Screen.Settings -> SettingsScreen(
                                state = state,
                                store = store,
                                onBack = { screen = current.returnTo },
                            )
                        }
                    }

                    updateInfo?.let { info ->
                        UpdateDialog(
                            info = info,
                            onDismiss = {
                                dismissedUpdate = info.version
                                updateInfo = null
                            },
                        )
                    }

                    pendingUrl?.let { url ->
                        AccountSwitcherSheet(
                            accounts = state.accounts,
                            currentId = "",
                            onDismiss = { pendingUrl = null },
                            onPick = { account ->
                                pendingUrl = null
                                val tab = TabItem(accountId = account.id, url = url)
                                val existing = state.tabs
                                    .filter { it.accountId == account.id }
                                store.setTabs(
                                    account.id,
                                    existing + tab,
                                    tab.id,
                                )
                                screen = Screen.Browser(account.id)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LockScreen(onUnlock: () -> Unit) {
    val context = LocalContext.current
    val activity = context as? ComponentActivity
    var tried by remember { mutableStateOf(false) }

    fun authenticate() {
        if (activity == null) {
            onUnlock()
            return
        }
        AppLock.authenticate(activity) { ok ->
            if (ok) onUnlock()
        }
    }

    LaunchedEffect(Unit) {
        if (!tried) {
            tried = true
            authenticate()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_launcher_foreground),
            contentDescription = null,
            modifier = Modifier
                .size(92.dp)
                .clip(RoundedCornerShape(26.dp)),
        )
        Spacer(Modifier.height(24.dp))
        Text("MB Account", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(22.dp))
        Button(
            onClick = { authenticate() },
            shape = RoundedCornerShape(18.dp),
        ) {
            androidx.compose.material3.Icon(
                Icons.Filled.Fingerprint,
                contentDescription = null,
            )
            Spacer(Modifier.size(8.dp))
            Text("Buka")
        }
    }
}
