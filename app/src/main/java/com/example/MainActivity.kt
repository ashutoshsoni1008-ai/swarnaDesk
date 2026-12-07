package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOutUser
import com.example.data.firebase.SwarnaRepository
import com.example.data.local.AppPreferences
import com.example.data.local.LocalSwarnaRepository
import com.example.data.model.ShopSettings
import com.example.data.network.LiveRateService
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.stringsFor
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BillingScreen
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.DashboardAndPosterScreen
import com.example.ui.screens.GirviScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.SalesReportScreen
import com.example.ui.screens.ShopSettingsScreen
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningContainer
import com.example.ui.theme.HeritageEmerald
import com.example.ui.theme.SoftEmeraldTint
import com.example.ui.theme.SwarnaDeskTheme
import com.example.ui.viewmodel.AppEvent
import com.example.ui.viewmodel.SwarnaViewModel
import com.example.ui.viewmodel.UiState
import com.example.util.SwarnaNotificationManager
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        SwarnaNotificationManager.ensureChannels(this)
        setContent {
            SwarnaDeskTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavigation()
                }
            }
        }
    }
}

private enum class MainTab(
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DESK(Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    BILLS(Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong),
    GIRVI(Icons.Filled.AccountBalance, Icons.Outlined.AccountBalance),
    STOCK(Icons.Filled.Inventory2, Icons.Outlined.Inventory2),
    HUB(Icons.Filled.Analytics, Icons.Outlined.Analytics);

    fun label(s: AppStrings): String = when (this) {
        DESK -> s.navDesk
        BILLS -> s.navBills
        GIRVI -> s.navGirvi
        STOCK -> s.navStock
        HUB -> s.navMore
    }
}

private enum class HubSubTab(
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    REPORTS(Icons.Filled.Analytics, Icons.Outlined.Analytics),
    CUSTOMERS(Icons.Filled.Groups, Icons.Outlined.Groups),
    SETTINGS(Icons.Filled.Settings, Icons.Outlined.Settings);

    fun label(s: AppStrings): String = when (this) {
        REPORTS -> s.navReports
        CUSTOMERS -> s.navCustomers
        SETTINGS -> s.navSettings
    }
}

private enum class DesktopDestination(
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DESK(Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    BILLS(Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong),
    GIRVI(Icons.Filled.AccountBalance, Icons.Outlined.AccountBalance),
    STOCK(Icons.Filled.Inventory2, Icons.Outlined.Inventory2),
    REPORTS(Icons.Filled.Analytics, Icons.Outlined.Analytics),
    CUSTOMERS(Icons.Filled.Groups, Icons.Outlined.Groups),
    SETTINGS(Icons.Filled.Settings, Icons.Outlined.Settings);

    fun label(s: AppStrings): String = when (this) {
        DESK -> s.navDesk
        BILLS -> s.navBills
        GIRVI -> s.navGirvi
        STOCK -> s.navStock
        REPORTS -> s.navReports
        CUSTOMERS -> s.navCustomers
        SETTINGS -> s.navSettings
    }
}

@Composable
private fun AppNavigation() {
    val context = LocalContext.current
    val appPrefs = remember(context) { AppPreferences(context) }
    val language by appPrefs.language.collectAsStateWithLifecycle()
    val offlineModeEnabled by appPrefs.offlineModeEnabled.collectAsStateWithLifecycle()
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    CompositionLocalProvider(LocalAppStrings provides stringsFor(language)) {
        val user = currentUser
        when {
            offlineModeEnabled -> {
                key("offline_local_session") {
                    SwarnaAppShell(
                        sessionKey = "offline_local_session",
                        currentUserId = LocalSwarnaRepository.OFFLINE_USER_ID,
                        userEmail = "",
                        isOfflineMode = true,
                        currentLanguage = language,
                        onChangeLanguage = { appPrefs.setLanguage(it) },
                        onSwitchToCloudSuccess = {
                            currentUser = Firebase.auth.currentUser
                            appPrefs.setOfflineModeEnabled(false)
                        },
                        onSwitchToOfflineMode = { appPrefs.setOfflineModeEnabled(true) }
                    )
                }
            }

            user != null -> {
                val uid = user.uid
                val email = user.email.orEmpty()
                key("cloud_$uid") {
                    SwarnaAppShell(
                        sessionKey = "cloud_$uid",
                        currentUserId = uid,
                        userEmail = email,
                        isOfflineMode = false,
                        currentLanguage = language,
                        onChangeLanguage = { appPrefs.setLanguage(it) },
                        onSwitchToCloudSuccess = { currentUser = Firebase.auth.currentUser },
                        onSwitchToOfflineMode = { appPrefs.setOfflineModeEnabled(true) }
                    )
                }
            }

            else -> {
                AuthScreen(
                    currentLanguage = language,
                    onSelectLanguage = { appPrefs.setLanguage(it) },
                    onAuthSuccess = {
                        appPrefs.setOfflineModeEnabled(false)
                        currentUser = Firebase.auth.currentUser
                    },
                    onContinueWithoutLogin = {
                        appPrefs.setOfflineModeEnabled(true)
                    },
                    allowSilentAutoSignIn = true
                )
            }
        }
    }
}

@Composable
private fun SwarnaAppShell(
    sessionKey: String,
    currentUserId: String,
    userEmail: String,
    isOfflineMode: Boolean,
    currentLanguage: AppLanguage,
    onChangeLanguage: (AppLanguage) -> Unit,
    onSwitchToCloudSuccess: () -> Unit,
    onSwitchToOfflineMode: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalAppStrings.current
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }
    val localRepo = remember(context) { LocalSwarnaRepository(context) }

    val viewModel: SwarnaViewModel = viewModel(
        key = sessionKey,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val repo = if (isOfflineMode) {
                    LocalSwarnaRepository(app)
                } else {
                    val databaseId = app.getString(R.string.firestore_database_id)
                    SwarnaRepository(FirebaseFirestore.getInstance(databaseId))
                }
                SwarnaViewModel(
                    repository = repo,
                    liveRateService = LiveRateService(),
                    currentUserId = currentUserId,
                    isOfflineMode = isOfflineMode
                )
            }
        }
    )

    val settingsState by viewModel.settingsState.collectAsStateWithLifecycle()
    val customersState by viewModel.customersState.collectAsStateWithLifecycle()
    val inventoryState by viewModel.inventoryState.collectAsStateWithLifecycle()
    val invoicesState by viewModel.invoicesState.collectAsStateWithLifecycle()
    val girviState by viewModel.girviLoansState.collectAsStateWithLifecycle()
    val syncingRates by viewModel.syncingRates.collectAsStateWithLifecycle()

    var activeTab by rememberSaveable { mutableStateOf(MainTab.DESK) }
    var hubSubTab by rememberSaveable { mutableStateOf(HubSubTab.REPORTS) }

    fun currentDesktopDestination(): DesktopDestination = when (activeTab) {
        MainTab.DESK -> DesktopDestination.DESK
        MainTab.BILLS -> DesktopDestination.BILLS
        MainTab.GIRVI -> DesktopDestination.GIRVI
        MainTab.STOCK -> DesktopDestination.STOCK
        MainTab.HUB -> when (hubSubTab) {
            HubSubTab.REPORTS -> DesktopDestination.REPORTS
            HubSubTab.CUSTOMERS -> DesktopDestination.CUSTOMERS
            HubSubTab.SETTINGS -> DesktopDestination.SETTINGS
        }
    }

    fun selectDesktopDestination(dest: DesktopDestination) {
        when (dest) {
            DesktopDestination.DESK -> activeTab = MainTab.DESK
            DesktopDestination.BILLS -> activeTab = MainTab.BILLS
            DesktopDestination.GIRVI -> activeTab = MainTab.GIRVI
            DesktopDestination.STOCK -> activeTab = MainTab.STOCK
            DesktopDestination.REPORTS -> {
                hubSubTab = HubSubTab.REPORTS
                activeTab = MainTab.HUB
            }
            DesktopDestination.CUSTOMERS -> {
                hubSubTab = HubSubTab.CUSTOMERS
                activeTab = MainTab.HUB
            }
            DesktopDestination.SETTINGS -> {
                hubSubTab = HubSubTab.SETTINGS
                activeTab = MainTab.HUB
            }
        }
    }

    BackHandler(enabled = activeTab != MainTab.DESK) {
        activeTab = MainTab.DESK
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is AppEvent.Message -> snackbarHostState.showSnackbar(event.text)
                is AppEvent.RateSyncedNotification ->
                    SwarnaNotificationManager.postRateSyncNotification(context, event.settings)
                is AppEvent.GirviDueNotification ->
                    SwarnaNotificationManager.postGirviAlertNotification(context, event.overdueCount, event.dueSoonCount)
                is AppEvent.BackupNotification ->
                    SwarnaNotificationManager.postBackupNotification(context, event.summary)
            }
        }
    }

    val settings = (settingsState as? UiState.Success)?.data ?: ShopSettings(userId = currentUserId)
    val customers = (customersState as? UiState.Success)?.data.orEmpty()
    val inventory = (inventoryState as? UiState.Success)?.data.orEmpty()
    val invoices = (invoicesState as? UiState.Success)?.data.orEmpty()
    val girviLoans = (girviState as? UiState.Success)?.data.orEmpty()

    val isInitialLoading = settingsState is UiState.Loading &&
        customersState is UiState.Loading &&
        invoicesState is UiState.Loading

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isDesktopLaptop = maxWidth >= 960.dp
        val useRail = maxWidth >= 600.dp && !isDesktopLaptop

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail && !isDesktopLaptop) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        MainTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            val label = tab.label(strings)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = innerPadding.calculateBottomPadding())
            ) {
                if (isDesktopLaptop) {
                    DesktopLaptopSidebar(
                        shopName = settings.shopName,
                        isOfflineMode = isOfflineMode,
                        activeDestination = currentDesktopDestination(),
                        currentLanguage = currentLanguage,
                        onSelectDestination = ::selectDesktopDestination,
                        onChangeLanguage = onChangeLanguage
                    )
                } else if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            val label = tab.label(strings)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars)
                ) {
                    if (isInitialLoading) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = strings.syncingLedger,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    } else {
                        when (activeTab) {
                            MainTab.DESK -> DashboardAndPosterScreen(
                                settings = settings,
                                isOfflineMode = isOfflineMode,
                                invoices = invoices,
                                girviLoans = girviLoans,
                                customers = customers,
                                inventory = inventory,
                                syncingRates = syncingRates,
                                onSyncLiveRates = { viewModel.syncLiveBullionRates(settings) },
                                onUpdateRates = { g, s -> viewModel.updateManualRates(settings, g, s) },
                                onSaveSettings = { viewModel.saveShopSettings(it, "Poster settings saved") },
                                onNavigateToBilling = { activeTab = MainTab.BILLS },
                                onNavigateToGirvi = { activeTab = MainTab.GIRVI },
                                onNavigateToInventory = { activeTab = MainTab.STOCK },
                                onNavigateToReports = {
                                    hubSubTab = HubSubTab.REPORTS
                                    activeTab = MainTab.HUB
                                },
                                onNavigateToCustomers = {
                                    hubSubTab = HubSubTab.CUSTOMERS
                                    activeTab = MainTab.HUB
                                },
                                onNavigateToSettings = {
                                    hubSubTab = HubSubTab.SETTINGS
                                    activeTab = MainTab.HUB
                                },
                                onCheckGirviAlerts = { viewModel.triggerGirviAlertCheck(girviLoans) }
                            )

                            MainTab.BILLS -> BillingScreen(
                                settings = settings,
                                invoices = invoices,
                                customers = customers,
                                inventory = inventory,
                                onCreateInvoice = { inv, onCreated ->
                                    viewModel.createInvoice(inv, settings, inventory, onCreated)
                                },
                                onRecordPayment = { inv, amt, mode ->
                                    viewModel.recordInvoicePayment(inv, amt, mode)
                                },
                                onDeleteInvoice = { viewModel.deleteInvoice(it) }
                            )

                            MainTab.GIRVI -> GirviScreen(
                                settings = settings,
                                loans = girviLoans,
                                customers = customers,
                                onCreateLoan = { viewModel.createGirviLoan(it) },
                                onCollectPayment = { loan, iAmt, pAmt, mode, note ->
                                    viewModel.collectGirviPayment(loan, iAmt, pAmt, mode, note)
                                },
                                onRedeemLoan = { loan, finalInt, mode, note ->
                                    viewModel.redeemGirviLoan(loan, finalInt, mode, note)
                                },
                                onDeleteLoan = { viewModel.deleteGirviLoan(it) },
                                onCheckAlerts = { viewModel.triggerGirviAlertCheck(girviLoans) }
                            )

                            MainTab.STOCK -> InventoryScreen(
                                settings = settings,
                                inventory = inventory,
                                onSaveItem = { viewModel.saveInventoryItem(it) },
                                onDeleteItem = { viewModel.deleteInventoryItem(it) }
                            )

                            MainTab.HUB -> Column(modifier = Modifier.fillMaxSize()) {
                                if (!isDesktopLaptop) {
                                    SingleChoiceSegmentedButtonRow(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 10.dp)
                                    ) {
                                        HubSubTab.entries.forEachIndexed { index, sub ->
                                            SegmentedButton(
                                                selected = hubSubTab == sub,
                                                onClick = { hubSubTab = sub },
                                                shape = SegmentedButtonDefaults.itemShape(
                                                    index = index,
                                                    count = HubSubTab.entries.size
                                                ),
                                                modifier = Modifier.testTag("hub_subtab_${sub.name.lowercase()}")
                                            ) {
                                                Text(sub.label(strings))
                                            }
                                        }
                                    }
                                }

                                Box(modifier = Modifier.weight(1f)) {
                                    when (hubSubTab) {
                                        HubSubTab.REPORTS -> SalesReportScreen(
                                            settings = settings,
                                            invoices = invoices,
                                            girviLoans = girviLoans
                                        )
                                        HubSubTab.CUSTOMERS -> CustomersScreen(
                                            customers = customers,
                                            invoices = invoices,
                                            girviLoans = girviLoans,
                                            onSaveCustomer = { viewModel.saveCustomer(it) },
                                            onDeleteCustomer = { viewModel.deleteCustomer(it) }
                                        )
                                        HubSubTab.SETTINGS -> ShopSettingsScreen(
                                            settings = settings,
                                            userEmail = userEmail,
                                            isOfflineMode = isOfflineMode,
                                            currentLanguage = currentLanguage,
                                            onChangeLanguage = onChangeLanguage,
                                            invoices = invoices,
                                            girviLoans = girviLoans,
                                            customers = customers,
                                            inventory = inventory,
                                            onSaveSettings = { viewModel.saveShopSettings(it) },
                                            onVerifyCloudBackup = { updated ->
                                                viewModel.triggerManualCloudBackupCheck(
                                                    settings = updated,
                                                    invoiceCount = invoices.size,
                                                    girviCount = girviLoans.size,
                                                    customerCount = customers.size,
                                                    stockCount = inventory.size
                                                )
                                            },
                                            onImportFullBackup = { backup ->
                                                viewModel.importFullBackup(backup)
                                            },
                                            onNotifyMessage = { msg, isErr ->
                                                viewModel.emitMessage(msg, isErr)
                                            },
                                            onSwitchToCloudSuccess = onSwitchToCloudSuccess,
                                            onImportOfflineIntoCloud = {
                                                viewModel.syncLocalRecordsToCloud(localRepo)
                                            },
                                            onSwitchToOfflineMode = onSwitchToOfflineMode,
                                            onSignOut = {
                                                signOutUser(credentialManager, scope)
                                            }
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

@Composable
private fun DesktopLaptopSidebar(
    shopName: String,
    isOfflineMode: Boolean,
    activeDestination: DesktopDestination,
    currentLanguage: AppLanguage,
    onSelectDestination: (DesktopDestination) -> Unit,
    onChangeLanguage: (AppLanguage) -> Unit
) {
    val strings = LocalAppStrings.current
    Surface(
        modifier = Modifier
            .width(256.dp)
            .fillMaxHeight(),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 12.dp, vertical = 14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_swarnadesk_logo_1796676944612),
                    contentDescription = "SwarnaDesk",
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "SwarnaDesk",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = shopName.take(22),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Mode Status Pill (Cloud Sync vs Offline Local)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isOfflineMode) AmberWarningContainer else SoftEmeraldTint,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isOfflineMode) Icons.Filled.OfflinePin else Icons.Filled.CloudDone,
                        contentDescription = null,
                        tint = if (isOfflineMode) AmberWarning else HeritageEmerald,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isOfflineMode) strings.offlineModeLabel else strings.cloudModeLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isOfflineMode) AmberWarning else HeritageEmerald
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(8.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                DesktopDestination.entries.forEach { dest ->
                    val selected = activeDestination == dest
                    val label = dest.label(strings)
                    NavigationDrawerItem(
                        label = { Text(label) },
                        selected = selected,
                        onClick = { onSelectDestination(dest) },
                        icon = {
                            Icon(
                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                contentDescription = label
                            )
                        },
                        colors = NavigationDrawerItemDefaults.colors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.testTag("desktop_nav_${dest.name.lowercase()}")
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(10.dp))

            // Instant Hindi / English toggle inside Laptop Sidebar footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Language,
                    contentDescription = "Language",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                AppLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = currentLanguage == lang,
                        onClick = { onChangeLanguage(lang) },
                        label = { Text(lang.nativeLabel) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
