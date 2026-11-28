package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Store
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.config.ApiConfig
import com.example.data.model.BluetoothPrinterConfig
import com.example.data.model.Customer
import com.example.data.model.Shift
import com.example.data.model.StoreSettings
import com.example.data.model.Transaction
import com.example.data.model.User
import com.example.ui.PosOverlay
import com.example.ui.PosUiState
import com.example.ui.components.DangerButton
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassSecondaryButton
import com.example.ui.components.KasirModalDialog
import com.example.ui.components.KasirTextField
import com.example.ui.components.NeonPrimaryButton
import com.example.ui.components.OnlineStatusBadge
import com.example.ui.components.StatusChip
import com.example.ui.components.safeSystemBarsWithImePadding
import com.example.ui.theme.BgElevated
import com.example.ui.theme.BorderGlass
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DangerRedBg
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.InfoBlueBg
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonGreenBorder
import com.example.ui.theme.NeonGreenDim
import com.example.ui.theme.OnNeonGreen
import com.example.ui.theme.SurfaceGlass
import com.example.ui.theme.SurfaceGlassBright
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberBg
import com.example.util.FormatUtils

@Composable
fun MoreScreen(
    state: PosUiState,
    onCustomerSearch: (String) -> Unit,
    onLoadMoreCustomers: () -> Unit,
    onLoadMoreShifts: () -> Unit,
    onSyncNow: () -> Unit,
    onOpenUsersManager: () -> Unit,
    onOpenShiftDetail: (Shift) -> Unit,
    onOpenOverlay: (PosOverlay) -> Unit
) {
    val isAdmin = state.currentUser?.isAdmin == true

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text(
                        text = "Lainnya",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "${state.currentUser?.fullName?.ifBlank { state.currentUser.username } ?: "-"} (${state.currentUser?.role?.uppercase() ?: "-"})",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                OnlineStatusBadge(
                    isOnline = state.isOnline,
                    pendingCount = state.offlineQueue.size
                )
            }
        }

        // Shift Management
        item {
            GlassCard(
                highlighted = state.activeShift != null,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Manajemen Shift Kasir",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(Modifier.height(8.dp))

                val active = state.activeShift
                if (active == null) {
                    Text(
                        text = "Tidak ada shift aktif saat ini.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(10.dp))
                    NeonPrimaryButton(
                        text = "Buka Shift Kasir",
                        icon = Icons.Rounded.LockOpen,
                        onClick = { onOpenOverlay(PosOverlay.OpenShiftModal) },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    ShiftStatRow("Kasir", active.cashierName.ifBlank { "-" })
                    ShiftStatRow("Dibuka", FormatUtils.formatDateTimeDisplay(active.openedAt))
                    ShiftStatRow("Modal Awal", FormatUtils.formatRupiah(active.openingCash))
                    ShiftStatRow("Total Transaksi", "${active.transactionCount}")
                    if (!active.status.equals("OPEN", ignoreCase = true)) {
                        ShiftStatRow("Penjualan Tunai", FormatUtils.formatRupiah(active.cashSales))
                        ShiftStatRow("Penjualan Non-Tunai", FormatUtils.formatRupiah(active.nonCashSales))
                        ShiftStatRow("Estimasi Kas Laci", FormatUtils.formatRupiah(active.expectedCash), highlight = true)
                    }
                    Spacer(Modifier.height(12.dp))
                    DangerButton(
                        text = "Tutup Shift Kasir",
                        icon = Icons.Rounded.Lock,
                        onClick = { onOpenOverlay(PosOverlay.CloseShiftModal(active)) },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "close_shift_button"
                    )
                }
            }
        }

        // Past Shifts History
        if (state.shifts.isNotEmpty()) {
            item {
                Text(
                    text = "Riwayat Shift Sebelumnya",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
            }
            items(state.shifts.take(5), key = { it.clientId ?: it.id }) { shift ->
                val isClosed = shift.status.equals("CLOSED", ignoreCase = true)
                GlassCard(
                    onClick = if (isClosed) ({ onOpenShiftDetail(shift) }) else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shift_history_card_${shift.id}")
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = shift.cashierName.ifBlank { "Kasir" },
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "${FormatUtils.formatDateTimeDisplay(shift.openedAt)} → ${FormatUtils.formatDateTimeDisplay(shift.closedAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            StatusChip(
                                text = shift.status,
                                color = if (shift.status == "OPEN") NeonGreen else InfoBlue,
                                bgColor = if (shift.status == "OPEN") NeonGreenDim else InfoBlueBg
                            )
                            if (isClosed) {
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = "Lihat detail shift",
                                    tint = TextMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Omzet: ${FormatUtils.formatRupiah(shift.totalSales)} (${shift.transactionCount} trx)",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = JetBrainsMono,
                            color = NeonGreen
                        )
                        Text(
                            text = "Selisih: ${FormatUtils.formatRupiah(shift.cashDifference)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = JetBrainsMono,
                            color = if (shift.cashDifference == 0.0) TextSecondary else WarningAmber
                        )
                    }
                }
            }
            if (state.shiftsHasMore) {
                item {
                    GlassSecondaryButton(
                        text = "Muat Riwayat Shift",
                        onClick = onLoadMoreShifts,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Export Laporan
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Export Laporan",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Detail penjualan, keuangan, transaksi, penjualan kasir, stok & pengeluaran dalam Excel, PDF, CSV, atau Gambar.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(Modifier.height(10.dp))
                NeonPrimaryButton(
                    text = "Export Laporan",
                    icon = Icons.Rounded.FileDownload,
                    onClick = { onOpenOverlay(PosOverlay.ExportReportsModal) },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "export_reports_button"
                )
            }
        }

        // Admin Settings & Users + Account Actions
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Akun, Sinkronisasi & Pengaturan",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(Modifier.height(10.dp))

                // Offline Queue Sync
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Antrean Offline Tertunda",
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = "${state.offlineQueue.size} data menunggu sinkronisasi",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (state.offlineQueue.isNotEmpty()) WarningAmber else TextSecondary
                        )
                    }
                    NeonPrimaryButton(
                        text = "Sinkronkan",
                        icon = Icons.Rounded.Sync,
                        isLoading = state.isSyncing,
                        onClick = onSyncNow,
                        testTag = "sync_now_button"
                    )
                }

                HorizontalDivider(color = BorderGlass, modifier = Modifier.padding(vertical = 12.dp))

                if (isAdmin) {
                    GlassSecondaryButton(
                        text = "Manajemen Pengguna / Kasir",
                        icon = Icons.Rounded.ManageAccounts,
                        onClick = onOpenUsersManager,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "manage_users_button"
                    )
                    Spacer(Modifier.height(8.dp))
                    GlassSecondaryButton(
                        text = "Pengaturan Toko & Pajak",
                        icon = Icons.Rounded.Store,
                        onClick = { onOpenOverlay(PosOverlay.StoreSettingsModal) },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "store_settings_button"
                    )
                    Spacer(Modifier.height(8.dp))
                }

                GlassSecondaryButton(
                    text = if (state.bluetoothPrinterConfig.isConnected) {
                        "Printer Bluetooth: ${state.bluetoothPrinterConfig.deviceName}"
                    } else {
                        "Koneksi Printer Termal Bluetooth"
                    },
                    icon = if (state.bluetoothPrinterConfig.isConnected) {
                        Icons.Rounded.BluetoothConnected
                    } else {
                        Icons.Rounded.Bluetooth
                    },
                    contentColor = if (state.bluetoothPrinterConfig.isConnected) NeonGreen else TextPrimary,
                    onClick = { onOpenOverlay(PosOverlay.BluetoothPrinterSheet) },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "bluetooth_printer_menu_button"
                )
                Spacer(Modifier.height(8.dp))

                GlassSecondaryButton(
                    text = "Ganti PIN Saya",
                    icon = Icons.Rounded.Key,
                    onClick = { onOpenOverlay(PosOverlay.ChangePinModal) },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "change_pin_button"
                )
                Spacer(Modifier.height(8.dp))
                DangerButton(
                    text = "Keluar (Logout)",
                    icon = Icons.AutoMirrored.Rounded.Logout,
                    onClick = { onOpenOverlay(PosOverlay.LogoutConfirmModal) },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "logout_button"
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Versi Aplikasi v${ApiConfig.APP_API_VERSION}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMono,
                    color = TextMuted
                )
            }
        }

        // CRM Pelanggan Section
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Pelanggan (CRM)",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                NeonPrimaryButton(
                    text = "Tambah",
                    icon = Icons.Rounded.PersonAdd,
                    onClick = { onOpenOverlay(PosOverlay.CustomerFormModal(null)) },
                    testTag = "add_customer_button"
                )
            }
            Spacer(Modifier.height(8.dp))
            KasirTextField(
                value = state.customerSearchQuery,
                onValueChange = onCustomerSearch,
                label = "Cari nama atau no. HP pelanggan",
                leadingIcon = Icons.Rounded.Search,
                trailingContent = if (state.customerSearchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { onCustomerSearch("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Bersihkan", tint = TextSecondary)
                        }
                    }
                } else null
            )
        }

        if (state.customers.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Group,
                    title = "Belum Ada Pelanggan",
                    subtitle = "Tambahkan pelanggan untuk mencatat riwayat belanja dan poin loyalitas."
                )
            }
        } else {
            items(state.customers, key = { it.clientId ?: it.id }) { cust ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = cust.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            if (cust.phone.isNotBlank()) {
                                Text(
                                    text = cust.phone,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = JetBrainsMono,
                                    color = TextSecondary
                                )
                            }
                            Text(
                                text = "Belanja: ${FormatUtils.formatRupiah(cust.totalSpent)} • ${cust.loyaltyPoints} poin",
                                style = MaterialTheme.typography.bodySmall,
                                color = NeonGreen
                            )
                        }
                        Row {
                            IconButton(
                                onClick = { onOpenOverlay(PosOverlay.CustomerFormModal(cust)) },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit pelanggan", tint = NeonGreen)
                            }
                            if (isAdmin) {
                                IconButton(
                                    onClick = { onOpenOverlay(PosOverlay.DeleteCustomerConfirm(cust)) },
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus pelanggan", tint = DangerRed)
                                }
                            }
                        }
                    }
                }
            }
            if (state.customersHasMore) {
                item {
                    GlassSecondaryButton(
                        text = "Muat Pelanggan Lainnya",
                        onClick = onLoadMoreCustomers,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun ShiftStatRow(label: String, value: String, highlight: Boolean = false) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = JetBrainsMono,
            color = if (highlight) NeonGreen else TextPrimary,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
fun CloseShiftModal(
    shift: Shift,
    isSubmitting: Boolean,
    onConfirmClose: (actualCash: Double, notes: String) -> Unit,
    onDismiss: () -> Unit
) {
    var actualCashText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    val actual = actualCashText.toDoubleOrNull() ?: 0.0

    KasirModalDialog(
        title = "Tutup Shift Kasir",
        subtitle = "Hitung uang tunai fisik di laci kasir.",
        onDismiss = onDismiss
    ) {
        ShiftStatRow("Modal Awal", FormatUtils.formatRupiah(shift.openingCash), highlight = true)
        Spacer(Modifier.height(10.dp))
        KasirTextField(
            value = actualCashText,
            onValueChange = { actualCashText = it.filter { c -> c.isDigit() } },
            label = "Uang Tunai Fisik di Laci (Rp)*",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            testTag = "close_shift_cash_input"
        )
        Spacer(Modifier.height(10.dp))
        KasirTextField(
            value = notes,
            onValueChange = { notes = it },
            label = "Catatan Tutup Shift"
        )
        Spacer(Modifier.height(16.dp))
        DangerButton(
            text = "Konfirmasi Tutup Shift",
            isLoading = isSubmitting,
            enabled = actualCashText.isNotBlank(),
            onClick = { onConfirmClose(actual, notes) },
            modifier = Modifier.fillMaxWidth(),
            testTag = "close_shift_submit_button"
        )
    }
}

@Composable
fun ShiftSummaryModal(
    closedShift: Shift,
    bluetoothConfig: BluetoothPrinterConfig,
    isPrintingBluetooth: Boolean,
    onPrintBluetooth: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    KasirModalDialog(
        title = "Laporan Tutup Shift",
        subtitle = closedShift.cashierName.ifBlank { "Kasir" },
        onDismiss = onDismiss
    ) {
        ShiftStatRow("Modal Awal", FormatUtils.formatRupiah(closedShift.openingCash))
        ShiftStatRow("Total Transaksi", "${closedShift.transactionCount}")
        ShiftStatRow("Total Penjualan", FormatUtils.formatRupiah(closedShift.totalSales))
        ShiftStatRow("Penjualan Tunai", FormatUtils.formatRupiah(closedShift.cashSales))
        ShiftStatRow("Non-Tunai", FormatUtils.formatRupiah(closedShift.nonCashSales))
        HorizontalDivider(color = BorderGlass, modifier = Modifier.padding(vertical = 8.dp))
        ShiftStatRow("Kas Sistem", FormatUtils.formatRupiah(closedShift.expectedCash))
        ShiftStatRow("Kas Fisik", FormatUtils.formatRupiah(closedShift.actualCash))
        ShiftStatRow("Selisih Kas", FormatUtils.formatRupiah(closedShift.cashDifference), highlight = true)
        if (closedShift.notes.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Catatan: ${closedShift.notes}",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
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

        Spacer(Modifier.height(14.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            GlassSecondaryButton(
                text = if (isPrintingBluetooth) "Mencetak..." else "Cetak Ulang",
                icon = Icons.Rounded.Print,
                enabled = !isPrintingBluetooth,
                onClick = onPrintBluetooth,
                modifier = Modifier.weight(1f),
                testTag = "print_shift_summary_button"
            )
            NeonPrimaryButton(
                text = "Selesai",
                onClick = onDismiss,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun ShiftDetailModal(
    shift: Shift,
    transactions: List<Transaction>,
    isLoadingTransactions: Boolean,
    bluetoothConfig: BluetoothPrinterConfig,
    isPrintingBluetooth: Boolean,
    onPrintBluetooth: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onTransactionClick: (Transaction) -> Unit,
    onDismiss: () -> Unit
) {
    val completedTxs = transactions.filter { it.status.equals("COMPLETED", ignoreCase = true) }
    val voidCount = transactions.count { it.status.equals("VOID", ignoreCase = true) }
    val paymentTotals = completedTxs
        .groupBy { it.paymentMethod.uppercase().ifBlank { "TUNAI" } }
        .mapValues { (_, list) -> list.sumOf { it.grandTotal } }

    KasirModalDialog(
        title = "Laporan Shift & Penjualan",
        subtitle = "${shift.cashierName.ifBlank { "Kasir" }} • ${shift.id}",
        onDismiss = onDismiss
    ) {
        // Laporan Tutup Shift section
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(BgElevated)
                .border(1.dp, BorderGlass, RoundedCornerShape(14.dp))
                .padding(12.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Ringkasan Tutup Shift",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    StatusChip(
                        text = shift.status,
                        color = if (shift.status == "OPEN") NeonGreen else InfoBlue,
                        bgColor = if (shift.status == "OPEN") NeonGreenDim else InfoBlueBg
                    )
                }
                Spacer(Modifier.height(6.dp))
                ShiftStatRow("Dibuka", FormatUtils.formatDateTimeDisplay(shift.openedAt))
                if (shift.closedAt.isNotBlank()) {
                    ShiftStatRow("Ditutup", FormatUtils.formatDateTimeDisplay(shift.closedAt))
                }
                HorizontalDivider(color = BorderGlass, modifier = Modifier.padding(vertical = 6.dp))
                ShiftStatRow("Modal Awal", FormatUtils.formatRupiah(shift.openingCash))
                ShiftStatRow("Total Transaksi", "${shift.transactionCount}")
                ShiftStatRow("Total Penjualan", FormatUtils.formatRupiah(shift.totalSales), highlight = true)
                ShiftStatRow("Penjualan Tunai", FormatUtils.formatRupiah(shift.cashSales))
                ShiftStatRow("Non-Tunai", FormatUtils.formatRupiah(shift.nonCashSales))
                if (paymentTotals.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    paymentTotals.forEach { (method, total) ->
                        ShiftStatRow("  • $method", FormatUtils.formatRupiah(total))
                    }
                }
                HorizontalDivider(color = BorderGlass, modifier = Modifier.padding(vertical = 6.dp))
                ShiftStatRow("Kas Sistem", FormatUtils.formatRupiah(shift.expectedCash))
                if (shift.status.equals("CLOSED", ignoreCase = true)) {
                    ShiftStatRow("Kas Fisik", FormatUtils.formatRupiah(shift.actualCash))
                    ShiftStatRow(
                        label = "Selisih Kas",
                        value = FormatUtils.formatRupiah(shift.cashDifference),
                        highlight = shift.cashDifference == 0.0
                    )
                }
                if (shift.notes.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Catatan: ${shift.notes}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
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
                        "Printer BT: ${bluetoothConfig.deviceName}"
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

        Spacer(Modifier.height(14.dp))
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Detail Penjualan Shift (${transactions.size})",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
            if (voidCount > 0) {
                Text(
                    text = "$voidCount VOID",
                    style = MaterialTheme.typography.labelSmall,
                    color = DangerRed
                )
            }
        }
        Spacer(Modifier.height(8.dp))

        when {
            isLoadingTransactions && transactions.isEmpty() -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp)
                ) {
                    CircularProgressIndicator(
                        color = NeonGreen,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Memuat detail penjualan shift...",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            transactions.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(BgElevated)
                        .border(1.dp, BorderGlass, RoundedCornerShape(12.dp))
                        .padding(14.dp)
                ) {
                    Text(
                        text = "Belum ada transaksi penjualan pada shift ini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
            }

            else -> {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    transactions.forEach { tx ->
                        val isVoid = tx.status.equals("VOID", ignoreCase = true)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(BgElevated)
                                .border(1.dp, BorderGlass, RoundedCornerShape(12.dp))
                                .clickable { onTransactionClick(tx) }
                                .padding(10.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = tx.invoiceNumber.ifBlank { tx.id },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                StatusChip(
                                    text = tx.status,
                                    color = if (isVoid) DangerRed else NeonGreen,
                                    bgColor = if (isVoid) DangerRedBg else NeonGreenDim
                                )
                            }
                            Spacer(Modifier.height(3.dp))
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = buildString {
                                        append(FormatUtils.formatDateTimeDisplay(tx.createdAt))
                                        append(" • ${tx.paymentMethod}")
                                        if (tx.customerName.isNotBlank()) append(" • ${tx.customerName}")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = FormatUtils.formatRupiah(tx.grandTotal),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isVoid) DangerRed else NeonGreen
                                )
                            }
                            if (tx.items.isNotEmpty()) {
                                Spacer(Modifier.height(3.dp))
                                val itemsSummary = tx.items.joinToString(", ") { "${it.qty}x ${it.productName}" }
                                Text(
                                    text = itemsSummary,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            GlassSecondaryButton(
                text = "Tutup",
                onClick = onDismiss,
                modifier = Modifier.weight(1f)
            )
            NeonPrimaryButton(
                text = if (isPrintingBluetooth) "Mencetak..." else "Cetak Laporan",
                icon = Icons.Rounded.Print,
                isLoading = isPrintingBluetooth,
                onClick = onPrintBluetooth,
                modifier = Modifier.weight(1f),
                testTag = "print_shift_detail_button"
            )
        }
    }
}

@Composable
fun CustomerFormModal(
    existing: Customer?,
    isSubmitting: Boolean,
    onSave: (id: String, name: String, phone: String, notes: String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var phone by remember { mutableStateOf(existing?.phone.orEmpty()) }
    var notes by remember { mutableStateOf(existing?.notes.orEmpty()) }

    KasirModalDialog(
        title = if (existing == null) "Tambah Pelanggan" else "Edit Pelanggan",
        onDismiss = onDismiss
    ) {
        KasirTextField(value = name, onValueChange = { name = it }, label = "Nama Pelanggan*")
        Spacer(Modifier.height(10.dp))
        KasirTextField(
            value = phone,
            onValueChange = { phone = it },
            label = "Nomor HP / WhatsApp",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
        )
        Spacer(Modifier.height(10.dp))
        KasirTextField(value = notes, onValueChange = { notes = it }, label = "Catatan")
        Spacer(Modifier.height(16.dp))
        NeonPrimaryButton(
            text = "Simpan Pelanggan",
            isLoading = isSubmitting,
            onClick = { onSave(existing?.id.orEmpty(), name, phone, notes) },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageUsersBottomSheet(
    users: List<User>,
    isLoading: Boolean,
    onAddUser: () -> Unit,
    onEditUser: (User) -> Unit,
    onDeleteUser: (User) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
                Text(
                    text = "Manajemen Pengguna",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                NeonPrimaryButton(
                    text = "Tambah",
                    icon = Icons.Rounded.Add,
                    onClick = onAddUser
                )
            }
            Spacer(Modifier.height(12.dp))
            if (isLoading && users.isEmpty()) {
                Text("Memuat daftar akun...", color = TextSecondary)
            } else if (users.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Rounded.ManageAccounts,
                    title = "Belum Ada Akun Lain",
                    subtitle = "Tambah akun kasir atau admin baru."
                )
            } else {
                users.forEach { u ->
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${u.fullName.ifBlank { u.username }} (@${u.username})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusChip(
                                        text = u.role.uppercase(),
                                        color = if (u.isAdmin) NeonGreen else InfoBlue,
                                        bgColor = if (u.isAdmin) NeonGreenDim else InfoBlueBg
                                    )
                                    StatusChip(
                                        text = if (u.isActive) "Aktif" else "Nonaktif",
                                        color = if (u.isActive) NeonGreen else DangerRed,
                                        bgColor = if (u.isActive) NeonGreenDim else DangerRedBg
                                    )
                                }
                            }
                            Row {
                                IconButton(onClick = { onEditUser(u) }, modifier = Modifier.size(44.dp)) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit akun", tint = NeonGreen)
                                }
                                IconButton(onClick = { onDeleteUser(u) }, modifier = Modifier.size(44.dp)) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus akun", tint = DangerRed)
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
fun UserFormModal(
    existing: User?,
    isSubmitting: Boolean,
    onSave: (id: String, username: String, fullName: String, pin: String, role: String, isActive: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var username by remember { mutableStateOf(existing?.username.orEmpty()) }
    var fullName by remember { mutableStateOf(existing?.fullName.orEmpty()) }
    var pin by remember { mutableStateOf("") }
    var role by remember { mutableStateOf(existing?.role ?: "kasir") }
    var isActive by remember { mutableStateOf(existing?.isActive ?: true) }

    KasirModalDialog(
        title = if (existing == null) "Tambah Akun Pengguna" else "Edit Akun / Reset PIN",
        onDismiss = onDismiss
    ) {
        KasirTextField(value = username, onValueChange = { username = it }, label = "Username*")
        Spacer(Modifier.height(10.dp))
        KasirTextField(value = fullName, onValueChange = { fullName = it }, label = "Nama Lengkap*")
        Spacer(Modifier.height(10.dp))
        KasirTextField(
            value = pin,
            onValueChange = { pin = it.filter { c -> c.isDigit() }.take(6) },
            label = if (existing == null) "PIN 6 Digit*" else "Reset PIN 6 Digit (Kosongkan jika tetap)",
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CategoryChip("Kasir", role == "kasir") { role = "kasir" }
            CategoryChip("Admin", role == "admin") { role = "admin" }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Akun Aktif", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
            Switch(
                checked = isActive,
                onCheckedChange = { isActive = it },
                colors = SwitchDefaults.colors(checkedThumbColor = OnNeonGreen, checkedTrackColor = NeonGreen)
            )
        }
        Spacer(Modifier.height(16.dp))
        NeonPrimaryButton(
            text = "Simpan Akun",
            isLoading = isSubmitting,
            onClick = { onSave(existing?.id.orEmpty(), username, fullName, pin, role, isActive) },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun StoreSettingsModal(
    current: StoreSettings,
    isSubmitting: Boolean,
    onSave: (StoreSettings) -> Unit,
    onDismiss: () -> Unit
) {
    var storeName by remember { mutableStateOf(current.storeName) }
    var storeAddress by remember { mutableStateOf(current.storeAddress) }
    var storePhone by remember { mutableStateOf(current.storePhone) }
    var receiptFooter by remember { mutableStateOf(current.receiptFooter) }
    var taxPercent by remember { mutableStateOf(current.taxPercent.toString()) }
    var pointsPerAmount by remember { mutableStateOf(current.pointsPerAmount.toLong().toString()) }

    KasirModalDialog(
        title = "Pengaturan Toko",
        onDismiss = onDismiss
    ) {
        KasirTextField(value = storeName, onValueChange = { storeName = it }, label = "Nama Toko*")
        Spacer(Modifier.height(10.dp))
        KasirTextField(value = storeAddress, onValueChange = { storeAddress = it }, label = "Alamat Toko")
        Spacer(Modifier.height(10.dp))
        KasirTextField(value = storePhone, onValueChange = { storePhone = it }, label = "Telepon Toko")
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KasirTextField(
                value = taxPercent,
                onValueChange = { taxPercent = it },
                label = "Pajak PPN (%)",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f)
            )
            KasirTextField(
                value = pointsPerAmount,
                onValueChange = { pointsPerAmount = it.filter { c -> c.isDigit() } },
                label = "Rp / 1 Poin",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(10.dp))
        KasirTextField(value = receiptFooter, onValueChange = { receiptFooter = it }, label = "Footer Struk")
        Spacer(Modifier.height(16.dp))
        NeonPrimaryButton(
            text = "Simpan Pengaturan",
            isLoading = isSubmitting,
            onClick = {
                onSave(
                    StoreSettings(
                        storeName = storeName,
                        storeAddress = storeAddress,
                        storePhone = storePhone,
                        receiptFooter = receiptFooter,
                        taxPercent = taxPercent.toDoubleOrNull() ?: 0.0,
                        pointsPerAmount = (pointsPerAmount.toDoubleOrNull() ?: 10000.0).coerceAtLeast(1.0)
                    )
                )
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun ChangePinModal(
    isSubmitting: Boolean,
    onSubmit: (oldPin: String, newPin: String, confirmPin: String) -> Unit,
    onDismiss: () -> Unit
) {
    var oldPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }

    KasirModalDialog(title = "Ganti PIN Saya", onDismiss = onDismiss) {
        KasirTextField(
            value = oldPin,
            onValueChange = { oldPin = it.filter { c -> c.isDigit() }.take(6) },
            label = "PIN Lama (6 Digit)",
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
        )
        Spacer(Modifier.height(10.dp))
        KasirTextField(
            value = newPin,
            onValueChange = { newPin = it.filter { c -> c.isDigit() }.take(6) },
            label = "PIN Baru (6 Digit)",
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
        )
        Spacer(Modifier.height(10.dp))
        KasirTextField(
            value = confirmPin,
            onValueChange = { confirmPin = it.filter { c -> c.isDigit() }.take(6) },
            label = "Konfirmasi PIN Baru",
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
        )
        Spacer(Modifier.height(16.dp))
        NeonPrimaryButton(
            text = "Simpan PIN Baru",
            isLoading = isSubmitting,
            onClick = { onSubmit(oldPin, newPin, confirmPin) },
            modifier = Modifier.fillMaxWidth()
        )
    }
}
