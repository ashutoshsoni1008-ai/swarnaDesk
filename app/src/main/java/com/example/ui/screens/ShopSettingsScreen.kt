package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.auth.GoogleSignInButton
import com.example.data.model.Customer
import com.example.data.model.GirviLoan
import com.example.data.model.InventoryItem
import com.example.data.model.Invoice
import com.example.data.model.PosterTheme
import com.example.data.model.ShopSettings
import com.example.ui.components.SectionHeader
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningContainer
import com.example.ui.theme.HeritageEmerald
import com.example.ui.theme.SoftEmeraldTint
import com.example.util.BackupExportManager
import com.example.util.SwarnaFullBackup
import com.example.util.SwarnaNotificationManager

@Composable
fun ShopSettingsScreen(
    settings: ShopSettings,
    userEmail: String,
    isOfflineMode: Boolean,
    currentLanguage: AppLanguage,
    onChangeLanguage: (AppLanguage) -> Unit,
    invoices: List<Invoice>,
    girviLoans: List<GirviLoan>,
    customers: List<Customer>,
    inventory: List<InventoryItem>,
    onSaveSettings: (ShopSettings) -> Unit,
    onVerifyCloudBackup: (ShopSettings) -> Unit,
    onImportFullBackup: (SwarnaFullBackup) -> Unit,
    onNotifyMessage: (String, Boolean) -> Unit,
    onSwitchToCloudSuccess: () -> Unit,
    onImportOfflineIntoCloud: () -> Unit,
    onSwitchToOfflineMode: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current

    var shopName by remember { mutableStateOf(settings.shopName) }
    var tagline by remember { mutableStateOf(settings.tagline) }
    var ownerName by remember { mutableStateOf(settings.ownerName) }
    var phone by remember { mutableStateOf(settings.phone) }
    var gstin by remember { mutableStateOf(settings.gstin) }
    var address by remember { mutableStateOf(settings.address) }
    var invoicePrefix by remember { mutableStateOf(settings.invoicePrefix) }
    var nextInvoiceNo by remember { mutableStateOf(settings.nextInvoiceNumber.toString()) }
    var defaultGst by remember { mutableStateOf(settings.defaultGstPercent.toString()) }
    var defaultMaking by remember { mutableStateOf(settings.defaultMakingPercent.toString()) }

    var factor22k by remember { mutableStateOf(String.format("%.4f", settings.purity22kFactor)) }
    var factor20k by remember { mutableStateOf(String.format("%.4f", settings.purity20kFactor)) }
    var factor18k by remember { mutableStateOf(String.format("%.4f", settings.purity18kFactor)) }
    var factor14k by remember { mutableStateOf(String.format("%.4f", settings.purity14kFactor)) }
    var factorSilver925 by remember { mutableStateOf(String.format("%.4f", settings.silver925Factor)) }
    var indiaPremium by remember { mutableStateOf(settings.indiaBullionPremiumPercent.toString()) }
    var autoSyncRates by remember { mutableStateOf(settings.autoSyncRates) }

    var posterTheme by remember { mutableStateOf(settings.resolvedPosterTheme()) }
    var posterHeadline by remember { mutableStateOf(settings.posterHeadline) }
    var posterFooter by remember { mutableStateOf(settings.posterFooterNote) }
    var show24k by remember { mutableStateOf(settings.show24k) }
    var show22k by remember { mutableStateOf(settings.show22k) }
    var show20k by remember { mutableStateOf(settings.show20k) }
    var show18k by remember { mutableStateOf(settings.show18k) }
    var show14k by remember { mutableStateOf(settings.show14k) }
    var showSilver by remember { mutableStateOf(settings.showSilver) }
    var showHallmark by remember { mutableStateOf(settings.showHallmarkBadge) }
    var showGstNote by remember { mutableStateOf(settings.showGstNote) }

    var notifyGirvi by remember { mutableStateOf(settings.notifyGirviDue) }
    var notifyRates by remember { mutableStateOf(settings.notifyRateReminders) }
    var autoBackup by remember { mutableStateOf(settings.autoCloudBackup) }
    var hasNotifPerm by remember { mutableStateOf(SwarnaNotificationManager.hasNotificationPermission(context)) }
    var authError by remember { mutableStateOf<String?>(null) }

    fun buildUpdatedSettings(): ShopSettings = settings.copy(
        shopName = shopName.trim().ifBlank { "Shree Swarna Jewellers" },
        tagline = tagline.trim(),
        ownerName = ownerName.trim(),
        phone = phone.trim(),
        gstin = gstin.trim().uppercase(),
        address = address.trim(),
        invoicePrefix = invoicePrefix.trim().ifBlank { "SW" },
        nextInvoiceNumber = nextInvoiceNo.toLongOrNull()?.coerceAtLeast(1L) ?: settings.nextInvoiceNumber,
        defaultGstPercent = defaultGst.toDoubleOrNull()?.coerceIn(0.0, 28.0) ?: 3.0,
        defaultMakingPercent = defaultMaking.toDoubleOrNull()?.coerceIn(0.0, 100.0) ?: 10.0,
        purity22kFactor = factor22k.toDoubleOrNull()?.coerceIn(0.5, 1.0) ?: 0.9167,
        purity20kFactor = factor20k.toDoubleOrNull()?.coerceIn(0.5, 1.0) ?: 0.8333,
        purity18kFactor = factor18k.toDoubleOrNull()?.coerceIn(0.5, 1.0) ?: 0.75,
        purity14kFactor = factor14k.toDoubleOrNull()?.coerceIn(0.3, 1.0) ?: 0.585,
        silver925Factor = factorSilver925.toDoubleOrNull()?.coerceIn(0.5, 1.0) ?: 0.925,
        indiaBullionPremiumPercent = indiaPremium.toDoubleOrNull()?.coerceIn(0.0, 35.0) ?: 9.5,
        autoSyncRates = autoSyncRates,
        posterTheme = posterTheme.name,
        posterHeadline = posterHeadline.trim(),
        posterFooterNote = posterFooter.trim(),
        show24k = show24k,
        show22k = show22k,
        show20k = show20k,
        show18k = show18k,
        show14k = show14k,
        showSilver = showSilver,
        showHallmarkBadge = showHallmark,
        showGstNote = showGstNote,
        notifyGirviDue = notifyGirvi,
        notifyRateReminders = notifyRates,
        autoCloudBackup = autoBackup
    )

    fun buildCurrentFullBackup(): SwarnaFullBackup = SwarnaFullBackup(
        settings = buildUpdatedSettings(),
        customers = customers,
        inventory = inventory,
        invoices = invoices,
        girviLoans = girviLoans
    )

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPerm = granted
        if (granted) SwarnaNotificationManager.ensureChannels(context)
    }

    // Zero-permission Storage Access Framework: Save backup directly to USB Pendrive / Laptop / Storage
    val exportPendriveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            BackupExportManager.writeBackupToUri(context, uri, buildCurrentFullBackup()).fold(
                onSuccess = { totalCount ->
                    val msg = if (currentLanguage == AppLanguage.HINDI) {
                        "पूरा डेटा ($totalCount रिकॉर्ड + सेटिंग्स) पेनड्राइव / फाइल में सेव हो गया!"
                    } else {
                        "Full backup ($totalCount records + settings) exported to Pendrive / Storage!"
                    }
                    onNotifyMessage(msg, false)
                    SwarnaNotificationManager.postBackupNotification(context, msg)
                },
                onFailure = { err ->
                    onNotifyMessage(err.localizedMessage ?: "Export failed", true)
                }
            )
        }
    }

    // Zero-permission Storage Access Framework: Restore backup from USB Pendrive / File
    val restorePendriveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            BackupExportManager.readBackupFromUri(context, uri).fold(
                onSuccess = { backup -> onImportFullBackup(backup) },
                onFailure = { err ->
                    onNotifyMessage(err.localizedMessage ?: "Invalid backup file", true)
                }
            )
        }
    }

    LaunchedEffect(settings.updatedAt) {
        shopName = settings.shopName
        tagline = settings.tagline
        ownerName = settings.ownerName
        phone = settings.phone
        gstin = settings.gstin
        address = settings.address
        invoicePrefix = settings.invoicePrefix
        nextInvoiceNo = settings.nextInvoiceNumber.toString()
        defaultGst = settings.defaultGstPercent.toString()
        defaultMaking = settings.defaultMakingPercent.toString()
        factor22k = String.format("%.4f", settings.purity22kFactor)
        factor20k = String.format("%.4f", settings.purity20kFactor)
        factor18k = String.format("%.4f", settings.purity18kFactor)
        factor14k = String.format("%.4f", settings.purity14kFactor)
        factorSilver925 = String.format("%.4f", settings.silver925Factor)
        indiaPremium = settings.indiaBullionPremiumPercent.toString()
        autoSyncRates = settings.autoSyncRates
        posterTheme = settings.resolvedPosterTheme()
        posterHeadline = settings.posterHeadline
        posterFooter = settings.posterFooterNote
        show24k = settings.show24k
        show22k = settings.show22k
        show20k = settings.show20k
        show18k = settings.show18k
        show14k = settings.show14k
        showSilver = settings.showSilver
        showHallmark = settings.showHallmarkBadge
        showGstNote = settings.showGstNote
        notifyGirvi = settings.notifyGirviDue
        notifyRates = settings.notifyRateReminders
        autoBackup = settings.autoCloudBackup
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val maxContentWidth = if (maxWidth >= 900.dp) 960.dp else maxWidth

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Column(modifier = Modifier.widthIn(max = maxContentWidth).fillMaxWidth()) {
                    SectionHeader(
                        title = strings.settingsTitle,
                        subtitle = strings.settingsSubtitle
                    )
                }
            }

            // 1. Language Selector Card (English / हिन्दी)
            item {
                SettingsCard(
                    title = strings.languageCardTitle,
                    modifier = Modifier.widthIn(max = maxContentWidth)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = strings.languageCardSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        AppLanguage.entries.forEachIndexed { idx, lang ->
                            SegmentedButton(
                                selected = currentLanguage == lang,
                                onClick = { onChangeLanguage(lang) },
                                shape = SegmentedButtonDefaults.itemShape(idx, AppLanguage.entries.size),
                                modifier = Modifier.testTag("settings_lang_${lang.code}")
                            ) {
                                Text(lang.nativeLabel)
                            }
                        }
                    }
                }
            }

            // 2. USB Pendrive & Full Data Export / Restore Card
            item {
                SettingsCard(
                    title = strings.pendriveCardTitle,
                    modifier = Modifier.widthIn(max = maxContentWidth)
                ) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(Icons.Filled.Usb, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = strings.pendriveCardSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "${invoices.size} Bills • ${girviLoans.size} Girvi • ${customers.size} Customers • ${inventory.size} Stock",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Button(
                        onClick = {
                            exportPendriveLauncher.launch(
                                BackupExportManager.suggestedBackupFileName(shopName)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("export_pendrive_button")
                    ) {
                        Icon(Icons.Filled.Usb, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.exportPendriveBtn)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                restorePendriveLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("restore_pendrive_button")
                        ) {
                            Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.restorePendriveBtn)
                        }
                        OutlinedButton(
                            onClick = {
                                BackupExportManager.shareBackupFile(context, buildCurrentFullBackup())
                                    .onFailure { onNotifyMessage(it.localizedMessage ?: "Share failed", true) }
                            },
                            modifier = Modifier.weight(0.85f)
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.shareBackupBtn)
                        }
                    }
                }
            }

            // 3. Login & Storage Mode Card (Cloud Sync vs Without Login Offline Mode)
            item {
                SettingsCard(
                    title = strings.accountModeCardTitle,
                    modifier = Modifier.widthIn(max = maxContentWidth)
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (isOfflineMode) AmberWarningContainer else SoftEmeraldTint
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isOfflineMode) Icons.Filled.OfflinePin else Icons.Filled.CloudDone,
                                contentDescription = null,
                                tint = if (isOfflineMode) AmberWarning else HeritageEmerald,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isOfflineMode) strings.offlineModeLabel else "${strings.cloudModeLabel}: ${userEmail.ifBlank { "Google Account" }}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isOfflineMode) AmberWarning else HeritageEmerald
                                )
                                Text(
                                    text = if (isOfflineMode) strings.offlineModeSubtitle else strings.cloudModeSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (isOfflineMode) {
                        GoogleSignInButton(
                            onAuthSuccess = {
                                authError = null
                                onSwitchToCloudSuccess()
                            },
                            onAuthError = { authError = it }
                        )
                        if (!authError.isNullOrBlank()) {
                            Text(authError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                    } else {
                        OutlinedButton(
                            onClick = onImportOfflineIntoCloud,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.syncLocalToCloudBtn)
                        }
                        OutlinedButton(
                            onClick = onSwitchToOfflineMode,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("switch_offline_mode_button")
                        ) {
                            Icon(Icons.Filled.OfflinePin, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.switchToOfflineMode)
                        }
                    }
                }
            }

            // 4. Showroom Profile & GST Billing Defaults
            item {
                SettingsCard(
                    title = strings.showroomProfileCardTitle,
                    modifier = Modifier.widthIn(max = maxContentWidth)
                ) {
                    OutlinedTextField(shopName, { shopName = it }, label = { Text("Shop Name*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(tagline, { tagline = it }, label = { Text("Shop Tagline (Poster & Header)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(ownerName, { ownerName = it }, label = { Text("Owner Name") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(phone, { phone = it }, label = { Text("Shop Phone") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(gstin, { gstin = it.uppercase() }, label = { Text("Shop GSTIN") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(address, { address = it }, label = { Text("Showroom Address") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(invoicePrefix, { invoicePrefix = it.uppercase() }, label = { Text("Bill Prefix") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(nextInvoiceNo, { nextInvoiceNo = it.filter(Char::isDigit) }, label = { Text("Next Bill #") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(defaultGst, { defaultGst = it }, label = { Text("Default GST %") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                        OutlinedTextField(defaultMaking, { defaultMaking = it }, label = { Text("Default Making %") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    }
                }
            }

            // 5. Karat Purity Multipliers & Live Bullion Auto-Sync
            item {
                SettingsCard(
                    title = strings.purityFormulasCardTitle,
                    modifier = Modifier.widthIn(max = maxContentWidth)
                ) {
                    Text(
                        text = "Customize how 24K Gold automatically calculates 22K, 20K, 18K, 14K & Silver 925 rates.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(factor22k, { factor22k = it }, label = { Text("22K Factor") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                        OutlinedTextField(factor20k, { factor20k = it }, label = { Text("20K Factor") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(factor18k, { factor18k = it }, label = { Text("18K Factor") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                        OutlinedTextField(factor14k, { factor14k = it }, label = { Text("14K Factor") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(factorSilver925, { factorSilver925 = it }, label = { Text("925 Silver Factor") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                        OutlinedTextField(indiaPremium, { indiaPremium = it }, label = { Text("India Duty/MCX %") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    }
                    SwitchRow("Auto-Sync Live Gold & Silver Rates", autoSyncRates) { autoSyncRates = it }
                }
            }

            // 6. Rate Poster Customization
            item {
                SettingsCard(
                    title = strings.posterDefaultsCardTitle,
                    modifier = Modifier.widthIn(max = maxContentWidth)
                ) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PosterTheme.entries.forEach { theme ->
                            FilterChip(
                                selected = posterTheme == theme,
                                onClick = { posterTheme = theme },
                                label = { Text(theme.label) }
                            )
                        }
                    }
                    OutlinedTextField(posterHeadline, { posterHeadline = it }, label = { Text("Poster Headline") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(posterFooter, { posterFooter = it }, label = { Text("Poster Footer Note") }, modifier = Modifier.fillMaxWidth())
                    SwitchRow("Show 24K Gold on Poster", show24k) { show24k = it }
                    SwitchRow("Show 22K Gold on Poster", show22k) { show22k = it }
                    SwitchRow("Show 20K Gold on Poster", show20k) { show20k = it }
                    SwitchRow("Show 18K Gold on Poster", show18k) { show18k = it }
                    SwitchRow("Show 14K Gold on Poster", show14k) { show14k = it }
                    SwitchRow("Show Silver 999 & 925 Rates", showSilver) { showSilver = it }
                    SwitchRow("Show BIS 916 Hallmark Badge", showHallmark) { showHallmark = it }
                    SwitchRow("Show GST & Making Disclaimer", showGstNote) { showGstNote = it }
                }
            }

            // 7. Mobile Notifications & Verification
            item {
                SettingsCard(
                    title = strings.notificationsCardTitle,
                    modifier = Modifier.widthIn(max = maxContentWidth)
                ) {
                    if (!hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        OutlinedButton(
                            onClick = { notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.enableNotificationsBtn)
                        }
                    }
                    SwitchRow("Girvi Due & Overdue Mobile Alerts", notifyGirvi) { notifyGirvi = it }
                    SwitchRow("Live Rate Sync Notifications", notifyRates) { notifyRates = it }
                    if (!isOfflineMode) {
                        SwitchRow("Real-Time Automatic Cloud Backup", autoBackup) { autoBackup = it }
                    }
                    OutlinedButton(
                        onClick = { onVerifyCloudBackup(buildUpdatedSettings()) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.CloudDone, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.verifyBackupBtn)
                    }
                }
            }

            // Save All Settings + Sign Out
            item {
                Column(modifier = Modifier.widthIn(max = maxContentWidth).fillMaxWidth()) {
                    Button(
                        onClick = { onSaveSettings(buildUpdatedSettings()) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("save_all_settings_button")
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.saveAllSettingsBtn)
                    }
                    if (!isOfflineMode) {
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sign_out_button"),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign Out", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.signOutGoogle)
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}

@Composable
private fun SwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
