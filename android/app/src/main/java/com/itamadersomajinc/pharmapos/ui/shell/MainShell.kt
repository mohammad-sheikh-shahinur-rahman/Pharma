package com.itamadersomajinc.pharmapos.ui.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.itamadersomajinc.pharmapos.data.session.CartStore
import com.itamadersomajinc.pharmapos.ui.RootUiState
import com.itamadersomajinc.pharmapos.ui.accounts.AccountsScreen
import com.itamadersomajinc.pharmapos.ui.components.PharmacyLogo
import com.itamadersomajinc.pharmapos.ui.components.bn
import com.itamadersomajinc.pharmapos.ui.dashboard.DashboardScreen
import com.itamadersomajinc.pharmapos.ui.dgda.DgdaScreen
import com.itamadersomajinc.pharmapos.ui.docs.DocsScreen
import com.itamadersomajinc.pharmapos.ui.inventory.InventoryScreen
import com.itamadersomajinc.pharmapos.ui.mobilepos.MobilePosScreen
import com.itamadersomajinc.pharmapos.ui.navigation.Routes
import com.itamadersomajinc.pharmapos.ui.pos.PosScreen
import com.itamadersomajinc.pharmapos.ui.settings.SettingsScreen
import com.itamadersomajinc.pharmapos.ui.sync.SyncScreen
import com.itamadersomajinc.pharmapos.ui.theme.Green600
import com.itamadersomajinc.pharmapos.ui.theme.Green700
import com.itamadersomajinc.pharmapos.ui.theme.Indigo700
import com.itamadersomajinc.pharmapos.ui.theme.Navy700
import com.itamadersomajinc.pharmapos.ui.theme.Rose700
import com.itamadersomajinc.pharmapos.ui.theme.Slate100
import com.itamadersomajinc.pharmapos.ui.theme.Slate400
import com.itamadersomajinc.pharmapos.ui.theme.Slate500
import com.itamadersomajinc.pharmapos.ui.theme.White
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ShellViewModel @Inject constructor(cartStore: CartStore) : ViewModel() {
    val cartCount: StateFlow<Int> = cartStore.items
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainShell(
    state: RootUiState,
    onLogout: () -> Unit,
    onSwitchRole: (String) -> Unit,
    onRerunOnboarding: () -> Unit,
    onSetTheme: (String) -> Unit,
    onShowToast: (String, Boolean) -> Unit,
    onClearToast: () -> Unit,
    shellViewModel: ShellViewModel = hiltViewModel()
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route ?: Routes.DASHBOARD
    val user = state.currentUser ?: return
    val cartCount by shellViewModel.cartCount.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showMoreSheet by remember { mutableStateOf(false) }

    fun navigateTo(target: String) {
        showMoreSheet = false
        navController.navigate(target) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    androidx.compose.runtime.LaunchedEffect(state.toast) {
        val message = state.toast
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            onClearToast()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (route != Routes.MOBILE_POS) {
                AppHeader(
                    subtitle = state.profile.pharmacy_name.ifBlank { "ফার্মাপিওস" },
                    title = Routes.title(route),
                    logoPath = state.profile.logo_url,
                    userName = user.name,
                    isSuperAdmin = user.isSuperAdmin,
                    showQuickPos = route != Routes.POS,
                    onSettings = { navigateTo(Routes.SETTINGS) },
                    onLogout = onLogout,
                    onQuickPos = { navigateTo(Routes.POS) }
                )
            }
        },
        bottomBar = {
            if (route != Routes.MOBILE_POS) {
                BottomBar(route = route, cartCount = cartCount, onNavigate = ::navigateTo, onMore = { showMoreSheet = true })
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            NavHost(navController = navController, startDestination = Routes.DASHBOARD) {
                composable(Routes.DASHBOARD) {
                    DashboardScreen(
                        pharmacyName = state.profile.pharmacy_name.ifBlank { "জনতা মডেল ফার্মেসি" },
                        onNavigate = { target -> navigateTo(target) }
                    )
                }
                composable(Routes.POS) {
                    PosScreen(
                        cashierName = user.name,
                        onSaleCompleted = { message -> onShowToast(message, false) }
                    )
                }
                composable(Routes.INVENTORY) {
                    InventoryScreen(onMessage = { msg -> onShowToast(msg, false) })
                }
                composable(Routes.ACCOUNTS) {
                    AccountsScreen(
                        isCashier = !user.isSuperAdmin,
                        cashierName = user.name,
                        onMessage = { msg -> onShowToast(msg, false) }
                    )
                }
                composable(Routes.DGDA) {
                    DgdaScreen(onMessage = { msg -> onShowToast(msg, false) })
                }
                composable(Routes.SYNC) {
                    SyncScreen(
                        onOpenMobilePos = { navController.navigate(Routes.MOBILE_POS) },
                        onMessage = { msg -> onShowToast(msg, false) }
                    )
                }
                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        currentUser = user,
                        themeMode = state.themeMode,
                        onSwitchRole = { onSwitchRole(if (user.isSuperAdmin) "CASHIER" else "SUPER_ADMIN") },
                        onLogout = onLogout,
                        onRerunOnboarding = onRerunOnboarding,
                        onSetTheme = onSetTheme,
                        onMessage = { msg, isError -> onShowToast(msg, isError) }
                    )
                }
                composable(Routes.DOCS) {
                    DocsScreen()
                }
                composable(Routes.MOBILE_POS) {
                    MobilePosScreen(
                        onExit = { navController.popBackStack() },
                        onMessage = { msg -> onShowToast(msg, false) }
                    )
                }
            }
        }
    }

    if (showMoreSheet) {
        ModalBottomSheet(onDismissRequest = { showMoreSheet = false }) {
            MoreSheetContent(
                user = user,
                activeRoute = route,
                onNavigate = ::navigateTo,
                onSwitchRole = { onSwitchRole(if (user.isSuperAdmin) "CASHIER" else "SUPER_ADMIN") },
                onMobilePos = {
                    showMoreSheet = false
                    navController.navigate(Routes.MOBILE_POS)
                },
                onLogout = { showMoreSheet = false; onLogout() }
            )
        }
    }
}

