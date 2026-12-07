package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToLong

enum class PosterTheme(val label: String, val subtitle: String) {
    ROYAL_MAROON("Royal Maroon", "Velvet burgundy & antique 24K gold"),
    EMERALD_GOLD("Emerald Heritage", "Deep jadau emerald & champagne gold"),
    IVORY_HERITAGE("Ivory Temple", "Warm silk parchment & temple gold"),
    OBSIDIAN_LUXE("Obsidian Luxe", "Midnight velvet & luminous bullion")
}

enum class MetalType(val label: String) {
    GOLD("Gold"),
    SILVER("Silver")
}

enum class MakingChargeType(val label: String) {
    PERCENT("% of Metal"),
    PER_GRAM("₹ / gram"),
    FIXED("Fixed ₹")
}

enum class StockStatus(val label: String) {
    IN_STOCK("In Stock"),
    SOLD("Sold"),
    RESERVED("Reserved")
}

enum class PaymentMode(val label: String) {
    CASH("Cash"),
    UPI("UPI"),
    CARD("Card"),
    BANK("Bank"),
    CREDIT("Udhaar")
}

enum class PaymentStatus(val label: String) {
    PAID("Paid"),
    PARTIAL("Partial"),
    UNPAID("Unpaid")
}

enum class GirviStatus(val label: String) {
    ACTIVE("Active"),
    REDEEMED("Redeemed"),
    DEFAULTED("Defaulted")
}

enum class InterestMode(val label: String) {
    SIMPLE("Simple Monthly"),
    COMPOUND("Compound Monthly")
}

inline fun <reified T : Enum<T>> safeEnumValueOf(raw: String?, default: T): T =
    enumValues<T>().firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: default

@Keep
@IgnoreExtraProperties
data class ShopSettings(
    @DocumentId val id: String = "shop",
    val userId: String = "",
    val shopName: String = "Shree Swarna Jewellers",
    val tagline: String = "BIS 916 Hallmarked Purity • Trusted Since Generations",
    val ownerName: String = "",
    val phone: String = "+91 98765 43210",
    val gstin: String = "",
    val address: String = "Sarafa Bazaar, Main Market",
    val invoicePrefix: String = "SW",
    val nextInvoiceNumber: Long = 1001L,
    val defaultGstPercent: Double = 3.0,
    val defaultMakingPercent: Double = 10.0,
    val gold24kPer10g: Double = 78500.0,
    val silver999PerKg: Double = 94500.0,
    val purity22kFactor: Double = 0.9167,
    val purity20kFactor: Double = 0.8333,
    val purity18kFactor: Double = 0.75,
    val purity14kFactor: Double = 0.585,
    val silver925Factor: Double = 0.925,
    val indiaBullionPremiumPercent: Double = 9.5,
    val autoSyncRates: Boolean = true,
    val lastRateSyncEpochMs: Long = 0L,
    val rateSourceLabel: String = "Manual Shop Rate",
    val posterTheme: String = PosterTheme.ROYAL_MAROON.name,
    val posterHeadline: String = "TODAY'S LIVE GOLD & SILVER RATES",
    val posterFooterNote: String = "Rates subject to market fluctuation. Making charges & 3% GST extra as applicable.",
    val show24k: Boolean = true,
    val show22k: Boolean = true,
    val show20k: Boolean = true,
    val show18k: Boolean = true,
    val show14k: Boolean = false,
    val showSilver: Boolean = true,
    val showGstNote: Boolean = true,
    val showHallmarkBadge: Boolean = true,
    val showMakingNote: Boolean = true,
    val notifyGirviDue: Boolean = true,
    val notifyRateReminders: Boolean = true,
    val autoCloudBackup: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun gold22kPer10g(): Double = (gold24kPer10g * purity22kFactor).roundToLong().toDouble()
    fun gold20kPer10g(): Double = (gold24kPer10g * purity20kFactor).roundToLong().toDouble()
    fun gold18kPer10g(): Double = (gold24kPer10g * purity18kFactor).roundToLong().toDouble()
    fun gold14kPer10g(): Double = (gold24kPer10g * purity14kFactor).roundToLong().toDouble()
    fun silver999Per10g(): Double = (silver999PerKg / 100.0).roundToLong().toDouble()
    fun silver925PerKg(): Double = (silver999PerKg * silver925Factor).roundToLong().toDouble()
    fun silver925Per10g(): Double = (silver925PerKg() / 100.0).roundToLong().toDouble()

    fun ratePerGramFor(metalType: String, purityLabel: String): Double {
        return if (metalType == MetalType.SILVER.name) {
            when (purityLabel) {
                "925" -> silver925PerKg() / 1000.0
                else -> silver999PerKg / 1000.0
            }
        } else {
            when (purityLabel) {
                "24K" -> gold24kPer10g / 10.0
                "22K" -> gold22kPer10g() / 10.0
                "20K" -> gold20kPer10g() / 10.0
                "18K" -> gold18kPer10g() / 10.0
                "14K" -> gold14kPer10g() / 10.0
                else -> gold22kPer10g() / 10.0
            }
        }
    }

    fun resolvedPosterTheme(): PosterTheme = safeEnumValueOf(posterTheme, PosterTheme.ROYAL_MAROON)
}

