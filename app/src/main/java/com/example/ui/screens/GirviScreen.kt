package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.model.Customer
import com.example.data.model.FormatUtils
import com.example.data.model.GirviCalculator
import com.example.data.model.GirviLoan
import com.example.data.model.GirviStatus
import com.example.data.model.InterestMode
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
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningContainer
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.HeritageEmerald
import com.example.ui.theme.NumericMonoFamily
import com.example.ui.theme.SoftEmeraldTint
import com.example.ui.theme.WarmGoldTint
import com.example.util.ExportAndShareManager
import kotlin.math.roundToLong

@Composable
fun GirviScreen(
    settings: ShopSettings,
    loans: List<GirviLoan>,
    customers: List<Customer>,
    onCreateLoan: (GirviLoan) -> Unit,
    onCollectPayment: (GirviLoan, Double, Double, String, String) -> Unit,
    onRedeemLoan: (GirviLoan, Double, String, String) -> Unit,
    onDeleteLoan: (String) -> Unit,
    onCheckAlerts: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("ACTIVE") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var detailLoanId by remember { mutableStateOf<String?>(null) }
    var paymentLoan by remember { mutableStateOf<GirviLoan?>(null) }
    var redeemLoan by remember { mutableStateOf<GirviLoan?>(null) }

    val activeLoans = remember(loans) { loans.filter { it.status == GirviStatus.ACTIVE.name } }
    val activeCalcs = remember(activeLoans) { activeLoans.associateWith { GirviCalculator.calculate(it) } }
    val totalPrincipal = remember(activeCalcs) { activeCalcs.values.sumOf { it.outstandingPrincipal } }
    val totalPendingInt = remember(activeCalcs) { activeCalcs.values.sumOf { it.pendingInterest } }
    val overdueCount = remember(activeCalcs) { activeCalcs.values.count { it.overdue } }

    val filtered = remember(loans, search, filter) {
        loans.filter { loan ->
            val calc = GirviCalculator.calculate(loan)
            val matchesFilter = when (filter) {
                "ACTIVE" -> loan.status == GirviStatus.ACTIVE.name
                "OVERDUE" -> calc.overdue || calc.dueSoon
                "REDEEMED" -> loan.status == GirviStatus.REDEEMED.name
                else -> true
            }
            val q = search.trim()
            val matchesQuery = q.isEmpty() ||
                loan.customerName.contains(q, ignoreCase = true) ||
                loan.ticketNumber.contains(q, ignoreCase = true) ||
                loan.packetNumber.contains(q, ignoreCase = true) ||
                loan.itemDescription.contains(q, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_girvi_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add New Girvi Pledge")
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
                    title = strings.girviTitle,
                    subtitle = "${activeLoans.size} active • $overdueCount overdue • ${strings.girviSubtitleHint}",
                    action = {
                        OutlinedButton(onClick = onCheckAlerts) {
                            Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.dueAlert)
                        }
                    }
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatKpiCard(
                        label = strings.principalLent,
                        value = FormatUtils.inr(totalPrincipal),
                        caption = "${activeLoans.size} active",
                        icon = Icons.Filled.AccountBalance,
                        accentColor = BurnishedGold,
                        containerColor = WarmGoldTint,
                        modifier = Modifier.weight(1f)
                    )
                    StatKpiCard(
                        label = strings.pendingInterest,
                        value = FormatUtils.inr(totalPendingInt),
                        caption = if (overdueCount > 0) "$overdueCount overdue!" else "Auto-accrued daily",
                        icon = if (overdueCount > 0) Icons.Filled.Warning else Icons.Filled.Payments,
                        accentColor = if (overdueCount > 0) AlertCrimson else HeritageEmerald,
                        containerColor = if (overdueCount > 0) AlertCrimsonContainer else SoftEmeraldTint,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text(strings.searchGirviPlaceholder) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = strings.searchGirviPlaceholder) },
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
                        "ACTIVE" to "${strings.filterActive} (${activeLoans.size})",
                        "OVERDUE" to strings.filterDueOverdue,
                        "REDEEMED" to strings.filterRedeemed,
                        "ALL" to strings.filterAll
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = filter == key,
                            onClick = { filter = key },
                            label = { Text(label) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyLedgerCard(
                        icon = Icons.Filled.AccountBalance,
                        title = strings.girviTitle,
                        description = "Record gold or silver mortgages with customer details, weight, LTV valuation, interest calculator, and full partial/redemption repayment logs.",
                        action = {
                            Button(onClick = { showCreateDialog = true }) {
                                Text(strings.createGirviEntry)
                            }
                        }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { loan ->
                    GirviLoanCard(
                        loan = loan,
                        onOpenDetail = { detailLoanId = loan.id },
                        onCollect = { paymentLoan = loan },
                        onRedeem = { redeemLoan = loan },
                        onShare = { ExportAndShareManager.shareGirviReceipt(context, settings, loan) },
                        onDelete = { onDeleteLoan(loan.id) }
                    )
                }
            }

            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    // Live-synced Detail Sheet (auto-updates when a payment is logged!)
    val activeDetailLoan = remember(detailLoanId, loans) {
        loans.firstOrNull { it.id == detailLoanId }
    }
    if (activeDetailLoan != null) {
        GirviLoanDetailDialog(
            loan = activeDetailLoan,
            settings = settings,
            onDismiss = { detailLoanId = null },
            onCollectPartial = { paymentLoan = activeDetailLoan },
            onRedeemFull = { redeemLoan = activeDetailLoan },
            onShareReceipt = { ExportAndShareManager.shareGirviReceipt(context, settings, activeDetailLoan) }
        )
    }

    if (showCreateDialog) {
        CreateGirviDialog(
            customers = customers,
            nextTicketNumber = "GRV-${101 + loans.size}",
            onDismiss = { showCreateDialog = false },
            onSave = { newLoan ->
                onCreateLoan(newLoan)
                showCreateDialog = false
            }
        )
    }

    paymentLoan?.let { target ->
        GirviPaymentDialog(
            loan = target,
            onDismiss = { paymentLoan = null },
            onConfirm = { interestPaid, principalPaid, mode, note ->
                onCollectPayment(target, interestPaid, principalPaid, mode, note)
                paymentLoan = null
            }
        )
    }

    redeemLoan?.let { target ->
        GirviRedeemDialog(
            loan = target,
            onDismiss = { redeemLoan = null },
            onConfirm = { finalInterest, mode, closingNote ->
                onRedeemLoan(target, finalInterest, mode, closingNote)
                redeemLoan = null
            }
        )
    }
}

@Composable
private fun GirviLoanCard(
    loan: GirviLoan,
    onOpenDetail: () -> Unit,
    onCollect: () -> Unit,
    onRedeem: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val calc = remember(loan) { GirviCalculator.calculate(loan) }
    val (statusLabel, pillBg, pillFg) = when {
        loan.status == GirviStatus.REDEEMED.name -> Triple("REDEEMED", SoftEmeraldTint, HeritageEmerald)
        calc.overdue -> Triple("OVERDUE", AlertCrimsonContainer, AlertCrimson)
        calc.dueSoon -> Triple("DUE SOON", AmberWarningContainer, AmberWarning)
        else -> Triple("ACTIVE", WarmGoldTint, BurnishedGold)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenDetail),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, if (calc.overdue) AlertCrimson.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (loan.photoUri.isNotBlank()) {
                    AsyncImage(
                        model = Uri.parse(loan.photoUri),
                        contentDescription = loan.itemDescription,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Spacer(Modifier.width(10.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "#${loan.ticketNumber} • ${loan.customerName}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "${loan.itemDescription} (${loan.metalType} ${loan.purityLabel} • ${FormatUtils.weight(loan.netWeightGrams)})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Packet: ${loan.packetNumber.ifBlank { "--" }} • Due: ${FormatUtils.dateShort(loan.dueDateEpochMs)} (${calc.daysElapsed}d)",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (calc.overdue) AlertCrimson else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(text = statusLabel, containerColor = pillBg, contentColor = pillFg)
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricCol("Principal", FormatUtils.inr(calc.outstandingPrincipal))
                MetricCol("Rate", "${loan.monthlyInterestRate}% / mo")
                MetricCol("Pending Int.", FormatUtils.inr(calc.pendingInterest))
                MetricCol("Net Payable", FormatUtils.inr(calc.totalPayableNow), highlight = true)
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val cardStrings = LocalAppStrings.current
                if (loan.status == GirviStatus.ACTIVE.name) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = onCollect) {
                            Icon(Icons.Filled.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(cardStrings.repay)
                        }
                        Button(
                            onClick = onRedeem,
                            colors = ButtonDefaults.buttonColors(containerColor = HeritageEmerald)
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(cardStrings.redeem)
                        }
                    }
                } else {
                    Text(
                        text = "Redeemed ${FormatUtils.dateShort(loan.redeemedDateEpochMs)} • ${loan.repaymentHistory.size} log(s)",
                        style = MaterialTheme.typography.labelMedium,
                        color = HeritageEmerald
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onOpenDetail) {
                        Icon(
                            Icons.Filled.History,
                            contentDescription = "View Repayment History & Calculator",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onShare) {
                        Icon(Icons.Filled.Share, contentDescription = "Share Girvi Receipt", tint = MaterialTheme.colorScheme.secondary)
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete Girvi Loan", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricCol(label: String, value: String, highlight: Boolean = false) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = NumericMonoFamily,
                fontWeight = FontWeight.Bold
            ),
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun CreateGirviDialog(
    customers: List<Customer>,
    nextTicketNumber: String,
    onDismiss: () -> Unit,
    onSave: (GirviLoan) -> Unit
) {
    var ticketNumber by remember { mutableStateOf(nextTicketNumber) }
    var packetNumber by remember { mutableStateOf("PKT-${(10..99).random()}") }
    var selectedCustomerId by remember { mutableStateOf("") }
    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var customerAddress by remember { mutableStateOf("") }
    var itemDescription by remember { mutableStateOf("") }
    var metal by remember { mutableStateOf(MetalType.GOLD) }
    var purity by remember { mutableStateOf("22K") }
    var grossWtStr by remember { mutableStateOf("") }
    var netWtStr by remember { mutableStateOf("") }
    var principalStr by remember { mutableStateOf("") }
    var monthlyRateStr by remember { mutableStateOf("2.0") }
    var interestMode by remember { mutableStateOf(InterestMode.SIMPLE) }
    var tenureDaysStr by remember { mutableStateOf("90") }
    var photoUri by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) photoUri = uri.toString() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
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
                    Text("New Girvi / Mortgage Loan", style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = onDismiss) { Text("Close") }
                }

                if (customers.isNotEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        customers.take(10).forEach { cust ->
                            FilterChip(
                                selected = selectedCustomerId == cust.id,
                                onClick = {
                                    selectedCustomerId = cust.id
                                    customerName = cust.name
                                    customerPhone = cust.phone
                                    customerAddress = cust.address
                                },
                                label = { Text(cust.name) }
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = ticketNumber,
                        onValueChange = { ticketNumber = it.uppercase() },
                        label = { Text("Ticket #") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = packetNumber,
                        onValueChange = { packetNumber = it.uppercase() },
                        label = { Text("Locker / Packet #") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = customerName,
                        onValueChange = { customerName = it },
                        label = { Text("Customer Name*") },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                    OutlinedTextField(
                        value = customerPhone,
                        onValueChange = { customerPhone = it },
                        label = { Text("Phone") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.weight(0.9f)
                    )
                }

                OutlinedTextField(
                    value = customerAddress,
                    onValueChange = { customerAddress = it },
                    label = { Text("Customer Address / ID Reference") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = itemDescription,
                    onValueChange = { itemDescription = it },
                    label = { Text("Pledged Item Description* (e.g. 2 Gold Bangles)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetalType.entries.forEach { m ->
                        FilterChip(
                            selected = metal == m,
                            onClick = {
                                metal = m
                                purity = if (m == MetalType.GOLD) "22K" else "999"
                            },
                            label = { Text(m.label) }
                        )
                    }
                    OutlinedTextField(
                        value = purity,
                        onValueChange = { purity = it.uppercase() },
                        label = { Text("Purity") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = grossWtStr,
                        onValueChange = {
                            grossWtStr = it
                            if (netWtStr.isBlank()) netWtStr = it
                        },
                        label = { Text("Gross Wt (g)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = netWtStr,
                        onValueChange = { netWtStr = it },
                        label = { Text("Net Wt (g)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = principalStr,
                        onValueChange = { principalStr = it },
                        label = { Text("Loan Principal (₹)*") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1.2f)
                    )
                    OutlinedTextField(
                        value = monthlyRateStr,
                        onValueChange = { monthlyRateStr = it },
                        label = { Text("Interest %/mo") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(0.8f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    InterestMode.entries.forEach { im ->
                        FilterChip(
                            selected = interestMode == im,
                            onClick = { interestMode = im },
                            label = { Text(im.label) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = tenureDaysStr,
                        onValueChange = { tenureDaysStr = it.filter(Char::isDigit) },
                        label = { Text("Due Tenure (Days)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.8f)
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notes / Witness") },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                }

                OutlinedButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (photoUri.isBlank()) "Attach Pledged Item Photo" else "Change Pledged Item Photo")
                }

                if (!errorText.isNullOrBlank()) {
                    Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                Button(
                    onClick = {
                        val principal = principalStr.toDoubleOrNull() ?: 0.0
                        if (customerName.isBlank() || itemDescription.isBlank() || principal <= 0.0) {
                            errorText = "Enter customer name, pledged item, and valid loan amount."
                            return@Button
                        }
                        val now = System.currentTimeMillis()
                        val tenure = (tenureDaysStr.toLongOrNull() ?: 90L).coerceIn(1L, 3650L)
                        val net = netWtStr.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                        val gross = grossWtStr.toDoubleOrNull()?.coerceAtLeast(net) ?: net
                        onSave(
                            GirviLoan(
                                ticketNumber = ticketNumber.trim().ifBlank { nextTicketNumber },
                                customerId = selectedCustomerId,
                                customerName = customerName.trim(),
                                customerPhone = customerPhone.trim(),
                                customerAddress = customerAddress.trim(),
                                itemDescription = itemDescription.trim(),
                                packetNumber = packetNumber.trim(),
                                metalType = metal.name,
                                purityLabel = purity.trim().ifBlank { "22K" },
                                grossWeightGrams = gross,
                                netWeightGrams = net,
                                principalAmount = principal,
                                monthlyInterestRate = monthlyRateStr.toDoubleOrNull()?.coerceIn(0.0, 25.0) ?: 2.0,
                                interestMode = interestMode.name,
                                startDateEpochMs = now,
                                dueDateEpochMs = now + tenure * 86_400_000L,
                                photoUri = photoUri,
                                notes = notes.trim()
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save Girvi Mortgage Entry")
                }
            }
        }
    }
}

@Composable
private fun GirviPaymentDialog(
    loan: GirviLoan,
    onDismiss: () -> Unit,
    onConfirm: (Double, Double, String, String) -> Unit
) {
    val calc = remember(loan) { GirviCalculator.calculate(loan) }
    var interestStr by remember { mutableStateOf(calc.pendingInterest.roundToLong().toString()) }
    var principalStr by remember { mutableStateOf("0") }
    var paymentMode by remember { mutableStateOf(PaymentMode.CASH) }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Partial Repayment — #${loan.ticketNumber}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Pending Interest: ${FormatUtils.inr(calc.pendingInterest)}\nOutstanding Principal: ${FormatUtils.inr(calc.outstandingPrincipal)}")
                OutlinedTextField(
                    value = interestStr,
                    onValueChange = { interestStr = it },
                    label = { Text("Interest Paid (₹)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = principalStr,
                    onValueChange = { principalStr = it },
                    label = { Text("Partial Principal Repaid (₹)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(PaymentMode.CASH, PaymentMode.UPI, PaymentMode.BANK, PaymentMode.CARD).forEach { mode ->
                        FilterChip(
                            selected = paymentMode == mode,
                            onClick = { paymentMode = mode },
                            label = { Text(mode.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Receipt / History Note") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val iAmt = interestStr.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    val pAmt = principalStr.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    if (iAmt > 0.0 || pAmt > 0.0) {
                        onConfirm(iAmt, pAmt, paymentMode.name, note.trim())
                    }
                }
            ) {
                Text("Log Repayment")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun GirviRedeemDialog(
    loan: GirviLoan,
    onDismiss: () -> Unit,
    onConfirm: (Double, String, String) -> Unit
) {
    val calc = remember(loan) { GirviCalculator.calculate(loan) }
    var finalInterestStr by remember(loan.id) { mutableStateOf(calc.pendingInterest.roundToLong().toString()) }
    var paymentMode by remember { mutableStateOf(PaymentMode.CASH) }
    var closingNote by remember { mutableStateOf("Full settlement & collateral released") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Full Redemption — #${loan.ticketNumber}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Customer: ${loan.customerName}")
                Text("Item: ${loan.itemDescription} (${FormatUtils.weight(loan.netWeightGrams)})")
                Text("Outstanding Principal: ${FormatUtils.inr(calc.outstandingPrincipal)}")
                Text("Accrued Pending Interest: ${FormatUtils.inr(calc.pendingInterest)}")
                OutlinedTextField(
                    value = finalInterestStr,
                    onValueChange = { finalInterestStr = it },
                    label = { Text("Final Interest Collected Now (₹)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(PaymentMode.CASH, PaymentMode.UPI, PaymentMode.BANK, PaymentMode.CARD).forEach { mode ->
                        FilterChip(
                            selected = paymentMode == mode,
                            onClick = { paymentMode = mode },
                            label = { Text(mode.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = closingNote,
                    onValueChange = { closingNote = it },
                    label = { Text("Closing Note") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "This logs a Full Redemption entry in the history and locks the ticket as Redeemed.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        finalInterestStr.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                        paymentMode.name,
                        closingNote.trim()
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = HeritageEmerald)
            ) {
                Text("Confirm Release")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
