package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.model.Customer
import com.example.data.model.GirviLoan
import com.example.data.model.GirviPaymentEntry
import com.example.data.model.InventoryItem
import com.example.data.model.Invoice
import com.example.data.model.InvoiceLineItem
import com.example.data.model.ShopSettings
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SwarnaFullBackup(
    val schemaVersion: Int = 1,
    val exportedAtEpochMs: Long = System.currentTimeMillis(),
    val settings: ShopSettings,
    val customers: List<Customer>,
    val inventory: List<InventoryItem>,
    val invoices: List<Invoice>,
    val girviLoans: List<GirviLoan>
)

object BackupExportManager {

    fun suggestedBackupFileName(shopName: String): String {
        val cleanShop = shopName.replace(Regex("[^A-Za-z0-9]+"), "_").trim('_').ifBlank { "SwarnaDesk" }.take(24)
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        return "${cleanShop}_Backup_${stamp}.json"
    }

    fun buildBackupJson(backup: SwarnaFullBackup): String {
        val root = JSONObject().apply {
            put("app", "SwarnaDesk")
            put("schemaVersion", backup.schemaVersion)
            put("exportedAtEpochMs", backup.exportedAtEpochMs)
            put("settings", encodeSettings(backup.settings))
            put("customers", JSONArray().apply { backup.customers.forEach { put(encodeCustomer(it)) } })
            put("inventory", JSONArray().apply { backup.inventory.forEach { put(encodeInventory(it)) } })
            put("invoices", JSONArray().apply { backup.invoices.forEach { put(encodeInvoice(it)) } })
            put("girviLoans", JSONArray().apply { backup.girviLoans.forEach { put(encodeGirvi(it)) } })
        }
        return root.toString(2)
    }

    fun writeBackupToUri(context: Context, uri: Uri, backup: SwarnaFullBackup): Result<Int> = runCatching {
        val json = buildBackupJson(backup)
        val stream = context.contentResolver.openOutputStream(uri, "wt")
            ?: throw IllegalStateException("Could not open selected USB/storage destination.")
        stream.use { out ->
            out.write(json.toByteArray(Charsets.UTF_8))
            out.flush()
        }
        backup.customers.size + backup.inventory.size + backup.invoices.size + backup.girviLoans.size
    }

    fun readBackupFromUri(context: Context, uri: Uri): Result<SwarnaFullBackup> = runCatching {
        val stream = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Could not read selected backup file.")
        val raw = stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        parseBackupJson(raw)
    }