@Keep
@IgnoreExtraProperties
data class Customer(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val phone: String = "",
    val address: String = "",
    val gstinOrPan: String = "",
    val notes: String = "",
    val openingBalance: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InventoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sku: String = "",
    val huid: String = "",
    val name: String = "",
    val category: String = "Ring",
    val metalType: String = MetalType.GOLD.name,
    val purityLabel: String = "22K",
    val grossWeightGrams: Double = 0.0,
    val stoneWeightGrams: Double = 0.0,
    val netWeightGrams: Double = 0.0,
    val makingChargeType: String = MakingChargeType.PERCENT.name,
    val makingChargeValue: Double = 10.0,
    val stoneCharge: Double = 0.0,
    val quantity: Long = 1L,
    val status: String = StockStatus.IN_STOCK.name,
    val photoUri: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun estimatedValue(settings: ShopSettings): Double {
        val metalValue = netWeightGrams * settings.ratePerGramFor(metalType, purityLabel)
        val making = when (safeEnumValueOf(makingChargeType, MakingChargeType.PERCENT)) {
            MakingChargeType.PERCENT -> metalValue * (makingChargeValue / 100.0)
            MakingChargeType.PER_GRAM -> netWeightGrams * makingChargeValue
            MakingChargeType.FIXED -> makingChargeValue
        }
        return metalValue + making + stoneCharge
    }
}

@Keep
@IgnoreExtraProperties
data class InvoiceLineItem(
    val itemName: String = "",
    val huid: String = "",
    val metalType: String = MetalType.GOLD.name,
    val purityLabel: String = "22K",
    val grossWeightGrams: Double = 0.0,
    val netWeightGrams: Double = 0.0,
    val ratePerGram: Double = 0.0,
    val makingChargeAmount: Double = 0.0,
    val stoneCharge: Double = 0.0,
    val lineTotal: Double = 0.0,
    val inventoryItemId: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "itemName" to itemName,
        "huid" to huid,
        "metalType" to metalType,
        "purityLabel" to purityLabel,
        "grossWeightGrams" to grossWeightGrams,
        "netWeightGrams" to netWeightGrams,
        "ratePerGram" to ratePerGram,
        "makingChargeAmount" to makingChargeAmount,
        "stoneCharge" to stoneCharge,
        "lineTotal" to lineTotal,
        "inventoryItemId" to inventoryItemId
    )
}

@Keep
@IgnoreExtraProperties
data class Invoice(
    @DocumentId val id: String = "",
    val userId: String = "",
    val invoiceNumber: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val customerGstin: String = "",
    val invoiceDateEpochMs: Long = System.currentTimeMillis(),
    val lineItems: List<InvoiceLineItem> = emptyList(),
    val subtotal: Double = 0.0,
    val gstPercent: Double = 3.0,
    val gstAmount: Double = 0.0,
    val discountAmount: Double = 0.0,
    val oldGoldDeduction: Double = 0.0,
    val grandTotal: Double = 0.0,
    val amountPaid: Double = 0.0,
    val balanceDue: Double = 0.0,
    val paymentMode: String = PaymentMode.CASH.name,
    val paymentStatus: String = PaymentStatus.PAID.name,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GirviPaymentEntry(
    val paidAtEpochMs: Long = System.currentTimeMillis(),
    val type: String = "PARTIAL_REPAYMENT", // INTEREST_ONLY, PARTIAL_REPAYMENT, FULL_REDEMPTION
    val interestPaid: Double = 0.0,
    val principalPaid: Double = 0.0,
    val paymentMode: String = PaymentMode.CASH.name,
    val note: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "paidAtEpochMs" to paidAtEpochMs,
        "type" to type,
        "interestPaid" to interestPaid,
        "principalPaid" to principalPaid,
        "paymentMode" to paymentMode,
        "note" to note.take(160)
    )
}

