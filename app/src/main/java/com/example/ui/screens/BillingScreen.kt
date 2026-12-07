package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.Customer
import com.example.data.model.FormatUtils
import com.example.data.model.InventoryItem
import com.example.data.model.Invoice
import com.example.data.model.InvoiceLineItem
import com.example.data.model.MakingChargeType
import com.example.data.model.MetalType
import com.example.data.model.PaymentMode
import com.example.data.model.PaymentStatus
import com.example.data.model.ShopSettings
import com.example.data.model.StockStatus
import com.example.data.model.safeEnumValueOf
import com.example.ui.components.EmptyLedgerCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AlertCrimsonContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningContainer
import com.example.ui.theme.HeritageEmerald
import com.example.ui.theme.NumericMonoFamily
import com.example.ui.theme.SoftEmeraldTint
import com.example.util.ExportAndShareManager
import kotlin.math.max
import kotlin.math.roundToLong

@Composable
fun BillingScreen(
    settings: ShopSettings,
    invoices: List<Invoice>,
    customers: List<Customer>,
    inventory: List<InventoryItem>,
    onCreateInvoice: (Invoice, (Invoice) -> Unit) -> Unit,
    onRecordPayment: (Invoice, Double, String) -> Unit,
    onDeleteInvoice: (String) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    var searchQuery by remember { mutableStateOf("") }
    var filterTab by remember { mutableStateOf("ALL") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var paymentTarget by remember { mutableStateOf<Invoice?>(null) }

    val todayKey = FormatUtils.todayKey()
    val filtered = remember(invoices, searchQuery, filterTab, todayKey) {
        invoices.filter { inv ->
            val matchesFilter = when (filterTab) {
                "TODAY" -> FormatUtils.todayKey(inv.invoiceDateEpochMs) == todayKey
                "PAID" -> inv.paymentStatus == PaymentStatus.PAID.name
                "DUE" -> inv.balanceDue > 1.0
                else -> true
            }
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                inv.customerName.contains(q, ignoreCase = true) ||
                inv.invoiceNumber.contains(q, ignoreCase = true) ||
                inv.customerPhone.contains(q, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("create_invoice_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Create New GST Invoice")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding()),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionHeader(
                    title = strings.billingTitle,
                    subtitle = "${invoices.size} bills • ${FormatUtils.inr(invoices.sumOf { it.balanceDue })} ${strings.filterPendingUdhaar}"
                )
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(strings.searchBillsPlaceholder) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = strings.searchBillsPlaceholder) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "ALL" to strings.filterAllBills,
                        "TODAY" to strings.filterToday,
                        "DUE" to strings.filterPendingUdhaar,
                        "PAID" to strings.filterPaid
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = filterTab == key,
                            onClick = { filterTab = key },
                            label = { Text(label) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyLedgerCard(
                        icon = Icons.Filled.ReceiptLong,
                        title = strings.noInvoicesYet,
                        description = "Create itemized gold or silver bills with HUID, making charges, 3% GST, old gold exchange, and 1-tap customer sharing.",
                        action = {
                            Button(onClick = { showCreateDialog = true }) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.createFirstBill)
                            }
                        }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { invoice ->
                    InvoiceCard(
                        invoice = invoice,
                        onShare = { ExportAndShareManager.shareInvoiceImage(context, settings, invoice) },
                        onCollectPayment = { paymentTarget = invoice },
                        onDelete = { onDeleteInvoice(invoice.id) }
                    )
                }
            }

            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (showCreateDialog) {
        CreateInvoiceDialog(
            settings = settings,
            customers = customers,
            inventory = inventory.filter { it.status == StockStatus.IN_STOCK.name && it.quantity > 0L },
            onDismiss = { showCreateDialog = false },
            onSave = { newInvoice, shareAfter ->
                onCreateInvoice(newInvoice) { saved ->
                    showCreateDialog = false
                    if (shareAfter) {
                        ExportAndShareManager.shareInvoiceImage(context, settings, saved)
                    }
                }
            }
        )
    }

    paymentTarget?.let { target ->
        CollectInvoiceBalanceDialog(
            invoice = target,
            onDismiss = { paymentTarget = null },
            onConfirm = { amount, mode ->
                onRecordPayment(target, amount, mode)
                paymentTarget = null
            }
        )
    }
}

@Composable
private fun InvoiceCard(
    invoice: Invoice,
    onShare: () -> Unit,
    onCollectPayment: () -> Unit,
    onDelete: () -> Unit
) {
    val (pillBg, pillFg) = when (invoice.paymentStatus) {
        PaymentStatus.PAID.name -> SoftEmeraldTint to HeritageEmerald
        PaymentStatus.PARTIAL.name -> AmberWarningContainer to AmberWarning
        else -> AlertCrimsonContainer to AlertCrimson
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "#${invoice.invoiceNumber} • ${invoice.customerName}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${FormatUtils.dateShort(invoice.invoiceDateEpochMs)} • ${invoice.lineItems.size} item(s) • ${invoice.paymentMode}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(
                    text = invoice.paymentStatus,
                    containerColor = pillBg,
                    contentColor = pillFg
                )
            }

            Spacer(Modifier.height(10.dp))
            invoice.lineItems.take(2).forEach { line ->
                Text(
                    text = "• ${line.itemName} (${line.purityLabel}, ${FormatUtils.weight(line.netWeightGrams)}) — ${FormatUtils.inr(line.lineTotal)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (invoice.lineItems.size > 2) {
                Text(
                    text = "+${invoice.lineItems.size - 2} more item(s)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = FormatUtils.inr(invoice.grandTotal),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = NumericMonoFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (invoice.balanceDue > 1.0) {
                        Text(
                            text = "Due: ${FormatUtils.inr(invoice.balanceDue)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = AlertCrimson
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (invoice.balanceDue > 1.0) {
                        OutlinedButton(onClick = onCollectPayment) {
                            Icon(Icons.Filled.Payments, contentDescription = "Collect Balance", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Collect")
                        }
                    }
                    IconButton(onClick = onShare) {
                        Icon(Icons.Filled.Share, contentDescription = "Share GST Bill", tint = MaterialTheme.colorScheme.secondary)
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete Invoice", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateInvoiceDialog(
    settings: ShopSettings,
    customers: List<Customer>,
    inventory: List<InventoryItem>,
    onDismiss: () -> Unit,
    onSave: (Invoice, Boolean) -> Unit
) {
    val suggestedNo = "${settings.invoicePrefix}-${settings.nextInvoiceNumber}"
    var invoiceNumber by remember { mutableStateOf(suggestedNo) }
    var selectedCustomerId by remember { mutableStateOf("") }
    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var customerGstin by remember { mutableStateOf("") }

    val lineItems = remember { mutableStateListOf<InvoiceLineItem>() }

    // Custom item composer fields
    var itemName by remember { mutableStateOf("") }
    var itemHuid by remember { mutableStateOf("") }
    var itemMetal by remember { mutableStateOf(MetalType.GOLD) }
    var itemPurity by remember { mutableStateOf("22K") }
    var itemGrossWt by remember { mutableStateOf("") }
    var itemNetWt by remember { mutableStateOf("") }
    var itemMakingPct by remember { mutableStateOf(settings.defaultMakingPercent.toString()) }
    var itemStoneCharge by remember { mutableStateOf("0") }

    var gstPercentStr by remember { mutableStateOf(settings.defaultGstPercent.toString()) }
    var discountStr by remember { mutableStateOf("0") }
    var oldGoldStr by remember { mutableStateOf("0") }
    var paymentMode by remember { mutableStateOf(PaymentMode.UPI) }
    var amountPaidStr by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val subtotal = lineItems.sumOf { it.lineTotal }
    val gstPct = gstPercentStr.toDoubleOrNull()?.coerceIn(0.0, 28.0) ?: settings.defaultGstPercent
    val gstAmt = (subtotal * (gstPct / 100.0)).roundToLong().toDouble()
    val discount = discountStr.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val oldGold = oldGoldStr.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val grandTotal = max(0.0, subtotal + gstAmt - discount - oldGold)
    val paid = amountPaidStr.toDoubleOrNull()?.coerceIn(0.0, grandTotal)
        ?: if (paymentMode == PaymentMode.CREDIT) 0.0 else grandTotal
    val balanceDue = max(0.0, grandTotal - paid)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("New GST Jewellery Invoice", style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = onDismiss) { Text("Close") }
                }

                // Quick Customer Picker Chips
                if (customers.isNotEmpty()) {
                    Text("Quick Pick Customer", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        customers.take(10).forEach { cust ->
                            FilterChip(
                                selected = selectedCustomerId == cust.id,
                                onClick = {
                                    selectedCustomerId = cust.id
                                    customerName = cust.name
                                    customerPhone = cust.phone
                                    customerGstin = cust.gstinOrPan
                                },
                                label = { Text(cust.name) }
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = invoiceNumber,
                        onValueChange = { invoiceNumber = it },
                        label = { Text("Invoice #") },
                        singleLine = true,
                        modifier = Modifier.weight(0.45f)
                    )
                    OutlinedTextField(
                        value = customerName,
                        onValueChange = { customerName = it },
                        label = { Text("Customer Name*") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(0.55f)
                            .testTag("invoice_customer_name_input")
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = customerPhone,
                        onValueChange = { customerPhone = it },
                        label = { Text("Phone") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = customerGstin,
                        onValueChange = { customerGstin = it.uppercase() },
                        label = { Text("Customer GSTIN/PAN") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Quick Pick From In-Stock Inventory
                if (inventory.isNotEmpty()) {
                    Text(
                        text = "Tap In-Stock Item to Add (Auto-Deducts Inventory)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        inventory.take(12).forEach { stock ->
                            OutlinedButton(
                                onClick = {
                                    val rate = settings.ratePerGramFor(stock.metalType, stock.purityLabel)
                                    val metalVal = stock.netWeightGrams * rate
                                    val making = when (safeEnumValueOf(stock.makingChargeType, MakingChargeType.PERCENT)) {
                                        MakingChargeType.PERCENT -> metalVal * (stock.makingChargeValue / 100.0)
                                        MakingChargeType.PER_GRAM -> stock.netWeightGrams * stock.makingChargeValue
                                        MakingChargeType.FIXED -> stock.makingChargeValue
                                    }
                                    lineItems.add(
                                        InvoiceLineItem(
                                            itemName = stock.name,
                                            huid = stock.huid,
                                            metalType = stock.metalType,
                                            purityLabel = stock.purityLabel,
                                            grossWeightGrams = stock.grossWeightGrams,
                                            netWeightGrams = stock.netWeightGrams,
                                            ratePerGram = rate,
                                            makingChargeAmount = making.roundToLong().toDouble(),
                                            stoneCharge = stock.stoneCharge,
                                            lineTotal = (metalVal + making + stock.stoneCharge).roundToLong().toDouble(),
                                            inventoryItemId = stock.id
                                        )
                                    )
                                }
                            ) {
                                Text("${stock.name} (${stock.purityLabel} • ${stock.netWeightGrams}g)")
                            }
                        }
                    }
                }

                // Add Custom Ornament Card
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Add Jewellery Item", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetalType.entries.forEach { m ->
                                FilterChip(
                                    selected = itemMetal == m,
                                    onClick = {
                                        itemMetal = m
                                        itemPurity = if (m == MetalType.GOLD) "22K" else "999"
                                    },
                                    label = { Text(m.label) }
                                )
                            }
                        }
                        val purities = if (itemMetal == MetalType.GOLD) listOf("24K", "22K", "20K", "18K", "14K") else listOf("999", "925")
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            purities.forEach { p ->
                                FilterChip(
                                    selected = itemPurity == p,
                                    onClick = { itemPurity = p },
                                    label = { Text("$p (${FormatUtils.inr(settings.ratePerGramFor(itemMetal.name, p))}/g)") }
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = itemName,
                                onValueChange = { itemName = it },
                                label = { Text("Item Name (e.g. Gold Chain)") },
                                singleLine = true,
                                modifier = Modifier.weight(1.3f)
                            )
                            OutlinedTextField(
                                value = itemHuid,
                                onValueChange = { itemHuid = it.uppercase() },
                                label = { Text("HUID") },
                                singleLine = true,
                                modifier = Modifier.weight(0.7f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = itemGrossWt,
                                onValueChange = {
                                    itemGrossWt = it
                                    if (itemNetWt.isBlank()) itemNetWt = it
                                },
                                label = { Text("Gross Wt (g)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = itemNetWt,
                                onValueChange = { itemNetWt = it },
                                label = { Text("Net Wt (g)*") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = itemMakingPct,
                                onValueChange = { itemMakingPct = it },
                                label = { Text("Making (%)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = itemStoneCharge,
                                onValueChange = { itemStoneCharge = it },
                                label = { Text("Stone ₹") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                val net = itemNetWt.toDoubleOrNull() ?: 0.0
                                if (itemName.isBlank() || net <= 0.0) {
                                    errorText = "Enter item name and valid net weight (> 0g)"
                                    return@OutlinedButton
                                }
                                errorText = null
                                val gross = itemGrossWt.toDoubleOrNull()?.coerceAtLeast(net) ?: net
                                val rate = settings.ratePerGramFor(itemMetal.name, itemPurity)
                                val metalVal = net * rate
                                val makingPct = itemMakingPct.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                                val makingAmt = (metalVal * (makingPct / 100.0)).roundToLong().toDouble()
                                val stone = itemStoneCharge.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                                lineItems.add(
                                    InvoiceLineItem(
                                        itemName = itemName.trim(),
                                        huid = itemHuid.trim(),
                                        metalType = itemMetal.name,
                                        purityLabel = itemPurity,
                                        grossWeightGrams = gross,
                                        netWeightGrams = net,
                                        ratePerGram = rate,
                                        makingChargeAmount = makingAmt,
                                        stoneCharge = stone,
                                        lineTotal = (metalVal + makingAmt + stone).roundToLong().toDouble()
                                    )
                                )
                                itemName = ""
                                itemHuid = ""
                                itemGrossWt = ""
                                itemNetWt = ""
                                itemStoneCharge = "0"
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add Item to Bill")
                        }
                    }
                }

                // Added Line Items Summary
                if (lineItems.isNotEmpty()) {
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Billed Items (${lineItems.size})", style = MaterialTheme.typography.titleSmall)
                            lineItems.forEachIndexed { idx, line ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${line.itemName} (${line.purityLabel})", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                        Text("${FormatUtils.weight(line.netWeightGrams)} • Making ${FormatUtils.inr(line.makingChargeAmount)}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    Text(FormatUtils.inr(line.lineTotal), style = MaterialTheme.typography.titleSmall.copy(fontFamily = NumericMonoFamily))
                                    IconButton(onClick = { lineItems.removeAt(idx) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Remove item", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // GST, Discount, Old Gold Exchange
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = gstPercentStr,
                        onValueChange = { gstPercentStr = it },
                        label = { Text("GST %") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(0.7f)
                    )
                    OutlinedTextField(
                        value = discountStr,
                        onValueChange = { discountStr = it },
                        label = { Text("Discount ₹") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = oldGoldStr,
                        onValueChange = { oldGoldStr = it },
                        label = { Text("Old Gold ₹") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }

                // Payment Mode & Paid Amount
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PaymentMode.entries.forEach { pm ->
                        FilterChip(
                            selected = paymentMode == pm,
                            onClick = {
                                paymentMode = pm
                                amountPaidStr = if (pm == PaymentMode.CREDIT) "0" else ""
                            },
                            label = { Text(pm.label) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amountPaidStr,
                        onValueChange = { amountPaidStr = it },
                        label = { Text("Amount Paid ₹ (blank = full)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes / Old Gold Weight Details") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Live Grand Total Breakdown
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        SummaryLine("Subtotal", FormatUtils.inr(subtotal))
                        SummaryLine("GST (${String.format("%.1f", gstPct)}% — CGST+SGST)", FormatUtils.inr(gstAmt))
                        if (discount > 0) SummaryLine("Discount", "- ${FormatUtils.inr(discount)}")
                        if (oldGold > 0) SummaryLine("Old Gold Deduction", "- ${FormatUtils.inr(oldGold)}")
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        SummaryLine("GRAND TOTAL", FormatUtils.inr(grandTotal), bold = true)
                        SummaryLine("Paid (${paymentMode.label}) • Balance Due", "${FormatUtils.inr(paid)} • ${FormatUtils.inr(balanceDue)}")
                    }
                }

                if (!errorText.isNullOrBlank()) {
                    Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            val built = buildInvoiceOrError(
                                invoiceNumber, selectedCustomerId, customerName, customerPhone, customerGstin,
                                lineItems.toList(), subtotal, gstPct, gstAmt, discount, oldGold, grandTotal,
                                paid, balanceDue, paymentMode, notes
                            ) { errorText = it }
                            if (built != null) onSave(built, false)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Save Bill")
                    }
                    Button(
                        onClick = {
                            val built = buildInvoiceOrError(
                                invoiceNumber, selectedCustomerId, customerName, customerPhone, customerGstin,
                                lineItems.toList(), subtotal, gstPct, gstAmt, discount, oldGold, grandTotal,
                                paid, balanceDue, paymentMode, notes
                            ) { errorText = it }
                            if (built != null) onSave(built, true)
                        },
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("save_and_share_invoice_button")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save & Share")
                    }
                }
            }
        }
    }
}

private fun buildInvoiceOrError(
    invoiceNumber: String,
    customerId: String,
    customerName: String,
    customerPhone: String,
    customerGstin: String,
    lineItems: List<InvoiceLineItem>,
    subtotal: Double,
    gstPct: Double,
    gstAmt: Double,
    discount: Double,
    oldGold: Double,
    grandTotal: Double,
    paid: Double,
    balanceDue: Double,
    paymentMode: PaymentMode,
    notes: String,
    onError: (String) -> Unit
): Invoice? {
    if (customerName.isBlank()) {
        onError("Customer name is required.")
        return null
    }
    if (lineItems.isEmpty()) {
        onError("Add at least one jewellery item to the invoice.")
        return null
    }
    val status = when {
        balanceDue <= 1.0 -> PaymentStatus.PAID.name
        paid > 0.0 -> PaymentStatus.PARTIAL.name
        else -> PaymentStatus.UNPAID.name
    }
    return Invoice(
        invoiceNumber = invoiceNumber.trim().ifBlank { "SW-${System.currentTimeMillis() % 10000}" },
        customerId = customerId,
        customerName = customerName.trim(),
        customerPhone = customerPhone.trim(),
        customerGstin = customerGstin.trim(),
        invoiceDateEpochMs = System.currentTimeMillis(),
        lineItems = lineItems,
        subtotal = subtotal,
        gstPercent = gstPct,
        gstAmount = gstAmt,
        discountAmount = discount,
        oldGoldDeduction = oldGold,
        grandTotal = grandTotal,
        amountPaid = paid,
        balanceDue = balanceDue,
        paymentMode = paymentMode.name,
        paymentStatus = status,
        notes = notes.trim()
    )
}

@Composable
private fun SummaryLine(label: String, value: String, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
        Text(
            text = value,
            style = (if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodySmall)
                .copy(fontFamily = NumericMonoFamily, fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium),
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}

@Composable
private fun CollectInvoiceBalanceDialog(
    invoice: Invoice,
    onDismiss: () -> Unit,
    onConfirm: (Double, String) -> Unit
) {
    var amountStr by remember { mutableStateOf(invoice.balanceDue.roundToLong().toString()) }
    var mode by remember { mutableStateOf(PaymentMode.UPI) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Collect Udhaar — #${invoice.invoiceNumber}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Customer: ${invoice.customerName}\nPending Due: ${FormatUtils.inr(invoice.balanceDue)}")
                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = it },
                    label = { Text("Amount Received (₹)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(PaymentMode.CASH, PaymentMode.UPI, PaymentMode.CARD, PaymentMode.BANK).forEach { pm ->
                        FilterChip(
                            selected = mode == pm,
                            onClick = { mode = pm },
                            label = { Text(pm.label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountStr.toDoubleOrNull() ?: 0.0
                    if (amt > 0.0) onConfirm(amt, mode.name)
                }
            ) {
                Text("Record Payment")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
