package app.mb.account.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.mb.account.R
import app.mb.account.browser.Profiles
import app.mb.account.browser.SessionRegistry
import app.mb.account.data.Account
import app.mb.account.data.AppState
import app.mb.account.data.SortMode
import app.mb.account.data.Store
import app.mb.account.data.UrlResolver
import app.mb.account.data.newId
import kotlinx.coroutines.launch

private enum class BatchAction { DELETE, CLEAR_CACHE, CLEAR_DATA }

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AccountsScreen(
    state: AppState,
    store: Store,
    onOpenAccount: (Account) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    var query by remember { mutableStateOf("") }
    var tagFilter by remember { mutableStateOf<String?>(null) }
    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }
    var editorTarget by remember { mutableStateOf<Account?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf<Pair<BatchAction, Set<String>>?>(null) }
    var sortMenu by remember { mutableStateOf(false) }

    val settings = state.settings
    val tags = remember(state.accounts) {
        state.accounts.map { it.tag }.filter { it.isNotBlank() }.distinct().sorted()
    }
    val visible = remember(state.accounts, query, tagFilter, settings.sortMode) {
        val filtered = state.accounts.filter { account ->
            (tagFilter == null || account.tag == tagFilter) &&
                (query.isBlank() ||
                    account.name.contains(query, ignoreCase = true) ||
                    account.tag.contains(query, ignoreCase = true) ||
                    account.startUrl.contains(query, ignoreCase = true) ||
                    account.lastUrl.contains(query, ignoreCase = true))
        }
        val sorted = when (settings.sortMode) {
            SortMode.RECENT -> filtered.sortedWith(
                compareByDescending<Account> { it.pinned }
                    .thenByDescending { maxOf(it.lastOpenedAt, it.createdAt) },
            )
            SortMode.NAME -> filtered.sortedWith(
                compareByDescending<Account> { it.pinned }
                    .thenBy { it.name.lowercase() },
            )
            SortMode.CREATED -> filtered.sortedWith(
                compareByDescending<Account> { it.pinned }
                    .thenByDescending { it.createdAt },
            )
        }
        sorted
    }
    val visibleIds = remember(visible) { visible.map { it.id }.toSet() }
    // Selection must never outlive the filter: accounts hidden by search
    // or tag filter are dropped, so batch actions cannot hit accounts
    // the user cannot see.
    LaunchedEffect(visibleIds) {
        val pruned = pruneSelection(selected, visibleIds)
        if (pruned != selected) selected = pruned
    }
    val selecting = selected.isNotEmpty()
    val allSelected = allVisibleSelected(selected, visibleIds)

    BackHandler(enabled = selecting) { selected = emptySet() }

    fun notify(message: String) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(message)
        }
    }

    fun runBatch(action: BatchAction, ids: Set<String>) {
        val accounts = state.accounts.filter { it.id in ids }
        when (action) {
            BatchAction.DELETE -> {
                accounts.forEach { account ->
                    SessionRegistry.destroy(account.id)
                    Profiles.delete(account)
                }
                store.removeAccounts(ids)
                notify("${accounts.size} akun dihapus")
            }
            BatchAction.CLEAR_CACHE -> {
                accounts.forEach { account ->
                    Profiles.clearCache(
                        context,
                        account,
                        SessionRegistry.peek(account.id)?.liveWebViews().orEmpty(),
                    )
                }
                notify("Cache ${accounts.size} akun dibersihkan")
            }
            BatchAction.CLEAR_DATA -> {
                val wiped = accounts.count { account ->
                    Profiles.clearData(
                        context,
                        account,
                        SessionRegistry.peek(account.id)?.liveWebViews().orEmpty(),
                    )
                }
                notify(
                    if (wiped == accounts.size) {
                        "Data ${accounts.size} akun dihapus"
                    } else {
                        "Isolasi tidak didukung: cookie bersama tidak dihapus"
                    },
                )
            }
        }
        selected = emptySet()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            AnimatedVisibility(
                visible = !selecting,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 },
            ) {
                ExtendedFloatingActionButton(
                    onClick = {
                        editorTarget = null
                        showEditor = true
                    },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Akun") },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(20.dp),
                )
            }
        },
        bottomBar = {
            AnimatedVisibility(
                visible = selecting,
                enter = slideInVertically { it },
                exit = slideOutVertically { it },
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 3.dp,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        BatchButton(Icons.Filled.CleaningServices, "Cache") {
                            confirm = BatchAction.CLEAR_CACHE to selected
                        }
                        BatchButton(Icons.Filled.RestartAlt, "Hapus data") {
                            confirm = BatchAction.CLEAR_DATA to selected
                        }
                        BatchButton(
                            Icons.Filled.Delete,
                            "Hapus",
                            color = MaterialTheme.colorScheme.error,
                        ) {
                            confirm = BatchAction.DELETE to selected
                        }
                    }
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            if (app.mb.account.BuildConfig.SHOW_DUAL_ACCOUNT_TEST && !selecting) {
                androidx.compose.material3.TextButton(
                    onClick = { app.mb.account.feasibility.launchPair(context) },
                ) { Text("双账号验证") }
            }
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 8.dp, top = 16.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (selecting) {
                    IconButton(onClick = { selected = emptySet() }) {
                        Icon(Icons.Filled.Close, contentDescription = "Batal")
                    }
                    Text(
                        "${selected.size} dipilih",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = {
                            selected = if (allSelected) {
                                selected - visibleIds
                            } else {
                                selected + visibleIds
                            }
                        },
                    ) {
                        Icon(
                            Icons.Filled.SelectAll,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (allSelected) "Batal semua" else "Pilih semua")
                    }
                } else {
                    Image(
                        painter = painterResource(R.drawable.ic_launcher_foreground),
                        contentDescription = null,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp)),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("MB Account", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "${state.accounts.size} akun",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Filled.Settings, contentDescription = "Pengaturan")
                    }
                }
            }

            // Search
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Cari akun") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Bersihkan")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
            )

            if (!Profiles.supported) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                ) {
                    Text(
                        "Isolasi sesi tidak didukung WebView ini. " +
                            "Semua akun berbagi cookie & storage.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }
            }

            if (tags.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        FilterChip(
                            selected = tagFilter == null,
                            onClick = { tagFilter = null },
                            label = { Text("Semua") },
                        )
                    }
                    items(tags, key = { it }) { tag ->
                        FilterChip(
                            selected = tagFilter == tag,
                            onClick = { tagFilter = if (tagFilter == tag) null else tag },
                            label = { Text(tag) },
                        )
                    }
                }
            }

            // Sort + layout
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box {
                    TextButton(onClick = { sortMenu = true }) {
                        Icon(
                            Icons.AutoMirrored.Filled.Sort,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            when (settings.sortMode) {
                                SortMode.RECENT -> "Terakhir dibuka"
                                SortMode.NAME -> "Nama"
                                SortMode.CREATED -> "Terbaru"
                            },
                        )
                    }
                    DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                        SortMode.entries.forEach { mode ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        when (mode) {
                                            SortMode.RECENT -> "Terakhir dibuka"
                                            SortMode.NAME -> "Nama"
                                            SortMode.CREATED -> "Terbaru dibuat"
                                        },
                                    )
                                },
                                trailingIcon = {
                                    if (settings.sortMode == mode) {
                                        Icon(Icons.Filled.Check, contentDescription = null)
                                    }
                                },
                                onClick = {
                                    sortMenu = false
                                    store.updateSettings { it.copy(sortMode = mode) }
                                },
                            )
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                IconButton(
                    onClick = {
                        store.updateSettings { it.copy(gridView = !it.gridView) }
                    },
                ) {
                    Icon(
                        if (settings.gridView) Icons.AutoMirrored.Filled.ViewList else Icons.Filled.GridView,
                        contentDescription = "Tampilan",
                    )
                }
            }

            if (visible.isEmpty()) {
                EmptyAccounts(
                    hasAny = state.accounts.isNotEmpty(),
                    onAdd = {
                        editorTarget = null
                        showEditor = true
                    },
                )
            } else if (settings.gridView) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 158.dp),
                    contentPadding = PaddingValues(
                        start = 20.dp, end = 20.dp, top = 4.dp, bottom = 110.dp,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(visible, key = { it.id }) { account ->
                        AccountCard(
                            account = account,
                            grid = true,
                            selected = account.id in selected,
                            selecting = selecting,
                            onClick = {
                                if (selecting) {
                                    selected = toggle(selected, account.id)
                                } else {
                                    onOpenAccount(account)
                                }
                            },
                            onLongClick = { selected = toggle(selected, account.id) },
                            onEdit = {
                                editorTarget = account
                                showEditor = true
                            },
                            onAction = { action, ids -> confirm = action to ids },
                            store = store,
                            notify = ::notify,
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(
                        start = 20.dp, end = 20.dp, top = 4.dp, bottom = 110.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(visible, key = { it.id }) { account ->
                        AccountCard(
                            account = account,
                            grid = false,
                            selected = account.id in selected,
                            selecting = selecting,
                            onClick = {
                                if (selecting) {
                                    selected = toggle(selected, account.id)
                                } else {
                                    onOpenAccount(account)
                                }
                            },
                            onLongClick = { selected = toggle(selected, account.id) },
                            onEdit = {
                                editorTarget = account
                                showEditor = true
                            },
                            onAction = { action, ids -> confirm = action to ids },
                            store = store,
                            notify = ::notify,
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }
        }
    }

    if (showEditor) {
        AccountEditorSheet(
            existing = editorTarget,
            onDismiss = { showEditor = false },
            onSave = { account ->
                if (editorTarget == null) {
                    store.addAccount(account)
                    notify("Akun ditambahkan")
                } else {
                    store.editAccount(account)
                    notify("Akun disimpan")
                }
                showEditor = false
            },
            onSaveMany = { accounts ->
                store.addAccounts(accounts)
                notify("${accounts.size} akun ditambahkan")
                showEditor = false
            },
        )
    }

    confirm?.let { (action, ids) ->
        val count = ids.size
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = {
                Text(
                    when (action) {
                        BatchAction.DELETE -> "Hapus $count akun?"
                        BatchAction.CLEAR_CACHE -> "Bersihkan cache $count akun?"
                        BatchAction.CLEAR_DATA -> "Hapus data $count akun?"
                    },
                )
            },
            text = {
                Text(
                    when (action) {
                        BatchAction.DELETE -> "Sesi dan data akun ikut terhapus permanen."
                        BatchAction.CLEAR_CACHE -> "Login tetap aman."
                        BatchAction.CLEAR_DATA -> "Cookie dan storage dihapus. Akun akan logout."
                    } + if (Profiles.supported) {
                        ""
                    } else {
                        "\n\nIsolasi sesi tidak didukung WebView ini: " +
                            "semua akun berbagi cookie & storage, jadi data " +
                            "bersama tidak ikut terhapus per akun."
                    },
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirm = null
                        runBatch(action, ids)
                    },
                    colors = if (action == BatchAction.CLEAR_CACHE) {
                        ButtonDefaults.buttonColors()
                    } else {
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        )
                    },
                ) {
                    Text(
                        when (action) {
                            BatchAction.DELETE -> "Hapus"
                            BatchAction.CLEAR_CACHE -> "Bersihkan"
                            BatchAction.CLEAR_DATA -> "Hapus data"
                        },
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { confirm = null }) { Text("Batal") }
            },
        )
    }
}