@Keep
@IgnoreExtraProperties
data class GirviLoan(
    @DocumentId val id: String = "",
    val userId: String = "",
    val ticketNumber: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val customerAddress: String = "",
    val itemDescription: String = "",
    val packetNumber: String = "",
    val metalType: String = MetalType.GOLD.name,
    val purityLabel: String = "22K",
    val grossWeightGrams: Double = 0.0,
    val netWeightGrams: Double = 0.0,
    val principalAmount: Double = 0.0,
    val monthlyInterestRate: Double = 2.0,
    val interestMode: String = InterestMode.SIMPLE.name,
    val startDateEpochMs: Long = System.currentTimeMillis(),
    val dueDateEpochMs: Long = System.currentTimeMillis() + 90L * 86_400_000L,
    val totalInterestPaid: Double = 0.0,
    val principalRepaid: Double = 0.0,
    val repaymentHistory: List<GirviPaymentEntry> = emptyList(),
    val status: String = GirviStatus.ACTIVE.name,
    val redeemedDateEpochMs: Long = 0L,
    val photoUri: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class GirviCalculation(
    val daysElapsed: Int,
    val monthsElapsed: Double,
    val outstandingPrincipal: Double,
    val totalAccruedInterest: Double,
    val pendingInterest: Double,
    val totalPayableNow: Double,
    val overdue: Boolean,
    val dueSoon: Boolean
)

object GirviCalculator {
    private const val DAY_MS = 86_400_000.0

    fun calculate(loan: GirviLoan, asOfEpochMs: Long = System.currentTimeMillis()): GirviCalculation {
        val endMs = if (loan.status == GirviStatus.REDEEMED.name && loan.redeemedDateEpochMs > 0L) {
            loan.redeemedDateEpochMs
        } else {
            asOfEpochMs
        }
        val elapsedMs = max(0.0, (endMs - loan.startDateEpochMs).toDouble())
        val days = max(1, (elapsedMs / DAY_MS).toInt())
        val months = days / 30.0
        val outstandingPrincipal = max(0.0, loan.principalAmount - loan.principalRepaid)
        val rateDecimal = loan.monthlyInterestRate / 100.0

        val accrued = if (safeEnumValueOf(loan.interestMode, InterestMode.SIMPLE) == InterestMode.COMPOUND) {
            outstandingPrincipal * ((1.0 + rateDecimal).pow(months) - 1.0)
        } else {
            outstandingPrincipal * rateDecimal * months
        }

        val pendingInterest = max(0.0, accrued - loan.totalInterestPaid)
        val totalPayable = outstandingPrincipal + pendingInterest
        val isActive = loan.status == GirviStatus.ACTIVE.name
        val overdue = isActive && asOfEpochMs > loan.dueDateEpochMs
        val dueSoon = isActive && !overdue && (loan.dueDateEpochMs - asOfEpochMs) <= (3L * 86_400_000L)

        return GirviCalculation(
            daysElapsed = days,
            monthsElapsed = months,
            outstandingPrincipal = outstandingPrincipal,
            totalAccruedInterest = accrued,
            pendingInterest = pendingInterest,
            totalPayableNow = totalPayable,
            overdue = overdue,
            dueSoon = dueSoon
        )
    }
}

object FormatUtils {
    private val indianLocale = Locale("en", "IN")

    fun inr(amount: Double): String {
        val formatter = NumberFormat.getCurrencyInstance(indianLocale)
        formatter.maximumFractionDigits = 0
        formatter.minimumFractionDigits = 0
        return formatter.format(amount.roundToLong())
    }

    fun inrExact(amount: Double): String {
        val formatter = NumberFormat.getCurrencyInstance(indianLocale)
        formatter.maximumFractionDigits = 2
        formatter.minimumFractionDigits = 0
        return formatter.format(amount)
    }

    fun weight(grams: Double): String = String.format(Locale.US, "%.3f g", grams)

    fun dateShort(epochMs: Long): String {
        if (epochMs <= 0L) return "--"
        return SimpleDateFormat("dd MMM yyyy", indianLocale).format(Date(epochMs))
    }

    fun dateTimeShort(epochMs: Long): String {
        if (epochMs <= 0L) return "Not synced yet"
        return SimpleDateFormat("dd MMM, hh:mm a", indianLocale).format(Date(epochMs))
    }

    fun todayKey(epochMs: Long = System.currentTimeMillis()): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(epochMs))
}
