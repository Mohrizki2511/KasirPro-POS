package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Customer
import com.example.data.model.HoldBill
import com.example.data.model.PaymentMethod
import com.example.ui.PosUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassSecondaryButton
import com.example.ui.components.KasirModalDialog
import com.example.ui.components.KasirTextField
import com.example.ui.components.NeonPrimaryButton
import com.example.ui.components.safeSystemBarsWithImePadding
import com.example.ui.theme.BgElevated
import com.example.ui.theme.BorderGlass
import com.example.ui.theme.BorderGlassStrong
import com.example.ui.theme.DangerRed
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonGreenBorder
import com.example.ui.theme.NeonGreenDim
import com.example.ui.theme.SurfaceGlass
import com.example.ui.theme.SurfaceGlassBright
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.FormatUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartBottomSheet(
    state: PosUiState,
    onDismiss: () -> Unit,
    onUpdateQty: (String, Int) -> Unit,
    onRemoveItem: (String) -> Unit,
    onSelectCustomer: (Customer?) -> Unit,
    onQuickAddCustomer: () -> Unit,
    onDiscountChange: (String) -> Unit,
    onSelectPaymentMethod: (PaymentMethod) -> Unit,
    onAmountPaidChange: (String) -> Unit,
    onExactCash: () -> Unit,
    onNotesChange: (String) -> Unit,
    onHoldBill: (String) -> Unit,
    onProcessPayment: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showCustomerPicker by remember { mutableStateOf(false) }
    var showHoldLabelDialog by remember { mutableStateOf(false) }
    var holdLabel by remember { mutableStateOf("") }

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
                    text = "Keranjang & Pembayaran",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                GlassSecondaryButton(
                    text = "Tahan",
                    icon = Icons.Rounded.BookmarkAdd,
                    onClick = {
                        holdLabel = state.selectedCustomer?.name.orEmpty()
                        showHoldLabelDialog = true
                    },
                    enabled = state.cartItems.isNotEmpty() && !state.isProcessingPayment,
                    testTag = "hold_bill_button"
                )
            }

            Spacer(Modifier.height(12.dp))

            // Cart items
            if (state.cartItems.isEmpty()) {
                Text(
                    text = "Keranjang kosong.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                state.cartItems.forEach { item ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(BgElevated)
                            .border(1.dp, BorderGlass, RoundedCornerShape(14.dp))
                            .padding(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.product.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${FormatUtils.formatRupiah(item.product.sellPrice)} • Sub: ${FormatUtils.formatRupiah(item.lineSubtotal)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = JetBrainsMono,
                                color = NeonGreen
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onUpdateQty(item.product.id, -1) },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Kurangi", tint = TextPrimary)
                            }
                            Text(
                                text = "${item.qty}",
                                style = MaterialTheme.typography.titleMedium,
                                fontFamily = JetBrainsMono,
                                color = TextPrimary,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            )
                            IconButton(
                                onClick = { onUpdateQty(item.product.id, 1) },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Tambah", tint = NeonGreen)
                            }
                            IconButton(
                                onClick = { onRemoveItem(item.product.id) },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus item", tint = DangerRed)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Customer Selector
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(BgElevated)
                        .border(1.dp, BorderGlassStrong, RoundedCornerShape(14.dp))
                        .clickable { showCustomerPicker = !showCustomerPicker }
                        .padding(horizontal = 12.dp, vertical = 14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PersonOutline,
                        contentDescription = null,
                        tint = NeonGreen,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = state.selectedCustomer?.name ?: "Pelanggan Umum (Opsional)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (state.selectedCustomer != null) TextPrimary else TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(SurfaceGlassBright)
                        .border(1.dp, NeonGreenBorder, RoundedCornerShape(14.dp))
                        .clickable { onQuickAddCustomer() }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PersonAdd,
                        contentDescription = "Tambah pelanggan cepat",
                        tint = NeonGreen
                    )
                }
            }

            if (showCustomerPicker) {
                Spacer(Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(BgElevated)
                        .border(1.dp, BorderGlass, RoundedCornerShape(14.dp))
                        .padding(8.dp)
                ) {
                    Text(
                        text = "Pelanggan Umum (Tanpa Nama)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                onSelectCustomer(null)
                                showCustomerPicker = false
                            }
                            .padding(10.dp)
                    )
                    state.customers.take(8).forEach { cust ->
                        Text(
                            text = "${cust.name}${if (cust.phone.isNotBlank()) " (${cust.phone})" else ""}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onSelectCustomer(cust)
                                    showCustomerPicker = false
                                }
                                .padding(10.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Discount & Notes
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                KasirTextField(
                    value = state.cartDiscountText,
                    onValueChange = onDiscountChange,
                    label = "Diskon (Rp)",
                    placeholder = "0",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    testTag = "cart_discount_input"
                )
                KasirTextField(
                    value = state.cartNotes,
                    onValueChange = onNotesChange,
                    label = "Catatan",
                    placeholder = "Opsional",
                    modifier = Modifier.weight(1f),
                    testTag = "cart_notes_input"
                )
            }

            Spacer(Modifier.height(12.dp))

            // Payment Summary Card
            GlassCard(
                contentPadding = PaddingValues(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                SummaryRow("Subtotal", FormatUtils.formatRupiah(state.cartSubtotal))
                if (state.cartDiscountAmount > 0.0) {
                    SummaryRow("Diskon", "-${FormatUtils.formatRupiah(state.cartDiscountAmount)}")
                }
                if (state.storeSettings.taxPercent > 0.0) {
                    SummaryRow(
                        "Pajak (${state.storeSettings.taxPercent}%)",
                        FormatUtils.formatRupiah(state.cartTaxAmount)
                    )
                }
                HorizontalDivider(color = BorderGlass, modifier = Modifier.padding(vertical = 6.dp))
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Total Bayar",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = FormatUtils.formatRupiah(state.cartGrandTotal),
                        style = MaterialTheme.typography.titleLarge,
                        fontFamily = JetBrainsMono,
                        color = NeonGreen,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = "Metode Pembayaran",
                style = MaterialTheme.typography.labelLarge,
                color = TextSecondary
            )
            Spacer(Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                PaymentMethod.entries.forEach { method ->
                    CategoryChip(
                        label = method.label,
                        selected = state.selectedPaymentMethod == method,
                        onClick = { onSelectPaymentMethod(method) }
                    )
                }
            }

            if (state.selectedPaymentMethod == PaymentMethod.TUNAI) {
                Spacer(Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    QuickCashChip("Uang Pas", onClick = onExactCash)
                    QuickCashChip("Rp 20.000") { onAmountPaidChange("20000") }
                    QuickCashChip("Rp 50.000") { onAmountPaidChange("50000") }
                    QuickCashChip("Rp 100.000") { onAmountPaidChange("100000") }
                }

                Spacer(Modifier.height(10.dp))

                KasirTextField(
                    value = state.amountPaidText,
                    onValueChange = onAmountPaidChange,
                    label = "Jumlah Uang Diterima (Rp)",
                    placeholder = "Masukkan nominal tunai",
                    leadingIcon = Icons.Rounded.Payments,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    testTag = "cart_amount_paid_input"
                )

                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Kembalian",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextSecondary
                    )
                    Text(
                        text = FormatUtils.formatRupiah(state.cartChangeAmount),
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = JetBrainsMono,
                        color = if (state.parsedAmountPaid >= state.cartGrandTotal) NeonGreen else TextMuted,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            NeonPrimaryButton(
                text = if (state.isProcessingPayment) "Memproses..." else "Proses Pembayaran",
                onClick = onProcessPayment,
                isLoading = state.isProcessingPayment,
                enabled = state.cartItems.isNotEmpty(),
                modifier = Modifier.fillMaxWidth(),
                testTag = "process_payment_button"
            )

            Spacer(Modifier.height(18.dp))
        }
    }

    if (showHoldLabelDialog) {
        KasirModalDialog(
            title = "Simpan Pesanan Sementara",
            onDismiss = { showHoldLabelDialog = false }
        ) {
            KasirTextField(
                value = holdLabel,
                onValueChange = { holdLabel = it },
                label = "Nama / Meja Pesanan",
                placeholder = "Contoh: Meja 4 / Pak Budi"
            )
            Spacer(Modifier.height(14.dp))
            NeonPrimaryButton(
                text = "Simpan Sementara",
                onClick = {
                    showHoldLabelDialog = false
                    onHoldBill(holdLabel)
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun QuickCashChip(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(SurfaceGlassBright)
            .border(1.dp, BorderGlassStrong, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = TextPrimary
        )
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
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
            color = TextPrimary
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HoldBillsBottomSheet(
    holdBills: List<HoldBill>,
    onResume: (HoldBill) -> Unit,
    onDelete: (String) -> Unit,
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
            Text(
                text = "Pesanan Ditunda (${holdBills.size})",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
            Spacer(Modifier.height(12.dp))
            if (holdBills.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Rounded.BookmarkAdd,
                    title = "Tidak Ada Pesanan Ditunda",
                    subtitle = "Pesanan yang ditahan dari keranjang akan tersimpan lokal di sini."
                )
            } else {
                holdBills.forEach { bill ->
                    val total = bill.items.sumOf { it.lineSubtotal } - bill.discountAmount
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = bill.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "${bill.items.sumOf { it.qty }} item • ${FormatUtils.formatMillisDisplay(bill.savedAt)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Text(
                                text = FormatUtils.formatRupiah(total.coerceAtLeast(0.0)),
                                style = MaterialTheme.typography.titleMedium,
                                fontFamily = JetBrainsMono,
                                color = NeonGreen
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassSecondaryButton(
                                text = "Hapus",
                                onClick = { onDelete(bill.id) },
                                contentColor = DangerRed,
                                modifier = Modifier.weight(1f)
                            )
                            NeonPrimaryButton(
                                text = "Lanjutkan",
                                onClick = { onResume(bill) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun OpenShiftModal(
    isSubmitting: Boolean,
    onSubmit: (openingCash: Double, notes: String) -> Unit,
    onDismiss: () -> Unit
) {
    var openingCashText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    KasirModalDialog(
        title = "Buka Shift Kasir",
        subtitle = "Masukkan modal uang tunai awal di laci kasir.",
        onDismiss = onDismiss
    ) {
        KasirTextField(
            value = openingCashText,
            onValueChange = { openingCashText = it.filter { ch -> ch.isDigit() } },
            label = "Modal Awal Tunai (Rp)",
            placeholder = "Contoh: 200000",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            testTag = "open_shift_cash_input"
        )
        Spacer(Modifier.height(12.dp))
        KasirTextField(
            value = notes,
            onValueChange = { notes = it },
            label = "Catatan Shift (Opsional)",
            placeholder = "Contoh: Shift Pagi",
            testTag = "open_shift_notes_input"
        )
        Spacer(Modifier.height(18.dp))
        NeonPrimaryButton(
            text = "Buka Shift Sekarang",
            onClick = { onSubmit(openingCashText.toDoubleOrNull() ?: 0.0, notes) },
            isLoading = isSubmitting,
            modifier = Modifier.fillMaxWidth(),
            testTag = "open_shift_submit_button"
        )
    }
}
