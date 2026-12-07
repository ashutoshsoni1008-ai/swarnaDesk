package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.model.FormatUtils
import com.example.data.model.GirviCalculator
import com.example.data.model.GirviLoan
import com.example.data.model.GirviPaymentEntry
import com.example.data.model.GirviStatus
import com.example.data.model.ShopSettings
import com.example.ui.components.StatusPill
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AlertCrimsonContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningContainer
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.HeritageEmerald
import com.example.ui.theme.NumericMonoFamily
import com.example.ui.theme.SoftEmeraldTint
import com.example.ui.theme.WarmGoldTint
import kotlin.math.roundToInt

@Composable
fun GirviLoanDetailDialog(
    loan: GirviLoan,
    settings: ShopSettings,
    onDismiss: () -> Unit,
    onCollectPartial: () -> Unit,
    onRedeemFull: () -> Unit,
    onShareReceipt: () -> Unit
) {
    val context = LocalContext.current
    val isActive = loan.status == GirviStatus.ACTIVE.name
    var projectionExtraDays by remember(loan.id) { mutableFloatStateOf(0f) }

    val asOfEpochMs = remember(projectionExtraDays) {
        System.currentTimeMillis() + (projectionExtraDays.roundToInt().toLong() * 86_400_000L)
    }
    val calc = remember(loan, asOfEpochMs) {
        GirviCalculator.calculate(loan, asOfEpochMs)
    }

    val liveRatePerGram = settings.ratePerGramFor(loan.metalType, loan.purityLabel)
    val collateralMarketValue = loan.netWeightGrams * liveRatePerGram
    val ltvPercent = if (collateralMarketValue > 0.0) {
        (calc.outstandingPrincipal / collateralMarketValue) * 100.0
    } else 0.0

    val (ltvBg, ltvFg) = when {
        ltvPercent >= 90.0 -> AlertCrimsonContainer to AlertCrimson
        ltvPercent >= 75.0 -> AmberWarningContainer to AmberWarning
        else -> SoftEmeraldTint to HeritageEmerald
    }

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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Girvi Ticket #${loan.ticketNumber}",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Packet ${loan.packetNumber.ifBlank { "N/A" }} • ${loan.status}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row {
                        IconButton(onClick = onShareReceipt) {
                            Icon(Icons.Filled.Share, contentDescription = "Share Girvi Receipt", tint = MaterialTheme.colorScheme.secondary)
                        }
                        TextButton(onClick = onDismiss) { Text("Close") }
                    }
                }

                // 1. Customer Details Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("CUSTOMER DETAILS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text(loan.customerName, style = MaterialTheme.typography.titleMedium)
                            if (loan.customerPhone.isNotBlank()) {
                                Text("Mobile: ${loan.customerPhone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (loan.customerAddress.isNotBlank()) {
                                Text("Address: ${loan.customerAddress}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        if (loan.customerPhone.isNotBlank()) {
                            IconButton(
                                onClick = {
                                    context.startActivity(
                                        Intent(Intent.ACTION_DIAL, Uri.parse("tel:${loan.customerPhone}"))
                                    )
                                }
                            ) {
                                Icon(Icons.Filled.Call, contentDescription = "Call Customer", tint = HeritageEmerald)
                            }
                        }
                    }
                }

                // 2. Pledged Item & Live Collateral Valuation Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("PLEDGED COLLATERAL", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            if (collateralMarketValue > 0.0) {
                                StatusPill(
                                    text = "LTV ${ltvPercent.roundToInt()}%",
                                    containerColor = ltvBg,
                                    contentColor = ltvFg
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (loan.photoUri.isNotBlank()) {
                                AsyncImage(
                                    model = Uri.parse(loan.photoUri),
                                    contentDescription = loan.itemDescription,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Spacer(Modifier.width(12.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(loan.itemDescription, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${loan.metalType} • ${loan.purityLabel} • Gross ${FormatUtils.weight(loan.grossWeightGrams)} • Net ${FormatUtils.weight(loan.netWeightGrams)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (collateralMarketValue > 0.0) {
                                    Text(
                                        text = "Live Market Collateral Value: ${FormatUtils.inr(collateralMarketValue)}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = NumericMonoFamily),
                                        color = BurnishedGold
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Live Interest Rate Calculator & Future Settlement Simulator
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "INTEREST CALCULATION (${loan.monthlyInterestRate}% / MONTH • ${loan.interestMode})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        DetailRow("Original Loan Principal", FormatUtils.inr(loan.principalAmount))
                        DetailRow("Principal Repaid", "- ${FormatUtils.inr(loan.principalRepaid)}")
                        DetailRow("Outstanding Principal", FormatUtils.inr(calc.outstandingPrincipal), bold = true)
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        DetailRow("Start / Due Date", "${FormatUtils.dateShort(loan.startDateEpochMs)} → ${FormatUtils.dateShort(loan.dueDateEpochMs)}")
                        DetailRow("Tenure Counted", "${calc.daysElapsed} days (${String.format("%.2f", calc.monthsElapsed)} months)")
                        DetailRow("Total Accrued Interest", FormatUtils.inr(calc.totalAccruedInterest))
                        DetailRow("Interest Paid So Far", "- ${FormatUtils.inr(loan.totalInterestPaid)}")
                        DetailRow("Pending Interest", FormatUtils.inr(calc.pendingInterest), bold = true)
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        DetailRow(
                            label = if (projectionExtraDays.roundToInt() == 0) "NET PAYABLE TODAY" else "PROJECTED IN +${projectionExtraDays.roundToInt()} DAYS",
                            value = FormatUtils.inr(calc.totalPayableNow),
                            bold = true,
                            highlight = true
                        )

                        if (isActive) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Future Redemption Estimator: +${projectionExtraDays.roundToInt()} days (${FormatUtils.dateShort(asOfEpochMs)})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Slider(
                                value = projectionExtraDays,
                                onValueChange = { projectionExtraDays = it },
                                valueRange = 0f..180f,
                                steps = 17,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("girvi_projection_slider")
                            )
                        }
                    }
                }

                // 4. Structured Repayment History Log
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Repayment History Log (${loan.repaymentHistory.size})",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        if (loan.repaymentHistory.isEmpty()) {
                            Text(
                                text = "No partial or full repayments recorded yet. Every interest collection, principal deduction, or redemption will appear here with date and payment mode.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            loan.repaymentHistory.sortedByDescending { it.paidAtEpochMs }.forEach { entry ->
                                RepaymentLogRow(entry = entry)
                            }
                        }
                    }
                }

                // Action Bar
                if (isActive) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onCollectPartial,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("girvi_detail_log_payment_button")
                        ) {
                            Icon(Icons.Filled.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Log Repayment")
                        }
                        Button(
                            onClick = onRedeemFull,
                            colors = ButtonDefaults.buttonColors(containerColor = HeritageEmerald),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("girvi_detail_redeem_button")
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Full Redeem")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
    bold: Boolean = false,
    highlight: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = (if (highlight) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium).copy(
                fontFamily = NumericMonoFamily,
                fontWeight = if (bold || highlight) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun RepaymentLogRow(entry: GirviPaymentEntry) {
    val (badgeLabel, bg, fg) = when (entry.type) {
        "FULL_REDEMPTION" -> Triple("FULL REDEMPTION", SoftEmeraldTint, HeritageEmerald)
        "PARTIAL_PRINCIPAL" -> Triple("PRINCIPAL", WarmGoldTint, BurnishedGold)
        "PARTIAL_REPAYMENT" -> Triple("PARTIAL PAY", WarmGoldTint, BurnishedGold)
        else -> Triple("INTEREST", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary)
    }
    val totalAmt = entry.interestPaid + entry.principalPaid

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(fg)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusPill(text = badgeLabel, containerColor = bg, contentColor = fg)
                    Text(
                        text = "${FormatUtils.dateShort(entry.paidAtEpochMs)} • ${entry.paymentMode}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = buildString {
                        if (entry.interestPaid > 0) append("Int: ${FormatUtils.inr(entry.interestPaid)}")
                        if (entry.interestPaid > 0 && entry.principalPaid > 0) append("  •  ")
                        if (entry.principalPaid > 0) append("Prin: ${FormatUtils.inr(entry.principalPaid)}")
                    },
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = NumericMonoFamily),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (entry.note.isNotBlank()) {
                    Text(
                        text = entry.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = FormatUtils.inr(totalAmt),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = NumericMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = fg
            )
        }
    }
}
