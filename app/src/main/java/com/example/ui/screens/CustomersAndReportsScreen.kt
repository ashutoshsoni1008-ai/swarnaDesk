package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TrendingUp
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.example.data.model.Invoice
import com.example.data.model.MetalType
import com.example.data.model.PaymentMode
import com.example.data.model.ShopSettings
import com.example.ui.components.EmptyLedgerCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatKpiCard
import com.example.ui.components.StatusPill
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AlertCrimsonContainer
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.HeritageEmerald
import com.example.ui.theme.NumericMonoFamily
import com.example.ui.theme.RoyalMaroon
import com.example.ui.theme.SoftEmeraldTint
import com.example.ui.theme.WarmGoldTint
import com.example.util.ExportAndShareManager

@Composable
fun CustomersScreen(
    customers: List<Customer>,
    invoices: List<Invoice>,
    girviLoans: List<GirviLoan>,
    onSaveCustomer: (Customer) -> Unit,
    onDeleteCustomer: (String) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    var search by remember { mutableStateOf("") }
    var editingCustomer by remember { mutableStateOf<Customer?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var detailCustomer by remember { mutableStateOf<Customer?>(null) }

    val filtered = remember(customers, search) {
        val q = search.trim()
        if (q.isEmpty()) customers
        else customers.filter {
            it.name.contains(q, ignoreCase = true) ||
                it.phone.contains(q, ignoreCase = true) ||
                it.address.contains(q, ignoreCase = true)
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingCustomer = null
                    showForm = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_customer_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add Customer")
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
                    title = strings.customersTitle,
                    subtitle = "${customers.size} registered customers"
                )
            }

            item {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text(strings.searchCustomersPlaceholder) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = strings.searchCustomersPlaceholder) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyLedgerCard(
                        icon = Icons.Filled.Groups,
                        title = strings.customersTitle,
                        description = "Save regular buyers and Girvi clients to track total purchases, pending Udhaar, and active gold loans in one Khata.",
                        action = {
                            Button(onClick = { editingCustomer = null; showForm = true }) {
                                Text(strings.addFirstCustomer)
                            }
                        }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { customer ->
                    val custInvoices = invoices.filter {
                        it.customerId == customer.id ||
                            it.customerName.equals(customer.name, ignoreCase = true)
                    }
                    val custGirvi = girviLoans.filter {
                        (it.customerId == customer.id || it.customerName.equals(customer.name, ignoreCase = true)) &&
                            it.status == GirviStatus.ACTIVE.name
                    }
                    val totalBought = custInvoices.sumOf { it.grandTotal }
                    val pendingUdhaar = customer.openingBalance + custInvoices.sumOf { it.balanceDue }
                    val activeGirviSum = custGirvi.sumOf { it.principalAmount - it.principalRepaid }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { detailCustomer = customer },
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = customer.name.take(1).uppercase(),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(customer.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = listOf(customer.phone, customer.address)
                                            .filter { it.isNotBlank() }.joinToString(" • ").ifBlank { "No phone added" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (customer.phone.isNotBlank()) {
                                    IconButton(
                                        onClick = {
                                            val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${customer.phone}"))
                                            context.startActivity(dial)
                                        }
                                    ) {
                                        Icon(Icons.Filled.Call, contentDescription = "Call Customer", tint = HeritageEmerald)
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        editingCustomer = customer
                                        showForm = true
                                    }
                                ) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit Customer")
                                }
                                IconButton(onClick = { onDeleteCustomer(customer.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete Customer", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatusPill(
                                    text = "Bought ${FormatUtils.inr(totalBought)}",
                                    containerColor = WarmGoldTint,
                                    contentColor = BurnishedGold
                                )
                                if (pendingUdhaar > 1.0) {
                                    StatusPill(
                                        text = "Udhaar ${FormatUtils.inr(pendingUdhaar)}",
                                        containerColor = AlertCrimsonContainer,
                                        contentColor = AlertCrimson
                                    )
                                }
                                if (activeGirviSum > 1.0) {
                                    StatusPill(
                                        text = "Girvi ${FormatUtils.inr(activeGirviSum)}",
                                        containerColor = SoftEmeraldTint,
                                        contentColor = HeritageEmerald
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (showForm) {
        CustomerFormDialog(
            initial = editingCustomer,
            onDismiss = { showForm = false },
            onSave = {
                onSaveCustomer(it)
                showForm = false
            }
        )
    }

    detailCustomer?.let { cust ->
        val custBills = invoices.filter { it.customerId == cust.id || it.customerName.equals(cust.name, ignoreCase = true) }
        val custLoans = girviLoans.filter { it.customerId == cust.id || it.customerName.equals(cust.name, ignoreCase = true) }
        AlertDialog(
            onDismissRequest = { detailCustomer = null },
            title = { Text("${cust.name} — Khata Summary") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (cust.phone.isNotBlank()) Text("Phone: ${cust.phone}")
                    if (cust.address.isNotBlank()) Text("Address: ${cust.address}")
                    if (cust.gstinOrPan.isNotBlank()) Text("GSTIN/PAN: ${cust.gstinOrPan}")
                    Text("Opening Balance: ${FormatUtils.inr(cust.openingBalance)}")
                    HorizontalDivider()
                    Text("Invoices (${custBills.size}): ${FormatUtils.inr(custBills.sumOf { it.grandTotal })}", fontWeight = FontWeight.SemiBold)
                    custBills.take(4).forEach {
                        Text("• #${it.invoiceNumber} (${FormatUtils.dateShort(it.invoiceDateEpochMs)}) — ${FormatUtils.inr(it.grandTotal)} [${it.paymentStatus}]", style = MaterialTheme.typography.bodySmall)
                    }
                    HorizontalDivider()
                    Text("Girvi Loans (${custLoans.size})", fontWeight = FontWeight.SemiBold)
                    custLoans.take(4).forEach {
                        val calc = GirviCalculator.calculate(it)
                        Text("• #${it.ticketNumber} ${it.itemDescription} — Principal ${FormatUtils.inr(it.principalAmount)}, Payable ${FormatUtils.inr(calc.totalPayableNow)} [${it.status}]", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { detailCustomer = null }) { Text("Close") } }
        )
    }
}

@Composable
private fun CustomerFormDialog(
    initial: Customer?,
    onDismiss: () -> Unit,
    onSave: (Customer) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    var address by remember { mutableStateOf(initial?.address ?: "") }
    var gstin by remember { mutableStateOf(initial?.gstinOrPan ?: "") }
    var openingBal by remember { mutableStateOf((initial?.openingBalance ?: 0.0).toString()) }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Customer" else "Edit Customer") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name*") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Mobile Number") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Address / City") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = gstin,
                    onValueChange = { gstin = it.uppercase() },
                    label = { Text("GSTIN or PAN (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = openingBal,
                    onValueChange = { openingBal = it },
                    label = { Text("Opening Udhaar Balance (₹)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes / Preferences") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            (initial ?: Customer()).copy(
                                name = name.trim(),
                                phone = phone.trim(),
                                address = address.trim(),
                                gstinOrPan = gstin.trim(),
                                openingBalance = openingBal.toDoubleOrNull() ?: 0.0,
                                notes = notes.trim()
                            )
                        )
                    }
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun SalesReportScreen(
    settings: ShopSettings,
    invoices: List<Invoice>,
    girviLoans: List<GirviLoan>
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    var range by remember { mutableStateOf("TODAY") }
    val now = System.currentTimeMillis()
    val todayKey = FormatUtils.todayKey(now)

    val filteredInvoices = remember(invoices, range, todayKey) {
        invoices.filter { inv ->
            when (range) {
                "TODAY" -> FormatUtils.todayKey(inv.invoiceDateEpochMs) == todayKey
                "WEEK" -> (now - inv.invoiceDateEpochMs) <= 7L * 86_400_000L
                "MONTH" -> (now - inv.invoiceDateEpochMs) <= 30L * 86_400_000L
                else -> true
            }
        }
    }

    val filteredGirvi = remember(girviLoans, range, todayKey) {
        girviLoans.filter { loan ->
            when (range) {
                "TODAY" -> FormatUtils.todayKey(loan.startDateEpochMs) == todayKey
                "WEEK" -> (now - loan.startDateEpochMs) <= 7L * 86_400_000L
                "MONTH" -> (now - loan.startDateEpochMs) <= 30L * 86_400_000L
                else -> true
            }
        }
    }

    val totalRevenue = filteredInvoices.sumOf { it.grandTotal }
    val totalCollected = filteredInvoices.sumOf { it.amountPaid }
    val totalUdhaar = filteredInvoices.sumOf { it.balanceDue }
    val totalGst = filteredInvoices.sumOf { it.gstAmount }
    val goldGramsSold = filteredInvoices.flatMap { it.lineItems }
        .filter { it.metalType == MetalType.GOLD.name }
        .sumOf { it.netWeightGrams }
    val silverGramsSold = filteredInvoices.flatMap { it.lineItems }
        .filter { it.metalType == MetalType.SILVER.name }
        .sumOf { it.netWeightGrams }

    val paymentBreakdown = remember(filteredInvoices) {
        PaymentMode.entries.map { mode ->
            mode to filteredInvoices.filter { it.paymentMode == mode.name }.sumOf { it.amountPaid }
        }.filter { it.second > 0.0 }
    }

    val girviDisbursed = filteredGirvi.sumOf { it.principalAmount }
    val girviInterestCollected = girviLoans.sumOf { it.totalInterestPaid }

    val rangeLabel = when (range) {
        "TODAY" -> "Today (${FormatUtils.dateShort(now)})"
        "WEEK" -> "Last 7 Days"
        "MONTH" -> "Last 30 Days"
        else -> "All Time"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = strings.reportsTitle,
                subtitle = rangeLabel,
                action = {
                    OutlinedButton(
                        onClick = {
                            val reportText = buildString {
                                appendLine("${settings.shopName} — Sales Report ($rangeLabel)")
                                appendLine("--------------------------------")
                                appendLine("Bills Count: ${filteredInvoices.size}")
                                appendLine("Total Sales: ${FormatUtils.inr(totalRevenue)}")
                                appendLine("Collected: ${FormatUtils.inr(totalCollected)}")
                                appendLine("Pending Udhaar: ${FormatUtils.inr(totalUdhaar)}")
                                appendLine("GST Collected: ${FormatUtils.inr(totalGst)}")
                                appendLine("Gold Sold: ${FormatUtils.weight(goldGramsSold)}")
                                appendLine("Silver Sold: ${FormatUtils.weight(silverGramsSold)}")
                                appendLine("Girvi Disbursed: ${FormatUtils.inr(girviDisbursed)}")
                                appendLine("Total Girvi Interest Earned: ${FormatUtils.inr(girviInterestCollected)}")
                            }
                            ExportAndShareManager.shareDailySalesText(
                                context = context,
                                title = "${settings.shopName} Sales Report",
                                reportBody = reportText
                            )
                        },
                        modifier = Modifier.testTag("share_sales_report_button")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = strings.share, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.share)
                    }
                }
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("TODAY" to strings.filterToday, "WEEK" to "7 Days", "MONTH" to "30 Days", "ALL" to strings.filterAll)
                    .forEach { (key, label) ->
                        FilterChip(
                            selected = range == key,
                            onClick = { range = key },
                            label = { Text(label) }
                        )
                    }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    StatKpiCard(
                        label = strings.grossSales,
                        value = FormatUtils.inr(totalRevenue),
                        caption = "${filteredInvoices.size} GST bills",
                        icon = Icons.Filled.TrendingUp,
                        accentColor = HeritageEmerald,
                        containerColor = SoftEmeraldTint,
                        modifier = Modifier.weight(1f)
                    )
                    StatKpiCard(
                        label = strings.gstCollected,
                        value = FormatUtils.inr(totalGst),
                        caption = "CGST + SGST",
                        icon = Icons.Filled.ReceiptLong,
                        accentColor = RoyalMaroon,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    StatKpiCard(
                        label = strings.goldSold,
                        value = FormatUtils.weight(goldGramsSold),
                        caption = "Net wt",
                        icon = Icons.Filled.Analytics,
                        accentColor = BurnishedGold,
                        containerColor = WarmGoldTint,
                        modifier = Modifier.weight(1f)
                    )
                    StatKpiCard(
                        label = strings.silverSold,
                        value = FormatUtils.weight(silverGramsSold),
                        caption = "Udhaar: ${FormatUtils.inr(totalUdhaar)}",
                        icon = Icons.Filled.Payments,
                        accentColor = if (totalUdhaar > 0) AlertCrimson else HeritageEmerald,
                        containerColor = if (totalUdhaar > 0) AlertCrimsonContainer else SoftEmeraldTint,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Payment Collection Mix Chart
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.paymentModeBreakdown, style = MaterialTheme.typography.titleMedium)
                    if (paymentBreakdown.isEmpty()) {
                        Text(
                            text = "No payments collected in this period yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val maxVal = paymentBreakdown.maxOf { it.second }.coerceAtLeast(1.0)
                        paymentBreakdown.forEach { (mode, amount) ->
                            val frac = (amount / maxVal).toFloat().coerceIn(0.05f, 1f)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(mode.label, style = MaterialTheme.typography.labelLarge)
                                    Text(
                                        FormatUtils.inr(amount),
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = NumericMonoFamily)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(frac)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(
                                                when (mode) {
                                                    PaymentMode.CASH -> HeritageEmerald
                                                    PaymentMode.UPI -> RoyalMaroon
                                                    PaymentMode.CARD -> BurnishedGold
                                                    else -> Color(0xFF4F5D75)
                                                }
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Girvi Financial Summary Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.AccountBalance, contentDescription = null, tint = BurnishedGold, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.girviBusinessSummary, style = MaterialTheme.typography.titleMedium)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("New Loans Disbursed ($rangeLabel)", style = MaterialTheme.typography.bodyMedium)
                        Text(FormatUtils.inr(girviDisbursed), style = MaterialTheme.typography.titleSmall.copy(fontFamily = NumericMonoFamily))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Cumulative Interest Collected", style = MaterialTheme.typography.bodyMedium)
                        Text(FormatUtils.inr(girviInterestCollected), style = MaterialTheme.typography.titleSmall.copy(fontFamily = NumericMonoFamily), color = HeritageEmerald)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}
