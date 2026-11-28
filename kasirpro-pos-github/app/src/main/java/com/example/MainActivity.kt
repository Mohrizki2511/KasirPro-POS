package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.MainTab
import com.example.data.model.ToastType
import com.example.ui.MainViewModel
import com.example.ui.PosOverlay
import com.example.ui.PosUiState
import com.example.ui.components.BarcodeScannerOverlay
import com.example.ui.components.ExportReportsModal
import com.example.ui.components.BluetoothPrinterModal
import com.example.ui.components.CustomConfirmDialog
import com.example.ui.components.LocalActivitySafeInsets
import com.example.ui.components.ReceiptModal
import com.example.ui.components.ToastHost
import com.example.ui.components.rememberActivitySafeInsets
import com.example.ui.screens.AdjustStockModal
import com.example.ui.screens.CartBottomSheet
import com.example.ui.screens.ChangePinModal
import com.example.ui.screens.CloseShiftModal
import com.example.ui.screens.CustomerFormModal
import com.example.ui.screens.ExpenseFormModal
import com.example.ui.screens.HoldBillsBottomSheet
import com.example.ui.screens.KonfigurasiScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.ManageUsersBottomSheet
import com.example.ui.screens.MoreScreen
import com.example.ui.screens.OpenShiftModal
import com.example.ui.screens.PosScreen
import com.example.ui.screens.ProductFormModal
import com.example.ui.screens.ProductsScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.ShiftDetailModal
import com.example.ui.screens.ShiftSummaryModal
import com.example.ui.screens.StoreSettingsModal
import com.example.ui.screens.TransactionDetailBottomSheet
import com.example.ui.screens.TransactionsScreen
import com.example.ui.screens.UserFormModal
import com.example.ui.screens.VoidTransactionModal
import com.example.ui.theme.BgPrimary
import com.example.ui.theme.BorderGlass
import com.example.ui.theme.KasirProTheme
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonGreenDim
import com.example.ui.theme.SurfaceGlass
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberBg

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            KasirProTheme {
                val viewModel: MainViewModel = viewModel()
                val state by viewModel.uiState.collectAsStateWithLifecycle()

                KasirProAppRoot(
                    state = state,
                    viewModel = viewModel
                )
            }
        }
    }
}

@Composable
private fun KasirProAppRoot(
    state: PosUiState,
    viewModel: MainViewModel
) {
    // Handle Android Back button: pop topmost overlay first; allow normal exit on main screen
    BackHandler(enabled = state.overlayStack.isNotEmpty() || (state.showConfigEditor && !state.isConfigMissing)) {
        if (state.overlayStack.isNotEmpty()) {
            viewModel.popOverlay()
        } else {
            viewModel.closeConfigEditorIfConfigured()
        }
    }

    val activitySafeInsets = rememberActivitySafeInsets()

    CompositionLocalProvider(LocalActivitySafeInsets provides activitySafeInsets) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BgPrimary)
        ) {
            when {
                state.showConfigEditor || (state.isConfigMissing && !state.bypassConfigPreview) -> {
                    KonfigurasiScreen(
                        initialUrl = state.configuredApiUrl,
                        isOnline = state.isOnline,
                        isChecking = state.isCheckingConfig,
                        configError = state.configError,
                        canReturnToLogin = !state.isConfigMissing,
                        onSaveAndConnect = { url -> viewModel.saveAndConnectApiUrl(url) },
                        onBackToLogin = { viewModel.closeConfigEditorIfConfigured() },
                        onPreviewUi = { viewModel.bypassConfigForPreview() }
                    )
                }

                !state.isLoggedIn -> {
                    LoginScreen(
                        isOnline = state.isOnline,
                        isLoggingIn = state.isLoggingIn,
                        loginError = state.loginError,
                        onLogin = { username, pin -> viewModel.login(username, pin) },
                        onOpenConfig = { viewModel.openConfigEditor() }
                    )
                }

                else -> {
                    MainAuthenticatedScaffold(state = state, viewModel = viewModel)
                }
            }

            // Render active topmost overlay
            state.overlayStack.lastOrNull()?.let { overlay ->
                OverlayRenderer(
                    overlay = overlay,
                    state = state,
                    viewModel = viewModel
                )
            }

            // Global Toast Host
            ToastHost(
                toasts = state.toasts,
                onDismiss = { viewModel.dismissToast(it) },
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    }
}

