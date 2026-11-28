package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.config.ApiConfig
import com.example.data.local.LocalStore
import com.example.data.model.BluetoothPrinterDevice
import com.example.data.model.CartItem
import com.example.data.model.Customer
import com.example.data.model.DashboardSummary
import com.example.data.model.DateRangeFilter
import com.example.data.model.Expense
import com.example.data.model.ExportFileFormat
import com.example.data.model.ExportReportType
import com.example.data.model.HoldBill
import com.example.data.model.MainTab
import com.example.data.model.PaymentMethod
import com.example.data.model.Product
import com.example.data.model.Shift
import com.example.data.model.StockDateFilter
import com.example.data.model.StockLog
import com.example.data.model.StoreSettings
import com.example.data.model.ToastMessage
import com.example.data.model.ToastType
import com.example.data.model.Transaction
import com.example.data.model.User
import com.example.data.remote.ApiClient
import com.example.data.remote.ApiException
import com.example.data.repository.PosRepository
import com.example.ui.screens.buildDailyStockMutations
import com.example.util.BluetoothPrinterManager
import com.example.util.ConnectivityObserver
import com.example.util.ExportCell
import com.example.util.ExportReportDocument
import com.example.util.ExportTableSection
import com.example.util.FormatUtils
import com.example.util.ReportExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val localStore = LocalStore(application)
    private val connectivityObserver = ConnectivityObserver(application)
    private val apiClient = ApiClient(localStore) { expiredMsg ->
        handleSessionExpired(expiredMsg)
    }
    private val repository = PosRepository(localStore, apiClient)

    private val _uiState = MutableStateFlow(PosUiState())
    val uiState: StateFlow<PosUiState> = _uiState.asStateFlow()

    private var posSearchJob: Job? = null
    private var tapAnimJob: Job? = null
    private var wasOffline = false

    private val isApiConfigured: Boolean
        get() = ApiConfig.isConfiguredUrl(apiClient.resolvedApiUrl())

    init {
        hydrateInitialState()
        observeConnectivity()
        if (isApiConfigured) {
            checkServerVersion()
        }
    }

    private fun hydrateInitialState() {
        val token = localStore.getToken()
        val user = localStore.getUser()
        val settings = localStore.getStoreSettings()
        val products = localStore.getCachedProducts()
        val categories = localStore.getCachedCategories()
        val customers = localStore.getCachedCustomers()
        val transactions = localStore.getCachedTransactions()
        val activeShift = localStore.getActiveShift()
        val shifts = localStore.getCachedShifts()
        val expenses = localStore.getCachedExpenses()
        val holdBills = localStore.getHoldBills()
        val offlineQueue = localStore.getOfflineQueue()
        val online = connectivityObserver.checkCurrentConnectivity()
        wasOffline = !online

        val savedApiUrl = localStore.getApiUrl().orEmpty()
        val configuredNow = isApiConfigured

        _uiState.update {
            it.copy(
                isConfigMissing = !configuredNow,
                configuredApiUrl = if (configuredNow) apiClient.resolvedApiUrl() else savedApiUrl,
                isOnline = online,
                isLoggedIn = !token.isNullOrBlank() && user != null,
                currentUser = user,
                storeSettings = settings,
                posProducts = products,
                catalogProducts = products,
                posCategories = categories,
                customers = customers,
                transactions = transactions,
                activeShift = activeShift,
                shifts = shifts,
                expenses = expenses,
                holdBills = holdBills,
                offlineQueue = offlineQueue,
                bluetoothPrinterConfig = localStore.getBluetoothPrinterConfig()
            )
        }

        if (!token.isNullOrBlank() && user != null && configuredNow) {
            refreshAllInitialData()
        }
    }

    private fun observeConnectivity() {
        viewModelScope.launch {
            connectivityObserver.isOnline.collect { online ->
                _uiState.update { it.copy(isOnline = online) }
                if (online && wasOffline && _uiState.value.isLoggedIn && isApiConfigured) {
                    if (localStore.getOfflineQueue().isNotEmpty()) {
                        syncOfflineQueue(showResultToast = true)
                    }
                }
                wasOffline = !online
            }
        }
    }

    private fun checkServerVersion() {
        viewModelScope.launch {
            try {
                val ping = repository.ping()
                if (ping.apiVersion.isNotBlank() && ping.apiVersion != ApiConfig.APP_API_VERSION) {
                    val msg = "Versi aplikasi (${ApiConfig.APP_API_VERSION}) berbeda dengan server (${ping.apiVersion})."
                    _uiState.update { it.copy(versionMismatchWarning = msg) }
                    showToast(msg, ToastType.WARNING)
                }
            } catch (_: Throwable) {
                // Silent if offline during startup
            }
        }
    }

    fun bypassConfigForPreview() {
        _uiState.update { it.copy(bypassConfigPreview = true, showConfigEditor = false) }
    }

    fun openConfigEditor() {
        _uiState.update {
            it.copy(
                showConfigEditor = true,
                bypassConfigPreview = false,
                configError = null,
                configuredApiUrl = localStore.getApiUrl()
                    ?: if (ApiConfig.isConfigured) ApiConfig.API_URL else ""
            )
        }
    }

    fun closeConfigEditorIfConfigured() {
        if (isApiConfigured) {
            _uiState.update { it.copy(showConfigEditor = false, configError = null) }
        }
    }

    fun saveAndConnectApiUrl(rawUrl: String) {
        val cleaned = rawUrl.trim()
        if (!ApiConfig.isConfiguredUrl(cleaned)) {
            _uiState.update {
                it.copy(
                    configError = "URL tidak valid. Harus diawali https:// dan merupakan URL Web App Google Apps Script (/exec)."
                )
            }
            return
        }
        localStore.saveApiUrl(cleaned)
        _uiState.update {
            it.copy(
                configuredApiUrl = cleaned,
                showConfigEditor = true,
                isCheckingConfig = true,
                configError = null
            )
        }
        viewModelScope.launch {
            try {
                val ping = repository.ping()
                val mismatch = if (ping.apiVersion.isNotBlank() && ping.apiVersion != ApiConfig.APP_API_VERSION) {
                    "Versi aplikasi (${ApiConfig.APP_API_VERSION}) berbeda dengan server (${ping.apiVersion})."
                } else null
                _uiState.update {
                    it.copy(
                        isCheckingConfig = false,
                        isConfigMissing = false,
                        showConfigEditor = false,
                        bypassConfigPreview = false,
                        versionMismatchWarning = mismatch,
                        configError = null
                    )
                }
                showToast("URL server tersimpan & terhubung!", ToastType.SUCCESS)
                if (mismatch != null) showToast(mismatch, ToastType.WARNING)
            } catch (e: ApiException) {
                _uiState.update {
                    it.copy(
                        isCheckingConfig = false,
                        isConfigMissing = false,
                        configError = e.message
                    )
                }
            } catch (e: Throwable) {
                _uiState.update {
                    it.copy(
                        isCheckingConfig = false,
                        configError = e.message ?: "Gagal menghubungi URL Web App."
                    )
                }
            }
        }
    }

    fun dismissVersionWarning() {
        _uiState.update { it.copy(versionMismatchWarning = null) }
    }

    fun showToast(message: String, type: ToastType = ToastType.INFO) {
        val id = FormatUtils.generateClientId()
        _uiState.update { state ->
            state.copy(toasts = (state.toasts + ToastMessage(id, message, type)).takeLast(3))
        }
        viewModelScope.launch {
            delay(3400L)
            dismissToast(id)
        }
    }

    fun dismissToast(id: String) {
        _uiState.update { state ->
            state.copy(toasts = state.toasts.filterNot { it.id == id })
        }
    }

    private fun handleSessionExpired(message: String) {
        _uiState.update {
            it.copy(
                isLoggedIn = false,
                currentUser = null,
                overlayStack = emptyList(),
                isLoggingIn = false,
                isSubmittingAction = false,
                isProcessingPayment = false
            )
        }
        showToast(message, ToastType.WARNING)
    }

    fun selectTab(tab: MainTab) {
        _uiState.update { it.copy(activeTab = tab) }
        if (!_uiState.value.isLoggedIn) return
        when (tab) {
            MainTab.POS -> {
                if (_uiState.value.posProducts.isEmpty()) loadPosProducts(reset = true)
            }
            MainTab.TRANSACTIONS -> {
                if (_uiState.value.transactions.isEmpty()) loadTransactions(reset = true)
            }
            MainTab.PRODUCTS -> {
                if (_uiState.value.catalogProducts.isEmpty()) loadCatalogProducts(reset = true)
            }
            MainTab.REPORTS -> {
                loadDashboardSummary()
                if (_uiState.value.expenses.isEmpty()) loadExpenses(reset = true)
            }
            MainTab.MORE -> {
                loadActiveShift()
                loadShifts(reset = true)
                if (_uiState.value.customers.isEmpty()) loadCustomers(reset = true)
            }
        }
    }

    fun pushOverlay(overlay: PosOverlay) {
        _uiState.update { it.copy(overlayStack = it.overlayStack + overlay) }
    }

    fun popOverlay() {
        _uiState.update {
            if (it.overlayStack.isEmpty()) it
            else it.copy(overlayStack = it.overlayStack.dropLast(1))
        }
    }

    fun replaceTopOverlay(overlay: PosOverlay) {
        _uiState.update {
            val base = if (it.overlayStack.isEmpty()) emptyList() else it.overlayStack.dropLast(1)
            it.copy(overlayStack = base + overlay)
        }
    }

    // ==================== AUTH ====================

    fun login(username: String, pin: String) {
        if (username.isBlank() || pin.length != 6) {
            _uiState.update { it.copy(loginError = "Masukkan username dan PIN 6 digit.") }
            return
        }
        if (!isApiConfigured) {
            _uiState.update {
                it.copy(loginError = "API_URL masih placeholder. Isi URL Google Apps Script terlebih dahulu.")
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoggingIn = true, loginError = null) }
            try {
                val res = repository.login(username, pin)
                _uiState.update {
                    it.copy(
                        isLoggingIn = false,
                        isLoggedIn = true,
                        currentUser = res.user,
                        storeSettings = res.storeSettings,
                        activeTab = MainTab.POS
                    )
                }
                showToast("Selamat datang, ${res.user.fullName.ifBlank { res.user.username }}!", ToastType.SUCCESS)
                checkServerVersion()
                refreshAllInitialData()
            } catch (e: ApiException) {
                _uiState.update { it.copy(isLoggingIn = false, loginError = e.message) }
            } catch (e: Throwable) {
                _uiState.update {
                    it.copy(isLoggingIn = false, loginError = e.message ?: "Gagal masuk.")
                }
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingAction = true) }
            repository.logout()
            _uiState.update {
                PosUiState(
                    isConfigMissing = !isApiConfigured,
                    bypassConfigPreview = it.bypassConfigPreview,
                    isOnline = it.isOnline,
                    offlineQueue = localStore.getOfflineQueue(),
                    holdBills = localStore.getHoldBills()
                )
            }
            showToast("Anda telah keluar.", ToastType.INFO)
        }
    }

    private fun refreshAllInitialData() {
        loadActiveShift()
        loadPosProducts(reset = true)
        loadCustomers(reset = true)
        loadTransactions(reset = true)
        if (_uiState.value.offlineQueue.isNotEmpty() && _uiState.value.isOnline) {
            syncOfflineQueue(showResultToast = false)
        }
    }

    // ==================== POS & CART ====================

    fun loadActiveShift() {
        if (!isApiConfigured) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingShift = true) }
            try {
                val shift = repository.getActiveShift()
                _uiState.update { it.copy(activeShift = shift, isLoadingShift = false) }
            } catch (_: Throwable) {
                _uiState.update { it.copy(isLoadingShift = false) }
            }
        }
    }

    fun onPosSearchChanged(query: String) {
        _uiState.update { it.copy(posSearchQuery = query) }
        posSearchJob?.cancel()
        posSearchJob = viewModelScope.launch {
            delay(300L)
            loadPosProducts(reset = true)
        }
    }

    fun onPosCategorySelected(category: String) {
        _uiState.update { it.copy(posSelectedCategory = category) }
        loadPosProducts(reset = true)
    }

    fun loadPosProducts(reset: Boolean, isRefresh: Boolean = false) {
        val state = _uiState.value
        val offset = if (reset) 0 else state.posProducts.size
        if (!isApiConfigured) {
            _uiState.update { it.copy(isLoadingPosProducts = false, isRefreshingPos = false) }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingPosProducts = reset && !isRefresh && it.posProducts.isEmpty(),
                    isRefreshingPos = isRefresh
                )
            }
            try {
                val res = repository.getProducts(
                    limit = 40,
                    offset = offset,
                    keyword = state.posSearchQuery,
                    category = state.posSelectedCategory
                )
                _uiState.update { curr ->
                    val merged = if (reset) res.items else (curr.posProducts + res.items).distinctBy { it.id }
                    val cats = if (res.categories.isNotEmpty()) res.categories else curr.posCategories
                    curr.copy(
                        posProducts = merged,
                        catalogProducts = if (state.posSearchQuery.isBlank() && state.posSelectedCategory.isBlank()) merged else curr.catalogProducts,
                        posCategories = cats,
                        posHasMore = res.hasMore,
                        isLoadingPosProducts = false,
                        isRefreshingPos = false
                    )
                }
            } catch (e: ApiException) {
                val fallback = filterLocalProducts(state.posSearchQuery, state.posSelectedCategory, false)
                _uiState.update {
                    it.copy(
                        posProducts = if (reset && fallback.isNotEmpty()) fallback else it.posProducts,
                        isLoadingPosProducts = false,
                        isRefreshingPos = false
                    )
                }
                if (!e.isNetworkError && e.code != "AUTH") showToast(e.message, ToastType.ERROR)
            }
        }
    }

    private fun filterLocalProducts(keyword: String, category: String, lowStockOnly: Boolean): List<Product> {
        return localStore.getCachedProducts().filter { p ->
            val matchKw = keyword.isBlank() ||
                p.name.contains(keyword, ignoreCase = true) ||
                p.sku.contains(keyword, ignoreCase = true)
            val matchCat = category.isBlank() || p.category.equals(category, ignoreCase = true)
            val matchLow = !lowStockOnly || p.isLowStock
            p.isActive && matchKw && matchCat && matchLow
        }
    }

    fun onBarcodeScanned(code: String) {
        val clean = code.trim()
        if (clean.isBlank()) return
        popOverlay()
        val match = (_uiState.value.posProducts + localStore.getCachedProducts())
            .firstOrNull { it.sku.equals(clean, ignoreCase = true) }
        if (match != null) {
            addToCart(match)
            showToast("Ditambahkan: ${match.name}", ToastType.SUCCESS)
        } else {
            onPosSearchChanged(clean)
            showToast("SKU \"$clean\" dicari di katalog", ToastType.INFO)
        }
    }

    fun addToCart(product: Product) {
        if (!product.isActive) {
            showToast("Produk tidak aktif.", ToastType.WARNING)
            return
        }
        val state = _uiState.value
        val existing = state.cartItems.firstOrNull { it.product.id == product.id }
        val nextQty = (existing?.qty ?: 0) + 1
        if (product.stock <= 0 || nextQty > product.stock) {
            showToast("Stok ${product.name} tidak mencukupi (sisa ${product.stock}).", ToastType.WARNING)
            return
        }

        _uiState.update { curr ->
            val updated = if (existing == null) {
                curr.cartItems + CartItem(product = product, qty = 1)
            } else {
                curr.cartItems.map {
                    if (it.product.id == product.id) it.copy(qty = nextQty) else it
                }
            }
            curr.copy(cartItems = updated, lastTappedProductId = product.id)
        }

        tapAnimJob?.cancel()
        tapAnimJob = viewModelScope.launch {
            delay(220L)
            _uiState.update { it.copy(lastTappedProductId = null) }
        }
    }

    fun updateCartItemQty(productId: String, delta: Int) {
        _uiState.update { curr ->
            val target = curr.cartItems.firstOrNull { it.product.id == productId } ?: return@update curr
            val newQty = target.qty + delta
            if (newQty <= 0) {
                curr.copy(cartItems = curr.cartItems.filterNot { it.product.id == productId })
            } else if (newQty > target.product.stock) {
                showToast("Stok maksimal ${target.product.stock} ${target.product.unit}.", ToastType.WARNING)
                curr
            } else {
                curr.copy(
                    cartItems = curr.cartItems.map {
                        if (it.product.id == productId) it.copy(qty = newQty) else it
                    }
                )
            }
        }
    }

    fun removeCartItem(productId: String) {
        _uiState.update { curr ->
            curr.copy(cartItems = curr.cartItems.filterNot { it.product.id == productId })
        }
    }

    fun selectCartCustomer(customer: Customer?) {
        _uiState.update { it.copy(selectedCustomer = customer) }
    }

    fun updateCartDiscount(value: String) {
        val digits = value.filter { it.isDigit() }
        _uiState.update { it.copy(cartDiscountText = digits) }
    }

    fun selectPaymentMethod(method: PaymentMethod) {
        _uiState.update { state ->
            val nextPaid = if (method != PaymentMethod.TUNAI) {
                state.cartGrandTotal.toLong().toString()
            } else state.amountPaidText
            state.copy(selectedPaymentMethod = method, amountPaidText = nextPaid)
        }
    }

    fun updateAmountPaid(value: String) {
        val digits = value.filter { it.isDigit() }
        _uiState.update { it.copy(amountPaidText = digits) }
    }

    fun setExactCashAmount() {
        _uiState.update {
            it.copy(amountPaidText = it.cartGrandTotal.toLong().toString())
        }
    }

    fun updateCartNotes(notes: String) {
        _uiState.update { it.copy(cartNotes = notes) }
    }

    fun holdCurrentBill(label: String) {
        val state = _uiState.value
        if (state.cartItems.isEmpty()) return
        val bill = HoldBill(
            id = FormatUtils.generateClientId(),
            label = label.trim().ifBlank {
                state.selectedCustomer?.name?.ifBlank { null } ?: "Pesanan #${state.holdBills.size + 1}"
            },
            customerId = state.selectedCustomer?.id.orEmpty(),
            customerName = state.selectedCustomer?.name.orEmpty(),
            discountAmount = state.cartDiscountAmount,
            notes = state.cartNotes,
            items = state.cartItems,
            savedAt = System.currentTimeMillis()
        )
        val updated = listOf(bill) + state.holdBills
        localStore.saveHoldBills(updated)
        _uiState.update {
            it.copy(
                holdBills = updated,
                cartItems = emptyList(),
                selectedCustomer = null,
                cartDiscountText = "",
                amountPaidText = "",
                cartNotes = ""
            )
        }
        popOverlay()
        showToast("Pesanan ditahan: ${bill.label}", ToastType.SUCCESS)
    }

    fun resumeHoldBill(bill: HoldBill) {
        val state = _uiState.value
        val customer = state.customers.firstOrNull { it.id == bill.customerId }
            ?: if (bill.customerName.isNotBlank()) Customer(id = bill.customerId, name = bill.customerName) else null
        val updatedHolds = state.holdBills.filterNot { it.id == bill.id }
        localStore.saveHoldBills(updatedHolds)
        _uiState.update {
            it.copy(
                holdBills = updatedHolds,
                cartItems = bill.items,
                selectedCustomer = customer,
                cartDiscountText = if (bill.discountAmount > 0) bill.discountAmount.toLong().toString() else "",
                cartNotes = bill.notes,
                amountPaidText = ""
            )
        }
        replaceTopOverlay(PosOverlay.CartSheet)
        showToast("Melanjutkan pesanan: ${bill.label}", ToastType.INFO)
    }

    fun deleteHoldBill(billId: String) {
        val updated = _uiState.value.holdBills.filterNot { it.id == billId }
        localStore.saveHoldBills(updated)
        _uiState.update { it.copy(holdBills = updated) }
    }

    fun processPayment() {
        val state = _uiState.value
        if (state.isProcessingPayment) return
        if (state.activeShift == null) {
            showToast("Buka shift kasir terlebih dahulu sebelum bertransaksi.", ToastType.WARNING)
            return
        }
        if (state.cartItems.isEmpty()) {
            showToast("Keranjang masih kosong.", ToastType.WARNING)
            return
        }
        val grandTotal = state.cartGrandTotal
        val paid = if (state.selectedPaymentMethod == PaymentMethod.TUNAI) {
            state.parsedAmountPaid
        } else {
            if (state.parsedAmountPaid <= 0.0) grandTotal else state.parsedAmountPaid
        }
        if (state.selectedPaymentMethod == PaymentMethod.TUNAI && paid < grandTotal) {
            showToast("Jumlah bayar tunai kurang dari total tagihan.", ToastType.WARNING)
            return
        }

        val user = state.currentUser
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessingPayment = true) }
            try {
                val res = repository.createTransaction(
                    shiftId = state.activeShift.id,
                    customerId = state.selectedCustomer?.id.orEmpty(),
                    customerName = state.selectedCustomer?.name.orEmpty(),
                    cartItems = state.cartItems,
                    discountAmount = state.cartDiscountAmount,
                    taxAmount = state.cartTaxAmount,
                    paymentMethod = state.selectedPaymentMethod.code,
                    amountPaid = paid,
                    notes = state.cartNotes,
                    cashierId = user?.id.orEmpty(),
                    cashierName = user?.fullName?.ifBlank { user.username }.orEmpty(),
                    isOnline = state.isOnline && isApiConfigured
                )

                _uiState.update { curr ->
                    val updatedMap = res.updatedProducts.associateBy { it.id }
                    val newPosProducts = curr.posProducts.map { p -> updatedMap[p.id] ?: p }
                    val newCatalog = curr.catalogProducts.map { p -> updatedMap[p.id] ?: p }
                    val newCustomers = if (res.updatedCustomer != null) {
                        curr.customers.map { c -> if (c.id == res.updatedCustomer.id) res.updatedCustomer else c }
                    } else curr.customers

                    val optimisticActiveShift = if (res.queuedOffline) {
                        localStore.getActiveShift() ?: curr.activeShift
                    } else {
                        curr.activeShift?.let { active ->
                            val cashDelta = if (res.transaction.paymentMethod.equals("TUNAI", ignoreCase = true)) {
                                res.transaction.grandTotal
                            } else 0.0
                            val nonCashDelta = if (!res.transaction.paymentMethod.equals("TUNAI", ignoreCase = true)) {
                                res.transaction.grandTotal
                            } else 0.0
                            active.copy(
                                totalSales = active.totalSales + res.transaction.grandTotal,
                                cashSales = active.cashSales + cashDelta,
                                nonCashSales = active.nonCashSales + nonCashDelta,
                                expectedCash = active.expectedCash + cashDelta,
                                transactionCount = active.transactionCount + 1
                            )
                        }
                    }

                    curr.copy(
                        isProcessingPayment = false,
                        cartItems = emptyList(),
                        selectedCustomer = null,
                        cartDiscountText = "",
                        amountPaidText = "",
                        cartNotes = "",
                        selectedPaymentMethod = PaymentMethod.TUNAI,
                        posProducts = newPosProducts,
                        catalogProducts = newCatalog,
                        customers = newCustomers,
                        transactions = listOf(res.transaction) + curr.transactions,
                        activeShift = optimisticActiveShift,
                        offlineQueue = localStore.getOfflineQueue()
                    )
                }

                replaceTopOverlay(PosOverlay.ReceiptModal(res.transaction))
                if (res.queuedOffline) {
                    showToast("Disimpan ke antrean offline. Akan disinkronkan saat online.", ToastType.WARNING)
                } else {
                    showToast("Pembayaran berhasil!", ToastType.SUCCESS)
                    loadActiveShift()
                }
                if (state.bluetoothPrinterConfig.isConnected && state.bluetoothPrinterConfig.autoPrintOnPayment) {
                    printTransactionBluetooth(res.transaction, silentIfNotConnected = true)
                }
            } catch (e: ApiException) {
                _uiState.update { it.copy(isProcessingPayment = false) }
                showToast(e.message, ToastType.ERROR)
            }
        }
    }

    // ==================== SHIFTS ====================

    fun openShift(openingCash: Double, notes: String) {
        val state = _uiState.value
        val user = state.currentUser
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingAction = true) }
            try {
                val (shift, queued) = repository.openShift(
                    openingCash = openingCash,
                    notes = notes,
                    cashierName = user?.fullName?.ifBlank { user.username }.orEmpty(),
                    userId = user?.id.orEmpty(),
                    isOnline = state.isOnline && isApiConfigured
                )
                _uiState.update {
                    it.copy(
                        isSubmittingAction = false,
                        activeShift = shift,
                        offlineQueue = localStore.getOfflineQueue()
                    )
                }
                popOverlay()
                showToast(
                    if (queued) "Shift dibuka secara offline." else "Shift kasir berhasil dibuka.",
                    if (queued) ToastType.WARNING else ToastType.SUCCESS
                )
                if (!queued) loadShifts(reset = true)
            } catch (e: ApiException) {
                _uiState.update { it.copy(isSubmittingAction = false) }
                showToast(e.message, ToastType.ERROR)
            }
        }
    }

    fun closeShift(shift: Shift, actualCash: Double, notes: String) {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingAction = true) }
            try {
                val (rawClosedShift, queued) = repository.closeShift(
                    shift = shift,
                    actualCash = actualCash,
                    notes = notes,
                    isOnline = state.isOnline && isApiConfigured
                )
                val knownTxs = (state.transactions + localStore.getCachedTransactions())
                    .distinctBy { it.clientId ?: it.id }
                val closedShift = mergeShiftStatsFallback(rawClosedShift, shift, knownTxs)
                _uiState.update {
                    it.copy(
                        isSubmittingAction = false,
                        activeShift = null,
                        shifts = listOf(closedShift) + it.shifts.filterNot { s ->
                            if (!closedShift.clientId.isNullOrBlank()) {
                                s.clientId == closedShift.clientId
                            } else {
                                s.id == closedShift.id
                            }
                        },
                        offlineQueue = localStore.getOfflineQueue()
                    )
                }
                replaceTopOverlay(PosOverlay.ShiftSummaryModal(closedShift))
                showToast(
                    if (queued) "Shift ditutup & masuk antrean offline." else "Shift kasir berhasil ditutup.",
                    if (queued) ToastType.WARNING else ToastType.SUCCESS
                )
                if (state.bluetoothPrinterConfig.isConnected) {
                    printShiftReportBluetooth(closedShift, silentIfNotConnected = true)
                }
            } catch (e: ApiException) {
                _uiState.update { it.copy(isSubmittingAction = false) }
                showToast(e.message, ToastType.ERROR)
                if (!e.isNetworkError) {
                    loadActiveShift()
                    loadShifts(reset = true)
                }
            }
        }
    }

    fun loadShifts(reset: Boolean) {
        if (!isApiConfigured) return
        val state = _uiState.value
        val offset = if (reset) 0 else state.shifts.size
        viewModelScope.launch {
            try {
                val res = repository.getShifts(limit = 20, offset = offset)
                _uiState.update { curr ->
                    val merged = if (reset) res.items else (curr.shifts + res.items).distinctBy { it.clientId ?: it.id }
                    curr.copy(shifts = merged, shiftsHasMore = res.hasMore)
                }
            } catch (_: Throwable) {
            }
        }
    }

    fun openShiftDetail(shift: Shift) {
        if (!shift.status.equals("CLOSED", ignoreCase = true)) return
        val state = _uiState.value
        val localKnown = (state.transactions + localStore.getCachedTransactions())
            .distinctBy { it.clientId ?: it.id }
            .filter { txMatchesShift(it, shift) }
            .sortedByDescending { it.createdAt }
        val initialShift = mergeShiftStatsFallback(shift, shift, localKnown)
        val shouldFetchRemote = isApiConfigured && state.isOnline && !shift.id.startsWith("SHIFT-")

        _uiState.update {
            it.copy(
                selectedShiftTransactions = localKnown,
                isLoadingShiftTransactions = shouldFetchRemote
            )
        }
        pushOverlay(PosOverlay.ShiftDetailModal(initialShift))

        if (!shouldFetchRemote) return

        viewModelScope.launch {
            try {
                val res = repository.getTransactions(
                    limit = 500,
                    offset = 0,
                    shiftId = shift.id,
                    shiftClientId = shift.clientId.orEmpty()
                )
                val remoteMatched = res.items.filter { txMatchesShift(it, shift) }
                val mergedTxs = (localKnown.filter { it.isPendingSync } + remoteMatched)
                    .distinctBy { it.clientId ?: it.id }
                    .sortedByDescending { it.createdAt }
                val updatedShift = mergeShiftStatsFallback(shift, initialShift, mergedTxs)

                _uiState.update { curr ->
                    val updatedStack = curr.overlayStack.map { ov ->
                        if (ov is PosOverlay.ShiftDetailModal && ov.shift.id == shift.id) {
                            PosOverlay.ShiftDetailModal(updatedShift)
                        } else {
                            ov
                        }
                    }
                    curr.copy(
                        selectedShiftTransactions = mergedTxs,
                        isLoadingShiftTransactions = false,
                        overlayStack = updatedStack,
                        shifts = curr.shifts.map { s -> if (s.id == updatedShift.id) updatedShift else s }
                    )
                }
            } catch (_: Throwable) {
                _uiState.update { it.copy(isLoadingShiftTransactions = false) }
            }
        }
    }

    private fun txMatchesShift(tx: Transaction, shift: Shift): Boolean {
        val txShiftId = tx.shiftId.trim()
        val sId = shift.id.trim()
        val sClientId = shift.clientId.orEmpty().trim()
        if (txShiftId.isNotBlank()) {
            if (sId.isNotBlank() && txShiftId == sId) return true
            if (sClientId.isNotBlank() && (txShiftId == sClientId || txShiftId == "SHIFT-$sClientId")) return true
            return false
        }
        val openedMs = FormatUtils.parseTimestampMillis(shift.openedAt)
        val txMs = FormatUtils.parseTimestampMillis(tx.createdAt)
        if (openedMs <= 0L || txMs <= 0L || txMs < openedMs) return false
        val closedMs = FormatUtils.parseTimestampMillis(shift.closedAt)
        if (closedMs > 0L && txMs > closedMs) return false
        return shift.cashierName.isBlank() || tx.cashierName.equals(shift.cashierName, ignoreCase = true)
    }

    private fun mergeShiftStatsFallback(
        target: Shift,
        previous: Shift,
        knownTxs: List<Transaction>
    ): Shift {
        val matchingCompleted = knownTxs.filter {
            txMatchesShift(it, target) && it.status.equals("COMPLETED", ignoreCase = true)
        }
        val txCountFromLogs = matchingCompleted.size
        val cashFromLogs = matchingCompleted
            .filter { it.paymentMethod.equals("TUNAI", ignoreCase = true) }
            .sumOf { it.grandTotal }
        val nonCashFromLogs = matchingCompleted
            .filterNot { it.paymentMethod.equals("TUNAI", ignoreCase = true) }
            .sumOf { it.grandTotal }
        val totalFromLogs = cashFromLogs + nonCashFromLogs

        val resolvedCount = when {
            target.transactionCount > 0 -> target.transactionCount
            txCountFromLogs > 0 -> txCountFromLogs
            else -> previous.transactionCount
        }
        val resolvedCash = when {
            target.cashSales > 0.0 -> target.cashSales
            cashFromLogs > 0.0 -> cashFromLogs
            previous.cashSales > 0.0 -> previous.cashSales
            target.expectedCash > target.openingCash -> target.expectedCash - target.openingCash
            else -> 0.0
        }
        val resolvedTotal = when {
            target.totalSales > 0.0 -> target.totalSales
            totalFromLogs > 0.0 -> totalFromLogs
            else -> previous.totalSales
        }
        val resolvedNonCash = when {
            target.nonCashSales > 0.0 -> target.nonCashSales
            nonCashFromLogs > 0.0 -> nonCashFromLogs
            previous.nonCashSales > 0.0 -> previous.nonCashSales
            resolvedTotal > resolvedCash -> (resolvedTotal - resolvedCash).coerceAtLeast(0.0)
            else -> 0.0
        }
        val resolvedExpected = if (target.expectedCash > 0.0) {
            target.expectedCash
        } else {
            target.openingCash + resolvedCash
        }
        return target.copy(
            cashierName = target.cashierName.ifBlank { previous.cashierName },
            transactionCount = resolvedCount,
            totalSales = resolvedTotal,
            cashSales = resolvedCash,
            nonCashSales = resolvedNonCash,
            expectedCash = resolvedExpected
        )
    }

    // ==================== TRANSACTIONS ====================

    fun updateTxFilters(
        keyword: String = _uiState.value.txSearchQuery,
        status: String = _uiState.value.txStatusFilter,
        dateFilter: DateRangeFilter = _uiState.value.txDateFilter,
        customFrom: String = _uiState.value.txCustomFrom,
        customTo: String = _uiState.value.txCustomTo
    ) {
        _uiState.update {
            it.copy(
                txSearchQuery = keyword,
                txStatusFilter = status,
                txDateFilter = dateFilter,
                txCustomFrom = customFrom,
                txCustomTo = customTo
            )
        }
        loadTransactions(reset = true)
    }

    fun loadTransactions(reset: Boolean, isRefresh: Boolean = false) {
        if (!isApiConfigured) {
            _uiState.update { it.copy(isLoadingTransactions = false, isRefreshingTransactions = false) }
            return
        }
        val state = _uiState.value
        val offset = if (reset) 0 else state.transactions.size
        val (dateFrom, dateTo) = resolveDateRange(state.txDateFilter, state.txCustomFrom, state.txCustomTo)

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingTransactions = reset && !isRefresh && it.transactions.isEmpty(),
                    isRefreshingTransactions = isRefresh
                )
            }
            try {
                val res = repository.getTransactions(
                    limit = 30,
                    offset = offset,
                    keyword = state.txSearchQuery,
                    status = state.txStatusFilter,
                    dateFrom = dateFrom,
                    dateTo = dateTo
                )
                _uiState.update { curr ->
                    val pending = if (reset) curr.transactions.filter { it.isPendingSync } else emptyList()
                    val merged = if (reset) {
                        (pending + res.items).distinctBy { it.clientId ?: it.id }
                    } else {
                        (curr.transactions + res.items).distinctBy { it.clientId ?: it.id }
                    }
                    curr.copy(
                        transactions = merged,
                        txHasMore = res.hasMore,
                        isLoadingTransactions = false,
                        isRefreshingTransactions = false
                    )
                }
            } catch (e: ApiException) {
                _uiState.update {
                    it.copy(isLoadingTransactions = false, isRefreshingTransactions = false)
                }
                if (!e.isNetworkError && e.code != "AUTH") showToast(e.message, ToastType.ERROR)
            }
        }
    }

    fun voidTransaction(tx: Transaction, reason: String) {
        if (reason.isBlank()) {
            showToast("Alasan pembatalan wajib diisi.", ToastType.WARNING)
            return
        }
        val snapshot = _uiState.value.transactions
        viewModelScope.launch {
            _uiState.update { curr ->
                curr.copy(
                    isSubmittingAction = true,
                    transactions = curr.transactions.map {
                        if (it.id == tx.id) it.copy(status = "VOID", voidReason = reason) else it
                    }
                )
            }
            try {
                val updatedTx = repository.voidTransaction(tx.id, reason)
                _uiState.update { curr ->
                    curr.copy(
                        isSubmittingAction = false,
                        transactions = curr.transactions.map { if (it.id == updatedTx.id) updatedTx else it }
                    )
                }
                popOverlay()
                replaceTopOverlay(PosOverlay.TransactionDetailSheet(updatedTx))
                showToast("Transaksi berhasil di-VOID.", ToastType.SUCCESS)
                loadPosProducts(reset = true)
                loadActiveShift()
            } catch (e: ApiException) {
                _uiState.update { it.copy(isSubmittingAction = false, transactions = snapshot) }
                showToast(e.message, ToastType.ERROR)
            }
        }
    }

    // ==================== PRODUCTS & STOCK ====================

    fun selectCatalogSubTab(index: Int) {
        _uiState.update { it.copy(catalogSubTab = index) }
        if (index == 1) {
            loadStockLogs(reset = true)
        }
    }

    fun updateCatalogFilters(
        keyword: String = _uiState.value.catalogSearchQuery,
        category: String = _uiState.value.catalogCategory,
        lowStockOnly: Boolean = _uiState.value.catalogLowStockOnly
    ) {
        _uiState.update {
            it.copy(
                catalogSearchQuery = keyword,
                catalogCategory = category,
                catalogLowStockOnly = lowStockOnly
            )
        }
        loadCatalogProducts(reset = true)
    }

    fun loadCatalogProducts(reset: Boolean, isRefresh: Boolean = false) {
        if (!isApiConfigured) {
            _uiState.update { it.copy(isLoadingCatalog = false, isRefreshingCatalog = false) }
            return
        }
        val state = _uiState.value
        val offset = if (reset) 0 else state.catalogProducts.size
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingCatalog = reset && !isRefresh && it.catalogProducts.isEmpty(),
                    isRefreshingCatalog = isRefresh
                )
            }
            try {
                val res = repository.getProducts(
                    limit = 40,
                    offset = offset,
                    keyword = state.catalogSearchQuery,
                    category = state.catalogCategory,
                    lowStockOnly = state.catalogLowStockOnly
                )
                _uiState.update { curr ->
                    val merged = if (reset) res.items else (curr.catalogProducts + res.items).distinctBy { it.id }
                    val cats = if (res.categories.isNotEmpty()) res.categories else curr.posCategories
                    curr.copy(
                        catalogProducts = merged,
                        posCategories = cats,
                        catalogHasMore = res.hasMore,
                        isLoadingCatalog = false,
                        isRefreshingCatalog = false
                    )
                }
            } catch (e: ApiException) {
                val fallback = filterLocalProducts(
                    state.catalogSearchQuery,
                    state.catalogCategory,
                    state.catalogLowStockOnly
                )
                _uiState.update {
                    it.copy(
                        catalogProducts = if (reset && fallback.isNotEmpty()) fallback else it.catalogProducts,
                        isLoadingCatalog = false,
                        isRefreshingCatalog = false
                    )
                }
                if (!e.isNetworkError && e.code != "AUTH") showToast(e.message, ToastType.ERROR)
            }
        }
    }

    fun saveProduct(
        id: String,
        sku: String,
        name: String,
        category: String,
        costPrice: Double,
        sellPrice: Double,
        stock: Int,
        minStock: Int,
        unit: String,
        isActive: Boolean
    ) {
        if (name.isBlank() || sellPrice <= 0.0) {
            showToast("Nama produk dan harga jual wajib valid.", ToastType.WARNING)
            return
        }
        val prevCatalog = _uiState.value.catalogProducts
        val prevPos = _uiState.value.posProducts
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingAction = true) }
            try {
                val saved = repository.saveProduct(
                    id, sku, name, category, costPrice, sellPrice, stock, minStock, unit, isActive
                )
                _uiState.update { curr ->
                    val nextCatalog = if (id.isBlank()) listOf(saved) + curr.catalogProducts
                    else curr.catalogProducts.map { if (it.id == saved.id) saved else it }
                    val nextPos = if (id.isBlank()) listOf(saved) + curr.posProducts
                    else curr.posProducts.map { if (it.id == saved.id) saved else it }
                    curr.copy(
                        isSubmittingAction = false,
                        catalogProducts = nextCatalog,
                        posProducts = nextPos
                    )
                }
                popOverlay()
                showToast("Produk berhasil disimpan.", ToastType.SUCCESS)
                loadCatalogProducts(reset = true)
            } catch (e: ApiException) {
                _uiState.update {
                    it.copy(isSubmittingAction = false, catalogProducts = prevCatalog, posProducts = prevPos)
                }
                showToast(e.message, ToastType.ERROR)
            }
        }
    }

    fun deleteProduct(product: Product) {
        val prevCatalog = _uiState.value.catalogProducts
        val prevPos = _uiState.value.posProducts
        viewModelScope.launch {
            _uiState.update { curr ->
                curr.copy(
                    isSubmittingAction = true,
                    catalogProducts = curr.catalogProducts.filterNot { it.id == product.id },
                    posProducts = curr.posProducts.filterNot { it.id == product.id }
                )
            }
            try {
                repository.deleteProduct(product.id)
                _uiState.update { it.copy(isSubmittingAction = false) }
                popOverlay()
                showToast("Produk dihapus.", ToastType.SUCCESS)
            } catch (e: ApiException) {
                _uiState.update {
                    it.copy(isSubmittingAction = false, catalogProducts = prevCatalog, posProducts = prevPos)
                }
                showToast(e.message, ToastType.ERROR)
            }
        }
    }

    fun adjustStock(product: Product, type: String, qtyChange: Int, notes: String) {
        if (qtyChange == 0 && type != "OPNAME") {
            showToast("Jumlah perubahan stok tidak boleh 0.", ToastType.WARNING)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingAction = true) }
            try {
                val (updatedProduct, log) = repository.adjustStock(product.id, type, qtyChange, notes)
                _uiState.update { curr ->
                    val nextCatalog = if (updatedProduct != null) {
                        curr.catalogProducts.map { if (it.id == updatedProduct.id) updatedProduct else it }
                    } else curr.catalogProducts
                    val nextPos = if (updatedProduct != null) {
                        curr.posProducts.map { if (it.id == updatedProduct.id) updatedProduct else it }
                    } else curr.posProducts
                    val nextLogs = if (log != null) listOf(log) + curr.stockLogs else curr.stockLogs
                    curr.copy(
                        isSubmittingAction = false,
                        catalogProducts = nextCatalog,
                        posProducts = nextPos,
                        stockLogs = nextLogs
                    )
                }
                popOverlay()
                showToast("Stok berhasil disesuaikan.", ToastType.SUCCESS)
            } catch (e: ApiException) {
                _uiState.update { it.copy(isSubmittingAction = false) }
                showToast(e.message, ToastType.ERROR)
            }
        }
    }

    fun updateStockLogsSearch(query: String) {
        _uiState.update { it.copy(stockLogsSearchQuery = query) }
    }

    fun selectStockLogsViewMode(mode: Int) {
        val prevMode = _uiState.value.stockLogsViewMode
        if (prevMode == mode) return
        _uiState.update { it.copy(stockLogsViewMode = mode) }
        if (_uiState.value.stockLogsDateFilter != StockDateFilter.ALL) {
            loadStockLogs(reset = true)
        }
    }

    fun selectStockLogsTypeFilter(typeFilter: String) {
        _uiState.update { it.copy(stockLogsTypeFilter = typeFilter) }
    }

    fun updateStockLogsDateFilter(
        filter: StockDateFilter,
        customFrom: String = _uiState.value.stockLogsCustomFrom,
        customTo: String = _uiState.value.stockLogsCustomTo
    ) {
        _uiState.update {
            it.copy(
                stockLogsDateFilter = filter,
                stockLogsCustomFrom = customFrom,
                stockLogsCustomTo = customTo
            )
        }
        loadStockLogs(reset = true)
    }

    fun onStockLogsBarcodeScanned(code: String) {
        val clean = code.trim()
        if (clean.isBlank()) return
        popOverlay()
        val match = (_uiState.value.catalogProducts + _uiState.value.posProducts + localStore.getCachedProducts())
            .firstOrNull { it.sku.equals(clean, ignoreCase = true) }
        _uiState.update { it.copy(stockLogsSearchQuery = clean) }
        if (match != null) {
            showToast("Menampilkan mutasi: ${match.name}", ToastType.SUCCESS)
        } else {
            showToast("Mencari SKU \"$clean\" di mutasi stok", ToastType.INFO)
        }
    }

    fun loadStockLogs(reset: Boolean, typeFilter: String = _uiState.value.stockLogsTypeFilter) {
        if (!isApiConfigured) return
        _uiState.update { it.copy(stockLogsTypeFilter = typeFilter) }
        val state = _uiState.value
        val offset = if (reset) 0 else state.stockLogs.size
        val (dateFrom, dateTo) = if (state.stockLogsViewMode == 0) {
            resolveStockDateRange(
                state.stockLogsDateFilter,
                state.stockLogsCustomFrom,
                state.stockLogsCustomTo
            )
        } else {
            "" to ""
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingStockLogs = reset && it.stockLogs.isEmpty()) }
            try {
                // Fetch all movement types (up to 250 per page) so daily summary rows compute
                // Saldo Awal, Sale, In, Out, Opname, and Saldo Akhir accurately without missing types.
                val res = repository.getStockLogs(
                    limit = 250,
                    offset = offset,
                    type = "",
                    dateFrom = dateFrom,
                    dateTo = dateTo
                )
                _uiState.update { curr ->
                    val merged = if (reset) res.items else (curr.stockLogs + res.items).distinctBy { it.id }
                    curr.copy(
                        stockLogs = merged,
                        stockLogsHasMore = res.hasMore,
                        isLoadingStockLogs = false
                    )
                }
            } catch (e: ApiException) {
                _uiState.update { it.copy(isLoadingStockLogs = false) }
                if (!e.isNetworkError && e.code != "AUTH") showToast(e.message, ToastType.ERROR)
            }
        }
    }

    // ==================== REPORTS & EXPENSES ====================

    fun updateReportDateFilter(
        filter: DateRangeFilter,
        customFrom: String = _uiState.value.reportCustomFrom,
        customTo: String = _uiState.value.reportCustomTo
    ) {
        _uiState.update {
            it.copy(
                reportDateFilter = filter,
                reportCustomFrom = customFrom,
                reportCustomTo = customTo
            )
        }
        loadDashboardSummary()
        loadExpenses(reset = true)
    }

    fun loadDashboardSummary() {
        if (!isApiConfigured) return
        val state = _uiState.value
        val (dateFrom, dateTo) = resolveDateRange(
            state.reportDateFilter,
            state.reportCustomFrom,
            state.reportCustomTo
        )
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingReports = true) }
            try {
                val summary = repository.getDashboardSummary(dateFrom, dateTo)
                _uiState.update { it.copy(dashboardSummary = summary, isLoadingReports = false) }
            } catch (e: ApiException) {
                _uiState.update { it.copy(isLoadingReports = false) }
                if (!e.isNetworkError && e.code != "AUTH") showToast(e.message, ToastType.ERROR)
            }
        }
    }

    fun loadExpenses(reset: Boolean) {
        if (!isApiConfigured) return
        val state = _uiState.value
        val offset = if (reset) 0 else state.expenses.size
        val (dateFrom, dateTo) = resolveDateRange(
            state.reportDateFilter,
            state.reportCustomFrom,
            state.reportCustomTo
        )
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingExpenses = reset && it.expenses.isEmpty()) }
            try {
                val res = repository.getExpenses(
                    limit = 30,
                    offset = offset,
                    dateFrom = dateFrom,
                    dateTo = dateTo
                )
                _uiState.update { curr ->
                    val pending = if (reset) curr.expenses.filter { it.isPendingSync } else emptyList()
                    val merged = if (reset) {
                        (pending + res.items).distinctBy { it.clientId ?: it.id }
                    } else {
                        (curr.expenses + res.items).distinctBy { it.clientId ?: it.id }
                    }
                    curr.copy(
                        expenses = merged,
                        expensesHasMore = res.hasMore,
                        isLoadingExpenses = false
                    )
                }
            } catch (e: ApiException) {
                _uiState.update { it.copy(isLoadingExpenses = false) }
                if (!e.isNetworkError && e.code != "AUTH") showToast(e.message, ToastType.ERROR)
            }
        }
    }

    fun saveExpense(id: String, expenseDate: String, category: String, description: String, amount: Double) {
        if (category.isBlank() || amount <= 0.0) {
            showToast("Kategori dan nominal pengeluaran wajib diisi.", ToastType.WARNING)
            return
        }
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingAction = true) }
            try {
                val (saved, queued) = repository.saveExpense(
                    id = id,
                    expenseDate = expenseDate.ifBlank { FormatUtils.todayApiDate() },
                    category = category,
                    description = description,
                    amount = amount,
                    isOnline = state.isOnline && isApiConfigured
                )
                _uiState.update { curr ->
                    val nextList = if (id.isBlank()) listOf(saved) + curr.expenses
                    else curr.expenses.map { if (it.id == saved.id) saved else it }
                    curr.copy(
                        isSubmittingAction = false,
                        expenses = nextList,
                        offlineQueue = localStore.getOfflineQueue()
                    )
                }
                popOverlay()
                showToast(
                    if (queued) "Pengeluaran masuk antrean offline." else "Pengeluaran berhasil dicatat.",
                    if (queued) ToastType.WARNING else ToastType.SUCCESS
                )
                if (!queued) loadDashboardSummary()
            } catch (e: ApiException) {
                _uiState.update { it.copy(isSubmittingAction = false) }
                showToast(e.message, ToastType.ERROR)
            }
        }
    }

    fun deleteExpense(expense: Expense) {
        val snapshot = _uiState.value.expenses
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSubmittingAction = true,
                    expenses = it.expenses.filterNot { e -> e.id == expense.id }
                )
            }
            try {
                repository.deleteExpense(expense.id)
                _uiState.update { it.copy(isSubmittingAction = false) }
                popOverlay()
                showToast("Pengeluaran dihapus.", ToastType.SUCCESS)
                loadDashboardSummary()
            } catch (e: ApiException) {
                _uiState.update { it.copy(isSubmittingAction = false, expenses = snapshot) }
                showToast(e.message, ToastType.ERROR)
            }
        }
    }

    // ==================== CUSTOMERS, USERS, SETTINGS ====================

    fun updateCustomerSearch(query: String) {
        _uiState.update { it.copy(customerSearchQuery = query) }
        loadCustomers(reset = true)
    }

    fun loadCustomers(reset: Boolean) {
        if (!isApiConfigured) return
        val state = _uiState.value
        val offset = if (reset) 0 else state.customers.size
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingCustomers = reset && it.customers.isEmpty()) }
            try {
                val res = repository.getCustomers(
                    limit = 40,
                    offset = offset,
                    keyword = state.customerSearchQuery
                )
                _uiState.update { curr ->
                    val merged = if (reset) res.items else (curr.customers + res.items).distinctBy { it.id }
                    curr.copy(
                        customers = merged,
                        customersHasMore = res.hasMore,
                        isLoadingCustomers = false
                    )
                }
            } catch (e: ApiException) {
                _uiState.update { it.copy(isLoadingCustomers = false) }
                if (!e.isNetworkError && e.code != "AUTH") showToast(e.message, ToastType.ERROR)
            }
        }
    }

    fun saveCustomer(id: String, name: String, phone: String, notes: String, selectForCart: Boolean = false) {
        if (name.isBlank()) {
            showToast("Nama pelanggan wajib diisi.", ToastType.WARNING)
            return
        }
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingAction = true) }
            try {
                val (saved, queued) = repository.saveCustomer(
                    id = id,
                    name = name,
                    phone = phone,
                    notes = notes,
                    isOnline = state.isOnline && isApiConfigured
                )
                _uiState.update { curr ->
                    val nextList = if (id.isBlank()) listOf(saved) + curr.customers
                    else curr.customers.map { if (it.id == saved.id) saved else it }
                    curr.copy(
                        isSubmittingAction = false,
                        customers = nextList,
                        selectedCustomer = if (selectForCart) saved else curr.selectedCustomer,
                        offlineQueue = localStore.getOfflineQueue()
                    )
                }
                popOverlay()
                showToast(
                    if (queued) "Pelanggan disimpan (antrean offline)." else "Data pelanggan disimpan.",
                    if (queued) ToastType.WARNING else ToastType.SUCCESS
                )
            } catch (e: ApiException) {
                _uiState.update { it.copy(isSubmittingAction = false) }
                showToast(e.message, ToastType.ERROR)
            }
        }
    }

    fun deleteCustomer(customer: Customer) {
        val snapshot = _uiState.value.customers
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSubmittingAction = true,
                    customers = it.customers.filterNot { c -> c.id == customer.id }
                )
            }
            try {
                repository.deleteCustomer(customer.id)
                _uiState.update { it.copy(isSubmittingAction = false) }
                popOverlay()
                showToast("Pelanggan dihapus.", ToastType.SUCCESS)
            } catch (e: ApiException) {
                _uiState.update { it.copy(isSubmittingAction = false, customers = snapshot) }
                showToast(e.message, ToastType.ERROR)
            }
        }
    }

    fun loadUsers() {
        if (!isApiConfigured) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingUsers = true) }
            try {
                val items = repository.getUsers()
                _uiState.update { it.copy(users = items, isLoadingUsers = false) }
            } catch (e: ApiException) {
                _uiState.update { it.copy(isLoadingUsers = false) }
                showToast(e.message, ToastType.ERROR)
            }
        }
    }

    fun saveUser(id: String, username: String, fullName: String, pin: String, role: String, isActive: Boolean) {
        if (username.isBlank() || fullName.isBlank()) {
            showToast("Username dan nama lengkap wajib diisi.", ToastType.WARNING)
            return
        }
        if (id.isBlank() && pin.length != 6) {
            showToast("PIN awal wajib 6 digit.", ToastType.WARNING)
            return
        }
        if (pin.isNotBlank() && pin.length != 6) {
            showToast("PIN harus 6 digit angka.", ToastType.WARNING)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingAction = true) }
            try {
                val saved = repository.saveUser(id, username, fullName, pin, role, isActive)
                _uiState.update { curr ->
                    val nextList = if (id.isBlank()) listOf(saved) + curr.users
                    else curr.users.map { if (it.id == saved.id) saved else it }
                    curr.copy(isSubmittingAction = false, users = nextList)
                }
                popOverlay()
                showToast("Akun pengguna disimpan.", ToastType.SUCCESS)
            } catch (e: ApiException) {
                _uiState.update { it.copy(isSubmittingAction = false) }
                showToast(e.message, ToastType.ERROR)
            }
        }
    }

    fun deleteUser(user: User) {
        val snapshot = _uiState.value.users
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSubmittingAction = true,
                    users = it.users.filterNot { u -> u.id == user.id }
                )
            }
            try {
                repository.deleteUser(user.id)
                _uiState.update { it.copy(isSubmittingAction = false) }
                popOverlay()
                showToast("Pengguna dihapus.", ToastType.SUCCESS)
            } catch (e: ApiException) {
                _uiState.update { it.copy(isSubmittingAction = false, users = snapshot) }
                showToast(e.message, ToastType.ERROR)
            }
        }
    }

    fun saveStoreSettings(settings: StoreSettings) {
        if (settings.storeName.isBlank()) {
            showToast("Nama toko wajib diisi.", ToastType.WARNING)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingAction = true) }
            try {
                val updated = repository.saveStoreSettings(settings)
                _uiState.update { it.copy(isSubmittingAction = false, storeSettings = updated) }
                popOverlay()
                showToast("Pengaturan toko disimpan.", ToastType.SUCCESS)
            } catch (e: ApiException) {
                _uiState.update { it.copy(isSubmittingAction = false) }
                showToast(e.message, ToastType.ERROR)
            }
        }
    }

    fun changePin(oldPin: String, newPin: String, confirmPin: String) {
        if (oldPin.length != 6 || newPin.length != 6) {
            showToast("PIN lama dan PIN baru harus 6 digit.", ToastType.WARNING)
            return
        }
        if (newPin != confirmPin) {
            showToast("Konfirmasi PIN baru tidak cocok.", ToastType.WARNING)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingAction = true) }
            try {
                repository.changePin(oldPin, newPin)
                _uiState.update { it.copy(isSubmittingAction = false) }
                popOverlay()
                showToast("PIN berhasil diperbarui.", ToastType.SUCCESS)
            } catch (e: ApiException) {
                _uiState.update { it.copy(isSubmittingAction = false) }
                showToast(e.message, ToastType.ERROR)
            }
        }
    }

    fun syncOfflineQueue(showResultToast: Boolean = true) {
        if (_uiState.value.isSyncing || !isApiConfigured) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true) }
            try {
                val res = repository.syncOfflineQueueAndUpdates()
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        offlineQueue = localStore.getOfflineQueue(),
                        storeSettings = localStore.getStoreSettings(),
                        posProducts = localStore.getCachedProducts(),
                        catalogProducts = localStore.getCachedProducts(),
                        customers = localStore.getCachedCustomers(),
                        transactions = localStore.getCachedTransactions(),
                        shifts = localStore.getCachedShifts(),
                        expenses = localStore.getCachedExpenses()
                    )
                }
                if (showResultToast) {
                    if (res.remainingCount == 0 && res.syncedCount > 0) {
                        showToast("${res.syncedCount} data offline berhasil disinkronkan.", ToastType.SUCCESS)
                    } else if (res.remainingCount > 0) {
                        showToast("Sebagian gagal sinkron (${res.remainingCount} tersisa).", ToastType.WARNING)
                    } else {
                        showToast("Semua data sudah sinkron.", ToastType.INFO)
                    }
                }
            } catch (e: ApiException) {
                _uiState.update { it.copy(isSyncing = false) }
                if (showResultToast && e.code != "AUTH") showToast(e.message, ToastType.ERROR)
            }
        }
    }

    private fun resolveDateRange(
        filter: DateRangeFilter,
        customFrom: String,
        customTo: String
    ): Pair<String, String> {
        return when (filter) {
            DateRangeFilter.TODAY -> FormatUtils.todayApiDate() to FormatUtils.todayApiDate()
            DateRangeFilter.LAST_7_DAYS -> FormatUtils.dateOffsetApiDate(6) to FormatUtils.todayApiDate()
            DateRangeFilter.THIS_MONTH -> FormatUtils.monthStartApiDate() to FormatUtils.todayApiDate()
            DateRangeFilter.CUSTOM -> {
                val from = customFrom.ifBlank { FormatUtils.todayApiDate() }
                val to = customTo.ifBlank { FormatUtils.todayApiDate() }
                from to to
            }
        }
    }

    private fun resolveStockDateRange(
        filter: StockDateFilter,
        customFrom: String,
        customTo: String
    ): Pair<String, String> {
        return when (filter) {
            StockDateFilter.ALL -> "" to ""
            StockDateFilter.TODAY -> FormatUtils.todayApiDate() to FormatUtils.todayApiDate()
            StockDateFilter.LAST_7_DAYS -> FormatUtils.dateOffsetApiDate(6) to FormatUtils.todayApiDate()
            StockDateFilter.THIS_MONTH -> FormatUtils.monthStartApiDate() to FormatUtils.todayApiDate()
            StockDateFilter.CUSTOM -> {
                val from = customFrom.ifBlank { FormatUtils.todayApiDate() }
                val to = customTo.ifBlank { FormatUtils.todayApiDate() }
                from to to
            }
        }
    }

    // ==================== BLUETOOTH THERMAL PRINTER ====================

    fun refreshPairedBluetoothPrinters() {
        val devices = BluetoothPrinterManager.getPairedDevices(getApplication())
        _uiState.update { it.copy(pairedBluetoothDevices = devices) }
    }

    fun selectBluetoothPrinter(device: BluetoothPrinterDevice) {
        val updated = _uiState.value.bluetoothPrinterConfig.copy(
            deviceName = device.name,
            deviceAddress = device.address
        )
        localStore.saveBluetoothPrinterConfig(updated)
        _uiState.update { it.copy(bluetoothPrinterConfig = updated) }
        showToast("Printer terhubung: ${device.name}", ToastType.SUCCESS)
    }

    fun disconnectBluetoothPrinter() {
        val updated = _uiState.value.bluetoothPrinterConfig.copy(
            deviceName = "",
            deviceAddress = ""
        )
        localStore.saveBluetoothPrinterConfig(updated)
        _uiState.update { it.copy(bluetoothPrinterConfig = updated) }
        showToast("Koneksi printer Bluetooth diputus.", ToastType.INFO)
    }

    fun updateBluetoothPaperWidth(widthMm: Int) {
        val updated = _uiState.value.bluetoothPrinterConfig.copy(paperWidthMm = widthMm)
        localStore.saveBluetoothPrinterConfig(updated)
        _uiState.update { it.copy(bluetoothPrinterConfig = updated) }
    }

    fun updateBluetoothAutoPrint(enabled: Boolean) {
        val updated = _uiState.value.bluetoothPrinterConfig.copy(autoPrintOnPayment = enabled)
        localStore.saveBluetoothPrinterConfig(updated)
        _uiState.update { it.copy(bluetoothPrinterConfig = updated) }
    }

    fun testPrintBluetooth() {
        val state = _uiState.value
        if (state.isPrintingBluetooth) return
        viewModelScope.launch {
            _uiState.update { it.copy(isPrintingBluetooth = true) }
            val result = BluetoothPrinterManager.printTestSlip(
                context = getApplication(),
                config = state.bluetoothPrinterConfig,
                settings = state.storeSettings
            )
            _uiState.update { it.copy(isPrintingBluetooth = false) }
            result.onSuccess {
                showToast("Tes cetak Bluetooth berhasil!", ToastType.SUCCESS)
            }.onFailure { err ->
                showToast(err.message ?: "Gagal tes cetak Bluetooth.", ToastType.ERROR)
            }
        }
    }

    fun printTransactionBluetooth(tx: Transaction, silentIfNotConnected: Boolean = false) {
        val state = _uiState.value
        if (!state.bluetoothPrinterConfig.isConnected) {
            if (!silentIfNotConnected) {
                showToast("Hubungkan printer Bluetooth terlebih dahulu.", ToastType.WARNING)
                pushOverlay(PosOverlay.BluetoothPrinterSheet)
            }
            return
        }
        if (state.isPrintingBluetooth) return
        viewModelScope.launch {
            _uiState.update { it.copy(isPrintingBluetooth = true) }
            val result = BluetoothPrinterManager.printReceipt(
                context = getApplication(),
                config = state.bluetoothPrinterConfig,
                tx = tx,
                settings = state.storeSettings
            )
            _uiState.update { it.copy(isPrintingBluetooth = false) }
            result.onSuccess {
                showToast("Struk dicetak ke ${state.bluetoothPrinterConfig.deviceName}.", ToastType.SUCCESS)
            }.onFailure { err ->
                showToast(err.message ?: "Gagal mencetak ke printer Bluetooth.", ToastType.ERROR)
            }
        }
    }

    fun printShiftReportBluetooth(shift: Shift, silentIfNotConnected: Boolean = false) {
        val state = _uiState.value
        if (!state.bluetoothPrinterConfig.isConnected) {
            if (!silentIfNotConnected) {
                showToast("Hubungkan printer Bluetooth terlebih dahulu.", ToastType.WARNING)
                pushOverlay(PosOverlay.BluetoothPrinterSheet)
            }
            return
        }
        if (state.isPrintingBluetooth) return
        viewModelScope.launch {
            _uiState.update { it.copy(isPrintingBluetooth = true) }
            val result = BluetoothPrinterManager.printShiftReport(
                context = getApplication(),
                config = state.bluetoothPrinterConfig,
                shift = shift,
                settings = state.storeSettings
            )
            _uiState.update { it.copy(isPrintingBluetooth = false) }
            result.onSuccess {
                showToast("Laporan tutup shift dicetak ke ${state.bluetoothPrinterConfig.deviceName}.", ToastType.SUCCESS)
            }.onFailure { err ->
                showToast(err.message ?: "Gagal mencetak laporan shift ke printer Bluetooth.", ToastType.ERROR)
            }
        }
    }

    // ==================== EXPORT LAPORAN ====================

    fun exportReport(
        reportType: ExportReportType,
        format: ExportFileFormat,
        dateFilter: DateRangeFilter,
        customFrom: String,
        customTo: String,
        onReady: (File, ExportFileFormat) -> Unit
    ) {
        val state = _uiState.value
        if (state.isExportingReport) return

        val (dateFrom, dateTo) = resolveDateRange(dateFilter, customFrom, customTo)
        val periodLabel = if (!reportType.usesDateRange) {
            "Snapshot Saat Ini (${FormatUtils.apiDateToDisplay(FormatUtils.todayApiDate())})"
        } else if (dateFrom == dateTo) {
            FormatUtils.apiDateToDisplay(dateFrom)
        } else {
            "${FormatUtils.apiDateToDisplay(dateFrom)} - ${FormatUtils.apiDateToDisplay(dateTo)}"
        }
        val dateSuffix = if (!reportType.usesDateRange) {
            FormatUtils.todayApiDate()
        } else if (dateFrom == dateTo) {
            dateFrom
        } else {
            "${dateFrom}_sd_$dateTo"
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isExportingReport = true) }
            try {
                val doc = buildExportDocument(
                    reportType = reportType,
                    dateFrom = dateFrom,
                    dateTo = dateTo,
                    periodLabel = periodLabel,
                    state = state
                )
                val file = withContext(Dispatchers.IO) {
                    ReportExporter.generateExportFile(
                        context = getApplication(),
                        doc = doc,
                        format = format,
                        dateSuffix = dateSuffix
                    )
                }
                _uiState.update { it.copy(isExportingReport = false) }
                onReady(file, format)
            } catch (e: ApiException) {
                _uiState.update { it.copy(isExportingReport = false) }
                showToast(e.message, ToastType.ERROR)
            } catch (t: Throwable) {
                _uiState.update { it.copy(isExportingReport = false) }
                showToast(t.message ?: "Gagal membuat file laporan.", ToastType.ERROR)
            }
        }
    }

    private suspend fun fetchAllTransactionsInRange(
        dateFrom: String,
        dateTo: String,
        state: PosUiState
    ): List<Transaction> {
        val canCallRemote = isApiConfigured && state.isOnline
        val fetched = if (canCallRemote) {
            val all = mutableListOf<Transaction>()
            var offset = 0
            while (all.size < 3000) {
                val res = repository.getTransactions(
                    limit = 200,
                    offset = offset,
                    dateFrom = dateFrom,
                    dateTo = dateTo
                )
                all.addAll(res.items)
                if (!res.hasMore || res.items.isEmpty()) break
                offset += res.items.size
            }
            all
        } else {
            localStore.getCachedTransactions()
        }
        val pendingLocal = state.transactions.filter { it.isPendingSync } +
            localStore.getCachedTransactions().filter { it.isPendingSync }
        return (pendingLocal + fetched)
            .distinctBy { it.clientId ?: it.id }
            .filter { tx ->
                val d = FormatUtils.toApiDateKey(tx.createdAt)
                d.length != 10 || (d >= dateFrom && d <= dateTo)
            }
            .sortedByDescending { it.createdAt }
    }

    private suspend fun fetchAllExpensesInRange(
        dateFrom: String,
        dateTo: String,
        state: PosUiState
    ): List<Expense> {
        val canCallRemote = isApiConfigured && state.isOnline
        val fetched = if (canCallRemote) {
            val all = mutableListOf<Expense>()
            var offset = 0
            while (all.size < 3000) {
                val res = repository.getExpenses(
                    limit = 200,
                    offset = offset,
                    dateFrom = dateFrom,
                    dateTo = dateTo
                )
                all.addAll(res.items)
                if (!res.hasMore || res.items.isEmpty()) break
                offset += res.items.size
            }
            all
        } else {
            localStore.getCachedExpenses()
        }
        val pendingLocal = state.expenses.filter { it.isPendingSync } +
            localStore.getCachedExpenses().filter { it.isPendingSync }
        return (pendingLocal + fetched)
            .distinctBy { it.clientId ?: it.id }
            .filter { exp ->
                val d = FormatUtils.toApiDateKey(exp.expenseDate.ifBlank { exp.createdAt })
                d.length != 10 || (d >= dateFrom && d <= dateTo)
            }
            .sortedByDescending { it.expenseDate.ifBlank { it.createdAt } }
    }

    private suspend fun fetchAllProducts(state: PosUiState): List<Product> {
        val canCallRemote = isApiConfigured && state.isOnline
        return if (canCallRemote) {
            val all = mutableListOf<Product>()
            var offset = 0
            while (all.size < 3000) {
                val res = repository.getProducts(limit = 200, offset = offset)
                all.addAll(res.items)
                if (!res.hasMore || res.items.isEmpty()) break
                offset += res.items.size
            }
            if (all.isNotEmpty()) all else (state.catalogProducts + state.posProducts).distinctBy { it.id }
        } else {
            (localStore.getCachedProducts() + state.catalogProducts + state.posProducts).distinctBy { it.id }
        }
    }

    private suspend fun fetchAllShiftsInRange(
        dateFrom: String,
        dateTo: String,
        state: PosUiState
    ): List<Shift> {
        val canCallRemote = isApiConfigured && state.isOnline
        val fetched = if (canCallRemote) {
            val all = mutableListOf<Shift>()
            var offset = 0
            while (all.size < 1000) {
                val res = repository.getShifts(limit = 100, offset = offset)
                all.addAll(res.items)
                if (!res.hasMore || res.items.isEmpty()) break
                offset += res.items.size
            }
            all
        } else {
            (listOfNotNull(state.activeShift) + state.shifts + localStore.getCachedShifts())
                .distinctBy { it.clientId ?: it.id }
        }
        return fetched.filter { shift ->
            val openedKey = FormatUtils.toApiDateKey(shift.openedAt)
            val closedKey = FormatUtils.toApiDateKey(shift.closedAt)
            (openedKey.length == 10 && openedKey >= dateFrom && openedKey <= dateTo) ||
                (closedKey.length == 10 && closedKey >= dateFrom && closedKey <= dateTo)
        }
    }

    private suspend fun fetchAllStockLogsInRange(
        dateFrom: String,
        dateTo: String,
        state: PosUiState
    ): List<StockLog> {
        val canCallRemote = isApiConfigured && state.isOnline
        val fetched = if (canCallRemote) {
            val all = mutableListOf<StockLog>()
            var offset = 0
            while (all.size < 3000) {
                val res = repository.getStockLogs(
                    limit = 250,
                    offset = offset,
                    dateFrom = dateFrom,
                    dateTo = dateTo
                )
                all.addAll(res.items)
                if (!res.hasMore || res.items.isEmpty()) break
                offset += res.items.size
            }
            all
        } else {
            state.stockLogs
        }
        return fetched.distinctBy { it.id }.filter { log ->
            val d = FormatUtils.toApiDateKey(log.createdAt)
            d.length != 10 || (d >= dateFrom && d <= dateTo)
        }
    }

    private suspend fun buildExportDocument(
        reportType: ExportReportType,
        dateFrom: String,
        dateTo: String,
        periodLabel: String,
        state: PosUiState
    ): ExportReportDocument {
        val storeName = state.storeSettings.storeName.ifBlank { "KasirPro POS" }
        val generatedAt = FormatUtils.formatMillisDisplay(System.currentTimeMillis())

        return when (reportType) {
            ExportReportType.SALES_DETAIL -> {
                val txs = fetchAllTransactionsInRange(dateFrom, dateTo, state)
                val completed = txs.filter { !it.status.equals("VOID", ignoreCase = true) }
                val productCostMap = (state.catalogProducts + state.posProducts + localStore.getCachedProducts())
                    .associate { it.id to it.costPrice }

                var totalQty = 0
                var totalSales = 0.0
                var totalHpp = 0.0
                var totalProfit = 0.0

                val rows = mutableListOf<List<ExportCell>>()
                completed.forEach { tx ->
                    val dt = FormatUtils.formatDateTimeDisplay(tx.createdAt)
                    val nota = tx.invoiceNumber.ifBlank { tx.id }
                    val cashier = tx.cashierName.ifBlank { "-" }
                    tx.items.forEach { item ->
                        val unitCost = if (item.costPrice > 0.0) item.costPrice else (productCostMap[item.productId] ?: 0.0)
                        val lineHpp = unitCost * item.qty
                        val lineProfit = item.subtotal - lineHpp
                        totalQty += item.qty
                        totalSales += item.subtotal
                        totalHpp += lineHpp
                        totalProfit += lineProfit

                        rows.add(
                            listOf(
                                ExportCell(dt),
                                ExportCell(nota),
                                ExportCell(cashier),
                                ExportCell(item.productName),
                                ExportCell(item.qty.toString(), numericValue = item.qty.toDouble()),
                                ExportCell(FormatUtils.formatRupiah(item.price), numericValue = item.price),
                                ExportCell(FormatUtils.formatRupiah(item.subtotal), numericValue = item.subtotal),
                                ExportCell(FormatUtils.formatRupiah(lineHpp), numericValue = lineHpp),
                                ExportCell(FormatUtils.formatRupiah(lineProfit), numericValue = lineProfit),
                                ExportCell(tx.paymentMethod)
                            )
                        )
                    }
                }
                if (rows.isNotEmpty()) {
                    rows.add(
                        listOf(
                            ExportCell("TOTAL", isBold = true),
                            ExportCell("", isBold = true),
                            ExportCell("", isBold = true),
                            ExportCell("${rows.size} baris", isBold = true),
                            ExportCell(totalQty.toString(), numericValue = totalQty.toDouble(), isBold = true),
                            ExportCell("", isBold = true),
                            ExportCell(FormatUtils.formatRupiah(totalSales), numericValue = totalSales, isBold = true),
                            ExportCell(FormatUtils.formatRupiah(totalHpp), numericValue = totalHpp, isBold = true),
                            ExportCell(FormatUtils.formatRupiah(totalProfit), numericValue = totalProfit, isBold = true),
                            ExportCell("", isBold = true)
                        )
                    )
                }

                ExportReportDocument(
                    fileNamePrefix = "Laporan_Detail_Penjualan",
                    title = reportType.title,
                    storeName = storeName,
                    periodLabel = periodLabel,
                    generatedAt = generatedAt,
                    summaryRows = listOf(
                        "Jumlah Transaksi Selesai" to "${completed.size}",
                        "Total Qty Terjual" to "$totalQty",
                        "Total Penjualan Item" to FormatUtils.formatRupiah(totalSales),
                        "Total HPP" to FormatUtils.formatRupiah(totalHpp),
                        "Estimasi Laba Item" to FormatUtils.formatRupiah(totalProfit)
                    ),
                    sections = listOf(
                        ExportTableSection(
                            title = "Rincian Penjualan Item",
                            headers = listOf("Waktu", "No. Nota", "Kasir", "Produk", "Qty", "Harga", "Subtotal", "HPP", "Laba", "Metode"),
                            columnWeights = listOf(1.4f, 1.4f, 1.1f, 2.0f, 0.7f, 1.1f, 1.2f, 1.1f, 1.1f, 0.9f),
                            rightAlignedCols = setOf(4, 5, 6, 7, 8),
                            rows = rows
                        )
                    )
                )
            }

            ExportReportType.FINANCIAL -> {
                val summary = if (isApiConfigured && state.isOnline) {
                    repository.getDashboardSummary(dateFrom, dateTo)
                } else {
                    state.dashboardSummary ?: DashboardSummary()
                }
                val expenses = fetchAllExpensesInRange(dateFrom, dateTo, state)

                val paymentRows = summary.paymentBreakdown.map { pb ->
                    listOf(
                        ExportCell(pb.method),
                        ExportCell(pb.count.toString(), numericValue = pb.count.toDouble()),
                        ExportCell(FormatUtils.formatRupiah(pb.amount), numericValue = pb.amount)
                    )
                }
                val topProductRows = summary.topProducts.take(10).mapIndexed { idx, tp ->
                    listOf(
                        ExportCell("${idx + 1}", numericValue = (idx + 1).toDouble()),
                        ExportCell(tp.name),
                        ExportCell(tp.qtySold.toString(), numericValue = tp.qtySold.toDouble()),
                        ExportCell(tp.transactionCount.toString(), numericValue = tp.transactionCount.toDouble()),
                        ExportCell(FormatUtils.formatRupiah(tp.revenue), numericValue = tp.revenue)
                    )
                }
                val expenseRows = expenses.map { exp ->
                    listOf(
                        ExportCell(FormatUtils.apiDateToDisplay(exp.expenseDate.ifBlank { FormatUtils.toApiDateKey(exp.createdAt) })),
                        ExportCell(exp.category),
                        ExportCell(exp.description.ifBlank { "-" }),
                        ExportCell(FormatUtils.formatRupiah(exp.amount), numericValue = exp.amount)
                    )
                }.toMutableList()
                if (expenses.isNotEmpty()) {
                    val expTotal = expenses.sumOf { it.amount }
                    expenseRows.add(
                        listOf(
                            ExportCell("TOTAL PENGELUARAN", isBold = true),
                            ExportCell("", isBold = true),
                            ExportCell("${expenses.size} item", isBold = true),
                            ExportCell(FormatUtils.formatRupiah(expTotal), numericValue = expTotal, isBold = true)
                        )
                    )
                }

                ExportReportDocument(
                    fileNamePrefix = "Laporan_Keuangan",
                    title = reportType.title,
                    storeName = storeName,
                    periodLabel = periodLabel,
                    generatedAt = generatedAt,
                    summaryRows = listOf(
                        "Total Omzet" to FormatUtils.formatRupiah(summary.totalRevenue),
                        "Jumlah Transaksi" to "${summary.transactionCount}",
                        "Rata-rata Belanja" to FormatUtils.formatRupiah(summary.avgBasketSize),
                        "Total HPP" to FormatUtils.formatRupiah(summary.totalCost),
                        "Laba Kotor" to FormatUtils.formatRupiah(summary.grossProfit),
                        "Total Pengeluaran" to FormatUtils.formatRupiah(summary.totalExpenses),
                        "Laba Bersih" to FormatUtils.formatRupiah(summary.netProfit)
                    ),
                    sections = buildList {
                        add(
                            ExportTableSection(
                                title = "Ringkasan Keuangan",
                                headers = listOf("Komponen Keuangan", "Nilai"),
                                columnWeights = listOf(2.2f, 1.5f),
                                rightAlignedCols = setOf(1),
                                rows = listOf(
                                    listOf(ExportCell("Total Omzet"), ExportCell(FormatUtils.formatRupiah(summary.totalRevenue), numericValue = summary.totalRevenue)),
                                    listOf(ExportCell("Jumlah Transaksi"), ExportCell("${summary.transactionCount}", numericValue = summary.transactionCount.toDouble())),
                                    listOf(ExportCell("Rata-rata Belanja"), ExportCell(FormatUtils.formatRupiah(summary.avgBasketSize), numericValue = summary.avgBasketSize)),
                                    listOf(ExportCell("Total HPP"), ExportCell(FormatUtils.formatRupiah(summary.totalCost), numericValue = summary.totalCost)),
                                    listOf(ExportCell("Laba Kotor"), ExportCell(FormatUtils.formatRupiah(summary.grossProfit), numericValue = summary.grossProfit)),
                                    listOf(ExportCell("Total Pengeluaran"), ExportCell(FormatUtils.formatRupiah(summary.totalExpenses), numericValue = summary.totalExpenses)),
                                    listOf(ExportCell("Laba Bersih", isBold = true), ExportCell(FormatUtils.formatRupiah(summary.netProfit), numericValue = summary.netProfit, isBold = true))
                                )
                            )
                        )
                        if (paymentRows.isNotEmpty()) {
                            add(
                                ExportTableSection(
                                    title = "Rincian Metode Pembayaran",
                                    headers = listOf("Metode", "Transaksi", "Nominal"),
                                    columnWeights = listOf(1.5f, 1f, 1.5f),
                                    rightAlignedCols = setOf(1, 2),
                                    rows = paymentRows
                                )
                            )
                        }
                        if (topProductRows.isNotEmpty()) {
                            add(
                                ExportTableSection(
                                    title = "Top 10 Produk Terlaris",
                                    headers = listOf("No", "Produk", "Qty Terjual", "Jml Struk", "Total Rupiah"),
                                    columnWeights = listOf(0.5f, 2.2f, 1f, 1f, 1.4f),
                                    rightAlignedCols = setOf(0, 2, 3, 4),
                                    rows = topProductRows
                                )
                            )
                        }
                        if (expenseRows.isNotEmpty()) {
                            add(
                                ExportTableSection(
                                    title = "Rincian Pengeluaran",
                                    headers = listOf("Tanggal", "Kategori", "Deskripsi", "Nominal"),
                                    columnWeights = listOf(1.1f, 1.2f, 2.2f, 1.2f),
                                    rightAlignedCols = setOf(3),
                                    rows = expenseRows
                                )
                            )
                        }
                    }
                )
            }

            ExportReportType.TRANSACTIONS -> {
                val txs = fetchAllTransactionsInRange(dateFrom, dateTo, state)
                val completed = txs.filter { !it.status.equals("VOID", ignoreCase = true) }
                val totalOmzet = completed.sumOf { it.grandTotal }
                val totalDiscount = completed.sumOf { it.discountAmount }
                val totalTax = completed.sumOf { it.taxAmount }

                val rows = txs.map { tx ->
                    listOf(
                        ExportCell(FormatUtils.formatDateTimeDisplay(tx.createdAt)),
                        ExportCell(tx.invoiceNumber.ifBlank { tx.id }),
                        ExportCell(tx.cashierName.ifBlank { "-" }),
                        ExportCell(tx.customerName.ifBlank { "Umum" }),
                        ExportCell(tx.items.sumOf { it.qty }.toString(), numericValue = tx.items.sumOf { it.qty }.toDouble()),
                        ExportCell(FormatUtils.formatRupiah(tx.subtotal), numericValue = tx.subtotal),
                        ExportCell(FormatUtils.formatRupiah(tx.discountAmount), numericValue = tx.discountAmount),
                        ExportCell(FormatUtils.formatRupiah(tx.taxAmount), numericValue = tx.taxAmount),
                        ExportCell(FormatUtils.formatRupiah(tx.grandTotal), numericValue = tx.grandTotal),
                        ExportCell(tx.paymentMethod),
                        ExportCell(tx.status)
                    )
                }.toMutableList()
                if (rows.isNotEmpty()) {
                    rows.add(
                        listOf(
                            ExportCell("TOTAL (COMPLETED)", isBold = true),
                            ExportCell("", isBold = true),
                            ExportCell("", isBold = true),
                            ExportCell("${completed.size} nota", isBold = true),
                            ExportCell(completed.sumOf { t -> t.items.sumOf { it.qty } }.toString(), numericValue = completed.sumOf { t -> t.items.sumOf { it.qty } }.toDouble(), isBold = true),
                            ExportCell(FormatUtils.formatRupiah(completed.sumOf { it.subtotal }), numericValue = completed.sumOf { it.subtotal }, isBold = true),
                            ExportCell(FormatUtils.formatRupiah(totalDiscount), numericValue = totalDiscount, isBold = true),
                            ExportCell(FormatUtils.formatRupiah(totalTax), numericValue = totalTax, isBold = true),
                            ExportCell(FormatUtils.formatRupiah(totalOmzet), numericValue = totalOmzet, isBold = true),
                            ExportCell("", isBold = true),
                            ExportCell("", isBold = true)
                        )
                    )
                }

                ExportReportDocument(
                    fileNamePrefix = "Laporan_Transaksi",
                    title = reportType.title,
                    storeName = storeName,
                    periodLabel = periodLabel,
                    generatedAt = generatedAt,
                    summaryRows = listOf(
                        "Total Nota (Semua Status)" to "${txs.size}",
                        "Nota Selesai (COMPLETED)" to "${completed.size}",
                        "Nota VOID" to "${txs.size - completed.size}",
                        "Total Diskon" to FormatUtils.formatRupiah(totalDiscount),
                        "Total Pajak" to FormatUtils.formatRupiah(totalTax),
                        "Total Omzet Bersih" to FormatUtils.formatRupiah(totalOmzet)
                    ),
                    sections = listOf(
                        ExportTableSection(
                            title = "Daftar Transaksi",
                            headers = listOf("Waktu", "No. Nota", "Kasir", "Pelanggan", "Qty", "Subtotal", "Diskon", "Pajak", "Total", "Metode", "Status"),
                            columnWeights = listOf(1.3f, 1.3f, 1.0f, 1.1f, 0.6f, 1.0f, 0.9f, 0.9f, 1.1f, 0.9f, 0.9f),
                            rightAlignedCols = setOf(4, 5, 6, 7, 8),
                            rows = rows
                        )
                    )
                )
            }

            ExportReportType.CASHIER_SALES -> {
                val txs = fetchAllTransactionsInRange(dateFrom, dateTo, state)
                val shifts = fetchAllShiftsInRange(dateFrom, dateTo, state)

                data class CashierAgg(
                    val cashier: String,
                    var completedCount: Int = 0,
                    var voidCount: Int = 0,
                    var cashSales: Double = 0.0,
                    var nonCashSales: Double = 0.0,
                    var totalSales: Double = 0.0
                )
                val map = linkedMapOf<String, CashierAgg>()
                txs.forEach { tx ->
                    val name = tx.cashierName.ifBlank { "Kasir" }
                    val agg = map.getOrPut(name) { CashierAgg(name) }
                    if (tx.status.equals("VOID", ignoreCase = true)) {
                        agg.voidCount++
                    } else {
                        agg.completedCount++
                        agg.totalSales += tx.grandTotal
                        if (tx.paymentMethod.equals("TUNAI", ignoreCase = true)) {
                            agg.cashSales += tx.grandTotal
                        } else {
                            agg.nonCashSales += tx.grandTotal
                        }
                    }
                }
                val shiftCountByCashier = shifts.groupBy { it.cashierName.ifBlank { "Kasir" } }
                    .mapValues { it.value.size }
                shiftCountByCashier.keys.forEach { name ->
                    if (!map.containsKey(name)) map[name] = CashierAgg(name)
                }

                val cashierRows = map.values.sortedByDescending { it.totalSales }.map { agg ->
                    val sCount = shiftCountByCashier[agg.cashier] ?: 0
                    listOf(
                        ExportCell(agg.cashier),
                        ExportCell(sCount.toString(), numericValue = sCount.toDouble()),
                        ExportCell(agg.completedCount.toString(), numericValue = agg.completedCount.toDouble()),
                        ExportCell(agg.voidCount.toString(), numericValue = agg.voidCount.toDouble()),
                        ExportCell(FormatUtils.formatRupiah(agg.cashSales), numericValue = agg.cashSales),
                        ExportCell(FormatUtils.formatRupiah(agg.nonCashSales), numericValue = agg.nonCashSales),
                        ExportCell(FormatUtils.formatRupiah(agg.totalSales), numericValue = agg.totalSales)
                    )
                }.toMutableList()

                val grandCash = map.values.sumOf { it.cashSales }
                val grandNonCash = map.values.sumOf { it.nonCashSales }
                val grandTotal = map.values.sumOf { it.totalSales }
                val grandTrx = map.values.sumOf { it.completedCount }
                val grandVoid = map.values.sumOf { it.voidCount }

                if (cashierRows.isNotEmpty()) {
                    cashierRows.add(
                        listOf(
                            ExportCell("TOTAL", isBold = true),
                            ExportCell(shifts.size.toString(), numericValue = shifts.size.toDouble(), isBold = true),
                            ExportCell(grandTrx.toString(), numericValue = grandTrx.toDouble(), isBold = true),
                            ExportCell(grandVoid.toString(), numericValue = grandVoid.toDouble(), isBold = true),
                            ExportCell(FormatUtils.formatRupiah(grandCash), numericValue = grandCash, isBold = true),
                            ExportCell(FormatUtils.formatRupiah(grandNonCash), numericValue = grandNonCash, isBold = true),
                            ExportCell(FormatUtils.formatRupiah(grandTotal), numericValue = grandTotal, isBold = true)
                        )
                    )
                }

                val shiftRows = shifts.map { s ->
                    listOf(
                        ExportCell(s.cashierName.ifBlank { "Kasir" }),
                        ExportCell(FormatUtils.formatDateTimeDisplay(s.openedAt)),
                        ExportCell(FormatUtils.formatDateTimeDisplay(s.closedAt)),
                        ExportCell(s.status),
                        ExportCell(FormatUtils.formatRupiah(s.openingCash), numericValue = s.openingCash),
                        ExportCell(s.transactionCount.toString(), numericValue = s.transactionCount.toDouble()),
                        ExportCell(FormatUtils.formatRupiah(s.cashSales), numericValue = s.cashSales),
                        ExportCell(FormatUtils.formatRupiah(s.nonCashSales), numericValue = s.nonCashSales),
                        ExportCell(FormatUtils.formatRupiah(s.totalSales), numericValue = s.totalSales),
                        ExportCell(FormatUtils.formatRupiah(s.actualCash), numericValue = s.actualCash),
                        ExportCell(FormatUtils.formatRupiah(s.cashDifference), numericValue = s.cashDifference)
                    )
                }

                ExportReportDocument(
                    fileNamePrefix = "Laporan_Penjualan_Kasir",
                    title = reportType.title,
                    storeName = storeName,
                    periodLabel = periodLabel,
                    generatedAt = generatedAt,
                    summaryRows = listOf(
                        "Jumlah Kasir Aktif" to "${map.size}",
                        "Total Transaksi Selesai" to "$grandTrx",
                        "Penjualan Tunai" to FormatUtils.formatRupiah(grandCash),
                        "Penjualan Non-Tunai" to FormatUtils.formatRupiah(grandNonCash),
                        "Total Omzet Kasir" to FormatUtils.formatRupiah(grandTotal)
                    ),
                    sections = buildList {
                        add(
                            ExportTableSection(
                                title = "Rekap Penjualan per Kasir",
                                headers = listOf("Kasir", "Shift", "Trx Selesai", "Void", "Tunai", "Non-Tunai", "Total Omzet"),
                                columnWeights = listOf(1.6f, 0.7f, 0.9f, 0.7f, 1.3f, 1.3f, 1.4f),
                                rightAlignedCols = setOf(1, 2, 3, 4, 5, 6),
                                rows = cashierRows
                            )
                        )
                        if (shiftRows.isNotEmpty()) {
                            add(
                                ExportTableSection(
                                    title = "Rincian Shift Kasir",
                                    headers = listOf("Kasir", "Dibuka", "Ditutup", "Status", "Modal", "Trx", "Tunai", "Non-Tunai", "Omzet", "Fisik", "Selisih"),
                                    columnWeights = listOf(1.1f, 1.2f, 1.2f, 0.8f, 1.0f, 0.6f, 1.0f, 1.0f, 1.1f, 1.0f, 1.0f),
                                    rightAlignedCols = setOf(4, 5, 6, 7, 8, 9, 10),
                                    rows = shiftRows
                                )
                            )
                        }
                    }
                )
            }

            ExportReportType.STOCK_MUTATION -> {
                val logs = fetchAllStockLogsInRange(dateFrom, dateTo, state)
                val products = fetchAllProducts(state)
                val skuMap = products.filter { it.id.isNotBlank() && it.sku.isNotBlank() }
                    .associate { it.id to it.sku }
                val dailyRows = buildDailyStockMutations(logs, skuMap)
                    .filter { it.date.length != 10 || (it.date >= dateFrom && it.date <= dateTo) }

                val rows = dailyRows.map { r ->
                    listOf(
                        ExportCell(r.date),
                        ExportCell(r.sku.ifBlank { r.productId }),
                        ExportCell(r.productName),
                        ExportCell(r.openingStock.toString(), numericValue = r.openingStock.toDouble()),
                        ExportCell(r.saleQty.toString(), numericValue = r.saleQty.toDouble()),
                        ExportCell(r.inQty.toString(), numericValue = r.inQty.toDouble()),
                        ExportCell(r.outQty.toString(), numericValue = r.outQty.toDouble()),
                        ExportCell(r.opnameQty.toString(), numericValue = r.opnameQty.toDouble()),
                        ExportCell(r.voidQty.toString(), numericValue = r.voidQty.toDouble()),
                        ExportCell(r.closingStock.toString(), numericValue = r.closingStock.toDouble(), isBold = true)
                    )
                }

                ExportReportDocument(
                    fileNamePrefix = "Laporan_Mutasi_Stok",
                    title = reportType.title,
                    storeName = storeName,
                    periodLabel = periodLabel,
                    generatedAt = generatedAt,
                    summaryRows = listOf(
                        "Jumlah Baris Mutasi Harian" to "${dailyRows.size}",
                        "Total Penjualan (Sale)" to "${dailyRows.sumOf { it.saleQty }}",
                        "Total Stok Masuk (In)" to "${dailyRows.sumOf { it.inQty }}",
                        "Total Stok Keluar (Out)" to "${dailyRows.sumOf { it.outQty }}",
                        "Total Selisih Opname" to "${dailyRows.sumOf { it.opnameQty }}"
                    ),
                    sections = listOf(
                        ExportTableSection(
                            title = "Tabel Mutasi Stok Harian",
                            headers = listOf("Tanggal", "SKU / ID", "Produk", "Awal", "Sale", "In", "Out", "Opname", "Void", "Akhir"),
                            columnWeights = listOf(1.1f, 1.3f, 2.2f, 0.8f, 0.7f, 0.7f, 0.7f, 0.8f, 0.7f, 0.8f),
                            rightAlignedCols = setOf(3, 4, 5, 6, 7, 8, 9),
                            rows = rows
                        )
                    )
                )
            }

            ExportReportType.PRODUCT_STOCK -> {
                val products = fetchAllProducts(state).sortedBy { it.name.lowercase() }
                val totalUnits = products.sumOf { it.stock }
                val totalAssetHpp = products.sumOf { it.stock * it.costPrice }
                val totalSellValue = products.sumOf { it.stock * it.sellPrice }
                val lowCount = products.count { it.isLowStock }

                val rows = products.map { p ->
                    val assetHpp = p.stock * p.costPrice
                    val status = if (p.isLowStock) "MENIPIS" else "AMAN"
                    listOf(
                        ExportCell(p.sku.ifBlank { p.id }),
                        ExportCell(p.name),
                        ExportCell(p.category.ifBlank { "Umum" }),
                        ExportCell(p.unit.ifBlank { "pcs" }),
                        ExportCell(FormatUtils.formatRupiah(p.costPrice), numericValue = p.costPrice),
                        ExportCell(FormatUtils.formatRupiah(p.sellPrice), numericValue = p.sellPrice),
                        ExportCell(p.stock.toString(), numericValue = p.stock.toDouble()),
                        ExportCell(p.minStock.toString(), numericValue = p.minStock.toDouble()),
                        ExportCell(FormatUtils.formatRupiah(assetHpp), numericValue = assetHpp),
                        ExportCell(status)
                    )
                }.toMutableList()
                if (rows.isNotEmpty()) {
                    rows.add(
                        listOf(
                            ExportCell("TOTAL", isBold = true),
                            ExportCell("${products.size} produk", isBold = true),
                            ExportCell("", isBold = true),
                            ExportCell("", isBold = true),
                            ExportCell("", isBold = true),
                            ExportCell("", isBold = true),
                            ExportCell(totalUnits.toString(), numericValue = totalUnits.toDouble(), isBold = true),
                            ExportCell("", isBold = true),
                            ExportCell(FormatUtils.formatRupiah(totalAssetHpp), numericValue = totalAssetHpp, isBold = true),
                            ExportCell("$lowCount menipis", isBold = true)
                        )
                    )
                }

                ExportReportDocument(
                    fileNamePrefix = "Laporan_Stok_Produk",
                    title = reportType.title,
                    storeName = storeName,
                    periodLabel = periodLabel,
                    generatedAt = generatedAt,
                    summaryRows = listOf(
                        "Total Produk" to "${products.size}",
                        "Produk Stok Menipis" to "$lowCount",
                        "Total Unit Tersedia" to "$totalUnits",
                        "Total Nilai Aset (HPP)" to FormatUtils.formatRupiah(totalAssetHpp),
                        "Potensi Nilai Jual" to FormatUtils.formatRupiah(totalSellValue)
                    ),
                    sections = listOf(
                        ExportTableSection(
                            title = "Daftar Stok & Nilai Aset Produk",
                            headers = listOf("SKU / ID", "Nama Produk", "Kategori", "Satuan", "HPP", "Harga Jual", "Stok", "Min", "Nilai HPP", "Status"),
                            columnWeights = listOf(1.2f, 2.0f, 1.0f, 0.7f, 1.0f, 1.0f, 0.7f, 0.6f, 1.2f, 0.9f),
                            rightAlignedCols = setOf(4, 5, 6, 7, 8),
                            rows = rows
                        )
                    )
                )
            }

            ExportReportType.EXPENSES -> {
                val expenses = fetchAllExpensesInRange(dateFrom, dateTo, state)
                val totalExp = expenses.sumOf { it.amount }
                val rows = expenses.map { e ->
                    listOf(
                        ExportCell(FormatUtils.apiDateToDisplay(e.expenseDate.ifBlank { FormatUtils.toApiDateKey(e.createdAt) })),
                        ExportCell(e.category),
                        ExportCell(e.description.ifBlank { "-" }),
                        ExportCell(e.createdBy.ifBlank { "-" }),
                        ExportCell(FormatUtils.formatRupiah(e.amount), numericValue = e.amount)
                    )
                }.toMutableList()
                if (rows.isNotEmpty()) {
                    rows.add(
                        listOf(
                            ExportCell("TOTAL", isBold = true),
                            ExportCell("", isBold = true),
                            ExportCell("${expenses.size} catatan", isBold = true),
                            ExportCell("", isBold = true),
                            ExportCell(FormatUtils.formatRupiah(totalExp), numericValue = totalExp, isBold = true)
                        )
                    )
                }

                ExportReportDocument(
                    fileNamePrefix = "Laporan_Pengeluaran",
                    title = reportType.title,
                    storeName = storeName,
                    periodLabel = periodLabel,
                    generatedAt = generatedAt,
                    summaryRows = listOf(
                        "Jumlah Catatan Pengeluaran" to "${expenses.size}",
                        "Total Pengeluaran" to FormatUtils.formatRupiah(totalExp)
                    ),
                    sections = listOf(
                        ExportTableSection(
                            title = "Daftar Pengeluaran Operasional",
                            headers = listOf("Tanggal", "Kategori", "Deskripsi", "Oleh", "Nominal"),
                            columnWeights = listOf(1.1f, 1.3f, 2.3f, 1.1f, 1.3f),
                            rightAlignedCols = setOf(4),
                            rows = rows
                        )
                    )
                )
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        connectivityObserver.unregister()
    }
}
