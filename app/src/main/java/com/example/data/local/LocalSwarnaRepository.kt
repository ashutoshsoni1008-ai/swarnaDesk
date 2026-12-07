package com.example.data.local

import android.content.Context
import com.example.data.SwarnaDataStoreRepository
import com.example.data.model.Customer
import com.example.data.model.GirviLoan
import com.example.data.model.GirviPaymentEntry
import com.example.data.model.GirviStatus
import com.example.data.model.InventoryItem
import com.example.data.model.Invoice
import com.example.data.model.InvoiceLineItem
import com.example.data.model.ShopSettings
import com.example.data.model.StockStatus
import com.google.firebase.Timestamp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.Date
import java.util.UUID
import kotlin.math.max

class LocalSwarnaRepository(
    private val dao: LocalRecordDao
) : SwarnaDataStoreRepository {

    constructor(context: Context) : this(LocalSwarnaDatabase.getInstance(context).localRecordDao())

    companion object {
        const val OFFLINE_USER_ID = "local_offline_desk"
        private const val COL_SETTINGS = "settings"
        private const val COL_CUSTOMERS = "customers"
        private const val COL_INVENTORY = "inventory"
        private const val COL_INVOICES = "invoices"
        private const val COL_GIRVI = "girvi_loans"
        private const val SETTINGS_KEY = "settings:shop"
    }

    override fun observeShopSettings(userId: String): Flow<ShopSettings> =
        dao.observeSingle(SETTINGS_KEY).map { entity ->
            if (entity == null) {
                ShopSettings(userId = OFFLINE_USER_ID, autoCloudBackup = false)
            } else {
                decodeSettings(entity.payloadJson, entity.updatedAtMs)
            }
        }

    override fun observeCustomers(userId: String): Flow<List<Customer>> =
        dao.observeCollection(COL_CUSTOMERS).map { list ->
            list.mapNotNull { runCatching { decodeCustomer(it.docId, it.payloadJson) }.getOrNull() }
                .sortedBy { it.name.lowercase() }
        }

    override fun observeInventory(userId: String): Flow<List<InventoryItem>> =
        dao.observeCollection(COL_INVENTORY).map { list ->
            list.mapNotNull { runCatching { decodeInventory(it.docId, it.payloadJson, it.updatedAtMs) }.getOrNull() }
        }

    override fun observeInvoices(userId: String): Flow<List<Invoice>> =
        dao.observeCollection(COL_INVOICES).map { list ->
            list.mapNotNull { runCatching { decodeInvoice(it.docId, it.payloadJson) }.getOrNull() }
                .sortedByDescending { it.invoiceDateEpochMs }
        }

    override fun observeGirviLoans(userId: String): Flow<List<GirviLoan>> =
        dao.observeCollection(COL_GIRVI).map { list ->
            list.mapNotNull { runCatching { decodeGirvi(it.docId, it.payloadJson) }.getOrNull() }
                .sortedByDescending { it.startDateEpochMs }
        }

    override suspend fun saveShopSettings(userId: String, settings: ShopSettings): Result<Unit> =
        runSafe {
            val safe = settings.copy(
                userId = OFFLINE_USER_ID,
                shopName = settings.shopName.trim().ifBlank { "Shree Swarna Jewellers" }.take(80),
                invoicePrefix = settings.invoicePrefix.trim().ifBlank { "SW" }.take(12)
            )
            dao.upsert(
                LocalRecordEntity(
                    recordKey = SETTINGS_KEY,
                    collection = COL_SETTINGS,
                    docId = "shop",
                    payloadJson = encodeSettings(safe).toString(),
                    updatedAtMs = System.currentTimeMillis()
                )
            )
        }

    override suspend fun saveCustomer(userId: String, customer: Customer): Result<String> =
        runSafe {
            val safeName = customer.name.trim().take(80)
            require(safeName.isNotEmpty()) { "Customer name is required" }
            val docId = customer.id.ifBlank { "loc_cust_${UUID.randomUUID().toString().take(8)}" }
            val clean = customer.copy(
                id = docId,
                userId = OFFLINE_USER_ID,
                name = safeName,
                phone = customer.phone.trim().take(25),
                address = customer.address.trim().take(200),
                gstinOrPan = customer.gstinOrPan.trim().uppercase().take(25),
                notes = customer.notes.trim().take(300)
            )
            dao.upsert(
                LocalRecordEntity(
                    recordKey = "$COL_CUSTOMERS:$docId",
                    collection = COL_CUSTOMERS,
                    docId = docId,
                    payloadJson = encodeCustomer(clean).toString(),
                    updatedAtMs = System.currentTimeMillis()
                )
            )
            docId
        }

    override suspend fun deleteCustomer(userId: String, customerId: String): Result<Unit> =
        runSafe {
            dao.deleteByKey("$COL_CUSTOMERS:$customerId")
        }

    override suspend fun saveInventoryItem(userId: String, item: InventoryItem): Result<String> =
        runSafe {
            val safeName = item.name.trim().take(100)
            require(safeName.isNotEmpty()) { "Item name is required" }
            val docId = item.id.ifBlank { "loc_inv_${UUID.randomUUID().toString().take(8)}" }
            val gross = item.grossWeightGrams.coerceIn(0.0, 100_000.0)
            val stone = item.stoneWeightGrams.coerceIn(0.0, gross)
            val net = (item.netWeightGrams.takeIf { it > 0.0 } ?: (gross - stone)).coerceIn(0.0, 100_000.0)
            val qty = item.quantity.coerceIn(0L, 100_000L)
            val status = if (qty == 0L) StockStatus.SOLD.name else item.status
            val clean = item.copy(
                id = docId,
                userId = OFFLINE_USER_ID,
                sku = item.sku.trim().ifBlank { "TAG-${System.currentTimeMillis() % 100000}" }.take(40),
                huid = item.huid.trim().uppercase().take(20),
                name = safeName,
                grossWeightGrams = gross,
                stoneWeightGrams = stone,
                netWeightGrams = net,
                quantity = qty,
                status = status
            )
            dao.upsert(
                LocalRecordEntity(
                    recordKey = "$COL_INVENTORY:$docId",
                    collection = COL_INVENTORY,
                    docId = docId,
                    payloadJson = encodeInventory(clean).toString(),
                    updatedAtMs = System.currentTimeMillis()
                )
            )
            docId
        }

    override suspend fun deleteInventoryItem(userId: String, itemId: String): Result<Unit> =
        runSafe {
            dao.deleteByKey("$COL_INVENTORY:$itemId")
        }

    override suspend fun createInvoice(
        userId: String,
        invoice: Invoice,
        currentSettings: ShopSettings,
        stockItemsToDeduct: Map<String, Long>
    ): Result<String> = runSafe {
        require(invoice.customerName.trim().isNotEmpty()) { "Customer name is required" }
        require(invoice.lineItems.isNotEmpty()) { "Invoice must have at least one item" }
        val docId = "loc_bill_${UUID.randomUUID().toString().take(8)}"
        val clean = invoice.copy(id = docId, userId = OFFLINE_USER_ID)
        dao.upsert(
            LocalRecordEntity(
                recordKey = "$COL_INVOICES:$docId",
                collection = COL_INVOICES,
                docId = docId,
                payloadJson = encodeInvoice(clean).toString(),
                updatedAtMs = System.currentTimeMillis()
            )
        )
        saveShopSettings(
            OFFLINE_USER_ID,
            currentSettings.copy(nextInvoiceNumber = currentSettings.nextInvoiceNumber + 1L)
        )
        stockItemsToDeduct.forEach { (itemId, newQty) ->
            val existing = dao.getSingleOnce("$COL_INVENTORY:$itemId") ?: return@forEach
            val decoded = runCatching { decodeInventory(itemId, existing.payloadJson, existing.updatedAtMs) }.getOrNull()
                ?: return@forEach
            val safeQty = max(0L, newQty)
            val updated = decoded.copy(
                quantity = safeQty,
                status = if (safeQty == 0L) StockStatus.SOLD.name else StockStatus.IN_STOCK.name
            )
            dao.upsert(
                LocalRecordEntity(
                    recordKey = "$COL_INVENTORY:$itemId",
                    collection = COL_INVENTORY,
                    docId = itemId,
                    payloadJson = encodeInventory(updated).toString(),
                    updatedAtMs = System.currentTimeMillis()
                )
            )
        }
        docId
    }

    override suspend fun recordInvoicePayment(
        userId: String,
        invoice: Invoice,
        additionalPayment: Double,
        paymentMode: String
    ): Result<Unit> = runSafe {
        require(invoice.id.isNotBlank()) { "Invalid invoice ID" }
        val newPaid = (invoice.amountPaid + max(0.0, additionalPayment)).coerceAtMost(invoice.grandTotal)
        val newBalance = max(0.0, invoice.grandTotal - newPaid)
        val newStatus = when {
            newBalance <= 1.0 -> "PAID"
            newPaid > 0.0 -> "PARTIAL"
            else -> "UNPAID"
        }
        val updated = invoice.copy(
            amountPaid = newPaid,
            balanceDue = newBalance,
            paymentMode = paymentMode,
            paymentStatus = newStatus
        )
        dao.upsert(
            LocalRecordEntity(
                recordKey = "$COL_INVOICES:${invoice.id}",
                collection = COL_INVOICES,
                docId = invoice.id,
                payloadJson = encodeInvoice(updated).toString(),
                updatedAtMs = System.currentTimeMillis()
            )
        )
    }

    override suspend fun deleteInvoice(userId: String, invoiceId: String): Result<Unit> =
        runSafe {
            dao.deleteByKey("$COL_INVOICES:$invoiceId")
        }

    override suspend fun createGirviLoan(userId: String, loan: GirviLoan): Result<String> =
        runSafe {
            require(loan.customerName.trim().isNotEmpty()) { "Customer name is required" }
            require(loan.itemDescription.trim().isNotEmpty()) { "Pledged item description is required" }
            require(loan.principalAmount > 0.0) { "Principal amount must be greater than zero" }
            val docId = "loc_grv_${UUID.randomUUID().toString().take(8)}"
            val clean = loan.copy(
                id = docId,
                userId = OFFLINE_USER_ID,
                status = GirviStatus.ACTIVE.name,
                repaymentHistory = emptyList()
            )
            dao.upsert(
                LocalRecordEntity(
                    recordKey = "$COL_GIRVI:$docId",
                    collection = COL_GIRVI,
                    docId = docId,
                    payloadJson = encodeGirvi(clean).toString(),
                    updatedAtMs = System.currentTimeMillis()
                )
            )
            docId
        }

    override suspend fun collectGirviPayment(
        userId: String,
        loan: GirviLoan,
        interestPayment: Double,
        principalPayment: Double,
        paymentMode: String,
        noteAppend: String
    ): Result<Unit> = runSafe {
        require(loan.id.isNotBlank()) { "Invalid loan ID" }
        require(loan.status != GirviStatus.REDEEMED.name) { "Loan is already redeemed" }
        val safeInterest = max(0.0, interestPayment)
        val maxRemaining = max(0.0, loan.principalAmount - loan.principalRepaid)
        val safePrincipal = max(0.0, principalPayment).coerceAtMost(maxRemaining)
        val entryType = when {
            safePrincipal > 0.0 && safeInterest > 0.0 -> "PARTIAL_REPAYMENT"
            safePrincipal > 0.0 -> "PARTIAL_PRINCIPAL"
            else -> "INTEREST_ONLY"
        }
        val entry = GirviPaymentEntry(
            paidAtEpochMs = System.currentTimeMillis(),
            type = entryType,
            interestPaid = safeInterest,
            principalPaid = safePrincipal,
            paymentMode = paymentMode,
            note = noteAppend.trim().take(160)
        )
        val updatedNotes = if (noteAppend.isNotBlank()) {
            (if (loan.notes.isBlank()) noteAppend else "${loan.notes}\n$noteAppend").take(300)
        } else {
            loan.notes.take(300)
        }
        val updated = loan.copy(
            totalInterestPaid = loan.totalInterestPaid + safeInterest,
            principalRepaid = (loan.principalRepaid + safePrincipal).coerceAtMost(loan.principalAmount),
            repaymentHistory = (loan.repaymentHistory + entry).takeLast(100),
            notes = updatedNotes
        )
        dao.upsert(
            LocalRecordEntity(
                recordKey = "$COL_GIRVI:${loan.id}",
                collection = COL_GIRVI,
                docId = loan.id,
                payloadJson = encodeGirvi(updated).toString(),
                updatedAtMs = System.currentTimeMillis()
            )
        )
    }

    override suspend fun redeemGirviLoan(
        userId: String,
        loan: GirviLoan,
        finalInterestPaid: Double,
        paymentMode: String,
        closingNote: String
    ): Result<Unit> = runSafe {
        require(loan.id.isNotBlank()) { "Invalid loan ID" }
        require(loan.status != GirviStatus.REDEEMED.name) { "Loan is already redeemed" }
        val now = System.currentTimeMillis()
        val safeFinalInt = max(0.0, finalInterestPaid)
        val remainingPrincipal = max(0.0, loan.principalAmount - loan.principalRepaid)
        val entry = GirviPaymentEntry(
            paidAtEpochMs = now,
            type = "FULL_REDEMPTION",
            interestPaid = safeFinalInt,
            principalPaid = remainingPrincipal,
            paymentMode = paymentMode,
            note = closingNote.trim().ifBlank { "Full redemption & pledged item released" }.take(160)
        )
        val updated = loan.copy(
            totalInterestPaid = loan.totalInterestPaid + safeFinalInt,
            principalRepaid = loan.principalAmount,
            repaymentHistory = (loan.repaymentHistory + entry).takeLast(100),
            status = GirviStatus.REDEEMED.name,
            redeemedDateEpochMs = now
        )
        dao.upsert(
            LocalRecordEntity(
                recordKey = "$COL_GIRVI:${loan.id}",
                collection = COL_GIRVI,
                docId = loan.id,
                payloadJson = encodeGirvi(updated).toString(),
                updatedAtMs = now
            )
        )
    }

    override suspend fun deleteGirviLoan(userId: String, loanId: String): Result<Unit> =
        runSafe {
            dao.deleteByKey("$COL_GIRVI:$loanId")
        }

    suspend fun countLocalBusinessRecords(): Int = dao.countBusinessRecords()

    suspend fun syncLocalRecordsToCloud(
        cloudRepo: SwarnaDataStoreRepository,
        cloudUserId: String
    ): Result<Int> = runSafe {
        var uploaded = 0
        dao.getSingleOnce(SETTINGS_KEY)?.let { entity ->
            val localSettings = decodeSettings(entity.payloadJson, entity.updatedAtMs)
            if (cloudRepo.saveShopSettings(cloudUserId, localSettings.copy(userId = cloudUserId, autoCloudBackup = true)).isSuccess) {
                uploaded++
            }
        }
        dao.getCollectionOnce(COL_CUSTOMERS).forEach { entity ->
            val item = decodeCustomer(entity.docId, entity.payloadJson).copy(id = "", userId = cloudUserId)
            if (cloudRepo.saveCustomer(cloudUserId, item).isSuccess) uploaded++
        }
        dao.getCollectionOnce(COL_INVENTORY).forEach { entity ->
            val item = decodeInventory(entity.docId, entity.payloadJson, entity.updatedAtMs).copy(id = "", userId = cloudUserId)
            if (cloudRepo.saveInventoryItem(cloudUserId, item).isSuccess) uploaded++
        }
        val settingsSnap = dao.getSingleOnce(SETTINGS_KEY)?.let { decodeSettings(it.payloadJson, it.updatedAtMs) }
            ?: ShopSettings(userId = cloudUserId)
        dao.getCollectionOnce(COL_INVOICES).forEach { entity ->
            val inv = decodeInvoice(entity.docId, entity.payloadJson).copy(id = "", userId = cloudUserId)
            if (cloudRepo.createInvoice(cloudUserId, inv, settingsSnap, emptyMap()).isSuccess) uploaded++
        }
        dao.getCollectionOnce(COL_GIRVI).forEach { entity ->
            val loan = decodeGirvi(entity.docId, entity.payloadJson).copy(id = "", userId = cloudUserId)
            if (cloudRepo.createGirviLoan(cloudUserId, loan).isSuccess) uploaded++
        }
        uploaded
    }

    private suspend inline fun <T> runSafe(block: () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    // -------------------- JSON CODECS --------------------

    private fun encodeSettings(s: ShopSettings): JSONObject = JSONObject().apply {
        put("shopName", s.shopName)
        put("tagline", s.tagline)
        put("ownerName", s.ownerName)
        put("phone", s.phone)
        put("gstin", s.gstin)
        put("address", s.address)
        put("invoicePrefix", s.invoicePrefix)
        put("nextInvoiceNumber", s.nextInvoiceNumber)
        put("defaultGstPercent", s.defaultGstPercent)
        put("defaultMakingPercent", s.defaultMakingPercent)
        put("gold24kPer10g", s.gold24kPer10g)
        put("silver999PerKg", s.silver999PerKg)
        put("purity22kFactor", s.purity22kFactor)
        put("purity20kFactor", s.purity20kFactor)
        put("purity18kFactor", s.purity18kFactor)
        put("purity14kFactor", s.purity14kFactor)
        put("silver925Factor", s.silver925Factor)
        put("indiaBullionPremiumPercent", s.indiaBullionPremiumPercent)
        put("autoSyncRates", s.autoSyncRates)
        put("lastRateSyncEpochMs", s.lastRateSyncEpochMs)
        put("rateSourceLabel", s.rateSourceLabel)
        put("posterTheme", s.posterTheme)
        put("posterHeadline", s.posterHeadline)
        put("posterFooterNote", s.posterFooterNote)
        put("show24k", s.show24k)
        put("show22k", s.show22k)
        put("show20k", s.show20k)
        put("show18k", s.show18k)
        put("show14k", s.show14k)
        put("showSilver", s.showSilver)
        put("showGstNote", s.showGstNote)
        put("showHallmarkBadge", s.showHallmarkBadge)
        put("showMakingNote", s.showMakingNote)
        put("notifyGirviDue", s.notifyGirviDue)
        put("notifyRateReminders", s.notifyRateReminders)
        put("autoCloudBackup", s.autoCloudBackup)
    }

    private fun decodeSettings(raw: String, updatedAtMs: Long): ShopSettings {
        val j = JSONObject(raw)
        val defaults = ShopSettings(userId = OFFLINE_USER_ID, autoCloudBackup = false)
        return defaults.copy(
            shopName = j.optString("shopName", defaults.shopName),
            tagline = j.optString("tagline", defaults.tagline),
            ownerName = j.optString("ownerName", defaults.ownerName),
            phone = j.optString("phone", defaults.phone),
            gstin = j.optString("gstin", defaults.gstin),
            address = j.optString("address", defaults.address),
            invoicePrefix = j.optString("invoicePrefix", defaults.invoicePrefix),
            nextInvoiceNumber = j.optLong("nextInvoiceNumber", defaults.nextInvoiceNumber),
            defaultGstPercent = j.optDouble("defaultGstPercent", defaults.defaultGstPercent),
            defaultMakingPercent = j.optDouble("defaultMakingPercent", defaults.defaultMakingPercent),
            gold24kPer10g = j.optDouble("gold24kPer10g", defaults.gold24kPer10g),
            silver999PerKg = j.optDouble("silver999PerKg", defaults.silver999PerKg),
            purity22kFactor = j.optDouble("purity22kFactor", defaults.purity22kFactor),
            purity20kFactor = j.optDouble("purity20kFactor", defaults.purity20kFactor),
            purity18kFactor = j.optDouble("purity18kFactor", defaults.purity18kFactor),
            purity14kFactor = j.optDouble("purity14kFactor", defaults.purity14kFactor),
            silver925Factor = j.optDouble("silver925Factor", defaults.silver925Factor),
            indiaBullionPremiumPercent = j.optDouble("indiaBullionPremiumPercent", defaults.indiaBullionPremiumPercent),
            autoSyncRates = j.optBoolean("autoSyncRates", defaults.autoSyncRates),
            lastRateSyncEpochMs = j.optLong("lastRateSyncEpochMs", defaults.lastRateSyncEpochMs),
            rateSourceLabel = j.optString("rateSourceLabel", defaults.rateSourceLabel),
            posterTheme = j.optString("posterTheme", defaults.posterTheme),
            posterHeadline = j.optString("posterHeadline", defaults.posterHeadline),
            posterFooterNote = j.optString("posterFooterNote", defaults.posterFooterNote),
            show24k = j.optBoolean("show24k", defaults.show24k),
            show22k = j.optBoolean("show22k", defaults.show22k),
            show20k = j.optBoolean("show20k", defaults.show20k),
            show18k = j.optBoolean("show18k", defaults.show18k),
            show14k = j.optBoolean("show14k", defaults.show14k),
            showSilver = j.optBoolean("showSilver", defaults.showSilver),
            showGstNote = j.optBoolean("showGstNote", defaults.showGstNote),
            showHallmarkBadge = j.optBoolean("showHallmarkBadge", defaults.showHallmarkBadge),
            showMakingNote = j.optBoolean("showMakingNote", defaults.showMakingNote),
            notifyGirviDue = j.optBoolean("notifyGirviDue", defaults.notifyGirviDue),
            notifyRateReminders = j.optBoolean("notifyRateReminders", defaults.notifyRateReminders),
            autoCloudBackup = j.optBoolean("autoCloudBackup", false),
            updatedAt = Timestamp(Date(updatedAtMs))
        )
    }

    private fun encodeCustomer(c: Customer): JSONObject = JSONObject().apply {
        put("name", c.name)
        put("phone", c.phone)
        put("address", c.address)
        put("gstinOrPan", c.gstinOrPan)
        put("notes", c.notes)
        put("openingBalance", c.openingBalance)
    }

    private fun decodeCustomer(id: String, raw: String): Customer {
        val j = JSONObject(raw)
        return Customer(
            id = id,
            userId = OFFLINE_USER_ID,
            name = j.optString("name", ""),
            phone = j.optString("phone", ""),
            address = j.optString("address", ""),
            gstinOrPan = j.optString("gstinOrPan", ""),
            notes = j.optString("notes", ""),
            openingBalance = j.optDouble("openingBalance", 0.0)
        )
    }

    private fun encodeInventory(i: InventoryItem): JSONObject = JSONObject().apply {
        put("sku", i.sku)
        put("huid", i.huid)
        put("name", i.name)
        put("category", i.category)
        put("metalType", i.metalType)
        put("purityLabel", i.purityLabel)
        put("grossWeightGrams", i.grossWeightGrams)
        put("stoneWeightGrams", i.stoneWeightGrams)
        put("netWeightGrams", i.netWeightGrams)
        put("makingChargeType", i.makingChargeType)
        put("makingChargeValue", i.makingChargeValue)
        put("stoneCharge", i.stoneCharge)
        put("quantity", i.quantity)
        put("status", i.status)
        put("photoUri", i.photoUri)
    }

    private fun decodeInventory(id: String, raw: String, updatedAtMs: Long): InventoryItem {
        val j = JSONObject(raw)
        return InventoryItem(
            id = id,
            userId = OFFLINE_USER_ID,
            sku = j.optString("sku", ""),
            huid = j.optString("huid", ""),
            name = j.optString("name", ""),
            category = j.optString("category", "Ring"),
            metalType = j.optString("metalType", "GOLD"),
            purityLabel = j.optString("purityLabel", "22K"),
            grossWeightGrams = j.optDouble("grossWeightGrams", 0.0),
            stoneWeightGrams = j.optDouble("stoneWeightGrams", 0.0),
            netWeightGrams = j.optDouble("netWeightGrams", 0.0),
            makingChargeType = j.optString("makingChargeType", "PERCENT"),
            makingChargeValue = j.optDouble("makingChargeValue", 10.0),
            stoneCharge = j.optDouble("stoneCharge", 0.0),
            quantity = j.optLong("quantity", 1L),
            status = j.optString("status", StockStatus.IN_STOCK.name),
            photoUri = j.optString("photoUri", ""),
            updatedAt = Timestamp(Date(updatedAtMs))
        )
    }

    private fun encodeInvoice(inv: Invoice): JSONObject = JSONObject().apply {
        put("invoiceNumber", inv.invoiceNumber)
        put("customerId", inv.customerId)
        put("customerName", inv.customerName)
        put("customerPhone", inv.customerPhone)
        put("customerGstin", inv.customerGstin)
        put("invoiceDateEpochMs", inv.invoiceDateEpochMs)
        put("subtotal", inv.subtotal)
        put("gstPercent", inv.gstPercent)
        put("gstAmount", inv.gstAmount)
        put("discountAmount", inv.discountAmount)
        put("oldGoldDeduction", inv.oldGoldDeduction)
        put("grandTotal", inv.grandTotal)
        put("amountPaid", inv.amountPaid)
        put("balanceDue", inv.balanceDue)
        put("paymentMode", inv.paymentMode)
        put("paymentStatus", inv.paymentStatus)
        put("notes", inv.notes)
        val arr = JSONArray()
        inv.lineItems.forEach { li ->
            arr.put(
                JSONObject().apply {
                    put("itemName", li.itemName)
                    put("huid", li.huid)
                    put("metalType", li.metalType)
                    put("purityLabel", li.purityLabel)
                    put("grossWeightGrams", li.grossWeightGrams)
                    put("netWeightGrams", li.netWeightGrams)
                    put("ratePerGram", li.ratePerGram)
                    put("makingChargeAmount", li.makingChargeAmount)
                    put("stoneCharge", li.stoneCharge)
                    put("lineTotal", li.lineTotal)
                    put("inventoryItemId", li.inventoryItemId)
                }
            )
        }
        put("lineItems", arr)
    }

    private fun decodeInvoice(id: String, raw: String): Invoice {
        val j = JSONObject(raw)
        val arr = j.optJSONArray("lineItems") ?: JSONArray()
        val lines = buildList {
            for (idx in 0 until arr.length()) {
                val o = arr.optJSONObject(idx) ?: continue
                add(
                    InvoiceLineItem(
                        itemName = o.optString("itemName", ""),
                        huid = o.optString("huid", ""),
                        metalType = o.optString("metalType", "GOLD"),
                        purityLabel = o.optString("purityLabel", "22K"),
                        grossWeightGrams = o.optDouble("grossWeightGrams", 0.0),
                        netWeightGrams = o.optDouble("netWeightGrams", 0.0),
                        ratePerGram = o.optDouble("ratePerGram", 0.0),
                        makingChargeAmount = o.optDouble("makingChargeAmount", 0.0),
                        stoneCharge = o.optDouble("stoneCharge", 0.0),
                        lineTotal = o.optDouble("lineTotal", 0.0),
                        inventoryItemId = o.optString("inventoryItemId", "")
                    )
                )
            }
        }
        return Invoice(
            id = id,
            userId = OFFLINE_USER_ID,
            invoiceNumber = j.optString("invoiceNumber", ""),
            customerId = j.optString("customerId", ""),
            customerName = j.optString("customerName", ""),
            customerPhone = j.optString("customerPhone", ""),
            customerGstin = j.optString("customerGstin", ""),
            invoiceDateEpochMs = j.optLong("invoiceDateEpochMs", 0L),
            lineItems = lines,
            subtotal = j.optDouble("subtotal", 0.0),
            gstPercent = j.optDouble("gstPercent", 3.0),
            gstAmount = j.optDouble("gstAmount", 0.0),
            discountAmount = j.optDouble("discountAmount", 0.0),
            oldGoldDeduction = j.optDouble("oldGoldDeduction", 0.0),
            grandTotal = j.optDouble("grandTotal", 0.0),
            amountPaid = j.optDouble("amountPaid", 0.0),
            balanceDue = j.optDouble("balanceDue", 0.0),
            paymentMode = j.optString("paymentMode", "CASH"),
            paymentStatus = j.optString("paymentStatus", "PAID"),
            notes = j.optString("notes", "")
        )
    }

    private fun encodeGirvi(g: GirviLoan): JSONObject = JSONObject().apply {
        put("ticketNumber", g.ticketNumber)
        put("customerId", g.customerId)
        put("customerName", g.customerName)
        put("customerPhone", g.customerPhone)
        put("customerAddress", g.customerAddress)
        put("itemDescription", g.itemDescription)
        put("packetNumber", g.packetNumber)
        put("metalType", g.metalType)
        put("purityLabel", g.purityLabel)
        put("grossWeightGrams", g.grossWeightGrams)
        put("netWeightGrams", g.netWeightGrams)
        put("principalAmount", g.principalAmount)
        put("monthlyInterestRate", g.monthlyInterestRate)
        put("interestMode", g.interestMode)
        put("startDateEpochMs", g.startDateEpochMs)
        put("dueDateEpochMs", g.dueDateEpochMs)
        put("totalInterestPaid", g.totalInterestPaid)
        put("principalRepaid", g.principalRepaid)
        put("status", g.status)
        put("redeemedDateEpochMs", g.redeemedDateEpochMs)
        put("photoUri", g.photoUri)
        put("notes", g.notes)
        val hist = JSONArray()
        g.repaymentHistory.forEach { e ->
            hist.put(
                JSONObject().apply {
                    put("paidAtEpochMs", e.paidAtEpochMs)
                    put("type", e.type)
                    put("interestPaid", e.interestPaid)
                    put("principalPaid", e.principalPaid)
                    put("paymentMode", e.paymentMode)
                    put("note", e.note)
                }
            )
        }
        put("repaymentHistory", hist)
    }

    private fun decodeGirvi(id: String, raw: String): GirviLoan {
        val j = JSONObject(raw)
        val histArr = j.optJSONArray("repaymentHistory") ?: JSONArray()
        val history = buildList {
            for (idx in 0 until histArr.length()) {
                val o = histArr.optJSONObject(idx) ?: continue
                add(
                    GirviPaymentEntry(
                        paidAtEpochMs = o.optLong("paidAtEpochMs", 0L),
                        type = o.optString("type", "PARTIAL_REPAYMENT"),
                        interestPaid = o.optDouble("interestPaid", 0.0),
                        principalPaid = o.optDouble("principalPaid", 0.0),
                        paymentMode = o.optString("paymentMode", "CASH"),
                        note = o.optString("note", "")
                    )
                )
            }
        }
        return GirviLoan(
            id = id,
            userId = OFFLINE_USER_ID,
            ticketNumber = j.optString("ticketNumber", ""),
            customerId = j.optString("customerId", ""),
            customerName = j.optString("customerName", ""),
            customerPhone = j.optString("customerPhone", ""),
            customerAddress = j.optString("customerAddress", ""),
            itemDescription = j.optString("itemDescription", ""),
            packetNumber = j.optString("packetNumber", ""),
            metalType = j.optString("metalType", "GOLD"),
            purityLabel = j.optString("purityLabel", "22K"),
            grossWeightGrams = j.optDouble("grossWeightGrams", 0.0),
            netWeightGrams = j.optDouble("netWeightGrams", 0.0),
            principalAmount = j.optDouble("principalAmount", 0.0),
            monthlyInterestRate = j.optDouble("monthlyInterestRate", 2.0),
            interestMode = j.optString("interestMode", "SIMPLE"),
            startDateEpochMs = j.optLong("startDateEpochMs", 0L),
            dueDateEpochMs = j.optLong("dueDateEpochMs", 0L),
            totalInterestPaid = j.optDouble("totalInterestPaid", 0.0),
            principalRepaid = j.optDouble("principalRepaid", 0.0),
            repaymentHistory = history,
            status = j.optString("status", GirviStatus.ACTIVE.name),
            redeemedDateEpochMs = j.optLong("redeemedDateEpochMs", 0L),
            photoUri = j.optString("photoUri", ""),
            notes = j.optString("notes", "")
        )
    }
}