@Composable
private fun MainAuthenticatedScaffold(
    state: PosUiState,
    viewModel: MainViewModel
) {
    Scaffold(
        containerColor = BgPrimary,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            NavigationBar(
                containerColor = SurfaceGlass,
                contentColor = TextPrimary,
                windowInsets = NavigationBarDefaults.windowInsets,
                tonalElevation = 0.dp,
                modifier = Modifier.border(1.dp, BorderGlass)
            ) {
                MainTab.entries.forEach { tab ->
                    val selected = state.activeTab == tab
                    val (activeIcon, inactiveIcon) = when (tab) {
                        MainTab.POS -> Icons.Rounded.PointOfSale to Icons.Outlined.PointOfSale
                        MainTab.TRANSACTIONS -> Icons.Rounded.ReceiptLong to Icons.Outlined.ReceiptLong
                        MainTab.PRODUCTS -> Icons.Rounded.Inventory2 to Icons.Outlined.Inventory2
                        MainTab.REPORTS -> Icons.Rounded.Analytics to Icons.Outlined.Analytics
                        MainTab.MORE -> Icons.Rounded.GridView to Icons.Outlined.GridView
                    }

                    NavigationBarItem(
                        selected = selected,
                        onClick = { viewModel.selectTab(tab) },
                        icon = {
                            if (tab == MainTab.MORE && state.offlineQueue.isNotEmpty()) {
                                BadgedBox(
                                    badge = {
                                        Badge(containerColor = WarningAmber, contentColor = BgPrimary) {
                                            Text("${state.offlineQueue.size}")
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (selected) activeIcon else inactiveIcon,
                                        contentDescription = tab.title
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = if (selected) activeIcon else inactiveIcon,
                                    contentDescription = tab.title
                                )
                            }
                        },
                        label = {
                            Text(
                                text = tab.title,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = NeonGreen,
                            selectedTextColor = NeonGreen,
                            indicatorColor = NeonGreenDim,
                            unselectedIconColor = TextMuted,
                            unselectedTextColor = TextMuted
                        ),
                        modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .displayCutoutPadding()
                .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal))
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
        ) {
            if (!state.versionMismatchWarning.isNullOrBlank()) {
                VersionMismatchBanner(
                    message = state.versionMismatchWarning,
                    onDismiss = { viewModel.dismissVersionWarning() }
                )
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (state.activeTab) {
                    MainTab.POS -> PosScreen(
                        state = state,
                        onSearchChange = { viewModel.onPosSearchChanged(it) },
                        onCategorySelect = { viewModel.onPosCategorySelected(it) },
                        onRefresh = { viewModel.loadPosProducts(reset = true, isRefresh = true) },
                        onLoadMore = { viewModel.loadPosProducts(reset = false) },
                        onProductTap = { viewModel.addToCart(it) },
                        onOpenOverlay = { viewModel.pushOverlay(it) }
                    )

                    MainTab.TRANSACTIONS -> TransactionsScreen(
                        state = state,
                        onUpdateFilters = { kw, st, df, cf, ct ->
                            viewModel.updateTxFilters(kw, st, df, cf, ct)
                        },
                        onRefresh = { viewModel.loadTransactions(reset = true, isRefresh = true) },
                        onLoadMore = { viewModel.loadTransactions(reset = false) },
                        onOpenOverlay = { viewModel.pushOverlay(it) }
                    )

                    MainTab.PRODUCTS -> ProductsScreen(
                        state = state,
                        onSelectSubTab = { viewModel.selectCatalogSubTab(it) },
                        onUpdateFilters = { kw, cat, low ->
                            viewModel.updateCatalogFilters(kw, cat, low)
                        },
                        onRefreshProducts = { viewModel.loadCatalogProducts(reset = true, isRefresh = true) },
                        onLoadMoreProducts = { viewModel.loadCatalogProducts(reset = false) },
                        onLoadStockLogs = { reset, type -> viewModel.loadStockLogs(reset, type) },
                        onUpdateStockLogsSearch = { viewModel.updateStockLogsSearch(it) },
                        onSelectStockLogsViewMode = { viewModel.selectStockLogsViewMode(it) },
                        onSelectStockLogsTypeFilter = { viewModel.selectStockLogsTypeFilter(it) },
                        onUpdateStockLogsDateFilter = { df, cf, ct ->
                            viewModel.updateStockLogsDateFilter(df, cf, ct)
                        },
                        onOpenOverlay = { viewModel.pushOverlay(it) }
                    )

                    MainTab.REPORTS -> ReportsScreen(
                        state = state,
                        onUpdateDateFilter = { df, cf, ct ->
                            viewModel.updateReportDateFilter(df, cf, ct)
                        },
                        onRefresh = {
                            viewModel.loadDashboardSummary()
                            viewModel.loadExpenses(reset = true)
                        },
                        onLoadMoreExpenses = { viewModel.loadExpenses(reset = false) },
                        onOpenOverlay = { viewModel.pushOverlay(it) }
                    )

                    MainTab.MORE -> MoreScreen(
                        state = state,
                        onCustomerSearch = { viewModel.updateCustomerSearch(it) },
                        onLoadMoreCustomers = { viewModel.loadCustomers(reset = false) },
                        onLoadMoreShifts = { viewModel.loadShifts(reset = false) },
                        onSyncNow = { viewModel.syncOfflineQueue(showResultToast = true) },
                        onOpenUsersManager = {
                            viewModel.loadUsers()
                            viewModel.pushOverlay(PosOverlay.ManageUsersSheet)
                        },
                        onOpenShiftDetail = { shift -> viewModel.openShiftDetail(shift) },
                        onOpenOverlay = { viewModel.pushOverlay(it) }
                    )
                }
            }
        }
    }
}

@Composable
private fun VersionMismatchBanner(message: String, onDismiss: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(WarningAmberBg)
            .border(1.dp, WarningAmber.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Warning,
            contentDescription = null,
            tint = WarningAmber,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Tutup peringatan",
                tint = WarningAmber,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun OverlayRenderer(
    overlay: PosOverlay,
    state: PosUiState,
    viewModel: MainViewModel
) {
    val isAdmin = state.currentUser?.isAdmin == true
    when (overlay) {
        is PosOverlay.CartSheet -> CartBottomSheet(
            state = state,
            onDismiss = { viewModel.popOverlay() },
            onUpdateQty = { id, delta -> viewModel.updateCartItemQty(id, delta) },
            onRemoveItem = { id -> viewModel.removeCartItem(id) },
            onSelectCustomer = { viewModel.selectCartCustomer(it) },
            onQuickAddCustomer = { viewModel.pushOverlay(PosOverlay.CustomerFormModal(null)) },
            onDiscountChange = { viewModel.updateCartDiscount(it) },
            onSelectPaymentMethod = { viewModel.selectPaymentMethod(it) },
            onAmountPaidChange = { viewModel.updateAmountPaid(it) },
            onExactCash = { viewModel.setExactCashAmount() },
            onNotesChange = { viewModel.updateCartNotes(it) },
            onHoldBill = { label -> viewModel.holdCurrentBill(label) },
            onProcessPayment = { viewModel.processPayment() }
        )

        is PosOverlay.HoldBillsSheet -> HoldBillsBottomSheet(
            holdBills = state.holdBills,
            onResume = { viewModel.resumeHoldBill(it) },
            onDelete = { viewModel.deleteHoldBill(it) },
            onDismiss = { viewModel.popOverlay() }
        )

        is PosOverlay.OpenShiftModal -> OpenShiftModal(
            isSubmitting = state.isSubmittingAction,
            onSubmit = { cash, notes -> viewModel.openShift(cash, notes) },
            onDismiss = { viewModel.popOverlay() }
        )

        is PosOverlay.CloseShiftModal -> CloseShiftModal(
            shift = overlay.shift,
            isSubmitting = state.isSubmittingAction,
            onConfirmClose = { actual, notes -> viewModel.closeShift(overlay.shift, actual, notes) },
            onDismiss = { viewModel.popOverlay() }
        )

        is PosOverlay.ShiftSummaryModal -> ShiftSummaryModal(
            closedShift = overlay.closedShift,
            bluetoothConfig = state.bluetoothPrinterConfig,
            isPrintingBluetooth = state.isPrintingBluetooth,
            onPrintBluetooth = { viewModel.printShiftReportBluetooth(overlay.closedShift) },
            onOpenBluetoothSettings = { viewModel.pushOverlay(PosOverlay.BluetoothPrinterSheet) },
            onDismiss = { viewModel.popOverlay() }
        )

        is PosOverlay.ShiftDetailModal -> ShiftDetailModal(
            shift = overlay.shift,
            transactions = state.selectedShiftTransactions,
            isLoadingTransactions = state.isLoadingShiftTransactions,
            bluetoothConfig = state.bluetoothPrinterConfig,
            isPrintingBluetooth = state.isPrintingBluetooth,
            onPrintBluetooth = { viewModel.printShiftReportBluetooth(overlay.shift) },
            onOpenBluetoothSettings = { viewModel.pushOverlay(PosOverlay.BluetoothPrinterSheet) },
            onTransactionClick = { tx -> viewModel.pushOverlay(PosOverlay.TransactionDetailSheet(tx)) },
            onDismiss = { viewModel.popOverlay() }
        )

        is PosOverlay.ReceiptModal -> ReceiptModal(
            transaction = overlay.transaction,
            storeSettings = state.storeSettings,
            bluetoothConfig = state.bluetoothPrinterConfig,
            isPrintingBluetooth = state.isPrintingBluetooth,
            onPrintBluetooth = { viewModel.printTransactionBluetooth(overlay.transaction) },
            onOpenBluetoothSettings = { viewModel.pushOverlay(PosOverlay.BluetoothPrinterSheet) },
            onSharedToast = { msg -> viewModel.showToast(msg, ToastType.SUCCESS) },
            onDismiss = { viewModel.popOverlay() }
        )

        is PosOverlay.TransactionDetailSheet -> TransactionDetailBottomSheet(
            tx = overlay.transaction,
            storeSettings = state.storeSettings,
            bluetoothConfig = state.bluetoothPrinterConfig,
            isPrintingBluetooth = state.isPrintingBluetooth,
            isAdmin = isAdmin,
            onPrintBluetooth = { viewModel.printTransactionBluetooth(overlay.transaction) },
            onOpenBluetoothSettings = { viewModel.pushOverlay(PosOverlay.BluetoothPrinterSheet) },
            onSharedToast = { msg -> viewModel.showToast(msg, ToastType.SUCCESS) },
            onVoidClick = { tx -> viewModel.pushOverlay(PosOverlay.VoidTransactionModal(tx)) },
            onDismiss = { viewModel.popOverlay() }
        )

        is PosOverlay.VoidTransactionModal -> VoidTransactionModal(
            tx = overlay.transaction,
            isSubmitting = state.isSubmittingAction,
            onConfirmVoid = { reason -> viewModel.voidTransaction(overlay.transaction, reason) },
            onDismiss = { viewModel.popOverlay() }
        )

        is PosOverlay.BarcodeScannerModal -> BarcodeScannerOverlay(
            onCodeScanned = { code -> viewModel.onBarcodeScanned(code) },
            onDismiss = { viewModel.popOverlay() }
        )

        is PosOverlay.StockLogsBarcodeScannerModal -> BarcodeScannerOverlay(
            onCodeScanned = { code -> viewModel.onStockLogsBarcodeScanned(code) },
            onDismiss = { viewModel.popOverlay() },
            manualSubmitLabel = "Cari"
        )

        is PosOverlay.ProductFormModal -> ProductFormModal(
            existing = overlay.product,
            isSubmitting = state.isSubmittingAction,
            onSave = { id, sku, name, cat, cost, sell, stock, min, unit, active ->
                viewModel.saveProduct(id, sku, name, cat, cost, sell, stock, min, unit, active)
            },
            onDismiss = { viewModel.popOverlay() }
        )

        is PosOverlay.AdjustStockModal -> AdjustStockModal(
            product = overlay.product,
            isSubmitting = state.isSubmittingAction,
            onSubmit = { type, qty, notes -> viewModel.adjustStock(overlay.product, type, qty, notes) },
            onDismiss = { viewModel.popOverlay() }
        )

        is PosOverlay.CustomerFormModal -> {
            val launchedFromCart = state.overlayStack.dropLast(1).lastOrNull() is PosOverlay.CartSheet
            CustomerFormModal(
                existing = overlay.customer,
                isSubmitting = state.isSubmittingAction,
                onSave = { id, name, phone, notes ->
                    viewModel.saveCustomer(id, name, phone, notes, selectForCart = launchedFromCart)
                },
                onDismiss = { viewModel.popOverlay() }
            )
        }

        is PosOverlay.ExpenseFormModal -> ExpenseFormModal(
            existing = overlay.expense,
            isSubmitting = state.isSubmittingAction,
            onSave = { id, date, cat, desc, amount ->
                viewModel.saveExpense(id, date, cat, desc, amount)
            },
            onDismiss = { viewModel.popOverlay() }
        )

        is PosOverlay.ManageUsersSheet -> ManageUsersBottomSheet(
            users = state.users,
            isLoading = state.isLoadingUsers,
            onAddUser = { viewModel.pushOverlay(PosOverlay.UserFormModal(null)) },
            onEditUser = { u -> viewModel.pushOverlay(PosOverlay.UserFormModal(u)) },
            onDeleteUser = { u -> viewModel.pushOverlay(PosOverlay.DeleteUserConfirm(u)) },
            onDismiss = { viewModel.popOverlay() }
        )

        is PosOverlay.UserFormModal -> UserFormModal(
            existing = overlay.user,
            isSubmitting = state.isSubmittingAction,
            onSave = { id, username, fullName, pin, role, active ->
                viewModel.saveUser(id, username, fullName, pin, role, active)
            },
            onDismiss = { viewModel.popOverlay() }
        )

        is PosOverlay.StoreSettingsModal -> StoreSettingsModal(
            current = state.storeSettings,
            isSubmitting = state.isSubmittingAction,
            onSave = { viewModel.saveStoreSettings(it) },
            onDismiss = { viewModel.popOverlay() }
        )

        is PosOverlay.ChangePinModal -> ChangePinModal(
            isSubmitting = state.isSubmittingAction,
            onSubmit = { oldPin, newPin, confirmPin ->
                viewModel.changePin(oldPin, newPin, confirmPin)
            },
            onDismiss = { viewModel.popOverlay() }
        )

        is PosOverlay.LogoutConfirmModal -> CustomConfirmDialog(
            title = "Keluar Aplikasi",
            message = "Apakah Anda yakin ingin keluar dari sesi kasir saat ini?",
            confirmText = "Ya, Keluar",
            isDanger = true,
            isLoading = state.isSubmittingAction,
            onConfirm = { viewModel.logout() },
            onDismiss = { viewModel.popOverlay() }
        )

        is PosOverlay.DeleteProductConfirm -> CustomConfirmDialog(
            title = "Hapus Produk",
            message = "Hapus produk \"${overlay.product.name}\" dari katalog?",
            confirmText = "Hapus",
            isDanger = true,
            isLoading = state.isSubmittingAction,
            onConfirm = { viewModel.deleteProduct(overlay.product) },
            onDismiss = { viewModel.popOverlay() }
        )

        is PosOverlay.DeleteCustomerConfirm -> CustomConfirmDialog(
            title = "Hapus Pelanggan",
            message = "Hapus data pelanggan \"${overlay.customer.name}\"?",
            confirmText = "Hapus",
            isDanger = true,
            isLoading = state.isSubmittingAction,
            onConfirm = { viewModel.deleteCustomer(overlay.customer) },
            onDismiss = { viewModel.popOverlay() }
        )

        is PosOverlay.DeleteExpenseConfirm -> CustomConfirmDialog(
            title = "Hapus Pengeluaran",
            message = "Hapus catatan pengeluaran \"${overlay.expense.category}\"?",
            confirmText = "Hapus",
            isDanger = true,
            isLoading = state.isSubmittingAction,
            onConfirm = { viewModel.deleteExpense(overlay.expense) },
            onDismiss = { viewModel.popOverlay() }
        )

        is PosOverlay.DeleteUserConfirm -> CustomConfirmDialog(
            title = "Hapus Pengguna",
            message = "Hapus akun \"${overlay.user.username}\"?",
            confirmText = "Hapus",
            isDanger = true,
            isLoading = state.isSubmittingAction,
            onConfirm = { viewModel.deleteUser(overlay.user) },
            onDismiss = { viewModel.popOverlay() }
        )

        is PosOverlay.BluetoothPrinterSheet -> BluetoothPrinterModal(
            config = state.bluetoothPrinterConfig,
            pairedDevices = state.pairedBluetoothDevices,
            isPrinting = state.isPrintingBluetooth,
            onRefreshDevices = { viewModel.refreshPairedBluetoothPrinters() },
            onSelectDevice = { device -> viewModel.selectBluetoothPrinter(device) },
            onDisconnect = { viewModel.disconnectBluetoothPrinter() },
            onSelectPaperWidth = { width -> viewModel.updateBluetoothPaperWidth(width) },
            onToggleAutoPrint = { enabled -> viewModel.updateBluetoothAutoPrint(enabled) },
            onTestPrint = { viewModel.testPrintBluetooth() },
            onDismiss = { viewModel.popOverlay() }
        )

        is PosOverlay.ExportReportsModal -> ExportReportsModal(
            isExporting = state.isExportingReport,
            onExport = { reportType, format, dateFilter, customFrom, customTo, onReady ->
                viewModel.exportReport(
                    reportType = reportType,
                    format = format,
                    dateFilter = dateFilter,
                    customFrom = customFrom,
                    customTo = customTo,
                    onReady = onReady
                )
            },
            onNotify = { msg, success ->
                viewModel.showToast(msg, if (success) ToastType.SUCCESS else ToastType.ERROR)
            },
            onDismiss = { viewModel.popOverlay() }
        )
    }
}
