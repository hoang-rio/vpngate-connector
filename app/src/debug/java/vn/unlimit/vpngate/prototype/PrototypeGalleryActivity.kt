package vn.unlimit.vpngate.prototype

import android.content.res.Configuration
import android.os.Bundle
import android.app.Activity
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import kotlinx.coroutines.launch
import vn.unlimit.vpngate.R
import java.util.Locale

class PrototypeGalleryActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val style = ProtoStyle.fromKey(intent.getStringExtra("style"))
        val nav = ProtoNav.fromKey(intent.getStringExtra("nav"))
        val switcher = ProtoSwitcher.fromKey(intent.getStringExtra("switcher"))
        val screen = ProtoScreen.fromKey(intent.getStringExtra("screen"))
        val dark = intent.getBooleanExtra("dark", false)
        val localeVi = intent.getStringExtra("locale")?.lowercase() != "en"
        val fontScale = intent.getFloatExtra("fontScale", -1f)
        setContent {
            val base = LocalConfiguration.current
            val config = remember(localeVi, fontScale) {
                Configuration(base).apply {
                    setLocale(if (localeVi) Locale("vi") else Locale.ENGLISH)
                    if (fontScale > 0f) this.fontScale = fontScale
                }
            }
            CompositionLocalProvider(LocalConfiguration provides config) {
                PrototypeApp(style, nav, switcher, screen, dark, localeVi)
            }
        }
    }
}

