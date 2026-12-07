package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.Customer
import com.example.data.model.FormatUtils
import com.example.data.model.GirviCalculator
import com.example.data.model.GirviLoan
import com.example.data.model.GirviStatus
import com.example.data.model.InventoryItem
import com.example.data.model.Invoice
import com.example.data.model.PosterTheme
import com.example.data.model.ShopSettings
import com.example.data.model.StockStatus
import com.example.ui.components.RatePosterPreviewCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatKpiCard
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AlertCrimsonContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepBurgundy
import com.example.ui.theme.HeritageEmerald
import com.example.ui.theme.NumericMonoFamily
import com.example.ui.theme.RoyalMaroon
import com.example.ui.theme.SoftEmeraldTint
import com.example.ui.theme.WarmGoldTint
import com.example.util.ExportAndShareManager
import kotlin.math.roundToLong

@Composable
fun DashboardAndPosterScreen(
    settings: ShopSettings,
    isOfflineMode: Boolean = false,
    invoices: List<Invoice>,
    girviLoans: List<GirviLoan>,
    customers: List<Customer>,
    inventory: List<InventoryItem>,
    syncingRates: Boolean,
    onSyncLiveRates: () -> Unit,
    onUpdateRates: (Double, Double) -> Unit,
    onSaveSettings: (ShopSettings) -> Unit,
    onNavigateToBilling: () -> Unit,
    onNavigateToGirvi: () -> Unit,
    onNavigateToInventory: () -> Unit,
    onNavigateToReports: () -> Unit,
    onNavigateToCustomers: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onCheckGirviAlerts: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    var goldInput by remember { mutableStateOf(settings.gold24kPer10g.roundToLong().toString()) }
    var silverInput by remember { mutableStateOf(settings.silver999PerKg.roundToLong().toString()) }
    var showPosterEditor by remember { mutableStateOf(false) }

    LaunchedEffect(settings.gold24kPer10g, settings.silver999PerKg) {
        goldInput = settings.gold24kPer10g.roundToLong().toString()
        silverInput = settings.silver999PerKg.roundToLong().toString()
    }

    val livePreviewSettings = remember(settings, goldInput, silverInput) {
        settings.copy(
            gold24kPer10g = goldInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: settings.gold24kPer10g,
            silver999PerKg = silverInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: settings.silver999PerKg
        )
    }

    val todayKey = FormatUtils.todayKey()
    val todayInvoices = remember(invoices, todayKey) {
        invoices.filter { FormatUtils.todayKey(it.invoiceDateEpochMs) == todayKey }
    }
    val todaySalesTotal = remember(todayInvoices) { todayInvoices.sumOf { it.grandTotal } }
    val activeGirvi = remember(girviLoans) { girviLoans.filter { it.status == GirviStatus.ACTIVE.name } }
    val activeGirviPrincipal = remember(activeGirvi) { activeGirvi.sumOf { it.principalAmount - it.principalRepaid } }
    val overdueGirviCount = remember(activeGirvi) {
        activeGirvi.count { GirviCalculator.calculate(it).overdue }
    }
    val inStockCount = remember(inventory) {
        inventory.filter { it.status == StockStatus.IN_STOCK.name }.sumOf { it.quantity }
    }

    val headerContent: @Composable () -> Unit = {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = settings.shopName,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isOfflineMode) Icons.Filled.OfflinePin else Icons.Filled.CloudDone,
                        contentDescription = if (isOfflineMode) strings.offlineModeLabel else strings.cloudModeSubtitle,
                        tint = if (isOfflineMode) AmberWarning else HeritageEmerald,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (isOfflineMode) strings.offlineModeLabel else strings.cloudModeSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isOfflineMode) AmberWarning else HeritageEmerald
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(
                    onClick = onCheckGirviAlerts,
                    modifier = Modifier.testTag("dashboard_alert_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.NotificationsActive,
                        contentDescription = "Check Girvi & Rate Alerts",
                        tint = if (overdueGirviCount > 0) AlertCrimson else MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onNavigateToSettings,
                    modifier = Modifier.testTag("dashboard_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = strings.navSettings,
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }

    val bullionCommandCard: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.linearGradient(listOf(RoyalMaroon, DeepBurgundy)))
                .padding(18.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.liveBullionDesk,
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold
                        )
                        Text(
                            text = "Synced: ${FormatUtils.dateTimeShort(settings.lastRateSyncEpochMs)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFE7D0D5)
                        )
                    }
                    Surface(
                        onClick = onSyncLiveRates,
                        enabled = !syncingRates,
                        shape = RoundedCornerShape(999.dp),
                        color = ChampagneGold,
                        modifier = Modifier.testTag("sync_live_rates_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (syncingRates) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = DeepBurgundy
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = strings.liveSync,
                                    tint = DeepBurgundy,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (syncingRates) strings.syncing else strings.liveSync,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = DeepBurgundy
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RatePillTile("24K GOLD", FormatUtils.inr(livePreviewSettings.gold24kPer10g), "/ 10g")
                    RatePillTile("22K (916)", FormatUtils.inr(livePreviewSettings.gold22kPer10g()), "/ 10g")
                    RatePillTile("20K (833)", FormatUtils.inr(livePreviewSettings.gold20kPer10g()), "/ 10g")
                    RatePillTile("18K (750)", FormatUtils.inr(livePreviewSettings.gold18kPer10g()), "/ 10g")
                    RatePillTile("SILVER 999", FormatUtils.inr(livePreviewSettings.silver999PerKg), "/ kg")
                }

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White.copy(alpha = 0.96f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = strings.enter24kPrompt,
                            style = MaterialTheme.typography.labelMedium,
                            color = RoyalMaroon
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = goldInput,
                                onValueChange = { goldInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                label = { Text(strings.gold24kInputLabel) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("input_gold_24k_rate")
                            )
                            OutlinedTextField(
                                value = silverInput,
                                onValueChange = { silverInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                label = { Text(strings.silver999InputLabel) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("input_silver_999_rate")
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = {
                                val g = goldInput.toDoubleOrNull() ?: settings.gold24kPer10g
                                val s = silverInput.toDoubleOrNull() ?: settings.silver999PerKg
                                onUpdateRates(g, s)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("save_daily_rates_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RoyalMaroon,
                                contentColor = Color.White
                            )
                        ) {
                            Text(strings.saveBroadcastRates)
                        }
                    }
                }
            }
        }
    }

    val kpiAndQuickActions: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatKpiCard(
                    label = strings.todaysSales,
                    value = FormatUtils.inr(todaySalesTotal),
                    caption = "${todayInvoices.size} bill(s)",
                    icon = Icons.Filled.TrendingUp,
                    accentColor = HeritageEmerald,
                    containerColor = SoftEmeraldTint,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onNavigateToReports)
                )
                StatKpiCard(
                    label = strings.activeGirvi,
                    value = FormatUtils.inr(activeGirviPrincipal),
                    caption = if (overdueGirviCount > 0) "$overdueGirviCount overdue!" else "${activeGirvi.size} active",
                    icon = Icons.Filled.AccountBalance,
                    accentColor = if (overdueGirviCount > 0) AlertCrimson else BurnishedGold,
                    containerColor = if (overdueGirviCount > 0) AlertCrimsonContainer else WarmGoldTint,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onNavigateToGirvi)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatKpiCard(
                    label = strings.stockPieces,
                    value = "$inStockCount pcs",
                    caption = "${inventory.size} SKUs",
                    icon = Icons.Filled.Inventory2,
                    accentColor = RoyalMaroon,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onNavigateToInventory)
                )
                StatKpiCard(
                    label = strings.customersLabel,
                    value = "${customers.size}",
                    caption = "Khata & CRM",
                    icon = Icons.Filled.Groups,
                    accentColor = BurnishedGold,
                    containerColor = WarmGoldTint,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onNavigateToCustomers)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionChip(strings.newGstBill, Icons.Filled.ReceiptLong, onNavigateToBilling)
                QuickActionChip(strings.girviEntry, Icons.Filled.AccountBalance, onNavigateToGirvi)
                QuickActionChip(strings.salesReport, Icons.Filled.Analytics, onNavigateToReports)
                QuickActionChip(strings.customersLabel, Icons.Filled.Groups, onNavigateToCustomers)
                QuickActionChip(strings.allSettings, Icons.Filled.Settings, onNavigateToSettings)
            }
        }
    }

    val posterStudioBlock: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionHeader(
                title = strings.posterStudioTitle,
                subtitle = strings.posterStudioSubtitle,
                action = {
                    OutlinedButton(
                        onClick = { showPosterEditor = !showPosterEditor },
                        modifier = Modifier.testTag("toggle_poster_editor_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = strings.editPoster,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (showPosterEditor) strings.done else strings.editPoster)
                    }
                }
            )
            if (showPosterEditor) {
                PosterQuickCustomizeCard(
                    settings = livePreviewSettings,
                    onSaveSettings = onSaveSettings
                )
            }
            RatePosterPreviewCard(settings = livePreviewSettings)
            Button(
                onClick = { ExportAndShareManager.shareRatePoster(context, livePreviewSettings) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("share_rate_poster_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                )
            ) {
                Icon(
                    imageVector = Icons.Filled.Share,
                    contentDescription = strings.sharePosterToCustomer,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.sharePosterToCustomer)
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isTwoPaneLaptop = maxWidth >= 880.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = if (isTwoPaneLaptop) 24.dp else 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { headerContent() }

            if (isTwoPaneLaptop) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1.1f),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            bullionCommandCard()
                            kpiAndQuickActions()
                        }
                        Column(
                            modifier = Modifier.weight(0.9f),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            posterStudioBlock()
                        }
                    }
                }
            } else {
                item { bullionCommandCard() }
                item { kpiAndQuickActions() }
                item { posterStudioBlock() }
            }

            item { Spacer(modifier = Modifier.height(18.dp)) }
        }
    }
}