    fun shareBackupFile(context: Context, backup: SwarnaFullBackup): Result<Unit> = runCatching {
        val dir = File(context.cacheDir, "shared_exports").apply { mkdirs() }
        val file = File(dir, suggestedBackupFileName(backup.settings.shopName))
        file.writeText(buildBackupJson(backup), Charsets.UTF_8)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "${backup.settings.shopName} — Full Backup")
            putExtra(Intent.EXTRA_TEXT, "SwarnaDesk full backup file (.json). Copy to USB Pendrive or Laptop to restore anytime.")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share / Save Backup File"))
    }

    fun parseBackupJson(raw: String): SwarnaFullBackup {
        val root = JSONObject(raw)
        val settingsObj = root.optJSONObject("settings") ?: JSONObject()
        val settings = decodeSettings(settingsObj)

        val customers = buildList {
            val arr = root.optJSONArray("customers") ?: JSONArray()
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { add(decodeCustomer(it)) }
            }
        }
        val inventory = buildList {
            val arr = root.optJSONArray("inventory") ?: JSONArray()
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { add(decodeInventory(it)) }
            }
        }
        val invoices = buildList {
            val arr = root.optJSONArray("invoices") ?: JSONArray()
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { add(decodeInvoice(it)) }
            }
        }
        val girviLoans = buildList {
            val arr = root.optJSONArray("girviLoans") ?: JSONArray()
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { add(decodeGirvi(it)) }
            }
        }
        return SwarnaFullBackup(
            schemaVersion = root.optInt("schemaVersion", 1),
            exportedAtEpochMs = root.optLong("exportedAtEpochMs", System.currentTimeMillis()),
            settings = settings,
            customers = customers,
            inventory = inventory,
            invoices = invoices,
            girviLoans = girviLoans
        )
    }

    private fun encodeSettings(s: ShopSettings) = JSONObject().apply {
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

    private fun decodeSettings(j: JSONObject): ShopSettings {
        val d = ShopSettings()
        return d.copy(
            shopName = j.optString("shopName", d.shopName),
            tagline = j.optString("tagline", d.tagline),
            ownerName = j.optString("ownerName", d.ownerName),
            phone = j.optString("phone", d.phone),
            gstin = j.optString("gstin", d.gstin),
            address = j.optString("address", d.address),
            invoicePrefix = j.optString("invoicePrefix", d.invoicePrefix),
            nextInvoiceNumber = j.optLong("nextInvoiceNumber", d.nextInvoiceNumber),
            defaultGstPercent = j.optDouble("defaultGstPercent", d.defaultGstPercent),
            defaultMakingPercent = j.optDouble("defaultMakingPercent", d.defaultMakingPercent),
            gold24kPer10g = j.optDouble("gold24kPer10g", d.gold24kPer10g),
            silver999PerKg = j.optDouble("silver999PerKg", d.silver999PerKg),
            purity22kFactor = j.optDouble("purity22kFactor", d.purity22kFactor),
            purity20kFactor = j.optDouble("purity20kFactor", d.purity20kFactor),
            purity18kFactor = j.optDouble("purity18kFactor", d.purity18kFactor),
            purity14kFactor = j.optDouble("purity14kFactor", d.purity14kFactor),
            silver925Factor = j.optDouble("silver925Factor", d.silver925Factor),
            indiaBullionPremiumPercent = j.optDouble("indiaBullionPremiumPercent", d.indiaBullionPremiumPercent),
            autoSyncRates = j.optBoolean("autoSyncRates", d.autoSyncRates),
            lastRateSyncEpochMs = j.optLong("lastRateSyncEpochMs", d.lastRateSyncEpochMs),
            rateSourceLabel = j.optString("rateSourceLabel", d.rateSourceLabel),
            posterTheme = j.optString("posterTheme", d.posterTheme),
            posterHeadline = j.optString("posterHeadline", d.posterHeadline),
            posterFooterNote = j.optString("posterFooterNote", d.posterFooterNote),
            show24k = j.optBoolean("show24k", d.show24k),
            show22k = j.optBoolean("show22k", d.show22k),
            show20k = j.optBoolean("show20k", d.show20k),
            show18k = j.optBoolean("show18k", d.show18k),
            show14k = j.optBoolean("show14k", d.show14k),
            showSilver = j.optBoolean("showSilver", d.showSilver),
            showGstNote = j.optBoolean("showGstNote", d.showGstNote),
            showHallmarkBadge = j.optBoolean("showHallmarkBadge", d.showHallmarkBadge),
            showMakingNote = j.optBoolean("showMakingNote", d.showMakingNote),
            notifyGirviDue = j.optBoolean("notifyGirviDue", d.notifyGirviDue),
            notifyRateReminders = j.optBoolean("notifyRateReminders", d.notifyRateReminders),
            autoCloudBackup = j.optBoolean("autoCloudBackup", d.autoCloudBackup)
        )
    }

    private fun encodeCustomer(c: Customer) = JSONObject().apply {
        put("name", c.name)
        put("phone", c.phone)
        put("address", c.address)
        put("gstinOrPan", c.gstinOrPan)
        put("notes", c.notes)
        put("openingBalance", c.openingBalance)
    }

    private fun decodeCustomer(j: JSONObject) = Customer(
        name = j.optString("name", ""),
        phone = j.optString("phone", ""),
        address = j.optString("address", ""),
        gstinOrPan = j.optString("gstinOrPan", ""),
        notes = j.optString("notes", ""),
        openingBalance = j.optDouble("openingBalance", 0.0)
    )

    private fun encodeInventory(i: InventoryItem) = JSONObject().apply {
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

    private fun decodeInventory(j: JSONObject) = InventoryItem(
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
        status = j.optString("status", "IN_STOCK"),
        photoUri = j.optString("photoUri", "")
    )

    private fun encodeInvoice(inv: Invoice) = JSONObject().apply {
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
        put("lineItems", JSONArray().apply {
            inv.lineItems.forEach { li ->
                put(JSONObject().apply {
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
                })
            }
        })
    }

    private fun decodeInvoice(j: JSONObject): Invoice {
        val arr = j.optJSONArray("lineItems") ?: JSONArray()
        val lines = buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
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
            invoiceNumber = j.optString("invoiceNumber", ""),
            customerId = j.optString("customerId", ""),
            customerName = j.optString("customerName", ""),
            customerPhone = j.optString("customerPhone", ""),
            customerGstin = j.optString("customerGstin", ""),
            invoiceDateEpochMs = j.optLong("invoiceDateEpochMs", System.currentTimeMillis()),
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

    private fun encodeGirvi(g: GirviLoan) = JSONObject().apply {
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
        put("repaymentHistory", JSONArray().apply {
            g.repaymentHistory.forEach { e ->
                put(JSONObject().apply {
                    put("paidAtEpochMs", e.paidAtEpochMs)
                    put("type", e.type)
                    put("interestPaid", e.interestPaid)
                    put("principalPaid", e.principalPaid)
                    put("paymentMode", e.paymentMode)
                    put("note", e.note)
                })
            }
        })
    }

    private fun decodeGirvi(j: JSONObject): GirviLoan {
        val histArr = j.optJSONArray("repaymentHistory") ?: JSONArray()
        val history = buildList {
            for (i in 0 until histArr.length()) {
                val o = histArr.optJSONObject(i) ?: continue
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
            startDateEpochMs = j.optLong("startDateEpochMs", System.currentTimeMillis()),
            dueDateEpochMs = j.optLong("dueDateEpochMs", System.currentTimeMillis() + 90L * 86_400_000L),
            totalInterestPaid = j.optDouble("totalInterestPaid", 0.0),
            principalRepaid = j.optDouble("principalRepaid", 0.0),
            repaymentHistory = history,
            status = j.optString("status", "ACTIVE"),
            redeemedDateEpochMs = j.optLong("redeemedDateEpochMs", 0L),
            photoUri = j.optString("photoUri", ""),
            notes = j.optString("notes", "")
        )
    }
}