private data class ProtoState(
    val style: ProtoStyle,
    val nav: ProtoNav,
    val switcher: ProtoSwitcher,
    val screen: ProtoScreen,
    val dark: Boolean,
    val localeVi: Boolean,
    val paidMode: Boolean = false,
    val connState: ConnState = ConnState.DISCONNECTED,
    val selectedServerId: Int = 1,
    val selectedTabFree: Int = 0,
    val selectedTabPaid: Int = 0,
    val protoFilter: String = "All",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PrototypeApp(
    initialStyle: ProtoStyle,
    initialNav: ProtoNav,
    initialSwitcher: ProtoSwitcher,
    initialScreen: ProtoScreen,
    initialDark: Boolean,
    initialLocaleVi: Boolean,
) {
    var s by remember {
        mutableStateOf(
            ProtoState(
                style = initialStyle,
                nav = initialNav,
                switcher = initialSwitcher,
                screen = initialScreen,
                dark = initialDark,
                localeVi = initialLocaleVi,
                paidMode = initialScreen == ProtoScreen.PAID_HOME,
            )
        )
    }
    var showControls by rememberSaveable { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    PrototypeTheme(style = s.style, dark = s.dark, paidContext = s.paidMode) {
        Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            val onSwitch = {
                s = s.copy(
                    paidMode = !s.paidMode,
                    screen = if (!s.paidMode) ProtoScreen.PAID_HOME else ProtoScreen.LIST,
                    selectedTabFree = 0,
                    selectedTabPaid = 0,
                )
            }
            if (s.nav == ProtoNav.DRAWER) {
                DrawerShell(state = s, onState = { s = it }, onSwitch = onSwitch)
            } else {
                BottomNavShell(state = s, onState = { s = it }, onSwitch = onSwitch)
            }

            SmallFloatingActionButton(
                onClick = { showControls = true },
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 96.dp),
                containerColor = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Text("⚙", fontSize = 18.sp)
            }

            if (showControls) {
                ModalBottomSheet(onDismissRequest = { showControls = false }, sheetState = sheetState) {
                    ControlsSheet(state = s, onState = { s = it }, onClose = { showControls = false })
                }
            }
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ControlsSheet(state: ProtoState, onState: (ProtoState) -> Unit, onClose: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp).navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.proto_controls), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            IconButton(onClick = onClose) { Icon(Icons.Default.Close, contentDescription = null) }
        }
        Text("Style", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            ProtoStyle.entries.forEach { opt ->
                FilterChip(selected = state.style == opt, onClick = { onState(state.copy(style = opt)) }, label = { Text(opt.label) })
            }
        }
        Text("Navigation / Switcher / Screen", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            ProtoNav.entries.forEach { opt -> FilterChip(selected = state.nav == opt, onClick = { onState(state.copy(nav = opt)) }, label = { Text(opt.key) }) }
            ProtoSwitcher.entries.forEach { opt -> FilterChip(selected = state.switcher == opt, onClick = { onState(state.copy(switcher = opt)) }, label = { Text(opt.key.uppercase()) }) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            ProtoScreen.entries.forEach { opt -> FilterChip(selected = state.screen == opt, onClick = { onState(state.copy(screen = opt, paidMode = opt == ProtoScreen.PAID_HOME)) }, label = { Text(opt.key) }) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.proto_dark_mode)); Switch(checked = state.dark, onCheckedChange = { onState(state.copy(dark = it)) })
            Text("VI"); Switch(checked = state.localeVi, onCheckedChange = { onState(state.copy(localeVi = it)) })
        }
        Text(stringResource(R.string.proto_mock_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DrawerShell(state: ProtoState, onState: (ProtoState) -> Unit, onSwitch: () -> Unit) {
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val items = listOf(
        DrawerItem("get_pro", "Get Pro", Icons.Default.Star),
        DrawerItem("home", stringResource(R.string.home), Icons.Default.Home),
        DrawerItem("paid", stringResource(R.string.paid_server), Icons.Default.Star),
        DrawerItem("status", stringResource(R.string.status), Icons.Default.Info),
        DrawerItem("setting", stringResource(R.string.setting), Icons.Default.Settings),
        DrawerItem("help", stringResource(R.string.help), Icons.Default.Info),
        DrawerItem("about", stringResource(R.string.about), Icons.Default.Info),
    )
    var selectedDrawer by remember { mutableStateOf("home") }
    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Spacer(Modifier.height(12.dp))
                Text("VPN Gate", modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                HorizontalDivider()
                items.forEach { item ->
                    NavigationDrawerItem(
                        icon = { Icon(item.icon, contentDescription = null) },
                        label = { Text(item.label) },
                        selected = selectedDrawer == item.id,
                        onClick = {
                            selectedDrawer = item.id
                            scope.launch { drawerState.close() }
                            when (item.id) {
                                "paid" -> onState(state.copy(paidMode = true, screen = ProtoScreen.PAID_HOME))
                                "home" -> onState(state.copy(paidMode = false, screen = ProtoScreen.LIST))
                                "status" -> onState(state.copy(paidMode = false, screen = ProtoScreen.STATUS))
                                "setting" -> onState(state.copy(paidMode = false, screen = ProtoScreen.SETTINGS))
                                else -> {}
                            }
                        },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                    )
                }
            }
        }
    ) {
        ScreenScaffold(
            state = state, onState = onState, onSwitch = onSwitch,
            onMenu = { scope.launch { drawerState.open() } },
            showBottomNav = false
        )
    }
}

private data class DrawerItem(val id: String, val label: String, val icon: ImageVector)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BottomNavShell(state: ProtoState, onState: (ProtoState) -> Unit, onSwitch: () -> Unit) {
    ScreenScaffold(state = state, onState = onState, onSwitch = onSwitch, onMenu = null, showBottomNav = true)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScreenScaffold(
    state: ProtoState,
    onState: (ProtoState) -> Unit,
    onSwitch: () -> Unit,
    onMenu: (() -> Unit)?,
    showBottomNav: Boolean,
) {
    val tokens = protoTokens()
    val accent = MaterialTheme.colorScheme.accentForContext(state.paidMode, tokens.paidAccent)
    val topTitle = when {
        state.paidMode -> stringResource(R.string.proto_paid_server)
        state.screen == ProtoScreen.STATUS -> stringResource(R.string.proto_screen_status)
        state.screen == ProtoScreen.DETAIL -> stringResource(R.string.proto_screen_detail)
        state.screen == ProtoScreen.SETTINGS -> stringResource(R.string.proto_screen_settings)
        else -> "VPN Gate"
    }
    val topContainer = when {
        state.paidMode -> tokens.paidContainer
        state.dark -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.primary
    }
    val topContent = when {
        state.paidMode -> tokens.paidOnContainer
        state.dark -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onPrimary
    }
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        window.statusBarColor = topContainer.toArgb()
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
    }
    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text(topTitle, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    navigationIcon = {
                        if (onMenu != null) IconButton(onClick = onMenu) { Icon(Icons.Default.Menu, contentDescription = stringResource(R.string.proto_open_drawer)) }
                    },
                    actions = {
                        if (state.switcher == ProtoSwitcher.S2) {
                            val label = if (state.paidMode) stringResource(R.string.proto_free_server) else stringResource(R.string.proto_paid_server)
                            FilledTonalButton(
                                onClick = onSwitch,
                                modifier = Modifier.padding(end = 8.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = Color.White.copy(alpha = 0.20f),
                                    contentColor = topContent
                                ),
                                shape = RoundedCornerShape(999.dp)
                            ) { Text(label, maxLines = 1) }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = topContainer,
                        titleContentColor = topContent,
                        navigationIconContentColor = topContent,
                        actionIconContentColor = topContent,
                    )
                )
                if (state.switcher == ProtoSwitcher.S1) {
                    SwitcherS1(paidMode = state.paidMode, onSwitch = onSwitch, paidAccent = tokens.paidAccent, paidContainer = tokens.paidContainer, paidOnContainer = tokens.paidOnContainer)
                }
            }
        },
        bottomBar = {
            if (showBottomNav) {
                if (state.paidMode) PaidBottomNav(state = state, onState = onState, paidAccent = tokens.paidAccent)
                else FreeBottomNav(state = state, onState = onState)
            }
        }
    ) { inner ->
        Box(Modifier.fillMaxSize().padding(inner)) {
            val selected = mockServers().first { it.id == state.selectedServerId }
            when {
                state.paidMode && (state.screen == ProtoScreen.PAID_HOME || (showBottomNav && state.selectedTabPaid == 0)) -> PaidHomeScreen(state)
                state.paidMode && showBottomNav && state.selectedTabPaid == 1 -> ServerListScreen(state, onState, onSelect = { onState(state.copy(selectedServerId = it.id, screen = ProtoScreen.DETAIL)) })
                state.paidMode && showBottomNav && state.selectedTabPaid == 2 -> PaidPersonalScreen(state)
                state.paidMode -> PaidHomeScreen(state)
                state.screen == ProtoScreen.STATUS -> StatusScreen(state = state, onState = onState, server = selected)
                state.screen == ProtoScreen.DETAIL -> DetailScreen(state = state, onState = onState, server = selected)
                state.screen == ProtoScreen.SETTINGS || (showBottomNav && state.selectedTabFree == 2) -> SettingsScreen(state)
                showBottomNav && state.selectedTabFree == 1 -> StatusScreen(state = state, onState = onState, server = selected)
                else -> ServerListScreen(state, onState, onSelect = { onState(state.copy(selectedServerId = it.id, screen = ProtoScreen.DETAIL)) })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwitcherS1(paidMode: Boolean, onSwitch: () -> Unit, paidAccent: Color, paidContainer: Color, paidOnContainer: Color) {
    val options = listOf(stringResource(R.string.proto_free_server), stringResource(R.string.proto_paid_server))
    val selected = if (paidMode) 1 else 0
    SingleChoiceSegmentedButtonRow(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp).height(48.dp)
    ) {
        options.forEachIndexed { index, label ->
            val isPaidOption = index == 1
            SegmentedButton(
                selected = selected == index,
                onClick = { if (selected != index) onSwitch() },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                icon = {},
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = if (isPaidOption) paidContainer else MaterialTheme.colorScheme.primaryContainer,
                    activeContentColor = if (isPaidOption) paidOnContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                    inactiveContainerColor = MaterialTheme.colorScheme.surface,
                    inactiveContentColor = MaterialTheme.colorScheme.onSurface,
                )
            ) { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
    }
}

@Composable
private fun FreeBottomNav(state: ProtoState, onState: (ProtoState) -> Unit) {
    val items = listOf(
        Triple(0, stringResource(R.string.proto_tab_servers), Icons.Default.Home),
        Triple(1, stringResource(R.string.proto_tab_connect), Icons.Default.Info),
        Triple(2, stringResource(R.string.proto_tab_settings), Icons.Default.Settings),
    )
    val selected = when (state.screen) {
        ProtoScreen.STATUS -> 1
        ProtoScreen.SETTINGS -> 2
        else -> state.selectedTabFree
    }
    NavigationBar {
        items.forEach { (idx, label, icon) ->
            NavigationBarItem(
                selected = selected == idx,
                onClick = {
                    val screen = when (idx) { 1 -> ProtoScreen.STATUS; 2 -> ProtoScreen.SETTINGS; else -> ProtoScreen.LIST }
                    onState(state.copy(selectedTabFree = idx, screen = screen))
                },
                icon = { Icon(icon, contentDescription = null) },
                label = { Text(label, maxLines = 1) }
            )
        }
    }
}

@Composable
private fun PaidBottomNav(state: ProtoState, onState: (ProtoState) -> Unit, paidAccent: Color) {
    val items = listOf(
        Triple(0, stringResource(R.string.proto_tab_home), Icons.Default.Home),
        Triple(1, stringResource(R.string.proto_tab_servers), Icons.Default.Search),
        Triple(2, stringResource(R.string.proto_tab_personal), Icons.Default.Person),
    )
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
        items.forEach { (idx, label, icon) ->
            NavigationBarItem(
                selected = state.selectedTabPaid == idx,
                onClick = {
                    val screen = when (idx) { 1 -> ProtoScreen.LIST; 2 -> ProtoScreen.PAID_HOME; else -> ProtoScreen.PAID_HOME }
                    onState(state.copy(selectedTabPaid = idx, screen = screen))
                },
                icon = { Icon(icon, contentDescription = null, tint = if (state.selectedTabPaid == idx) paidAccent else MaterialTheme.colorScheme.onSurfaceVariant) },
                label = { Text(label, maxLines = 1, color = if (state.selectedTabPaid == idx) paidAccent else MaterialTheme.colorScheme.onSurfaceVariant) }
            )
        }
    }
}

@Composable
private fun ServerListScreen(state: ProtoState, onState: (ProtoState) -> Unit, onSelect: (MockServer) -> Unit) {
    val servers = remember { mockServers() }
    val ads = remember { mockAds() }
    val tokens = protoTokens()
    var query by rememberSaveable { mutableStateOf("") }
    var sortBy by rememberSaveable { mutableStateOf("score") }
    val filters = listOf("All", "TCP", "UDP", "SSTP", "L2TP")
    val filtered = servers.filter { s ->
        val matchQ = query.isBlank() || s.countryEn.contains(query, true) || s.countryVi.contains(query, true) || s.cityEn.contains(query, true) || s.ip.contains(query)
        val matchProto = state.protoFilter == "All" || s.protocols.any { it.contains(state.protoFilter, true) }
        matchQ && matchProto
    }.let { list ->
        when (sortBy) { "ping" -> list.sortedBy { it.pingMs ?: 9999 }; "speed" -> list.sortedByDescending { it.speedMbps ?: -1 }; else -> list.sortedByDescending { it.score } }
    }
    val connected = servers.firstOrNull { it.id == state.selectedServerId }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (state.style == ProtoStyle.HUB && state.connState == ConnState.CONNECTED && connected != null) {
                item { MiniStatusBanner(connected = connected, state = state, onOpen = { onState(state.copy(screen = ProtoScreen.STATUS)) }) }
            }
            item {
                OutlinedTextField(
                    value = query, onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(stringResource(R.string.proto_search_hint)) },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    singleLine = true,
                    shape = RoundedCornerShape(999.dp)
                )
            }
            item {
                if (state.style == ProtoStyle.COMPACT) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.weight(1f)) {
                            filters.forEachIndexed { i, f ->
                                SegmentedButton(
                                    selected = state.protoFilter == f,
                                    onClick = { onState(state.copy(protoFilter = f)) },
                                    shape = SegmentedButtonDefaults.itemShape(i, filters.size),
                                    icon = {},
                                ) { Text(f, maxLines = 1, style = MaterialTheme.typography.labelSmall) }
                            }
                        }
                    }
                } else {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("score" to stringResource(R.string.proto_sort_score), "ping" to stringResource(R.string.proto_sort_ping), "speed" to stringResource(R.string.proto_sort_speed)).forEach { (k, label) ->
                            FilterChip(selected = sortBy == k, onClick = { sortBy = k }, label = { Text(label) })
                        }
                        FilterChip(selected = false, onClick = {}, label = { Text(stringResource(R.string.proto_filter)) })
                    }
                }
            }
            val withAds = buildList {
                filtered.forEachIndexed { index, server ->
                    add(server)
                    if (!state.paidMode && index == 2) add(ads[0])
                    if (!state.paidMode && index == 7) add(ads[1])
                }
            }
            itemsIndexed(withAds, key = { idx, item -> "${item.id}-$idx" }) { _, item ->
                if (item.isAd) AdMockCard() else ServerCard(
                    server = item,
                    state = state,
                    isConnected = state.connState == ConnState.CONNECTED && item.id == state.selectedServerId,
                    onClick = { onSelect(item) }
                )
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
        if (!state.paidMode) {
            Surface(shadowElevation = 6.dp, color = MaterialTheme.colorScheme.surface) {
                BannerAdMock(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp))
            }
        }
    }
}

