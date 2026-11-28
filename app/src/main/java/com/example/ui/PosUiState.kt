package com.example.ui

import com.example.data.model.BluetoothPrinterConfig
import com.example.data.model.BluetoothPrinterDevice
import com.example.data.model.CartItem
import com.example.data.model.Customer
import com.example.data.model.DashboardSummary
import com.example.data.model.DateRangeFilter
import com.example.data.model.Expense
import com.example.data.model.HoldBill
import com.example.data.model.MainTab
import com.example.data.model.OfflineQueueItem
import com.example.data.model.PaymentMethod
import com.example.data.model.Product
import com.example.data.model.Shift
import com.example.data.model.StockDateFilter
import com.example.data.model.StockLog
import com.example.data.model.StoreSettings
import com.example.data.model.ToastMessage
import com.example.data.model.Transaction
import com.example.data.model.User

sealed interface PosOverlay {
    data object CartSheet : PosOverlay
    data object HoldBillsSheet : PosOverlay
    data object OpenShiftModal : PosOverlay
    data class CloseShiftModal(val shift: Shift) : PosOverlay
    data class ShiftSummaryModal(val closedShift: Shift) : PosOverlay
    data class ShiftDetailModal(val shift: Shift) : PosOverlay
    data class ReceiptModal(val transaction: Transaction) : PosOverlay
    data class TransactionDetailSheet(val transaction: Transaction) : PosOverlay
    data class VoidTransactionModal(val transaction: Transaction) : PosOverlay
    data object BarcodeScannerModal : PosOverlay
    data object StockLogsBarcodeScannerModal : PosOverlay
    data class ProductFormModal(val product: Product?) : PosOverlay
    data class AdjustStockModal(val product: Product) : PosOverlay
    data class CustomerFormModal(val customer: Customer?) : PosOverlay
    data class ExpenseFormModal(val expense: Expense?) : PosOverlay
    data class UserFormModal(val user: User?) : PosOverlay
    data object StoreSettingsModal : PosOverlay
    data object ChangePinModal : PosOverlay
    data object LogoutConfirmModal : PosOverlay
    data class DeleteProductConfirm(val product: Product) : PosOverlay
    data class DeleteCustomerConfirm(val customer: Customer) : PosOverlay
    data class DeleteExpenseConfirm(val expense: Expense) : PosOverlay
    data class DeleteUserConfirm(val user: User) : PosOverlay
    data object ManageUsersSheet : PosOverlay
    data object BluetoothPrinterSheet : PosOverlay
    data object ExportReportsModal : PosOverlay
}

