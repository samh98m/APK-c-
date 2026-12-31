package com.saleserp.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.saleserp.android.data.local.AppDatabase
import com.saleserp.android.data.local.SeedDataHelper
import com.saleserp.android.data.prefs.MasterIpSettingsStore
import com.saleserp.android.sync.LanSyncWorker
import com.saleserp.android.ui.*
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LanSyncWorker.schedulePeriodic(applicationContext)

        val db = AppDatabase.getInstance(applicationContext)
        val settingsStore = MasterIpSettingsStore(applicationContext)

        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MaterialTheme {
                    LaunchedEffect(Unit) {
                        SeedDataHelper.ensureSeeded(db)
                    }

                    val scope = rememberCoroutineScope()
                    val drawerState = rememberDrawerState(DrawerValue.Closed)
                    var route by remember { mutableStateOf("dashboard") }
                    var activeUserRole by remember { mutableStateOf("owner") }
                    var isLocked by remember { mutableStateOf(false) }
                    val pendingCount by db.syncOutboxDao().observePendingCount().collectAsState(initial = 0)

                    val allScreens = listOf(
                        "dashboard" to "لوحة التحكم والمؤشرات",
                        "pos" to "نقطة البيع (POS + GPS)",
                        "invoices" to "سجل الفواتير والمرتجعات",
                        "customers" to "العملاء والموردون + Google Maps",
                        "products" to "المنتجات والجرد والتبريد والهالك",
                        "finance" to "الحسابات والخزينة والشيكات",
                        "operations" to "التحميل والحجز والتارجت والانكماش",
                        "reports" to "التقارير والأرباح والأمان والـ PIN",
                        "master" to "إعدادات IP الماستر والمزامنة ($pendingCount)"
                    )

                    if (isLocked) {
                        AndroidPinLockOverlay(onUnlock = { isLocked = false })
                    } else {
                        ModalNavigationDrawer(
                            drawerState = drawerState,
                            drawerContent = {
                                ModalDrawerSheet {
                                    Column(
                                        modifier = Modifier
                                            .verticalScroll(rememberScrollState())
                                            .padding(12.dp)
                                    ) {
                                        Text(
                                            "منظومة المبيعات — كل الشاشات",
                                            style = MaterialTheme.typography.titleMedium,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                        allScreens.forEach { (key, title) ->
                                            NavigationDrawerItem(
                                                label = { Text(title) },
                                                selected = route == key,
                                                onClick = {
                                                    route = key
                                                    scope.launch { drawerState.close() }
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        ) {
                            Scaffold(
                                topBar = {
                                    TopAppBar(
                                        title = { Text("منظومة المبيعات") },
                                        navigationIcon = {
                                            IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                                Icon(Icons.Default.Menu, contentDescription = "القائمة")
                                            }
                                        },
                                        actions = {
                                            IconButton(onClick = { isLocked = true }) {
                                                Icon(Icons.Default.Lock, contentDescription = "قفل الشاشة")
                                            }
                                            IconButton(onClick = { route = "master" }) {
                                                BadgedBox(
                                                    badge = {
                                                        if (pendingCount > 0) Badge { Text("$pendingCount") }
                                                    }
                                                ) {
                                                    Icon(Icons.Default.Sync, contentDescription = "مزامنة الماستر")
                                                }
                                            }
                                        }
                                    )
                                },
                                bottomBar = {
                                    NavigationBar {
                                        NavigationBarItem(
                                            selected = route == "dashboard",
                                            onClick = { route = "dashboard" },
                                            icon = { Icon(Icons.Default.Home, contentDescription = null) },
                                            label = { Text("الرئيسية") }
                                        )
                                        NavigationBarItem(
                                            selected = route == "pos",
                                            onClick = { route = "pos" },
                                            icon = { Icon(Icons.Default.ShoppingCart, contentDescription = null) },
                                            label = { Text("البيع") }
                                        )
                                        NavigationBarItem(
                                            selected = route == "customers",
                                            onClick = { route = "customers" },
                                            icon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
                                            label = { Text("العملاء") }
                                        )
                                        NavigationBarItem(
                                            selected = route == "products",
                                            onClick = { route = "products" },
                                            icon = { Icon(Icons.Default.Inventory2, contentDescription = null) },
                                            label = { Text("المخزون") }
                                        )
                                        NavigationBarItem(
                                            selected = route !in listOf("dashboard", "pos", "customers", "products"),
                                            onClick = { scope.launch { drawerState.open() } },
                                            icon = { Icon(Icons.Default.Apps, contentDescription = null) },
                                            label = { Text("كل الشاشات") }
                                        )
                                    }
                                }
                            ) { innerPadding ->
                                Box(modifier = Modifier.padding(innerPadding)) {
                                    when (route) {
                                        "dashboard" -> DashboardScreen(
                                            db = db,
                                            pendingSyncCount = pendingCount,
                                            onNavigateRoute = { route = it }
                                        )
                                        "pos" -> PosOfflineScreen(db = db, activeUser = activeUserRole)
                                        "invoices" -> InvoicesReceiptsScreen(db = db)
                                        "customers" -> CustomersSuppliersScreen(db = db)
                                        "products" -> ProductsInventoryScreen(db = db)
                                        "finance" -> AccountsFinanceScreen(db = db, isOwner = activeUserRole == "owner")
                                        "operations" -> OperationsGrowthScreen(db = db)
                                        "reports" -> ReportsSecurityScreen(
                                            db = db,
                                            activeUserRole = activeUserRole,
                                            onSwitchUserRole = { activeUserRole = it },
                                            onLockScreen = { isLocked = true }
                                        )
                                        else -> MasterIpSettingsScreen(
                                            pendingCount = pendingCount,
                                            settingsStore = settingsStore
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}