@Composable
private fun MiniStatusBanner(connected: MockServer, state: ProtoState, onOpen: () -> Unit) {
    val tokens = protoTokens()
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth().clickable { onOpen() },
        shape = RoundedCornerShape(tokens.cardRadius.dp)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).background(Color(0xFF1DB954), CircleShape))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.proto_connected), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                Text("${connected.flag} ${countryName(connected, state.localeVi)} · ${connected.ip}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            Text("›", fontSize = 22.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}

@Composable
private fun AdMockCard() {
    val tokens = protoTokens()
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(tokens.cardRadius.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).background(MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                Text("AD", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.proto_ad_label), fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Sponsored placement / Vị trí quảng cáo mẫu", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun BannerAdMock(modifier: Modifier = Modifier, visible: Boolean = true) {
    if (!visible) return
    OutlinedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 12.dp),
        ) {
            Box(
                modifier = Modifier.align(Alignment.CenterStart)
                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.18f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text("AD", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Banner Ad (mock) / Banner quảng cáo (mẫu)", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("320 × 50", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ServerCard(server: MockServer, state: ProtoState, isConnected: Boolean, onClick: () -> Unit) {
    val tokens = protoTokens()
    val accent = MaterialTheme.colorScheme.accentForContext(state.paidMode, tokens.paidAccent)
    val border = if (isConnected) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
    val container = if (isConnected) accent.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        shape = RoundedCornerShape(tokens.cardRadius.dp),
        colors = CardDefaults.cardColors(containerColor = container),
        border = androidx.compose.foundation.BorderStroke(if (isConnected) 1.5.dp else 1.dp, border)
    ) {
        if (state.style == ProtoStyle.COMPACT) {
            CompactServerRow(server, state, isConnected, accent)
        } else {
            StandardServerRow(server, state, isConnected, accent)
        }
    }
}

@Composable
private fun StandardServerRow(server: MockServer, state: ProtoState, isConnected: Boolean, accent: Color) {
    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        FlagBlock(server.flag)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(countryName(server, state.localeVi), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                if (isConnected) {
                    Spacer(Modifier.width(8.dp))
                    StatusPill(stringResource(R.string.proto_connected), Color(0xFF1B7F4B))
                }
            }
            Text(cityName(server, state.localeVi), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                PingBadge(server.pingMs)
                Text(speedText(server.speedMbps), style = MaterialTheme.typography.bodySmall)
                Text("•", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${server.score}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            server.protocols.take(2).forEach { p -> ProtocolChip(p, small = false) }
        }
    }
}

@Composable
private fun CompactServerRow(server: MockServer, state: ProtoState, isConnected: Boolean, accent: Color) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        FlagBlock(server.flag, size = 34)
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(countryName(server, state.localeVi), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                if (isConnected) { Spacer(Modifier.width(6.dp)); StatusPill("ON", Color(0xFF1B7F4B)) }
            }
            Text(cityName(server, state.localeVi), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { server.protocols.take(2).forEach { ProtocolChip(it, small = true) } }
        }
        Row(Modifier.width(190.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            MetricCell(label = "Ping", value = server.pingMs?.let { "${it}ms" } ?: "—", color = pingColor(server.pingMs))
            MetricCell(label = "Speed", value = speedText(server.speedMbps), color = MaterialTheme.colorScheme.onSurface)
            MetricCell(label = "Score", value = shortScore(server.score), color = accent)
        }
    }
}

@Composable
private fun MetricCell(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.End, modifier = Modifier.width(60.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = color, maxLines = 1)
    }
}