@Composable
private fun AppHeader(
    subtitle: String,
    title: String,
    logoPath: String?,
    userName: String,
    isSuperAdmin: Boolean,
    showQuickPos: Boolean,
    onSettings: () -> Unit,
    onLogout: () -> Unit,
    onQuickPos: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PharmacyLogo(logoPath, size = 36.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(subtitle + " · PharmaPOS", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
        }
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(22.dp).clip(CircleShape).background(if (isSuperAdmin) Indigo700 else MaterialTheme.colorScheme.secondary),
                contentAlignment = Alignment.Center
            ) { Text(if (isSuperAdmin) "অ্যা" else "ক্যা", color = White, fontSize = 9.sp, fontWeight = FontWeight.Bold) }
            if (showQuickPos) {
                Spacer(Modifier.width(6.dp))
                IconButton(onClick = onQuickPos, modifier = Modifier.size(32.dp).testTag("header_quick_pos")) {
                    Icon(Icons.Default.AddShoppingCart, contentDescription = "নতুন বিক্রয়", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                }
            }
        }
        IconButton(onClick = onSettings, modifier = Modifier.testTag("header_settings")) {
            Icon(Icons.Default.Settings, contentDescription = "সেটিংস", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        }
        IconButton(onClick = onLogout, modifier = Modifier.testTag("header_logout")) {
            Icon(Icons.Default.Logout, contentDescription = "লগআউট", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        }
    }
}

private data class BottomItem(val route: String, val label: String, val icon: ImageVector)

@Composable
private fun BottomBar(route: String, cartCount: Int, onNavigate: (String) -> Unit, onMore: () -> Unit) {
    val items = listOf(
        BottomItem(Routes.DASHBOARD, "ড্যাশবোর্ড", Icons.Default.Dashboard),
        BottomItem(Routes.POS, "বিক্রয়", Icons.Default.ShoppingCart),
        BottomItem(Routes.INVENTORY, "মজুদ", Icons.Default.Inventory2),
        BottomItem(Routes.ACCOUNTS, "হিসাব", Icons.Default.PieChart)
    )
    val moreActive = route in Routes.moreTabs
    NavigationBar(
        modifier = Modifier.navigationBarsPadding(),
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        items.forEach { item ->
            val selected = route == item.route
            NavigationBarItem(
                selected = selected,
                onClick = { onNavigate(item.route) },
                modifier = Modifier.testTag("bottom_${item.route}"),
                icon = {
                    if (item.route == Routes.POS && cartCount > 0) {
                        BadgedBox(badge = { Badge { Text(bn(cartCount), fontSize = 9.sp) } }) {
                            Icon(item.icon, contentDescription = item.label)
                        }
                    } else {
                        Icon(item.icon, contentDescription = item.label)
                    }
                },
                label = { Text(item.label, fontSize = 10.sp, fontWeight = FontWeight.SemiBold) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
        NavigationBarItem(
            selected = moreActive,
            onClick = onMore,
            modifier = Modifier.testTag("bottom_more"),
            icon = { Icon(Icons.Default.Menu, contentDescription = "আরও") },
            label = { Text("আরও", fontSize = 10.sp, fontWeight = FontWeight.SemiBold) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.primary,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        )
    }
}

@Composable
private fun MoreSheetContent(
    user: com.itamadersomajinc.pharmapos.domain.model.AppUser,
    activeRoute: String,
    onNavigate: (String) -> Unit,
    onSwitchRole: () -> Unit,
    onMobilePos: () -> Unit,
    onLogout: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp)
    ) {
        Text("সব মেনু", fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.size(12.dp))
        val moreItems = listOf(
            Triple(Routes.DGDA, "রেজিস্টার", Icons.Default.Description),
            Triple(Routes.SYNC, "সিঙ্ক", Icons.Default.Refresh),
            Triple(Routes.SETTINGS, "সেটিংস", Icons.Default.Settings),
            Triple(Routes.DOCS, "ডকুমেন্টস", Icons.Default.Description)
        )
        moreItems.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { (dest, label, icon) ->
                    val active = activeRoute == dest
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                            .clickable { onNavigate(dest) }
                            .padding(14.dp)
                            .testTag("more_$dest"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(icon, contentDescription = null, tint = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
            Spacer(Modifier.size(8.dp))
        }
        Spacer(Modifier.size(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(user.name, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(if (user.isSuperAdmin) "সুপার এডমিন (মালিক)" else "ক্যাশিয়ার (স্টাফ)", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            com.itamadersomajinc.pharmapos.ui.components.AppButton(
                text = if (user.isSuperAdmin) "ক্যাশিয়ারে যান" else "এডমিনে যান",
                onClick = onSwitchRole,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                minHeight = 36.dp,
                modifier = Modifier.testTag("more_switch_role")
            )
        }
        Spacer(Modifier.size(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            com.itamadersomajinc.pharmapos.ui.components.AppButton(
                text = "মোবাইল ভিউ", onClick = onMobilePos, icon = Icons.Default.Smartphone,
                containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f)
            )
            com.itamadersomajinc.pharmapos.ui.components.AppButton(
                text = "লগআউট", onClick = onLogout, icon = Icons.Default.Logout,
                containerColor = com.itamadersomajinc.pharmapos.ui.theme.Rose50, contentColor = MaterialTheme.colorScheme.error, modifier = Modifier.weight(1f)
            )
        }
    }
}
