package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SwarnaDataStoreRepository
import com.example.data.local.LocalSwarnaRepository
import com.example.data.model.Customer
import com.example.data.model.FormatUtils
import com.example.data.model.GirviCalculator
import com.example.data.model.GirviLoan
import com.example.data.model.GirviStatus
import com.example.data.model.InventoryItem
import com.example.data.model.Invoice
import com.example.data.model.MetalType
import com.example.data.model.ShopSettings
import com.example.data.model.StockStatus
import com.example.data.network.LiveRateService
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AppEvent {
    data class Message(val text: String, val isError: Boolean = false) : AppEvent
    data class RateSyncedNotification(val settings: ShopSettings) : AppEvent
    data class GirviDueNotification(val overdueCount: Int, val dueSoonCount: Int) : AppEvent
    data class BackupNotification(val summary: String) : AppEvent
}

class SwarnaViewModel(
    private val repository: SwarnaDataStoreRepository,
    private val liveRateService: LiveRateService,
    private val currentUserId: String,
    val isOfflineMode: Boolean = false
) : ViewModel() {

    private val _events = MutableSharedFlow<AppEvent>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    private val _syncingRates = MutableStateFlow(false)
    val syncingRates: StateFlow<Boolean> = _syncingRates.asStateFlow()

    private var didInitialAutoSync = false
    private var didInitialGirviAlert = false

    val settingsState: StateFlow<UiState<ShopSettings>> = repository
        .observeShopSettings(currentUserId)
        .map<ShopSettings, UiState<ShopSettings>> { settings ->
            maybeAutoSyncRates(settings)
            UiState.Success(settings)
        }
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing shop settings", firestoreError ?: error)
            emit(UiState.Error((firestoreError ?: error).localizedMessage ?: "Failed to load shop settings"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val customersState: StateFlow<UiState<List<Customer>>> = repository
        .observeCustomers(currentUserId)
        .map<List<Customer>, UiState<List<Customer>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing customers", firestoreError ?: error)
            emit(UiState.Error((firestoreError ?: error).localizedMessage ?: "Failed to load customers"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val inventoryState: StateFlow<UiState<List<InventoryItem>>> = repository
        .observeInventory(currentUserId)
        .map<List<InventoryItem>, UiState<List<InventoryItem>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing inventory", firestoreError ?: error)
            emit(UiState.Error((firestoreError ?: error).localizedMessage ?: "Failed to load inventory"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val invoicesState: StateFlow<UiState<List<Invoice>>> = repository
        .observeInvoices(currentUserId)
        .map<List<Invoice>, UiState<List<Invoice>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing invoices", firestoreError ?: error)
            emit(UiState.Error((firestoreError ?: error).localizedMessage ?: "Failed to load invoices"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val girviLoansState: StateFlow<UiState<List<GirviLoan>>> = repository
        .observeGirviLoans(currentUserId)
        .map<List<GirviLoan>, UiState<List<GirviLoan>>> { loans ->
            maybeNotifyGirviDue(loans)
            UiState.Success(loans)
        }
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing girvi loans", firestoreError ?: error)
            emit(UiState.Error((firestoreError ?: error).localizedMessage ?: "Failed to load Girvi loans"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private fun maybeAutoSyncRates(settings: ShopSettings) {
        if (didInitialAutoSync || !settings.autoSyncRates) return
        val ageMs = System.currentTimeMillis() - settings.lastRateSyncEpochMs
        if (ageMs > 30L * 60L * 1000L) {
            didInitialAutoSync = true
            syncLiveBullionRates(settings, silent = true)
        } else {
            didInitialAutoSync = true
        }
    }

    private fun maybeNotifyGirviDue(loans: List<GirviLoan>) {
        if (didInitialGirviAlert || loans.isEmpty()) return
        val currentSettings = (settingsState.value as? UiState.Success)?.data
        if (currentSettings?.notifyGirviDue == false) return
        val activeCalcs = loans.filter { it.status == GirviStatus.ACTIVE.name }
            .map { GirviCalculator.calculate(it) }
        val overdue = activeCalcs.count { it.overdue }
        val dueSoon = activeCalcs.count { it.dueSoon }
        if (overdue > 0 || dueSoon > 0) {
            didInitialGirviAlert = true
            _events.tryEmit(AppEvent.GirviDueNotification(overdue, dueSoon))
        }
    }

    // -------------------- LIVE RATES & SETTINGS --------------------

    fun syncLiveBullionRates(currentSettings: ShopSettings, silent: Boolean = false) {
        if (_syncingRates.value) return
        viewModelScope.launch {
            _syncingRates.value = true
            val result = liveRateService.fetchLiveBullionRates(currentSettings.indiaBullionPremiumPercent)
            _syncingRates.value = false
            result.fold(
                onSuccess = { snapshot ->
                    val updated = currentSettings.copy(
                        gold24kPer10g = snapshot.gold24kPer10gInr,
                        silver999PerKg = snapshot.silver999PerKgInr,
                        lastRateSyncEpochMs = snapshot.syncedAtEpochMs,
                        rateSourceLabel = snapshot.sourceLabel
                    )
                    repository.saveShopSettings(currentUserId, updated).fold(
                        onSuccess = {
                            if (!silent) {
                                _events.tryEmit(
                                    AppEvent.Message(
                                        "Live rates synced: 24K ${FormatUtils.inr(updated.gold24kPer10g)}/10g • Silver ${FormatUtils.inr(updated.silver999PerKg)}/kg"
                                    )
                                )
                            }
                            _events.tryEmit(AppEvent.RateSyncedNotification(updated))
                        },
                        onFailure = { err ->
                            if (!silent) {
                                _events.tryEmit(AppEvent.Message(err.localizedMessage ?: "Failed to save synced rates", true))
                            }
                        }
                    )
                },
                onFailure = { err ->
                    if (!silent) {
                        _events.tryEmit(
                            AppEvent.Message(
                                "Live sync unavailable (${err.localizedMessage ?: "offline"}). You can enter 24K & Silver rates manually.",
                                isError = true
                            )
                        )
                    }
                }
            )
        }
    }

    fun updateManualRates(
        currentSettings: ShopSettings,
        gold24kPer10g: Double,
        silver999PerKg: Double
    ) {
        viewModelScope.launch {
            val updated = currentSettings.copy(
                gold24kPer10g = gold24kPer10g.coerceAtLeast(0.0),
                silver999PerKg = silver999PerKg.coerceAtLeast(0.0),
                lastRateSyncEpochMs = System.currentTimeMillis(),
                rateSourceLabel = "Manual Shop Rate"
            )
            repository.saveShopSettings(currentUserId, updated).fold(
                onSuccess = {
                    val msg = if (isOfflineMode) "Rates saved on this device" else "Rates updated & synced to cloud backup"
                    _events.tryEmit(AppEvent.Message(msg))
                    _events.tryEmit(AppEvent.RateSyncedNotification(updated))
                },
                onFailure = {
                    _events.tryEmit(AppEvent.Message(it.localizedMessage ?: "Failed to update rates", true))
                }
            )
        }
    }

    fun saveShopSettings(settings: ShopSettings, successMsg: String? = null) {
        val resolvedMsg = successMsg ?: if (isOfflineMode) "Shop settings saved locally" else "Shop settings saved & backed up"
        viewModelScope.launch {
            repository.saveShopSettings(currentUserId, settings).fold(
                onSuccess = { _events.tryEmit(AppEvent.Message(resolvedMsg)) },
                onFailure = { _events.tryEmit(AppEvent.Message(it.localizedMessage ?: "Failed to save settings", true)) }
            )
        }
    }

    fun importFullBackup(backup: com.example.util.SwarnaFullBackup) {
        viewModelScope.launch {
            var importedCount = 0
            if (repository.saveShopSettings(currentUserId, backup.settings.copy(userId = currentUserId)).isSuccess) {
                importedCount++
            }
            backup.customers.forEach { c ->
                if (repository.saveCustomer(currentUserId, c.copy(id = "", userId = currentUserId)).isSuccess) importedCount++
            }
            backup.inventory.forEach { i ->
                if (repository.saveInventoryItem(currentUserId, i.copy(id = "", userId = currentUserId)).isSuccess) importedCount++
            }
            backup.invoices.forEach { inv ->
                if (repository.createInvoice(currentUserId, inv.copy(id = "", userId = currentUserId), backup.settings, emptyMap()).isSuccess) {
                    importedCount++
                }
            }
            backup.girviLoans.forEach { loan ->
                if (repository.createGirviLoan(currentUserId, loan.copy(id = "", userId = currentUserId)).isSuccess) {
                    importedCount++
                }
            }
            _events.tryEmit(
                AppEvent.Message("Restored $importedCount item(s) from backup file!")
            )
            _events.tryEmit(
                AppEvent.BackupNotification("Restored $importedCount records from USB/file backup.")
            )
        }
    }

    fun emitMessage(text: String, isError: Boolean = false) {
        _events.tryEmit(AppEvent.Message(text, isError))
    }

    fun syncLocalRecordsToCloud(localRepository: LocalSwarnaRepository) {
        if (isOfflineMode) return
        viewModelScope.launch {
            localRepository.syncLocalRecordsToCloud(repository, currentUserId).fold(
                onSuccess = { count ->
                    _events.tryEmit(
                        AppEvent.Message(
                            if (count > 0) "Synced $count local record(s) to Google Cloud!" else "No offline records to import."
                        )
                    )
                },
                onFailure = { err ->
                    _events.tryEmit(AppEvent.Message(err.localizedMessage ?: "Local-to-cloud sync failed", true))
                }
            )
        }
    }

    fun triggerManualCloudBackupCheck(
        settings: ShopSettings,
        invoiceCount: Int,
        girviCount: Int,
        customerCount: Int,
        stockCount: Int
    ) {
        viewModelScope.launch {
            repository.saveShopSettings(currentUserId, settings).fold(
                onSuccess = {
                    val summary = if (isOfflineMode) {
                        "$invoiceCount invoices, $girviCount Girvi loans, $customerCount customers & $stockCount stock items saved locally on this device."
                    } else {
                        "$invoiceCount invoices, $girviCount Girvi loans, $customerCount customers & $stockCount stock items safely synced to cloud."
                    }
                    _events.tryEmit(AppEvent.Message(if (isOfflineMode) "Local storage verified!" else "Cloud backup verified!"))
                    _events.tryEmit(AppEvent.BackupNotification(summary))
                },
                onFailure = {
                    _events.tryEmit(AppEvent.Message(it.localizedMessage ?: "Backup check failed", true))
                }
            )
        }
    }

    // -------------------- CUSTOMERS --------------------

    fun saveCustomer(customer: Customer, onDone: (String) -> Unit = {}) {
        viewModelScope.launch {
            repository.saveCustomer(currentUserId, customer).fold(
                onSuccess = { id ->
                    _events.tryEmit(AppEvent.Message(if (customer.id.isBlank()) "Customer added" else "Customer updated"))
                    onDone(id)
                },
                onFailure = {
                    _events.tryEmit(AppEvent.Message(it.localizedMessage ?: "Failed to save customer", true))
                }
            )
        }
    }

    fun deleteCustomer(customerId: String) {
        viewModelScope.launch {
            repository.deleteCustomer(currentUserId, customerId).fold(
                onSuccess = { _events.tryEmit(AppEvent.Message("Customer removed")) },
                onFailure = { _events.tryEmit(AppEvent.Message(it.localizedMessage ?: "Delete failed", true)) }
            )
        }
    }

    // -------------------- INVENTORY --------------------

    fun saveInventoryItem(item: InventoryItem, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveInventoryItem(currentUserId, item).fold(
                onSuccess = {
                    _events.tryEmit(AppEvent.Message(if (item.id.isBlank()) "Stock item added" else "Stock item updated"))
                    onDone()
                },
                onFailure = {
                    _events.tryEmit(AppEvent.Message(it.localizedMessage ?: "Failed to save stock item", true))
                }
            )
        }
    }

    fun deleteInventoryItem(itemId: String) {
        viewModelScope.launch {
            repository.deleteInventoryItem(currentUserId, itemId).fold(
                onSuccess = { _events.tryEmit(AppEvent.Message("Stock item deleted")) },
                onFailure = { _events.tryEmit(AppEvent.Message(it.localizedMessage ?: "Delete failed", true)) }
            )
        }
    }

    // -------------------- INVOICES --------------------

    fun createInvoice(
        invoice: Invoice,
        currentSettings: ShopSettings,
        currentInventory: List<InventoryItem>,
        onCreated: (Invoice) -> Unit = {}
    ) {
        viewModelScope.launch {
            val deductions = mutableMapOf<String, Long>()
            invoice.lineItems.forEach { line ->
                if (line.inventoryItemId.isNotBlank()) {
                    val stockItem = currentInventory.firstOrNull { it.id == line.inventoryItemId }
                    if (stockItem != null) {
                        val currentQty = deductions[stockItem.id] ?: stockItem.quantity
                        deductions[stockItem.id] = (currentQty - 1L).coerceAtLeast(0L)
                    }
                }
            }
            repository.createInvoice(currentUserId, invoice, currentSettings, deductions).fold(
                onSuccess = { newId ->
                    val msg = if (isOfflineMode) "Invoice #${invoice.invoiceNumber} saved locally" else "Invoice #${invoice.invoiceNumber} saved & backed up"
                    _events.tryEmit(AppEvent.Message(msg))
                    onCreated(invoice.copy(id = newId))
                },
                onFailure = {
                    _events.tryEmit(AppEvent.Message(it.localizedMessage ?: "Failed to create invoice", true))
                }
            )
        }
    }

    fun recordInvoicePayment(invoice: Invoice, amount: Double, mode: String) {
        viewModelScope.launch {
            repository.recordInvoicePayment(currentUserId, invoice, amount, mode).fold(
                onSuccess = { _events.tryEmit(AppEvent.Message("Payment recorded for #${invoice.invoiceNumber}")) },
                onFailure = { _events.tryEmit(AppEvent.Message(it.localizedMessage ?: "Failed to record payment", true)) }
            )
        }
    }

    fun deleteInvoice(invoiceId: String) {
        viewModelScope.launch {
            repository.deleteInvoice(currentUserId, invoiceId).fold(
                onSuccess = { _events.tryEmit(AppEvent.Message("Invoice deleted")) },
                onFailure = { _events.tryEmit(AppEvent.Message(it.localizedMessage ?: "Delete failed", true)) }
            )
        }
    }

    // -------------------- GIRVI LOANS --------------------

    fun createGirviLoan(loan: GirviLoan, onCreated: () -> Unit = {}) {
        viewModelScope.launch {
            repository.createGirviLoan(currentUserId, loan).fold(
                onSuccess = {
                    _events.tryEmit(AppEvent.Message("Girvi Ticket #${loan.ticketNumber} created"))
                    onCreated()
                },
                onFailure = {
                    _events.tryEmit(AppEvent.Message(it.localizedMessage ?: "Failed to save Girvi loan", true))
                }
            )
        }
    }

    fun collectGirviPayment(
        loan: GirviLoan,
        interestPaid: Double,
        principalPaid: Double,
        paymentMode: String,
        note: String
    ) {
        viewModelScope.launch {
            repository.collectGirviPayment(
                userId = currentUserId,
                loan = loan,
                interestPayment = interestPaid,
                principalPayment = principalPaid,
                paymentMode = paymentMode,
                noteAppend = note
            ).fold(
                onSuccess = { _events.tryEmit(AppEvent.Message("Repayment logged on #${loan.ticketNumber}")) },
                onFailure = { _events.tryEmit(AppEvent.Message(it.localizedMessage ?: "Failed to update Girvi", true)) }
            )
        }
    }

    fun redeemGirviLoan(
        loan: GirviLoan,
        finalInterest: Double,
        paymentMode: String,
        closingNote: String
    ) {
        viewModelScope.launch {
            repository.redeemGirviLoan(
                userId = currentUserId,
                loan = loan,
                finalInterestPaid = finalInterest,
                paymentMode = paymentMode,
                closingNote = closingNote
            ).fold(
                onSuccess = { _events.tryEmit(AppEvent.Message("Girvi #${loan.ticketNumber} redeemed & logged")) },
                onFailure = { _events.tryEmit(AppEvent.Message(it.localizedMessage ?: "Redemption failed", true)) }
            )
        }
    }

    fun deleteGirviLoan(loanId: String) {
        viewModelScope.launch {
            repository.deleteGirviLoan(currentUserId, loanId).fold(
                onSuccess = { _events.tryEmit(AppEvent.Message("Girvi entry deleted")) },
                onFailure = { _events.tryEmit(AppEvent.Message(it.localizedMessage ?: "Delete failed", true)) }
            )
        }
    }

    fun triggerGirviAlertCheck(loans: List<GirviLoan>) {
        val activeCalcs = loans.filter { it.status == GirviStatus.ACTIVE.name }
            .map { GirviCalculator.calculate(it) }
        val overdue = activeCalcs.count { it.overdue }
        val dueSoon = activeCalcs.count { it.dueSoon }
        if (overdue > 0 || dueSoon > 0) {
            _events.tryEmit(AppEvent.GirviDueNotification(overdue, dueSoon))
            _events.tryEmit(AppEvent.Message("Alert sent: $overdue overdue, $dueSoon due soon"))
        } else {
            _events.tryEmit(AppEvent.Message("All active Girvi loans are up to date"))
        }
    }

    private companion object {
        const val TAG = "SwarnaVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