@Composable
private fun FlagBlock(flag: String, size: Int = 42) {
    Box(
        Modifier.size(size.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) { Text(flag, fontSize = (size * 0.45f).sp) }
}

@Composable
private fun PingBadge(pingMs: Int?) {
    val c = pingColor(pingMs)
    Box(Modifier.background(c.copy(alpha = 0.14f), RoundedCornerShape(999.dp)).padding(horizontal = 8.dp, vertical = 3.dp)) {
        Text(pingMs?.let { "${it} ms" } ?: "timeout", color = c, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun StatusPill(text: String, color: Color) {
    Box(Modifier.background(color.copy(alpha = 0.14f), RoundedCornerShape(999.dp)).padding(horizontal = 8.dp, vertical = 3.dp)) {
        Text(text, color = color, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ProtocolChip(name: String, small: Boolean) {
    val short = when {
        name.contains("UDP", true) -> "UDP"
        name.contains("TCP", true) -> "TCP"
        name.contains("SSTP", true) -> "SSTP"
        name.contains("L2TP", true) -> "L2TP"
        else -> name.take(4)
    }
    Box(
        Modifier.background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(6.dp))
            .padding(horizontal = if (small) 5.dp else 7.dp, vertical = if (small) 2.dp else 3.dp)
    ) { Text(short, style = if (small) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer) }
}

private fun pingColor(ping: Int?): Color = when {
    ping == null -> Color(0xFFD14343)
    ping < 80 -> Color(0xFF1B8F4A)
    ping < 180 -> Color(0xFFCC8A00)
    else -> Color(0xFFD14343)
}
private fun speedText(mbps: Int?): String = mbps?.let { if (it >= 1000) String.format("%.1f Gbps", it / 1000f) else "$it Mbps" } ?: "—"
private fun shortScore(score: Int): String = if (score >= 1000) String.format("%.1fk", score / 1000f) else score.toString()
private fun countryName(s: MockServer, vi: Boolean) = if (vi) s.countryVi else s.countryEn
private fun cityName(s: MockServer, vi: Boolean) = if (vi) s.cityVi else s.cityEn

@Composable
private fun StatusScreen(state: ProtoState, onState: (ProtoState) -> Unit, server: MockServer) {
    val tokens = protoTokens()
    val accent = MaterialTheme.colorScheme.accentForContext(state.paidMode, tokens.paidAccent)
    val connColor = when (state.connState) {
        ConnState.CONNECTED -> Color(0xFF1B8F4A)
        ConnState.CONNECTING -> Color(0xFFCC8A00)
        ConnState.DISCONNECTED -> MaterialTheme.colorScheme.outline
    }
    val connLabel = when (state.connState) {
        ConnState.CONNECTED -> stringResource(R.string.proto_connected)
        ConnState.CONNECTING -> stringResource(R.string.proto_connecting)
        ConnState.DISCONNECTED -> stringResource(R.string.proto_disconnected)
    }
    val nextState = when (state.connState) {
        ConnState.DISCONNECTED -> ConnState.CONNECTING
        ConnState.CONNECTING -> ConnState.CONNECTED
        ConnState.CONNECTED -> ConnState.DISCONNECTED
    }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(server.flag + "  " + countryName(server, state.localeVi), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("${cityName(server, state.localeVi)} · ${server.ip}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)

        when (state.style) {
            ProtoStyle.HUB -> {
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier.size(tokens.statusButtonSize.dp).clip(CircleShape).background(connColor).clickable { onState(state.copy(connState = nextState)) },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("⏻", fontSize = 42.sp, color = Color.White)
                        Text(if (state.connState == ConnState.CONNECTED) stringResource(R.string.proto_disconnect) else stringResource(R.string.proto_connect), color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
                Text(connLabel, color = connColor, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium)
                HubStatsGrid(server)
            }
            ProtoStyle.CLEAN -> {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(tokens.cardRadius.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                ) {
                    Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(12.dp).background(connColor, CircleShape))
                            Spacer(Modifier.width(8.dp))
                            Text(connLabel, fontWeight = FontWeight.SemiBold, color = connColor)
                        }
                        Box(
                            modifier = Modifier.size(tokens.statusButtonSize.dp).clip(CircleShape).background(connColor).clickable { onState(state.copy(connState = nextState)) },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("⏻", fontSize = 30.sp, color = Color.White)
                                Text(if (state.connState == ConnState.CONNECTED) "ON" else "OFF", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                        CleanStatsGrid(server)
                    }
                }
            }
            ProtoStyle.COMPACT -> {
                OutlinedCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(tokens.cardRadius.dp)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(10.dp).background(connColor, CircleShape))
                                Spacer(Modifier.width(8.dp))
                                Text(connLabel, fontWeight = FontWeight.SemiBold, color = connColor)
                            }
                            FilledTonalButton(onClick = { onState(state.copy(connState = nextState)) }) {
                                Text(if (state.connState == ConnState.CONNECTED) stringResource(R.string.proto_disconnect) else stringResource(R.string.proto_connect))
                            }
                        }
                        HorizontalDivider()
                        CompactStatTable(server, connLabel)
                    }
                }
                Box(
                    modifier = Modifier.size(tokens.statusButtonSize.dp).clip(RoundedCornerShape(24.dp)).background(connColor.copy(alpha = 0.15f)).clickable { onState(state.copy(connState = nextState)) },
                    contentAlignment = Alignment.Center
                ) {
                    Text("⏻", fontSize = 40.sp, color = connColor)
                }
            }
        }

        OutlinedButton(onClick = { onState(state.copy(connState = nextState)) }, modifier = Modifier.fillMaxWidth()) {
            Text(when (state.connState) {
                ConnState.DISCONNECTED -> stringResource(R.string.proto_tap_to_connect)
                ConnState.CONNECTING -> stringResource(R.string.proto_connecting)
                ConnState.CONNECTED -> stringResource(R.string.proto_disconnect)
            })
        }
        BannerAdMock()
    }
}

@Composable
private fun HubStatsGrid(server: MockServer) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile(stringResource(R.string.proto_download), "12.4 MB/s", Modifier.weight(1f))
            StatTile(stringResource(R.string.proto_upload), "3.1 MB/s", Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile(stringResource(R.string.proto_session), "00:14:32", Modifier.weight(1f))
            StatTile(stringResource(R.string.proto_latency), server.pingMs?.let { "$it ms" } ?: "timeout", Modifier.weight(1f))
        }
    }
}