@Composable
private fun RatePillTile(
    title: String,
    price: String,
    unit: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.11f),
        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = ChampagneGold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = price,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = NumericMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = Color.White
            )
            Text(
                text = unit,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFE3C8CE)
            )
        }
    }
}

@Composable
private fun QuickActionChip(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun PosterQuickCustomizeCard(
    settings: ShopSettings,
    onSaveSettings: (ShopSettings) -> Unit
) {
    var draft by remember(settings) { mutableStateOf(settings) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Poster Theme & Layout Controls",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PosterTheme.entries.forEach { theme ->
                    FilterChip(
                        selected = draft.resolvedPosterTheme() == theme,
                        onClick = {
                            draft = draft.copy(posterTheme = theme.name)
                            onSaveSettings(draft)
                        },
                        label = { Text(theme.label) }
                    )
                }
            }

            OutlinedTextField(
                value = draft.posterHeadline,
                onValueChange = { draft = draft.copy(posterHeadline = it) },
                label = { Text("Poster Top Headline") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = draft.posterFooterNote,
                onValueChange = { draft = draft.copy(posterFooterNote = it) },
                label = { Text("Poster Footer Note / GST Disclaimer") },
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ToggleChip("24K", draft.show24k) {
                    draft = draft.copy(show24k = it)
                    onSaveSettings(draft)
                }
                ToggleChip("22K", draft.show22k) {
                    draft = draft.copy(show22k = it)
                    onSaveSettings(draft)
                }
                ToggleChip("20K", draft.show20k) {
                    draft = draft.copy(show20k = it)
                    onSaveSettings(draft)
                }
                ToggleChip("18K", draft.show18k) {
                    draft = draft.copy(show18k = it)
                    onSaveSettings(draft)
                }
                ToggleChip("14K", draft.show14k) {
                    draft = draft.copy(show14k = it)
                    onSaveSettings(draft)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Show Silver 999 & 925 Rates", style = MaterialTheme.typography.bodyMedium)
                Switch(
                    checked = draft.showSilver,
                    onCheckedChange = {
                        draft = draft.copy(showSilver = it)
                        onSaveSettings(draft)
                    }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Show BIS 916 Hallmark Badge", style = MaterialTheme.typography.bodyMedium)
                Switch(
                    checked = draft.showHallmarkBadge,
                    onCheckedChange = {
                        draft = draft.copy(showHallmarkBadge = it)
                        onSaveSettings(draft)
                    }
                )
            }

            Button(
                onClick = { onSaveSettings(draft) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Poster Text & Layout")
            }
        }
    }
}

@Composable
private fun ToggleChip(label: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    FilterChip(
        selected = checked,
        onClick = { onToggle(!checked) },
        label = { Text(label) }
    )
}