private fun toggle(selected: Set<String>, id: String): Set<String> =
    if (id in selected) selected - id else selected + id

/** Drop selected ids that are not currently visible (filter/search). */
internal fun pruneSelection(selected: Set<String>, visibleIds: Set<String>): Set<String> =
    selected intersect visibleIds

/** True only when every visible account is selected (set, not count). */
internal fun allVisibleSelected(selected: Set<String>, visibleIds: Set<String>): Boolean =
    visibleIds.isNotEmpty() && selected.containsAll(visibleIds)

@Composable
private fun BatchButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    color: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
) {
    TextButton(onClick = onClick) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, color = color)
    }
}

@Composable
private fun EmptyAccounts(hasAny: Boolean, onAdd: () -> Unit) {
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
                .size(88.dp)
                .clip(RoundedCornerShape(24.dp)),
        )
        Spacer(Modifier.height(20.dp))
        Text(
            if (hasAny) "Tidak ditemukan" else "Belum ada akun",
            style = MaterialTheme.typography.titleLarge,
        )
        if (!hasAny) {
            Spacer(Modifier.height(16.dp))
            Button(onClick = onAdd, shape = RoundedCornerShape(16.dp)) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Tambah akun")
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AccountCard(
    account: Account,
    grid: Boolean,
    selected: Boolean,
    selecting: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onEdit: () -> Unit,
    onAction: (BatchAction, Set<String>) -> Unit,
    store: Store,
    notify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var menu by remember { mutableStateOf(false) }
    val host = UrlResolver.displayHost(account.lastUrl.ifBlank { account.startUrl })
    val container = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }

    Surface(
        color = container,
        shape = RoundedCornerShape(24.dp),
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        if (grid) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AccountAvatar(account.name, account.colorIndex, size = 46.dp)
                    Spacer(Modifier.weight(1f))
                    CardTrailing(
                        account, selected, selecting, menu,
                        onMenu = { menu = it },
                        onEdit = onEdit, onAction = onAction, store = store, notify = notify,
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    account.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    host,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                AccountMeta(account)
            }
        } else {
            Row(
                modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 14.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AccountAvatar(account.name, account.colorIndex, size = 50.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        account.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        host,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    AccountMeta(account)
                }
                CardTrailing(
                    account, selected, selecting, menu,
                    onMenu = { menu = it },
                    onEdit = onEdit, onAction = onAction, store = store, notify = notify,
                )
            }
        }
    }
}