@Composable
private fun CleanStatsGrid(server: MockServer) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile(stringResource(R.string.proto_download), "12.4 MB/s", Modifier.weight(1f))
            StatTile(stringResource(R.string.proto_upload), "3.1 MB/s", Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile(stringResource(R.string.proto_session), "00:14:32", Modifier.weight(1f))
            StatTile(stringResource(R.string.proto_uptime), "${server.uptimeHours} h", Modifier.weight(1f))
        }
    }
}

@Composable
private fun CompactStatTable(server: MockServer, status: String) {
    val rows = listOf(
        stringResource(R.string.proto_status_label) to status,
        "IP" to server.ip,
        stringResource(R.string.proto_latency) to (server.pingMs?.let { "$it ms" } ?: "timeout"),
        stringResource(R.string.proto_download) to "12.4 MB/s",
        stringResource(R.string.proto_upload) to "3.1 MB/s",
        stringResource(R.string.proto_session) to "00:14:32",
    )
    Column {
        rows.forEach { (k, v) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(k, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(v, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    val tokens = protoTokens()
    Card(modifier = modifier, shape = RoundedCornerShape((tokens.cardRadius - 4).coerceAtLeast(8).dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DetailScreen(state: ProtoState, onState: (ProtoState) -> Unit, server: MockServer) {
    val tokens = protoTokens()
    var selectedProto by rememberSaveable { mutableStateOf("OpenVPN TCP") }
    var expanded by rememberSaveable { mutableStateOf(false) }
    val protocols = listOf("OpenVPN TCP", "OpenVPN UDP", "SSTP", "L2TP")
    val accent = MaterialTheme.colorScheme.accentForContext(state.paidMode, tokens.paidAccent)

    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(shape = RoundedCornerShape(tokens.cardRadius.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    FlagBlock(server.flag, size = 52)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(countryName(server, state.localeVi), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(cityName(server, state.localeVi), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(server.ip, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    }
                    OutlinedButton(onClick = { /* mock copy */ }) { Text(stringResource(R.string.proto_copy_ip)) }
                }
            }

            Text(stringResource(R.string.proto_protocol), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                protocols.forEach { p ->
                    FilterChip(selected = selectedProto == p, onClick = { selectedProto = p }, label = { Text(p) })
                }
            }

            Text("Stats", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile(stringResource(R.string.proto_latency), server.pingMs?.let { "$it ms" } ?: "timeout", Modifier.weight(1f))
                    StatTile(stringResource(R.string.speed), speedText(server.speedMbps), Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile(stringResource(R.string.score), server.score.toString(), Modifier.weight(1f))
                    StatTile(stringResource(R.string.proto_uptime), "${server.uptimeHours} h", Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile(stringResource(R.string.proto_sessions), "${server.sessions} / ${server.totalSessions}", Modifier.weight(1f))
                    StatTile(stringResource(R.string.proto_owner), server.owner, Modifier.weight(1f))
                }
            }

            OutlinedCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(tokens.cardRadius.dp)) {
                Column(Modifier.padding(14.dp)) {
                    Row(Modifier.fillMaxWidth().clickable { expanded = !expanded }, horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.proto_advanced), fontWeight = FontWeight.SemiBold)
                        Text(if (expanded) "▲" else "▼")
                    }
                    if (expanded) {
                        Spacer(Modifier.height(10.dp))
                        Text("Hostname: public-vpn-${server.id}.opengw.net", style = MaterialTheme.typography.bodySmall)
                        Text("Operator: ${server.owner}", style = MaterialTheme.typography.bodySmall)
                        Text("Total users: ${server.totalSessions}", style = MaterialTheme.typography.bodySmall)
                        Text("Protocol selected: $selectedProto", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            Spacer(Modifier.height(80.dp))
        }

        Column {
            BannerAdMock(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
            Surface(shadowElevation = 8.dp) {
            Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp)) {
                val isConnected = state.connState == ConnState.CONNECTED && state.selectedServerId == server.id
                val buttonContainer = if (isConnected) MaterialTheme.colorScheme.error else accent
                val buttonContent = when {
                    isConnected -> MaterialTheme.colorScheme.onError
                    state.paidMode -> tokens.paidOnAccent
                    else -> MaterialTheme.colorScheme.onPrimary
                }
                Button(
                    onClick = {
                        val next = when {
                            isConnected -> ConnState.DISCONNECTED
                            state.connState == ConnState.CONNECTING -> ConnState.CONNECTED
                            else -> ConnState.CONNECTING
                        }
                        onState(state.copy(connState = next, selectedServerId = server.id))
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = buttonContainer, contentColor = buttonContent)
                ) {
                    Text(if (isConnected) stringResource(R.string.proto_disconnect) else stringResource(R.string.proto_connect))
                }
            }
        }
        }
    }
}

@Composable
private fun SettingsScreen(state: ProtoState) {
    val tokens = protoTokens()
    var noti by rememberSaveable { mutableStateOf(true) }
    var udp by rememberSaveable { mutableStateOf(true) }
    var domain by rememberSaveable { mutableStateOf(false) }
    var autoReconnect by rememberSaveable { mutableStateOf(true) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text(stringResource(R.string.proto_screen_settings), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(4.dp)) }
        item { SettingsGroup(title = "Connection") {
            SettingSwitch("Auto reconnect / Tự kết nối lại", "Reconnect when network changes", autoReconnect) { autoReconnect = it }
            HorizontalDivider()
            SettingSwitch("Include UDP servers / Bao gồm UDP", "Show UDP servers in list", udp) { udp = it }
            HorizontalDivider()
            SettingSwitch("Use domain name / Dùng tên miền", "Prefer .opengw.net hostname", domain) { domain = it }
        } }
        item { SettingsGroup(title = "Notifications") {
            SettingSwitch("Speed in notification / Tốc độ trong thông báo", "Show speed stats while connected", noti) { noti = it }
        } }
        item { SettingsGroup(title = "Appearance") {
            SettingValue("Startup screen / Màn hình khởi động", "List screen / Màn hình danh sách")
            HorizontalDivider()
            SettingValue("Cache time / Thời gian cache", "30 minutes / 30 phút")
        } }
        item { Spacer(Modifier.navigationBarsPadding()) }
    }
}

@Composable
private fun SettingsGroup(title: String, content: @Composable () -> Unit) {
    val tokens = protoTokens()
    Card(shape = RoundedCornerShape(tokens.cardRadius.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))) {
        Column(Modifier.fillMaxWidth()) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp))
            content()
        }
    }
}

@Composable
private fun SettingSwitch(title: String, subtitle: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(subtitle) },
        trailingContent = { Switch(checked = checked, onCheckedChange = onChecked) }
    )
}

@Composable
private fun SettingValue(title: String, value: String) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(value, color = MaterialTheme.colorScheme.primary) }
    )
}