data class PosUiState(
    val isConfigMissing: Boolean = false,
    val showConfigEditor: Boolean = false,
    val configuredApiUrl: String = "",
    val isCheckingConfig: Boolean = false,
    val configError: String? = null,
    val bypassConfigPreview: Boolean = false,
    val versionMismatchWarning: String? = null,
    val isOnline: Boolean = true,
    val isLoggedIn: Boolean = false,
    val isLoggingIn: Boolean = false,
    val loginError: String? = null,
    val currentUser: User? = null,
    val storeSettings: StoreSettings = StoreSettings(),
    val activeTab: MainTab = MainTab.POS,
    val overlayStack: List<PosOverlay> = emptyList(),
    val toasts: List<ToastMessage> = emptyList(),

    // Shift
    val activeShift: Shift? = null,
    val shifts: List<Shift> = emptyList(),
    val shiftsHasMore: Boolean = false,
    val isLoadingShift: Boolean = false,
    val selectedShiftTransactions: List<Transaction> = emptyList(),
    val isLoadingShiftTransactions: Boolean = false,

    // POS & Products
    val posProducts: List<Product> = emptyList(),
    val posCategories: List<String> = emptyList(),
    val posSearchQuery: String = "",
    val posSelectedCategory: String = "",
    val posHasMore: Boolean = false,
    val isLoadingPosProducts: Boolean = false,
    val isRefreshingPos: Boolean = false,
    val lastTappedProductId: String? = null,

    // Cart & Checkout
    val cartItems: List<CartItem> = emptyList(),
    val selectedCustomer: Customer? = null,
    val cartDiscountText: String = "",
    val selectedPaymentMethod: PaymentMethod = PaymentMethod.TUNAI,
    val amountPaidText: String = "",
    val cartNotes: String = "",
    val isProcessingPayment: Boolean = false,
    val holdBills: List<HoldBill> = emptyList(),

    // Transactions Tab
    val transactions: List<Transaction> = emptyList(),
    val txSearchQuery: String = "",
    val txStatusFilter: String = "", // "", COMPLETED, VOID
    val txDateFilter: DateRangeFilter = DateRangeFilter.TODAY,
    val txCustomFrom: String = "",
    val txCustomTo: String = "",
    val txHasMore: Boolean = false,
    val isLoadingTransactions: Boolean = false,
    val isRefreshingTransactions: Boolean = false,

    // Products & Stock Tab
    val catalogSubTab: Int = 0, // 0 = Produk, 1 = Mutasi Stok
    val catalogProducts: List<Product> = emptyList(),
    val catalogSearchQuery: String = "",
    val catalogCategory: String = "",
    val catalogLowStockOnly: Boolean = false,
    val catalogHasMore: Boolean = false,
    val isLoadingCatalog: Boolean = false,
    val isRefreshingCatalog: Boolean = false,
    val stockLogs: List<StockLog> = emptyList(),
    val stockLogsSearchQuery: String = "",
    val stockLogsTypeFilter: String = "",
    val stockLogsViewMode: Int = 0, // 0 = Tabel Harian, 1 = Detail Log
    val stockLogsDateFilter: StockDateFilter = StockDateFilter.ALL,
    val stockLogsCustomFrom: String = "",
    val stockLogsCustomTo: String = "",
    val stockLogsHasMore: Boolean = false,
    val isLoadingStockLogs: Boolean = false,

    // Reports & Expenses Tab
    val reportDateFilter: DateRangeFilter = DateRangeFilter.TODAY,
    val reportCustomFrom: String = "",
    val reportCustomTo: String = "",
    val dashboardSummary: DashboardSummary? = null,
    val isLoadingReports: Boolean = false,
    val expenses: List<Expense> = emptyList(),
    val expensesHasMore: Boolean = false,
    val isLoadingExpenses: Boolean = false,

    // Customers & Users (More Tab)
    val customers: List<Customer> = emptyList(),
    val customerSearchQuery: String = "",
    val customersHasMore: Boolean = false,
    val isLoadingCustomers: Boolean = false,
    val users: List<User> = emptyList(),
    val isLoadingUsers: Boolean = false,

    // Sync & Global Submitting
    val offlineQueue: List<OfflineQueueItem> = emptyList(),
    val isSyncing: Boolean = false,
    val isSubmittingAction: Boolean = false,

    // Bluetooth Thermal Printer
    val bluetoothPrinterConfig: BluetoothPrinterConfig = BluetoothPrinterConfig(),
    val pairedBluetoothDevices: List<BluetoothPrinterDevice> = emptyList(),
    val isPrintingBluetooth: Boolean = false,
    val isExportingReport: Boolean = false
) {
    val cartTotalCount: Int
        get() = cartItems.sumOf { it.qty }

    val cartSubtotal: Double
        get() = cartItems.sumOf { it.lineSubtotal }

    val cartDiscountAmount: Double
        get() = (cartDiscountText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, cartSubtotal)

    val cartTaxAmount: Double
        get() {
            val taxable = (cartSubtotal - cartDiscountAmount).coerceAtLeast(0.0)
            return taxable * (storeSettings.taxPercent.coerceAtLeast(0.0) / 100.0)
        }

    val cartGrandTotal: Double
        get() = ((cartSubtotal - cartDiscountAmount).coerceAtLeast(0.0) + cartTaxAmount)

    val parsedAmountPaid: Double
        get() = amountPaidText.toDoubleOrNull() ?: 0.0

    val cartChangeAmount: Double
        get() = if (selectedPaymentMethod == PaymentMethod.TUNAI) {
            (parsedAmountPaid - cartGrandTotal).coerceAtLeast(0.0)
        } else 0.0
}
