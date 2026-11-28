package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import com.example.data.model.BluetoothPrinterConfig
import com.example.data.model.DateRangeFilter
import com.example.data.model.StoreSettings
import com.example.data.model.Transaction
import com.example.ui.PosOverlay
import com.example.ui.PosUiState
import com.example.ui.components.DangerButton
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassSecondaryButton
import com.example.ui.components.KasirModalDialog
import com.example.ui.components.KasirTextField
import com.example.ui.components.NeonPrimaryButton
import com.example.ui.components.SkeletonBox
import com.example.ui.components.StatusChip
import com.example.ui.components.safeSystemBarsWithImePadding
import com.example.ui.theme.BorderGlass
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DangerRedBg
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.InfoBlueBg
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonGreenBorder
import com.example.ui.theme.NeonGreenDim
import com.example.ui.theme.SurfaceGlass
import com.example.ui.theme.SurfaceGlassBright
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberBg
import com.example.util.FormatUtils
import com.example.util.ReceiptPrinter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(
    state: PosUiState,
    onUpdateFilters: (
        keyword: String,
        status: String,
        dateFilter: DateRangeFilter,
        customFrom: String,
        customTo: String
    ) -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenOverlay: (PosOverlay) -> Unit
) {
    var showDatePicker by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Riwayat Transaksi",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                if (state.txDateFilter == DateRangeFilter.CUSTOM && state.txCustomFrom.isNotBlank()) {
                    StatusChip(
                        text = "${FormatUtils.apiDateToDisplay(state.txCustomFrom)} - ${FormatUtils.apiDateToDisplay(state.txCustomTo)}",
                        color = InfoBlue,
                        bgColor = InfoBlueBg
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            KasirTextField(
                value = state.txSearchQuery,
                onValueChange = { kw ->
                    onUpdateFilters(kw, state.txStatusFilter, state.txDateFilter, state.txCustomFrom, state.txCustomTo)
                },
                label = "Cari no. nota atau pelanggan",
                placeholder = "INV-...",
                leadingIcon = Icons.Rounded.Search,
                trailingContent = if (state.txSearchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = {
                            onUpdateFilters("", state.txStatusFilter, state.txDateFilter, state.txCustomFrom, state.txCustomTo)
                        }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Bersihkan", tint = TextSecondary)
                        }
                    }
                } else null,
                testTag = "tx_search_input"
            )

            Spacer(Modifier.height(10.dp))

            // Status filter
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                listOf("" to "Semua", "COMPLETED" to "COMPLETED", "VOID" to "VOID").forEach { (code, label) ->
                    CategoryChip(
                        label = label,
                        selected = state.txStatusFilter == code,
                        onClick = {
                            onUpdateFilters(state.txSearchQuery, code, state.txDateFilter, state.txCustomFrom, state.txCustomTo)
                        }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Date range filter
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                DateRangeFilter.entries.forEach { df ->
                    CategoryChip(
                        label = if (df == DateRangeFilter.CUSTOM) "Pilih Tanggal" else df.label,
                        selected = state.txDateFilter == df,
                        onClick = {
                            if (df == DateRangeFilter.CUSTOM) {
                                showDatePicker = true
                            } else {
                                onUpdateFilters(state.txSearchQuery, state.txStatusFilter, df, state.txCustomFrom, state.txCustomTo)
                            }
                        }
                    )
                }
            }
        }

        PullToRefreshBox(
            isRefreshing = state.isRefreshingTransactions,
            onRefresh = onRefresh,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when {
                state.isLoadingTransactions -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(5) {
                            SkeletonBox(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(92.dp)
                            )
                        }
                    }
                }

                state.transactions.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    ) {
                        EmptyStateCard(
                            icon = Icons.Rounded.ReceiptLong,
                            title = "Belum Ada Transaksi",
                            subtitle = "Transaksi yang selesai akan tercatat di sini sesuai filter tanggal yang dipilih.",
                            actionLabel = "Muat Ulang",
                            onAction = onRefresh
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(state.transactions, key = { it.clientId ?: it.id }) { tx ->
                            TransactionCard(
                                tx = tx,
                                onClick = { onOpenOverlay(PosOverlay.TransactionDetailSheet(tx)) }
                            )
                        }
                        if (state.txHasMore) {
                            item {
                                GlassSecondaryButton(
                                    text = "Muat Lebih Banyak",
                                    onClick = onLoadMore,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDateRangePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            ),
            modifier = Modifier
                .safeSystemBarsWithImePadding()
                .padding(16.dp),
            confirmButton = {
                TextButton(onClick = {
                    val start = pickerState.selectedStartDateMillis?.let(FormatUtils::millisToApiDate)
                        ?: FormatUtils.todayApiDate()
                    val end = pickerState.selectedEndDateMillis?.let(FormatUtils::millisToApiDate)
                        ?: start
                    showDatePicker = false
                    onUpdateFilters(
                        state.txSearchQuery,
                        state.txStatusFilter,
                        DateRangeFilter.CUSTOM,
                        start,
                        end
                    )
                }) {
                    Text("Terapkan", color = NeonGreen)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Batal", color = TextSecondary)
                }
            }
        ) {
            DateRangePicker(
                state = pickerState,
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Icon(Icons.Rounded.DateRange, contentDescription = null, tint = NeonGreen)
                        Text(
                            text = " Pilih Rentang Tanggal",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            )
        }
    }
}

@Composable
private fun TransactionCard(tx: Transaction, onClick: () -> Unit) {
    val isVoid = tx.status.equals("VOID", ignoreCase = true)
    GlassCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tx.invoiceNumber.ifBlank { tx.id },
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = JetBrainsMono,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${FormatUtils.formatDateTimeDisplay(tx.createdAt)} • ${tx.cashierName.ifBlank { "-" }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (tx.isPendingSync) {
                    StatusChip("Offline", WarningAmber, WarningAmberBg)
                }
                StatusChip(
                    text = tx.status,
                    color = if (isVoid) DangerRed else NeonGreen,
                    bgColor = if (isVoid) DangerRedBg else NeonGreenDim
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = buildString {
                    append("${tx.items.sumOf { it.qty }} item")
                    if (tx.customerName.isNotBlank()) append(" • ${tx.customerName}")
                    append(" • ${tx.paymentMethod}")
                },
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = FormatUtils.formatRupiah(tx.grandTotal),
                style = MaterialTheme.typography.titleMedium,
                fontFamily = JetBrainsMono,
                color = if (isVoid) DangerRed else NeonGreen,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionDetailBottomSheet(
    tx: Transaction,
    storeSettings: StoreSettings,
    bluetoothConfig: BluetoothPrinterConfig,
    isPrintingBluetooth: Boolean,
    isAdmin: Boolean,
    onPrintBluetooth: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onSharedToast: (String) -> Unit,
    onVoidClick: (Transaction) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isVoid = tx.status.equals("VOID", ignoreCase = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceGlass,
        contentColor = TextPrimary,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .safeSystemBarsWithImePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text(
                        text = tx.invoiceNumber.ifBlank { tx.id },
                        style = MaterialTheme.typography.titleLarge,
                        fontFamily = JetBrainsMono,
                        color = TextPrimary
                    )
                    Text(
                        text = FormatUtils.formatDateTimeDisplay(tx.createdAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                StatusChip(
                    text = tx.status,
                    color = if (isVoid) DangerRed else NeonGreen,
                    bgColor = if (isVoid) DangerRedBg else NeonGreenDim
                )
            }

            if (isVoid && tx.voidReason.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Alasan Void: ${tx.voidReason}",
                    style = MaterialTheme.typography.bodySmall,
                    color = DangerRed
                )
            }

            Spacer(Modifier.height(12.dp))
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Kasir: ${tx.cashierName.ifBlank { "-" }}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                if (tx.customerName.isNotBlank()) {
                    Text(
                        text = "Pelanggan: ${tx.customerName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                HorizontalDivider(color = BorderGlass, modifier = Modifier.padding(vertical = 8.dp))
                tx.items.forEach { item ->
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.productName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "${item.qty} ${item.unit} x ${FormatUtils.formatRupiah(item.price)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = JetBrainsMono,
                                color = TextMuted
                            )
                        }
                        Text(
                            text = FormatUtils.formatRupiah(item.subtotal),
                            style = MaterialTheme.typography.bodyMedium,
                            fontFamily = JetBrainsMono,
                            color = TextPrimary
                        )
                    }
                }
                HorizontalDivider(color = BorderGlass, modifier = Modifier.padding(vertical = 8.dp))
                DetailRow("Subtotal", FormatUtils.formatRupiah(tx.subtotal))
                if (tx.discountAmount > 0.0) {
                    DetailRow("Diskon", "-${FormatUtils.formatRupiah(tx.discountAmount)}")
                }
                if (tx.taxAmount > 0.0) {
                    DetailRow("Pajak", FormatUtils.formatRupiah(tx.taxAmount))
                }
                DetailRow("Grand Total", FormatUtils.formatRupiah(tx.grandTotal), highlight = true)
                DetailRow("Bayar (${tx.paymentMethod})", FormatUtils.formatRupiah(tx.amountPaid))
                DetailRow("Kembalian", FormatUtils.formatRupiah(tx.changeAmount))
            }

            Spacer(Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (bluetoothConfig.isConnected) NeonGreenDim else SurfaceGlassBright)
                    .border(
                        1.dp,
                        if (bluetoothConfig.isConnected) NeonGreenBorder else BorderGlass,
                        RoundedCornerShape(12.dp)
                    )
                    .clickable { onOpenBluetoothSettings() }
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = if (bluetoothConfig.isConnected) Icons.Rounded.BluetoothConnected else Icons.Rounded.Bluetooth,
                        contentDescription = null,
                        tint = if (bluetoothConfig.isConnected) NeonGreen else TextSecondary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (bluetoothConfig.isConnected) {
                            "Printer BT: ${bluetoothConfig.deviceName} (${bluetoothConfig.paperWidthMm}mm)"
                        } else {
                            "Printer BT belum terhubung"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (bluetoothConfig.isConnected) NeonGreen else TextSecondary
                    )
                }
                Text(
                    text = "Atur",
                    style = MaterialTheme.typography.labelMedium,
                    color = NeonGreen,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(12.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                GlassSecondaryButton(
                    text = "Bagikan",
                    icon = Icons.Rounded.Share,
                    onClick = {
                        val shared = ReceiptPrinter.shareReceipt(context, tx, storeSettings)
                        onSharedToast(
                            if (shared) "Gambar struk siap dibagikan."
                            else "Gagal membuat gambar struk."
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
                NeonPrimaryButton(
                    text = if (isPrintingBluetooth) "Mencetak..." else "Cetak Ulang",
                    icon = Icons.Rounded.Print,
                    isLoading = isPrintingBluetooth,
                    onClick = {
                        if (bluetoothConfig.isConnected) {
                            onPrintBluetooth()
                        } else {
                            ReceiptPrinter.printThermalReceipt(context, tx, storeSettings)
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            if (isAdmin && !isVoid && !tx.isPendingSync) {
                Spacer(Modifier.height(10.dp))
                DangerButton(
                    text = "Void Transaksi",
                    icon = Icons.Rounded.Block,
                    onClick = { onVoidClick(tx) },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "void_tx_button"
                )
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String, highlight: Boolean = false) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        Text(
            text = label,
            style = if (highlight) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            color = if (highlight) TextPrimary else TextSecondary
        )
        Text(
            text = value,
            style = if (highlight) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            fontFamily = JetBrainsMono,
            color = if (highlight) NeonGreen else TextPrimary,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
fun VoidTransactionModal(
    tx: Transaction,
    isSubmitting: Boolean,
    onConfirmVoid: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var reason by remember { mutableStateOf("") }
    KasirModalDialog(
        title = "Void Transaksi",
        subtitle = "Nota ${tx.invoiceNumber.ifBlank { tx.id }} (${FormatUtils.formatRupiah(tx.grandTotal)})",
        onDismiss = onDismiss
    ) {
        Text(
            text = "Pembatalan transaksi akan mengembalikan stok produk terkait. Tindakan ini tidak dapat dibatalkan.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
        Spacer(Modifier.height(12.dp))
        KasirTextField(
            value = reason,
            onValueChange = { reason = it },
            label = "Alasan Pembatalan (Wajib)",
            placeholder = "Contoh: Salah input item / batal beli",
            testTag = "void_reason_input"
        )
        Spacer(Modifier.height(16.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            GlassSecondaryButton(
                text = "Batal",
                onClick = onDismiss,
                enabled = !isSubmitting,
                modifier = Modifier.weight(1f)
            )
            DangerButton(
                text = "Konfirmasi Void",
                onClick = { onConfirmVoid(reason) },
                isLoading = isSubmitting,
                enabled = reason.isNotBlank(),
                modifier = Modifier.weight(1f),
                testTag = "void_confirm_button"
            )
        }
    }
}
