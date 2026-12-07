package com.example.data

import com.example.data.model.Customer
import com.example.data.model.GirviLoan
import com.example.data.model.InventoryItem
import com.example.data.model.Invoice
import com.example.data.model.ShopSettings
import kotlinx.coroutines.flow.Flow

interface SwarnaDataStoreRepository {
    fun observeShopSettings(userId: String): Flow<ShopSettings>
    fun observeCustomers(userId: String): Flow<List<Customer>>
    fun observeInventory(userId: String): Flow<List<InventoryItem>>
    fun observeInvoices(userId: String): Flow<List<Invoice>>
    fun observeGirviLoans(userId: String): Flow<List<GirviLoan>>

    suspend fun saveShopSettings(userId: String, settings: ShopSettings): Result<Unit>
    suspend fun saveCustomer(userId: String, customer: Customer): Result<String>
    suspend fun deleteCustomer(userId: String, customerId: String): Result<Unit>
    suspend fun saveInventoryItem(userId: String, item: InventoryItem): Result<String>
    suspend fun deleteInventoryItem(userId: String, itemId: String): Result<Unit>
    suspend fun createInvoice(
        userId: String,
        invoice: Invoice,
        currentSettings: ShopSettings,
        stockItemsToDeduct: Map<String, Long>
    ): Result<String>
    suspend fun recordInvoicePayment(
        userId: String,
        invoice: Invoice,
        additionalPayment: Double,
        paymentMode: String
    ): Result<Unit>
    suspend fun deleteInvoice(userId: String, invoiceId: String): Result<Unit>
    suspend fun createGirviLoan(userId: String, loan: GirviLoan): Result<String>
    suspend fun collectGirviPayment(
        userId: String,
        loan: GirviLoan,
        interestPayment: Double,
        principalPayment: Double,
        paymentMode: String,
        noteAppend: String
    ): Result<Unit>
    suspend fun redeemGirviLoan(
        userId: String,
        loan: GirviLoan,
        finalInterestPaid: Double,
        paymentMode: String,
        closingNote: String
    ): Result<Unit>
    suspend fun deleteGirviLoan(userId: String, loanId: String): Result<Unit>
}
