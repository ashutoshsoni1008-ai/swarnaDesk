package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.SwarnaDataStoreRepository
import com.example.data.model.Customer
import com.example.data.model.GirviLoan
import com.example.data.model.GirviStatus
import com.example.data.model.InventoryItem
import com.example.data.model.Invoice
import com.example.data.model.ShopSettings
import com.example.data.model.StockStatus
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.max

class SwarnaRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) : SwarnaDataStoreRepository {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        if (expectedUserId != null) {
            check(uid == expectedUserId) { "Signed-in user changed; refusing cross-user operation." }
        }
        return uid
    }

    private fun settingsDoc(uid: String) =
        db.collection("users").document(uid).collection("settings").document("shop")

    private fun customersCol(uid: String) =
        db.collection("users").document(uid).collection("customers")

    private fun inventoryCol(uid: String) =
        db.collection("users").document(uid).collection("inventory")

    private fun invoicesCol(uid: String) =
        db.collection("users").document(uid).collection("invoices")

    private fun girviCol(uid: String) =
        db.collection("users").document(uid).collection("girvi_loans")

    // -------------------- OBSERVE STREAMS --------------------

    override fun observeShopSettings(userId: String): Flow<ShopSettings> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/settings/shop"
        emitAll(
            settingsDoc(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            ShopSettings::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: ShopSettings(userId = uid)
                    } else {
                        ShopSettings(userId = uid)
                    }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    override fun observeCustomers(userId: String): Flow<List<Customer>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/customers"
        emitAll(
            customersCol(uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        Customer::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.name.lowercase() }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    override fun observeInventory(userId: String): Flow<List<InventoryItem>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/inventory"
        emitAll(
            inventoryCol(uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        InventoryItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    override fun observeInvoices(userId: String): Flow<List<Invoice>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/invoices"
        emitAll(
            invoicesCol(uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        Invoice::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.invoiceDateEpochMs }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    override fun observeGirviLoans(userId: String): Flow<List<GirviLoan>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/girvi_loans"
        emitAll(
            girviCol(uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        GirviLoan::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.startDateEpochMs }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    private fun logStreamErrorIfActive(
        error: Throwable,
        op: OperationType,
        path: String,
        uid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    // -------------------- SHOP SETTINGS --------------------

    override suspend fun saveShopSettings(userId: String, settings: ShopSettings): Result<Unit> {
        val path = "users/$userId/settings/shop"
        return try {
            val uid = requireUserId(userId)
            val safeName = settings.shopName.trim().ifBlank { "Shree Swarna Jewellers" }.take(80)
            val safePrefix = settings.invoicePrefix.trim().ifBlank { "SW" }.take(12)
            val docRef = settingsDoc(uid)
            val existing = docRef.get().await()

            val mutablePayload = mutableMapOf<String, Any>(
                "shopName" to safeName,
                "tagline" to settings.tagline.trim().take(120),
                "ownerName" to settings.ownerName.trim().take(80),
                "phone" to settings.phone.trim().take(30),
                "gstin" to settings.gstin.trim().uppercase().take(20),
                "address" to settings.address.trim().take(200),
                "invoicePrefix" to safePrefix,
                "nextInvoiceNumber" to settings.nextInvoiceNumber.coerceIn(1L, 9_999_999L),
                "defaultGstPercent" to settings.defaultGstPercent.coerceIn(0.0, 28.0),
                "defaultMakingPercent" to settings.defaultMakingPercent.coerceIn(0.0, 100.0),
                "gold24kPer10g" to settings.gold24kPer10g.coerceIn(0.0, 5_000_000.0),
                "silver999PerKg" to settings.silver999PerKg.coerceIn(0.0, 5_000_000.0),
                "purity22kFactor" to settings.purity22kFactor.coerceIn(0.5, 1.0),
                "purity20kFactor" to settings.purity20kFactor.coerceIn(0.5, 1.0),
                "purity18kFactor" to settings.purity18kFactor.coerceIn(0.5, 1.0),
                "purity14kFactor" to settings.purity14kFactor.coerceIn(0.3, 1.0),
                "silver925Factor" to settings.silver925Factor.coerceIn(0.5, 1.0),
                "indiaBullionPremiumPercent" to settings.indiaBullionPremiumPercent.coerceIn(0.0, 35.0),
                "autoSyncRates" to settings.autoSyncRates,
                "lastRateSyncEpochMs" to max(0L, settings.lastRateSyncEpochMs),
                "rateSourceLabel" to settings.rateSourceLabel.trim().take(80),
                "posterTheme" to settings.resolvedPosterTheme().name,
                "posterHeadline" to settings.posterHeadline.trim().take(80),
                "posterFooterNote" to settings.posterFooterNote.trim().take(200),
                "show24k" to settings.show24k,
                "show22k" to settings.show22k,
                "show20k" to settings.show20k,
                "show18k" to settings.show18k,
                "show14k" to settings.show14k,
                "showSilver" to settings.showSilver,
                "showGstNote" to settings.showGstNote,
                "showHallmarkBadge" to settings.showHallmarkBadge,
                "showMakingNote" to settings.showMakingNote,
                "notifyGirviDue" to settings.notifyGirviDue,
                "notifyRateReminders" to settings.notifyRateReminders,
                "autoCloudBackup" to settings.autoCloudBackup,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (existing.exists()) {
                docRef.update(mutablePayload).await()
            } else {
                mutablePayload["userId"] = uid
                mutablePayload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(mutablePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // -------------------- CUSTOMERS --------------------

    override suspend fun saveCustomer(userId: String, customer: Customer): Result<String> {
        var path = "users/$userId/customers"
        return try {
            val uid = requireUserId(userId)
            val safeName = customer.name.trim().take(80)
            require(safeName.isNotEmpty()) { "Customer name is required" }

            if (customer.id.isBlank()) {
                val docRef = customersCol(uid).document()
                path = docRef.path
                val payload = mapOf(
                    "userId" to uid,
                    "name" to safeName,
                    "phone" to customer.phone.trim().take(25),
                    "address" to customer.address.trim().take(200),
                    "gstinOrPan" to customer.gstinOrPan.trim().uppercase().take(25),
                    "notes" to customer.notes.trim().take(300),
                    "openingBalance" to customer.openingBalance.coerceIn(-100_000_000.0, 100_000_000.0),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                Result.success(docRef.id)
            } else {
                val docRef = customersCol(uid).document(customer.id)
                path = docRef.path
                docRef.update(
                    mapOf(
                        "name" to safeName,
                        "phone" to customer.phone.trim().take(25),
                        "address" to customer.address.trim().take(200),
                        "gstinOrPan" to customer.gstinOrPan.trim().uppercase().take(25),
                        "notes" to customer.notes.trim().take(300),
                        "openingBalance" to customer.openingBalance.coerceIn(-100_000_000.0, 100_000_000.0),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(customer.id)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteCustomer(userId: String, customerId: String): Result<Unit> {
        val path = "users/$userId/customers/$customerId"
        return try {
            val uid = requireUserId(userId)
            require(customerId.isNotBlank()) { "Invalid customer ID" }
            customersCol(uid).document(customerId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // -------------------- INVENTORY --------------------

    override suspend fun saveInventoryItem(userId: String, item: InventoryItem): Result<String> {
        var path = "users/$userId/inventory"
        return try {
            val uid = requireUserId(userId)
            val safeName = item.name.trim().take(100)
            val safeSku = item.sku.trim().ifBlank { "TAG-${System.currentTimeMillis() % 100000}" }.take(40)
            require(safeName.isNotEmpty()) { "Item name is required" }

            val gross = item.grossWeightGrams.coerceIn(0.0, 100_000.0)
            val stone = item.stoneWeightGrams.coerceIn(0.0, gross)
            val net = (item.netWeightGrams.takeIf { it > 0.0 } ?: (gross - stone)).coerceIn(0.0, 100_000.0)
            val qty = item.quantity.coerceIn(0L, 100_000L)
            val status = if (qty == 0L) StockStatus.SOLD.name else item.status

            if (item.id.isBlank()) {
                val docRef = inventoryCol(uid).document()
                path = docRef.path
                val payload = mapOf(
                    "userId" to uid,
                    "sku" to safeSku,
                    "huid" to item.huid.trim().uppercase().take(20),
                    "name" to safeName,
                    "category" to item.category.trim().ifBlank { "Ring" }.take(40),
                    "metalType" to item.metalType,
                    "purityLabel" to item.purityLabel,
                    "grossWeightGrams" to gross,
                    "stoneWeightGrams" to stone,
                    "netWeightGrams" to net,
                    "makingChargeType" to item.makingChargeType,
                    "makingChargeValue" to item.makingChargeValue.coerceIn(0.0, 10_000_000.0),
                    "stoneCharge" to item.stoneCharge.coerceIn(0.0, 10_000_000.0),
                    "quantity" to qty,
                    "status" to status,
                    "photoUri" to item.photoUri.trim().take(500),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                Result.success(docRef.id)
            } else {
                val docRef = inventoryCol(uid).document(item.id)
                path = docRef.path
                docRef.update(
                    mapOf(
                        "sku" to safeSku,
                        "huid" to item.huid.trim().uppercase().take(20),
                        "name" to safeName,
                        "category" to item.category.trim().ifBlank { "Ring" }.take(40),
                        "metalType" to item.metalType,
                        "purityLabel" to item.purityLabel,
                        "grossWeightGrams" to gross,
                        "stoneWeightGrams" to stone,
                        "netWeightGrams" to net,
                        "makingChargeType" to item.makingChargeType,
                        "makingChargeValue" to item.makingChargeValue.coerceIn(0.0, 10_000_000.0),
                        "stoneCharge" to item.stoneCharge.coerceIn(0.0, 10_000_000.0),
                        "quantity" to qty,
                        "status" to status,
                        "photoUri" to item.photoUri.trim().take(500),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(item.id)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteInventoryItem(userId: String, itemId: String): Result<Unit> {
        val path = "users/$userId/inventory/$itemId"
        return try {
            val uid = requireUserId(userId)
            require(itemId.isNotBlank()) { "Invalid item ID" }
            inventoryCol(uid).document(itemId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // -------------------- INVOICES --------------------

    override suspend fun createInvoice(
        userId: String,
        invoice: Invoice,
        currentSettings: ShopSettings,
        stockItemsToDeduct: Map<String, Long>
    ): Result<String> {
        var path = "users/$userId/invoices"
        return try {
            val uid = requireUserId(userId)
            require(invoice.customerName.trim().isNotEmpty()) { "Customer name is required" }
            require(invoice.lineItems.isNotEmpty() && invoice.lineItems.size <= 50) {
                "Invoice must have between 1 and 50 items"
            }

            val docRef = invoicesCol(uid).document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "invoiceNumber" to invoice.invoiceNumber.trim().take(30),
                "customerId" to invoice.customerId.trim().take(128),
                "customerName" to invoice.customerName.trim().take(80),
                "customerPhone" to invoice.customerPhone.trim().take(25),
                "customerGstin" to invoice.customerGstin.trim().uppercase().take(25),
                "invoiceDateEpochMs" to max(0L, invoice.invoiceDateEpochMs),
                "lineItems" to invoice.lineItems.map { it.toMap() },
                "subtotal" to max(0.0, invoice.subtotal),
                "gstPercent" to invoice.gstPercent.coerceIn(0.0, 28.0),
                "gstAmount" to max(0.0, invoice.gstAmount),
                "discountAmount" to max(0.0, invoice.discountAmount),
                "oldGoldDeduction" to max(0.0, invoice.oldGoldDeduction),
                "grandTotal" to max(0.0, invoice.grandTotal),
                "amountPaid" to max(0.0, invoice.amountPaid),
                "balanceDue" to max(0.0, invoice.balanceDue),
                "paymentMode" to invoice.paymentMode,
                "paymentStatus" to invoice.paymentStatus,
                "notes" to invoice.notes.trim().take(300),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()

            // Increment next invoice number in shop settings
            saveShopSettings(
                uid,
                currentSettings.copy(nextInvoiceNumber = currentSettings.nextInvoiceNumber + 1L)
            )

            // Auto-deduct linked stock items
            stockItemsToDeduct.forEach { (itemId, newQty) ->
                if (itemId.isNotBlank()) {
                    val safeQty = max(0L, newQty)
                    val newStatus = if (safeQty == 0L) StockStatus.SOLD.name else StockStatus.IN_STOCK.name
                    try {
                        inventoryCol(uid).document(itemId).update(
                            mapOf(
                                "quantity" to safeQty,
                                "status" to newStatus,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    } catch (ex: Exception) {
                        handleFirestoreError(ex, OperationType.UPDATE, "users/$uid/inventory/$itemId")
                    }
                }
            }

            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun recordInvoicePayment(
        userId: String,
        invoice: Invoice,
        additionalPayment: Double,
        paymentMode: String
    ): Result<Unit> {
        val path = "users/$userId/invoices/${invoice.id}"
        return try {
            val uid = requireUserId(userId)
            require(invoice.id.isNotBlank()) { "Invalid invoice ID" }
            val newPaid = (invoice.amountPaid + max(0.0, additionalPayment)).coerceAtMost(invoice.grandTotal)
            val newBalance = max(0.0, invoice.grandTotal - newPaid)
            val newStatus = when {
                newBalance <= 1.0 -> "PAID"
                newPaid > 0.0 -> "PARTIAL"
                else -> "UNPAID"
            }
            invoicesCol(uid).document(invoice.id).update(
                mapOf(
                    "amountPaid" to newPaid,
                    "balanceDue" to newBalance,
                    "paymentMode" to paymentMode,
                    "paymentStatus" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteInvoice(userId: String, invoiceId: String): Result<Unit> {
        val path = "users/$userId/invoices/$invoiceId"
        return try {
            val uid = requireUserId(userId)
            require(invoiceId.isNotBlank()) { "Invalid invoice ID" }
            invoicesCol(uid).document(invoiceId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // -------------------- GIRVI LOANS --------------------

    override suspend fun createGirviLoan(userId: String, loan: GirviLoan): Result<String> {
        var path = "users/$userId/girvi_loans"
        return try {
            val uid = requireUserId(userId)
            require(loan.customerName.trim().isNotEmpty()) { "Customer name is required" }
            require(loan.itemDescription.trim().isNotEmpty()) { "Pledged item description is required" }
            require(loan.principalAmount > 0.0) { "Principal amount must be greater than zero" }

            val docRef = girviCol(uid).document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "ticketNumber" to loan.ticketNumber.trim().ifBlank { "GRV-${System.currentTimeMillis() % 100000}" }.take(30),
                "customerId" to loan.customerId.trim().take(128),
                "customerName" to loan.customerName.trim().take(80),
                "customerPhone" to loan.customerPhone.trim().take(25),
                "customerAddress" to loan.customerAddress.trim().take(200),
                "itemDescription" to loan.itemDescription.trim().take(150),
                "packetNumber" to loan.packetNumber.trim().take(30),
                "metalType" to loan.metalType,
                "purityLabel" to loan.purityLabel.trim().take(16),
                "grossWeightGrams" to loan.grossWeightGrams.coerceIn(0.0, 100_000.0),
                "netWeightGrams" to loan.netWeightGrams.coerceIn(0.0, 100_000.0),
                "principalAmount" to loan.principalAmount.coerceIn(1.0, 100_000_000.0),
                "monthlyInterestRate" to loan.monthlyInterestRate.coerceIn(0.0, 25.0),
                "interestMode" to loan.interestMode,
                "startDateEpochMs" to max(0L, loan.startDateEpochMs),
                "dueDateEpochMs" to max(0L, loan.dueDateEpochMs),
                "totalInterestPaid" to max(0.0, loan.totalInterestPaid),
                "principalRepaid" to max(0.0, loan.principalRepaid),
                "repaymentHistory" to emptyList<Map<String, Any>>(),
                "status" to GirviStatus.ACTIVE.name,
                "redeemedDateEpochMs" to 0L,
                "photoUri" to loan.photoUri.trim().take(500),
                "notes" to loan.notes.trim().take(300),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun collectGirviPayment(
        userId: String,
        loan: GirviLoan,
        interestPayment: Double,
        principalPayment: Double,
        paymentMode: String,
        noteAppend: String
    ): Result<Unit> {
        val path = "users/$userId/girvi_loans/${loan.id}"
        return try {
            val uid = requireUserId(userId)
            require(loan.id.isNotBlank()) { "Invalid loan ID" }
            require(loan.status != GirviStatus.REDEEMED.name) { "Loan is already redeemed" }
            val safeInterest = max(0.0, interestPayment)
            val maxRemainingPrincipal = max(0.0, loan.principalAmount - loan.principalRepaid)
            val safePrincipal = max(0.0, principalPayment).coerceAtMost(maxRemainingPrincipal)
            val newInterest = loan.totalInterestPaid + safeInterest
            val newPrincipalRepaid = (loan.principalRepaid + safePrincipal).coerceAtMost(loan.principalAmount)

            val entryType = when {
                safePrincipal > 0.0 && safeInterest > 0.0 -> "PARTIAL_REPAYMENT"
                safePrincipal > 0.0 -> "PARTIAL_PRINCIPAL"
                else -> "INTEREST_ONLY"
            }
            val newEntry = com.example.data.model.GirviPaymentEntry(
                paidAtEpochMs = System.currentTimeMillis(),
                type = entryType,
                interestPaid = safeInterest,
                principalPaid = safePrincipal,
                paymentMode = paymentMode,
                note = noteAppend.trim().take(160)
            )
            val updatedHistory = (loan.repaymentHistory + newEntry).takeLast(100).map { it.toMap() }
            val updatedNotes = if (noteAppend.isNotBlank()) {
                (if (loan.notes.isBlank()) noteAppend else "${loan.notes}\n$noteAppend").take(300)
            } else {
                loan.notes.take(300)
            }
            girviCol(uid).document(loan.id).update(
                mapOf(
                    "totalInterestPaid" to newInterest,
                    "principalRepaid" to newPrincipalRepaid,
                    "repaymentHistory" to updatedHistory,
                    "notes" to updatedNotes,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun redeemGirviLoan(
        userId: String,
        loan: GirviLoan,
        finalInterestPaid: Double,
        paymentMode: String,
        closingNote: String
    ): Result<Unit> {
        val path = "users/$userId/girvi_loans/${loan.id}"
        return try {
            val uid = requireUserId(userId)
            require(loan.id.isNotBlank()) { "Invalid loan ID" }
            require(loan.status != GirviStatus.REDEEMED.name) { "Loan is already redeemed" }
            val safeFinalInt = max(0.0, finalInterestPaid)
            val remainingPrincipal = max(0.0, loan.principalAmount - loan.principalRepaid)
            val now = System.currentTimeMillis()
            val redemptionEntry = com.example.data.model.GirviPaymentEntry(
                paidAtEpochMs = now,
                type = "FULL_REDEMPTION",
                interestPaid = safeFinalInt,
                principalPaid = remainingPrincipal,
                paymentMode = paymentMode,
                note = closingNote.trim().ifBlank { "Full redemption & pledged item released" }.take(160)
            )
            val updatedHistory = (loan.repaymentHistory + redemptionEntry).takeLast(100).map { it.toMap() }
            girviCol(uid).document(loan.id).update(
                mapOf(
                    "totalInterestPaid" to max(0.0, loan.totalInterestPaid + safeFinalInt),
                    "principalRepaid" to loan.principalAmount,
                    "repaymentHistory" to updatedHistory,
                    "status" to GirviStatus.REDEEMED.name,
                    "redeemedDateEpochMs" to now,
                    "notes" to loan.notes.take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteGirviLoan(userId: String, loanId: String): Result<Unit> {
        val path = "users/$userId/girvi_loans/$loanId"
        return try {
            val uid = requireUserId(userId)
            require(loanId.isNotBlank()) { "Invalid loan ID" }
            girviCol(uid).document(loanId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