@Composable
private fun AccountMeta(account: Account) {
    val parts = buildList {
        if (account.tag.isNotBlank()) add(account.tag)
        if (account.lastOpenedAt > 0) add(relativeTime(account.lastOpenedAt))
    }
    if (parts.isEmpty() && !account.pinned && !account.ephemeral) return
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(top = 3.dp),
    ) {
        if (account.pinned) {
            Icon(
                Icons.Filled.PushPin,
                contentDescription = "Dipin",
                modifier = Modifier.size(13.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(4.dp))
        }
        if (account.ephemeral) {
            Icon(
                Icons.Filled.Schedule,
                contentDescription = "Sementara",
                modifier = Modifier.size(13.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(4.dp))
        }
        if (parts.isNotEmpty()) {
            Text(
                parts.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CardTrailing(
    account: Account,
    selected: Boolean,
    selecting: Boolean,
    menu: Boolean,
    onMenu: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onAction: (BatchAction, Set<String>) -> Unit,
    store: Store,
    notify: (String) -> Unit,
) {
    if (selecting) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(
                    if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Icon(
                    Icons.Filled.Check,
                    contentDescription = "Dipilih",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(17.dp),
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        return
    }
    Box {
        IconButton(onClick = { onMenu(true) }) {
            Icon(Icons.Filled.MoreVert, contentDescription = "Opsi")
        }
        DropdownMenu(expanded = menu, onDismissRequest = { onMenu(false) }) {
            DropdownMenuItem(
                text = { Text("Edit") },
                leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                onClick = {
                    onMenu(false)
                    onEdit()
                },
            )
            DropdownMenuItem(
                text = { Text(if (account.pinned) "Lepas pin" else "Pin") },
                leadingIcon = { Icon(Icons.Filled.PushPin, contentDescription = null) },
                onClick = {
                    onMenu(false)
                    store.editAccount(account.copy(pinned = !account.pinned))
                },
            )
            DropdownMenuItem(
                text = { Text("Duplikat") },
                leadingIcon = { Icon(Icons.Filled.ContentCopy, contentDescription = null) },
                onClick = {
                    onMenu(false)
                    store.addAccount(
                        account.copy(
                            id = newId(),
                            name = "${account.name} salinan",
                            pinned = false,
                            createdAt = System.currentTimeMillis(),
                            lastOpenedAt = 0L,
                            lastUrl = "",
                            lastTitle = "",
                        ),
                    )
                    notify("Akun diduplikat")
                },
            )
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text("Bersihkan cache") },
                leadingIcon = { Icon(Icons.Filled.CleaningServices, contentDescription = null) },
                onClick = {
                    onMenu(false)
                    onAction(BatchAction.CLEAR_CACHE, setOf(account.id))
                },
            )
            DropdownMenuItem(
                text = { Text("Hapus data") },
                leadingIcon = { Icon(Icons.Filled.RestartAlt, contentDescription = null) },
                onClick = {
                    onMenu(false)
                    onAction(BatchAction.CLEAR_DATA, setOf(account.id))
                },
            )
            DropdownMenuItem(
                text = {
                    Text("Hapus akun", color = MaterialTheme.colorScheme.error)
                },
                leadingIcon = {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                    )
                },
                onClick = {
                    onMenu(false)
                    onAction(BatchAction.DELETE, setOf(account.id))
                },
            )
        }
    }
}

// Referenced to keep the icon set explicit for R8 (no reflection involved).
@Suppress("unused")
private val keepIcons = listOf(
    Icons.Filled.CheckCircle,
    Icons.Filled.DeleteSweep,
)
