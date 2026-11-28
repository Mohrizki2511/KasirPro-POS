package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.DateRangeFilter
import com.example.data.model.Expense
import com.example.ui.PosOverlay
import com.example.ui.PosUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassSecondaryButton
import com.example.ui.components.KasirModalDialog
import com.example.ui.components.KasirTextField
import com.example.ui.components.NeonPrimaryButton
import com.example.ui.components.safeSystemBarsWithImePadding
import com.example.ui.components.SkeletonBox
import com.example.ui.components.StatusChip
import com.example.ui.theme.BgElevated
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DangerRedBg
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.InfoBlueBg
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonGreenDim
import com.example.ui.theme.PurpleAccent
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberBg
import com.example.util.FormatUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    state: PosUiState,
    onUpdateDateFilter: (DateRangeFilter, String, String) -> Unit,
    onRefresh: () -> Unit,
    onLoadMoreExpenses: () -> Unit,
    onOpenOverlay: (PosOverlay) -> Unit
) {
    val isAdmin = state.currentUser?.isAdmin == true
    var showDatePicker by remember { mutableStateOf(false) }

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
                        text = "Laporan & Keuangan",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    if (state.reportDateFilter == DateRangeFilter.CUSTOM && state.reportCustomFrom.isNotBlank()) {
                        Text(
                            text = "${FormatUtils.apiDateToDisplay(state.reportCustomFrom)} - ${FormatUtils.apiDateToDisplay(state.reportCustomTo)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = InfoBlue
                        )
                    }
                }
                IconButton(onClick = onRefresh, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Segarkan laporan", tint = NeonGreen)
                }
            }
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                DateRangeFilter.entries.forEach { df ->
                    CategoryChip(
                        label = if (df == DateRangeFilter.CUSTOM) "Custom" else df.label,
                        selected = state.reportDateFilter == df,
                        onClick = {
                            if (df == DateRangeFilter.CUSTOM) showDatePicker = true
                            else onUpdateDateFilter(df, state.reportCustomFrom, state.reportCustomTo)
                        }
                    )
                }
            }
        }

        if (state.isLoadingReports && state.dashboardSummary == null) {
            items(3) {
                SkeletonBox(modifier = Modifier.fillMaxWidth().height(92.dp))
            }
        } else {
            val summary = state.dashboardSummary
            if (summary == null) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Analytics,
                        title = "Ringkasan Belum Tersedia",
                        subtitle = "Pastikan koneksi internet aktif untuk memuat laporan dari Google Sheets.",
                        actionLabel = "Muat Ulang",
                        onAction = onRefresh
                    )
                }
            } else {
                // Main metrics grid
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricCard(
                            label = "Total Omzet",
                            value = FormatUtils.formatRupiah(summary.totalRevenue),
                            accent = NeonGreen,
                            modifier = Modifier.weight(1f)
                        )
                        MetricCard(
                            label = "Jumlah Transaksi",
                            value = "${summary.transactionCount}",
                            accent = InfoBlue,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricCard(
                            label = "Rata-rata Belanja",
                            value = FormatUtils.formatRupiah(summary.avgBasketSize),
                            accent = PurpleAccent,
                            modifier = Modifier.weight(1f)
                        )
                        MetricCard(
                            label = "Total Pengeluaran",
                            value = FormatUtils.formatRupiah(summary.totalExpenses),
                            accent = WarningAmber,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (isAdmin) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MetricCard(
                                label = "Total HPP",
                                value = FormatUtils.formatRupiah(summary.totalCost),
                                accent = TextSecondary,
                                modifier = Modifier.weight(1f)
                            )
                            MetricCard(
                                label = "Laba Kotor",
                                value = FormatUtils.formatRupiah(summary.grossProfit),
                                accent = InfoBlue,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    item {
                        GlassCard(highlighted = true, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Laba Bersih",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextSecondary
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = FormatUtils.formatRupiah(summary.netProfit),
                                style = MaterialTheme.typography.headlineMedium,
                                fontFamily = JetBrainsMono,
                                color = if (summary.netProfit >= 0) NeonGreen else DangerRed,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Payment Breakdown Visualization (local Canvas bar + breakdown rows)
                if (summary.paymentBreakdown.isNotEmpty()) {
                    item {
                        val totalAmt = summary.paymentBreakdown.sumOf { it.amount }.coerceAtLeast(1.0)
                        val palette = listOf(NeonGreen, InfoBlue, PurpleAccent, WarningAmber)

                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Komposisi Metode Pembayaran",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Spacer(Modifier.height(12.dp))

                            // Stacked segmented Canvas bar
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(16.dp)
                                    .clip(RoundedCornerShape(50))
                            ) {
                                var startX = 0f
                                summary.paymentBreakdown.forEachIndexed { idx, item ->
                                    val fraction = (item.amount / totalAmt).toFloat().coerceIn(0f, 1f)
                                    val segWidth = size.width * fraction
                                    if (segWidth > 0f) {
                                        drawRoundRect(
                                            color = palette[idx % palette.size],
                                            topLeft = Offset(startX, 0f),
                                            size = Size(segWidth, size.height),
                                            cornerRadius = CornerRadius(4f, 4f)
                                        )
                                        startX += segWidth
                                    }
                                }
                            }

                            Spacer(Modifier.height(12.dp))
                            summary.paymentBreakdown.forEachIndexed { idx, item ->
                                val pct = ((item.amount / totalAmt) * 100).toInt()
                                val barColor = palette[idx % palette.size]
                                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(barColor)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = "${item.method} (${item.count} trx • $pct%)",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = TextPrimary
                                            )
                                        }
                                        Text(
                                            text = FormatUtils.formatRupiah(item.amount),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontFamily = JetBrainsMono,
                                            color = barColor,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Top 10 Products
                if (summary.topProducts.isNotEmpty()) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Produk Terlaris (Top 10)",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Spacer(Modifier.height(8.dp))
                            summary.topProducts.take(10).forEachIndexed { idx, top ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${idx + 1}. ${top.name}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = "${top.qtySold} qty terjual • ${top.transactionCount} struk",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = FormatUtils.formatRupiah(top.revenue),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontFamily = JetBrainsMono,
                                        color = NeonGreen,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                // Low Stock Warning
                if (summary.lowStockProducts.isNotEmpty()) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Warning, contentDescription = null, tint = DangerRed, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Peringatan Stok Menipis (${summary.lowStockProducts.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = DangerRed
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            summary.lowStockProducts.forEach { p ->
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                ) {
                                    Text(
                                        text = p.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    StatusChip(
                                        text = "Sisa ${p.stock} ${p.unit}",
                                        color = DangerRed,
                                        bgColor = DangerRedBg
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Expenses Section
        item {
            Spacer(Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Catatan Pengeluaran Toko",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                NeonPrimaryButton(
                    text = "Catat",
                    icon = Icons.Rounded.Add,
                    onClick = { onOpenOverlay(PosOverlay.ExpenseFormModal(null)) },
                    testTag = "add_expense_button"
                )
            }
        }

        if (state.expenses.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Receipt,
                    title = "Belum Ada Pengeluaran",
                    subtitle = "Catat biaya operasional harian toko seperti listrik, plastik, atau transportasi."
                )
            }
        } else {
            items(state.expenses, key = { it.clientId ?: it.id }) { exp ->
                GlassCard(
                    onClick = if (isAdmin) {
                        { onOpenOverlay(PosOverlay.ExpenseFormModal(exp)) }
                    } else null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = exp.category,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                if (exp.isPendingSync) {
                                    StatusChip("Offline", WarningAmber, WarningAmberBg)
                                }
                            }
                            if (exp.description.isNotBlank()) {
                                Text(
                                    text = exp.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Text(
                                text = FormatUtils.formatDateDisplay(exp.expenseDate.ifBlank { exp.createdAt }),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = FormatUtils.formatRupiah(exp.amount),
                                style = MaterialTheme.typography.titleMedium,
                                fontFamily = JetBrainsMono,
                                color = WarningAmber,
                                fontWeight = FontWeight.Bold
                            )
                            if (isAdmin && !exp.isPendingSync) {
                                IconButton(
                                    onClick = { onOpenOverlay(PosOverlay.DeleteExpenseConfirm(exp)) },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus pengeluaran", tint = DangerRed)
                                }
                            }
                        }
                    }
                }
            }
            if (state.expensesHasMore) {
                item {
                    GlassSecondaryButton(
                        text = "Muat Pengeluaran Lainnya",
                        onClick = onLoadMoreExpenses,
                        modifier = Modifier.fillMaxWidth()
                    )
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
                    onUpdateDateFilter(DateRangeFilter.CUSTOM, start, end)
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
                        Text(" Rentang Tanggal Laporan", style = MaterialTheme.typography.titleMedium)
                    }
                }
            )
        }
    }
}

@Composable
private fun MetricCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    GlassCard(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontFamily = JetBrainsMono,
            color = accent,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun ExpenseFormModal(
    existing: Expense?,
    isSubmitting: Boolean,
    onSave: (id: String, expenseDate: String, category: String, description: String, amount: Double) -> Unit,
    onDismiss: () -> Unit
) {
    var expenseDate by remember {
        mutableStateOf(existing?.expenseDate?.ifBlank { FormatUtils.todayApiDate() } ?: FormatUtils.todayApiDate())
    }
    var category by remember { mutableStateOf(existing?.category.orEmpty()) }
    var description by remember { mutableStateOf(existing?.description.orEmpty()) }
    var amount by remember { mutableStateOf(existing?.amount?.toLong()?.toString().orEmpty()) }

    KasirModalDialog(
        title = if (existing == null) "Catat Pengeluaran" else "Edit Pengeluaran",
        onDismiss = onDismiss
    ) {
        KasirTextField(
            value = expenseDate,
            onValueChange = { expenseDate = it },
            label = "Tanggal (YYYY-MM-DD)",
            placeholder = FormatUtils.todayApiDate()
        )
        Spacer(Modifier.height(10.dp))
        KasirTextField(
            value = category,
            onValueChange = { category = it },
            label = "Kategori Biaya*",
            placeholder = "Contoh: Listrik, Kemasan, Transport"
        )
        Spacer(Modifier.height(10.dp))
        KasirTextField(
            value = description,
            onValueChange = { description = it },
            label = "Keterangan",
            placeholder = "Detail pengeluaran"
        )
        Spacer(Modifier.height(10.dp))
        KasirTextField(
            value = amount,
            onValueChange = { amount = it.filter { c -> c.isDigit() } },
            label = "Nominal (Rp)*",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        Spacer(Modifier.height(16.dp))
        NeonPrimaryButton(
            text = "Simpan Pengeluaran",
            isLoading = isSubmitting,
            onClick = {
                onSave(
                    existing?.id.orEmpty(),
                    expenseDate,
                    category,
                    description,
                    amount.toDoubleOrNull() ?: 0.0
                )
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}