@Composable
private fun PaidHomeScreen(state: ProtoState) {
    val tokens = protoTokens()
    val accent = tokens.paidAccent
    val sessions = remember { mockPaidSessions() }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Card(
                shape = RoundedCornerShape(tokens.cardRadius.dp),
                colors = CardDefaults.cardColors(containerColor = accent.copy(alpha = 0.12f))
            ) {
                Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.proto_data_remaining), style = MaterialTheme.typography.labelLarge, color = accent)
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("128.4", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, color = accent)
                        Spacer(Modifier.width(6.dp))
                        Text("GB", style = MaterialTheme.typography.titleLarge, color = accent, modifier = Modifier.padding(bottom = 6.dp))
                    }
                    LinearProgressIndicator(progress = { 0.64f }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)), color = accent, trackColor = accent.copy(alpha = 0.18f))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("64% used / đã dùng", style = MaterialTheme.typography.bodySmall)
                        Text("${stringResource(R.string.proto_expires)}: 2026-05-30", style = MaterialTheme.typography.bodySmall)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {},
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (tokens.isDark) tokens.paidContainer else tokens.paidAccent,
                                contentColor = tokens.paidOnContainer
                            ),
                            modifier = Modifier.weight(1f)
                        ) { Text(stringResource(R.string.proto_buy_data)) }
                        OutlinedButton(onClick = {}, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.proto_history)) }
                    }
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(tokens.cardRadius.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))) {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text(stringResource(R.string.proto_usage_chart), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(12.dp))
                    UsageChartMock(accent = accent)
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN").forEach {
                            Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        item { Text(stringResource(R.string.proto_recent_sessions), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
        itemsIndexed(sessions) { _, s ->
            Card(shape = RoundedCornerShape(tokens.cardRadius.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(s.server, fontWeight = FontWeight.SemiBold)
                        Text(s.time, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("↓ ${s.down}", style = MaterialTheme.typography.bodySmall, color = accent)
                        Text("↑ ${s.up}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        item { Spacer(Modifier.navigationBarsPadding().height(8.dp)) }
    }
}

@Composable
private fun UsageChartMock(accent: Color) {
    val values = listOf(0.35f, 0.55f, 0.25f, 0.80f, 0.62f, 0.45f, 0.70f)
    val grid = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    Canvas(modifier = Modifier.fillMaxWidth().height(140.dp)) {
        val h = size.height
        val w = size.width
        for (i in 0..3) {
            val y = h - (h * i / 3f)
            drawLine(grid, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
        }
        val barW = (w / values.size) * 0.45f
        val gap = (w / values.size)
        values.forEachIndexed { i, v ->
            val left = i * gap + (gap - barW) / 2f
            val top = h - (h * v * 0.85f) - 8f
            drawRoundRect(
                color = accent.copy(alpha = 0.75f),
                topLeft = Offset(left, top),
                size = Size(barW, h - top),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f, 10f)
            )
        }
        // simple line overlay
        val points = values.mapIndexed { i, v -> Offset(i * gap + gap / 2f, h - (h * v * 0.85f) - 8f) }
        for (i in 0 until points.lastIndex) {
            drawLine(accent, points[i], points[i + 1], strokeWidth = 4f)
        }
        points.forEach { p -> drawCircle(Color.White, radius = 6f, center = p); drawCircle(accent, radius = 4f, center = p) }
    }
}

@Composable
private fun PaidPersonalScreen(state: ProtoState) {
    val tokens = protoTokens()
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(shape = RoundedCornerShape(tokens.cardRadius.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))) {
            ListItem(headlineContent = { Text("user@example.com") }, supportingContent = { Text("Paid plan / Gói trả phí") }, leadingContent = { Icon(Icons.Default.Person, null) })
        }
        SettingsGroup(title = "Account") {
            SettingValue("Plan / Gói", "Premium 200GB")
            HorizontalDivider()
            SettingValue("Renewal / Gia hạn", "2026-05-30")
        }
        Spacer(Modifier.weight(1f))
        OutlinedButton(onClick = {}, modifier = Modifier.fillMaxWidth()) { Text("Sign out / Đăng xuất") }
    }
}

@Composable
private fun PreviewHost(style: ProtoStyle, dark: Boolean, screen: ProtoScreen, nav: ProtoNav = ProtoNav.BOTTOM, switcher: ProtoSwitcher = ProtoSwitcher.S1) {
    val state = ProtoState(style = style, nav = nav, switcher = switcher, screen = screen, dark = dark, localeVi = true, paidMode = screen == ProtoScreen.PAID_HOME, selectedServerId = 1, connState = ConnState.CONNECTED)
    PrototypeTheme(style = style, dark = dark, paidContext = state.paidMode) {
        Surface { Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            val selected = mockServers().first()
            when (screen) {
                ProtoScreen.LIST -> ServerListScreen(state, {}, {})
                ProtoScreen.STATUS -> StatusScreen(state, {}, selected)
                ProtoScreen.DETAIL -> DetailScreen(state, {}, selected)
                ProtoScreen.SETTINGS -> SettingsScreen(state)
                ProtoScreen.PAID_HOME -> PaidHomeScreen(state)
            }
        } }
    }
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, name = "Hub List Light")
@Composable private fun PrevHubListLight() { PreviewHost(ProtoStyle.HUB, false, ProtoScreen.LIST) }
@androidx.compose.ui.tooling.preview.Preview(showBackground = true, name = "Hub List Dark")
@Composable private fun PrevHubListDark() { PreviewHost(ProtoStyle.HUB, true, ProtoScreen.LIST) }
@androidx.compose.ui.tooling.preview.Preview(showBackground = true, name = "Clean Status Light")
@Composable private fun PrevCleanStatus() { PreviewHost(ProtoStyle.CLEAN, false, ProtoScreen.STATUS) }
@androidx.compose.ui.tooling.preview.Preview(showBackground = true, name = "Compact Detail Dark")
@Composable private fun PrevCompactDetail() { PreviewHost(ProtoStyle.COMPACT, true, ProtoScreen.DETAIL) }
@androidx.compose.ui.tooling.preview.Preview(showBackground = true, name = "Paid Home Light")
@Composable private fun PrevPaidHome() { PreviewHost(ProtoStyle.HUB, false, ProtoScreen.PAID_HOME) }
