package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material3.Icon
import com.example.data.model.BluetoothPrinterConfig
import com.example.data.model.StoreSettings
import com.example.data.model.Transaction
import com.example.ui.theme.BgElevated
import com.example.ui.theme.BorderGlass
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DangerRedBg
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonGreenBorder
import com.example.ui.theme.NeonGreenDim
import com.example.ui.theme.SurfaceGlassBright
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberBg
import com.example.util.FormatUtils
import com.example.util.ReceiptPrinter

@Composable
fun ReceiptModal(
    transaction: Transaction,
    storeSettings: StoreSettings,
    bluetoothConfig: BluetoothPrinterConfig,
    isPrintingBluetooth: Boolean,
    onPrintBluetooth: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onSharedToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    KasirModalDialog(
        title = "Struk Digital",
        subtitle = transaction.invoiceNumber.ifBlank { transaction.id },
        onDismiss = onDismiss
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(BgElevated)
                .border(1.dp, BorderGlass, RoundedCornerShape(16.dp))
                .padding(16.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = storeSettings.storeName.ifBlank { "KasirPro POS" },
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                if (storeSettings.storeAddress.isNotBlank()) {
                    Text(
                        text = storeSettings.storeAddress,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (storeSettings.storePhone.isNotBlank()) {
                    Text(
                        text = "Telp: ${storeSettings.storePhone}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (transaction.status.equals("VOID", ignoreCase = true)) {
                    Spacer(Modifier.height(8.dp))
                    StatusChip(
                        text = "VOID: ${transaction.voidReason}",
                        color = DangerRed,
                        bgColor = DangerRedBg,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                } else if (transaction.isPendingSync) {
                    Spacer(Modifier.height(8.dp))
                    StatusChip(
                        text = "Menunggu Sinkronisasi Offline",
                        color = WarningAmber,
                        bgColor = WarningAmberBg,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }

                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = BorderGlass)
                Spacer(Modifier.height(8.dp))

                ReceiptMetaRow("No. Nota", transaction.invoiceNumber.ifBlank { transaction.id })
                ReceiptMetaRow("Tanggal", FormatUtils.formatDateTimeDisplay(transaction.createdAt))
                ReceiptMetaRow("Kasir", transaction.cashierName.ifBlank { "-" })
                if (transaction.customerName.isNotBlank()) {
                    ReceiptMetaRow("Pelanggan", transaction.customerName)
                }

                Spacer(Modifier.height(8.dp))
                HorizontalDivider(color = BorderGlass)
                Spacer(Modifier.height(8.dp))

                transaction.items.forEach { item ->
                    Column(modifier = Modifier.padding(vertical = 3.dp)) {
                        Text(
                            text = item.productName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${item.qty} x ${FormatUtils.formatRupiah(item.price)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = JetBrainsMono,
                                color = TextSecondary
                            )
                            Text(
                                text = FormatUtils.formatRupiah(item.subtotal),
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = JetBrainsMono,
                                color = TextPrimary
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                HorizontalDivider(color = BorderGlass)
                Spacer(Modifier.height(8.dp))

                ReceiptMetaRow("Subtotal", FormatUtils.formatRupiah(transaction.subtotal), mono = true)
                if (transaction.discountAmount > 0.0) {
                    ReceiptMetaRow("Diskon", "-${FormatUtils.formatRupiah(transaction.discountAmount)}", mono = true)
                }
                if (transaction.taxAmount > 0.0) {
                    ReceiptMetaRow("Pajak", FormatUtils.formatRupiah(transaction.taxAmount), mono = true)
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "GRAND TOTAL",
                        style = MaterialTheme.typography.titleMedium,
                        color = NeonGreen,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = FormatUtils.formatRupiah(transaction.grandTotal),
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = JetBrainsMono,
                        color = NeonGreen,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(4.dp))
                ReceiptMetaRow(
                    "Bayar (${transaction.paymentMethod})",
                    FormatUtils.formatRupiah(transaction.amountPaid),
                    mono = true
                )
                ReceiptMetaRow("Kembalian", FormatUtils.formatRupiah(transaction.changeAmount), mono = true)

                if (transaction.notes.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Catatan: ${transaction.notes}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }

                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = BorderGlass)
                Spacer(Modifier.height(8.dp))
                Text(
                    text = storeSettings.receiptFooter.ifBlank { "Terima kasih atas kunjungan Anda!" },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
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
                    val shared = ReceiptPrinter.shareReceipt(context, transaction, storeSettings)
                    onSharedToast(
                        if (shared) "Gambar struk siap dibagikan."
                        else "Gagal membuat gambar struk."
                    )
                },
                modifier = Modifier.weight(1f),
                testTag = "share_receipt_button"
            )
            NeonPrimaryButton(
                text = if (isPrintingBluetooth) "Mencetak..." else "Cetak Struk",
                icon = Icons.Rounded.Print,
                isLoading = isPrintingBluetooth,
                onClick = {
                    if (bluetoothConfig.isConnected) {
                        onPrintBluetooth()
                    } else {
                        ReceiptPrinter.printThermalReceipt(context, transaction, storeSettings)
                    }
                },
                modifier = Modifier.weight(1f),
                testTag = "print_receipt_button"
            )
        }
    }
}

@Composable
private fun ReceiptMetaRow(label: String, value: String, mono: Boolean = false) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = if (mono) JetBrainsMono else MaterialTheme.typography.bodySmall.fontFamily,
            color = TextPrimary
        )
    }
}
