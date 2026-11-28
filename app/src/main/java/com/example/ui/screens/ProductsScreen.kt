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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.activity.compose.BackHandler
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.DailyStockMutationRow
import com.example.data.model.Product
import com.example.data.model.StockDateFilter
import com.example.data.model.StockLog
import com.example.ui.PosOverlay
import com.example.ui.PosUiState
import com.example.ui.components.BarcodeScannerOverlay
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
import com.example.ui.theme.OnNeonGreen
import com.example.ui.theme.SurfaceGlass
import com.example.ui.theme.SurfaceGlassBright
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberBg
import com.example.util.FormatUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductsScreen(
    state: PosUiState,
    onSelectSubTab: (Int) -> Unit,
    onUpdateFilters: (keyword: String, category: String, lowStockOnly: Boolean) -> Unit,
    onRefreshProducts: () -> Unit,
    onLoadMoreProducts: () -> Unit,
    onLoadStockLogs: (reset: Boolean, typeFilter: String) -> Unit,
    onUpdateStockLogsSearch: (String) -> Unit,
    onSelectStockLogsViewMode: (Int) -> Unit,
    onSelectStockLogsTypeFilter: (String) -> Unit,
    onUpdateStockLogsDateFilter: (StockDateFilter, String, String) -> Unit,
    onOpenOverlay: (PosOverlay) -> Unit
) {
    val isAdmin = state.currentUser?.isAdmin == true
    var showStockDatePicker by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Text(
                    text = "Produk & Stok",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )

                if (isAdmin) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SubTabButton(
                            label = "Katalog Produk",
                            selected = state.catalogSubTab == 0,
                            onClick = { onSelectSubTab(0) },
                            modifier = Modifier.weight(1f)
                        )
                        SubTabButton(
                            label = "Mutasi Stok",
                            selected = state.catalogSubTab == 1,
                            onClick = { onSelectSubTab(1) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (state.catalogSubTab == 0 || !isAdmin) {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    KasirTextField(
                        value = state.catalogSearchQuery,
                        onValueChange = { kw ->
                            onUpdateFilters(kw, state.catalogCategory, state.catalogLowStockOnly)
                        },
                        label = "Cari nama atau SKU produk",
                        leadingIcon = Icons.Rounded.Search,
                        trailingContent = if (state.catalogSearchQuery.isNotEmpty()) {
                            {
                                IconButton(onClick = {
                                    onUpdateFilters("", state.catalogCategory, state.catalogLowStockOnly)
                                }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Bersihkan", tint = TextSecondary)
                                }
                            }
                        } else null,
                        testTag = "catalog_search_input"
                    )

                    Spacer(Modifier.height(8.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        CategoryChip(
                            label = "Stok Menipis",
                            selected = state.catalogLowStockOnly,
                            onClick = {
                                onUpdateFilters(
                                    state.catalogSearchQuery,
                                    state.catalogCategory,
                                    !state.catalogLowStockOnly
                                )
                            }
                        )
                        CategoryChip(
                            label = "Semua Kategori",
                            selected = state.catalogCategory.isBlank(),
                            onClick = {
                                onUpdateFilters(state.catalogSearchQuery, "", state.catalogLowStockOnly)
                            }
                        )
                        state.posCategories.forEach { cat ->
                            CategoryChip(
                                label = cat,
                                selected = state.catalogCategory.equals(cat, ignoreCase = true),
                                onClick = {
                                    onUpdateFilters(state.catalogSearchQuery, cat, state.catalogLowStockOnly)
                                }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }

                PullToRefreshBox(
                    isRefreshing = state.isRefreshingCatalog,
                    onRefresh = onRefreshProducts,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    when {
                        state.isLoadingCatalog -> {
                            LazyColumn(
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(5) {
                                    SkeletonBox(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(104.dp)
                                    )
                                }
                            }
                        }

                        state.catalogProducts.isEmpty() -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp)
                            ) {
                                EmptyStateCard(
                                    icon = Icons.Rounded.Inventory2,
                                    title = "Produk Tidak Ditemukan",
                                    subtitle = if (isAdmin) {
                                        "Tambah produk baru dengan tombol + di kanan bawah."
                                    } else {
                                        "Belum ada data produk yang cocok dengan filter."
                                    },
                                    actionLabel = if (isAdmin) "Tambah Produk" else "Muat Ulang",
                                    onAction = {
                                        if (isAdmin) onOpenOverlay(PosOverlay.ProductFormModal(null))
                                        else onRefreshProducts()
                                    }
                                )
                            }
                        }

                        else -> {
                            LazyColumn(
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 4.dp,
                                    bottom = if (isAdmin) 88.dp else 16.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(state.catalogProducts, key = { it.id }) { product ->
                                    CatalogProductCard(
                                        product = product,
                                        isAdmin = isAdmin,
                                        onEdit = { onOpenOverlay(PosOverlay.ProductFormModal(product)) },
                                        onDelete = { onOpenOverlay(PosOverlay.DeleteProductConfirm(product)) },
                                        onAdjustStock = { onOpenOverlay(PosOverlay.AdjustStockModal(product)) }
                                    )
                                }
                                if (state.catalogHasMore) {
                                    item {
                                        GlassSecondaryButton(
                                            text = "Muat Lebih Banyak",
                                            onClick = onLoadMoreProducts,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Admin Stock Mutation Logs & Daily Table Sub-Tab
                val productSkuById = remember(state.catalogProducts, state.posProducts) {
                    (state.posProducts + state.catalogProducts)
                        .filter { it.id.isNotBlank() && it.sku.isNotBlank() }
                        .associate { it.id to it.sku }
                }

                val searchKw = state.stockLogsSearchQuery.trim()
                val typeFilter = state.stockLogsTypeFilter.trim().uppercase()
                val (dateFrom, dateTo) = remember(
                    state.stockLogsDateFilter,
                    state.stockLogsCustomFrom,
                    state.stockLogsCustomTo
                ) {
                    when (state.stockLogsDateFilter) {
                        StockDateFilter.ALL -> "" to ""
                        StockDateFilter.TODAY -> FormatUtils.todayApiDate() to FormatUtils.todayApiDate()
                        StockDateFilter.LAST_7_DAYS -> FormatUtils.dateOffsetApiDate(6) to FormatUtils.todayApiDate()
                        StockDateFilter.THIS_MONTH -> FormatUtils.monthStartApiDate() to FormatUtils.todayApiDate()
                        StockDateFilter.CUSTOM -> {
                            val from = state.stockLogsCustomFrom.ifBlank { FormatUtils.todayApiDate() }
                            val to = state.stockLogsCustomTo.ifBlank { from }
                            from to to
                        }
                    }
                }

                val dailyRows = remember(
                    state.stockLogs,
                    productSkuById,
                    searchKw,
                    typeFilter,
                    dateFrom,
                    dateTo
                ) {
                    buildDailyStockMutations(
                        logs = state.stockLogs,
                        productSkuById = productSkuById
                    ).filter { row ->
                        val matchKw = searchKw.isBlank() ||
                            row.productName.contains(searchKw, ignoreCase = true) ||
                            row.productId.contains(searchKw, ignoreCase = true) ||
                            row.sku.contains(searchKw, ignoreCase = true)
                        val matchType = when (typeFilter) {
                            "IN" -> row.inQty > 0
                            "OUT" -> row.outQty > 0
                            "OPNAME" -> row.opnameQty != 0
                            "SALE" -> row.saleQty > 0
                            "VOID" -> row.voidQty > 0
                            else -> true
                        }
                        val matchDate = (dateFrom.isBlank() && dateTo.isBlank()) ||
                            (row.date.length == 10 &&
                                (dateFrom.isBlank() || row.date >= dateFrom) &&
                                (dateTo.isBlank() || row.date <= dateTo))
                        matchKw && matchType && matchDate
                    }
                }

                val filteredLogs = remember(state.stockLogs, productSkuById, searchKw, typeFilter) {
                    state.stockLogs.filter { log ->
                        val resolvedSku = log.sku.ifBlank { productSkuById[log.productId].orEmpty() }
                        val matchKw = searchKw.isBlank() ||
                            log.productName.contains(searchKw, ignoreCase = true) ||
                            log.productId.contains(searchKw, ignoreCase = true) ||
                            resolvedSku.contains(searchKw, ignoreCase = true)
                        val matchType = typeFilter.isBlank() ||
                            log.type.equals(typeFilter, ignoreCase = true)
                        matchKw && matchType
                    }
                }

                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    // Search + Barcode Scan Button (matching Kasir menu)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        KasirTextField(
                            value = state.stockLogsSearchQuery,
                            onValueChange = onUpdateStockLogsSearch,
                            label = "Cari produk / SKU",
                            placeholder = "Ketik nama atau kode...",
                            leadingIcon = Icons.Rounded.Search,
                            trailingContent = if (state.stockLogsSearchQuery.isNotEmpty()) {
                                {
                                    IconButton(onClick = { onUpdateStockLogsSearch("") }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Bersihkan", tint = TextSecondary)
                                    }
                                }
                            } else null,
                            modifier = Modifier.weight(1f),
                            testTag = "stock_logs_search_input"
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(SurfaceGlassBright)
                                .border(1.dp, NeonGreenBorder, RoundedCornerShape(14.dp))
                                .clickable { onOpenOverlay(PosOverlay.StockLogsBarcodeScannerModal) }
                                .testTag("stock_logs_scan_barcode_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.QrCodeScanner,
                                contentDescription = "Scan Barcode",
                                tint = NeonGreen,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    // View Mode Switcher: Tabel Harian vs Detail Log
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SubTabButton(
                            label = "Tabel Harian",
                            selected = state.stockLogsViewMode == 0,
                            onClick = { onSelectStockLogsViewMode(0) },
                            modifier = Modifier.weight(1f)
                        )
                        SubTabButton(
                            label = "Detail Log",
                            selected = state.stockLogsViewMode == 1,
                            onClick = { onSelectStockLogsViewMode(1) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        listOf("" to "Semua", "IN" to "Masuk", "OUT" to "Keluar", "OPNAME" to "Opname", "SALE" to "Penjualan", "VOID" to "Void")
                            .forEach { (code, label) ->
                                CategoryChip(
                                    label = label,
                                    selected = state.stockLogsTypeFilter == code,
                                    onClick = { onSelectStockLogsTypeFilter(code) }
                                )
                            }
                    }

                    if (state.stockLogsViewMode == 0) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            StockDateFilter.entries.forEach { df ->
                                val chipLabel = if (df == StockDateFilter.CUSTOM &&
                                    state.stockLogsDateFilter == StockDateFilter.CUSTOM &&
                                    state.stockLogsCustomFrom.isNotBlank()
                                ) {
                                    val fromDisp = FormatUtils.apiDateToDisplay(state.stockLogsCustomFrom)
                                    val toDisp = FormatUtils.apiDateToDisplay(state.stockLogsCustomTo.ifBlank { state.stockLogsCustomFrom })
                                    if (fromDisp == toDisp) fromDisp else "$fromDisp - $toDisp"
                                } else {
                                    df.label
                                }
                                CategoryChip(
                                    label = chipLabel,
                                    selected = state.stockLogsDateFilter == df,
                                    onClick = {
                                        if (df == StockDateFilter.CUSTOM) {
                                            showStockDatePicker = true
                                        } else {
                                            onUpdateStockLogsDateFilter(df, state.stockLogsCustomFrom, state.stockLogsCustomTo)
                                        }
                                    }
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }

                PullToRefreshBox(
                    isRefreshing = state.isLoadingStockLogs && state.stockLogs.isNotEmpty(),
                    onRefresh = { onLoadStockLogs(true, state.stockLogsTypeFilter) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    when {
                        state.isLoadingStockLogs && state.stockLogs.isEmpty() -> {
                            LazyColumn(
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(5) {
                                    SkeletonBox(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(84.dp)
                                    )
                                }
                            }
                        }

                        state.stockLogsViewMode == 0 -> {
                            if (dailyRows.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(16.dp)
                                ) {
                                    EmptyStateCard(
                                        icon = Icons.Rounded.History,
                                        title = "Belum Ada Data Mutasi Harian",
                                        subtitle = "Mutasi harian per produk akan muncul di sini sesuai filter dan pencarian.",
                                        actionLabel = "Muat Ulang",
                                        onAction = { onLoadStockLogs(true, state.stockLogsTypeFilter) }
                                    )
                                }
                            } else {
                                DailyStockMutationTable(
                                    rows = dailyRows,
                                    hasMore = state.stockLogsHasMore,
                                    onLoadMore = { onLoadStockLogs(false, state.stockLogsTypeFilter) },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }

                        filteredLogs.isEmpty() -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp)
                            ) {
                                EmptyStateCard(
                                    icon = Icons.Rounded.History,
                                    title = "Belum Ada Riwayat Mutasi",
                                    subtitle = "Mutasi stok masuk, keluar, opname, dan penjualan akan muncul di sini.",
                                    actionLabel = "Muat Ulang",
                                    onAction = { onLoadStockLogs(true, state.stockLogsTypeFilter) }
                                )
                            }
                        }

                        else -> {
                            LazyColumn(
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(filteredLogs, key = { it.id }) { log ->
                                    StockLogCard(
                                        log = log,
                                        resolvedSku = log.sku.ifBlank { productSkuById[log.productId].orEmpty() }
                                    )
                                }
                                if (state.stockLogsHasMore) {
                                    item {
                                        GlassSecondaryButton(
                                            text = "Muat Lebih Banyak",
                                            onClick = { onLoadStockLogs(false, state.stockLogsTypeFilter) },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isAdmin && state.catalogSubTab == 0) {
            FloatingActionButton(
                onClick = { onOpenOverlay(PosOverlay.ProductFormModal(null)) },
                containerColor = NeonGreen,
                contentColor = OnNeonGreen,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("add_product_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Tambah Produk")
            }
        }
    }

    if (showStockDatePicker) {
        val pickerState = rememberDateRangePickerState()
        DatePickerDialog(
            onDismissRequest = { showStockDatePicker = false },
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
                    showStockDatePicker = false
                    onUpdateStockLogsDateFilter(StockDateFilter.CUSTOM, start, end)
                }) {
                    Text("Terapkan", color = NeonGreen)
                }
            },
            dismissButton = {
                TextButton(onClick = { showStockDatePicker = false }) {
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
                            text = " Pilih Tanggal Tabel Harian",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            )
        }
    }
}

@Composable
private fun SubTabButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) NeonGreenDim else SurfaceGlass)
            .border(1.dp, if (selected) NeonGreen else BorderGlass, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) NeonGreen else TextSecondary
        )
    }
}

@Composable
private fun CatalogProductCard(
    product: Product,
    isAdmin: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAdjustStock: () -> Unit
) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${product.sku.ifBlank { "-" }} • ${product.category.ifBlank { "Umum" }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            StatusChip(
                text = "${product.stock} ${product.unit}",
                color = if (product.isLowStock) DangerRed else NeonGreen,
                bgColor = if (product.isLowStock) DangerRedBg else NeonGreenDim
            )
        }

        Spacer(Modifier.height(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Text(
                    text = "Jual: ${FormatUtils.formatRupiah(product.sellPrice)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = JetBrainsMono,
                    color = NeonGreen,
                    fontWeight = FontWeight.Bold
                )
                if (isAdmin) {
                    Text(
                        text = "HPP: ${FormatUtils.formatRupiah(product.costPrice)} • Min: ${product.minStock}",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = JetBrainsMono,
                        color = TextMuted
                    )
                }
            }

            if (isAdmin) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onAdjustStock, modifier = Modifier.size(44.dp)) {
                        Icon(Icons.Rounded.Tune, contentDescription = "Sesuaikan stok", tint = InfoBlue)
                    }
                    IconButton(onClick = onEdit, modifier = Modifier.size(44.dp)) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit produk", tint = NeonGreen)
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(44.dp)) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus produk", tint = DangerRed)
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyStockMutationTable(
    rows: List<DailyStockMutationRow>,
    hasMore: Boolean,
    onLoadMore: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hScrollState = rememberScrollState()

    Column(
        modifier = modifier
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(SurfaceGlass)
                .border(1.dp, BorderGlass, RoundedCornerShape(16.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(hScrollState)
            ) {
                Column {
                    // Table Header
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .background(SurfaceGlassBright)
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        TableHeaderCell("Tgl", 98.dp, TextAlign.Start)
                        TableHeaderCell("productId", 156.dp, TextAlign.Start)
                        TableHeaderCell("productName", 172.dp, TextAlign.Start)
                        TableHeaderCell("Saldo Awal", 74.dp, TextAlign.End)
                        TableHeaderCell("Sale", 54.dp, TextAlign.End)
                        TableHeaderCell("In", 54.dp, TextAlign.End)
                        TableHeaderCell("Out", 54.dp, TextAlign.End)
                        TableHeaderCell("Opname", 68.dp, TextAlign.End)
                        TableHeaderCell("Saldo Akhir", 78.dp, TextAlign.End)
                    }
                    HorizontalDivider(
                        color = BorderGlass,
                        modifier = Modifier.width(832.dp)
                    )

                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 8.dp)
                    ) {
                        items(rows, key = { "${it.date}_${it.productId}" }) { row ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = row.date,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = JetBrainsMono,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    modifier = Modifier.width(98.dp)
                                )
                                Text(
                                    text = row.productId.ifBlank { "-" },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMono,
                                    color = TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .width(156.dp)
                                        .padding(end = 8.dp)
                                )
                                Column(
                                    modifier = Modifier
                                        .width(172.dp)
                                        .padding(end = 8.dp)
                                ) {
                                    Text(
                                        text = row.productName.ifBlank { row.productId },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (row.sku.isNotBlank()) {
                                        Text(
                                            text = row.sku,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = JetBrainsMono,
                                            color = TextMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                TableNumberCell(
                                    text = row.openingStock.toString(),
                                    width = 74.dp,
                                    color = TextPrimary
                                )
                                TableNumberCell(
                                    text = row.saleQty.toString(),
                                    width = 54.dp,
                                    color = if (row.saleQty > 0) DangerRed else TextMuted
                                )
                                TableNumberCell(
                                    text = row.inQty.toString(),
                                    width = 54.dp,
                                    color = if (row.inQty > 0) NeonGreen else TextMuted
                                )
                                TableNumberCell(
                                    text = row.outQty.toString(),
                                    width = 54.dp,
                                    color = if (row.outQty > 0) WarningAmber else TextMuted
                                )
                                val opnamePrefix = if (row.opnameQty > 0) "+" else ""
                                val opnameColor = when {
                                    row.opnameQty < 0 -> DangerRed
                                    row.opnameQty > 0 -> NeonGreen
                                    else -> TextMuted
                                }
                                TableNumberCell(
                                    text = "$opnamePrefix${row.opnameQty}",
                                    width = 68.dp,
                                    color = opnameColor,
                                    bold = row.opnameQty != 0
                                )
                                TableNumberCell(
                                    text = row.closingStock.toString(),
                                    width = 78.dp,
                                    color = NeonGreen,
                                    bold = true
                                )
                            }
                            HorizontalDivider(
                                color = BorderGlass.copy(alpha = 0.5f),
                                modifier = Modifier.width(832.dp)
                            )
                        }
                    }
                }
            }
        }

        if (hasMore) {
            Spacer(Modifier.height(10.dp))
            GlassSecondaryButton(
                text = "Muat Data Lebih Lama",
                onClick = onLoadMore,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun TableHeaderCell(
    text: String,
    width: androidx.compose.ui.unit.Dp,
    align: TextAlign
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = TextPrimary,
        fontWeight = FontWeight.Bold,
        textAlign = align,
        maxLines = 1,
        modifier = Modifier.width(width)
    )
}

@Composable
private fun TableNumberCell(
    text: String,
    width: androidx.compose.ui.unit.Dp,
    color: androidx.compose.ui.graphics.Color,
    bold: Boolean = false
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        fontFamily = JetBrainsMono,
        color = color,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        textAlign = TextAlign.End,
        maxLines = 1,
        modifier = Modifier.width(width)
    )
}

internal fun buildDailyStockMutations(
    logs: List<StockLog>,
    productSkuById: Map<String, String>
): List<DailyStockMutationRow> {
    if (logs.isEmpty()) return emptyList()

    val grouped = logs
        .filter { it.productId.isNotBlank() || it.productName.isNotBlank() }
        .groupBy { log ->
            val dateKey = FormatUtils.toApiDateKey(log.createdAt).ifBlank { "-" }
            val prodKey = log.productId.ifBlank { log.productName }
            dateKey to prodKey
        }

    return grouped.map { (key, dayLogs) ->
        val (dateKey, prodKey) = key
        val ordered = dayLogs.sortedWith(
            compareBy<StockLog>(
                { FormatUtils.parseTimestampMillis(it.createdAt) },
                { it.id }
            )
        )
        val firstLog = ordered.first()
        val lastLog = ordered.last()

        val openingStock = firstLog.stockBefore
        val saleQty = -ordered.filter { it.type.equals("SALE", ignoreCase = true) }.sumOf { it.qtyChange }
        val inQty = ordered.filter { it.type.equals("IN", ignoreCase = true) }.sumOf { it.qtyChange }
        val outQty = -ordered.filter { it.type.equals("OUT", ignoreCase = true) }.sumOf { it.qtyChange }
        val opnameQty = ordered.filter { it.type.uppercase().startsWith("OPNA") }.sumOf { it.qtyChange }
        val voidQty = ordered.filter { it.type.equals("VOID", ignoreCase = true) }.sumOf { it.qtyChange }

        val formulaClosing = openingStock - saleQty + inQty - outQty + opnameQty + voidQty
        val closingStock = if (formulaClosing == lastLog.stockAfter) formulaClosing else lastLog.stockAfter

        val resolvedName = ordered.lastOrNull { it.productName.isNotBlank() }?.productName ?: prodKey
        val resolvedSku = ordered.firstOrNull { it.sku.isNotBlank() }?.sku
            ?: productSkuById[firstLog.productId].orEmpty()

        DailyStockMutationRow(
            date = dateKey,
            productId = firstLog.productId,
            productName = resolvedName,
            sku = resolvedSku,
            openingStock = openingStock,
            saleQty = saleQty,
            inQty = inQty,
            outQty = outQty,
            opnameQty = opnameQty,
            voidQty = voidQty,
            closingStock = closingStock
        )
    }.sortedWith(
        compareByDescending<DailyStockMutationRow> { it.date }
            .thenBy { it.productName.lowercase() }
    )
}

@Composable
private fun StockLogCard(
    log: StockLog,
    resolvedSku: String = ""
) {
    val (color, bg) = when (log.type.uppercase()) {
        "IN", "VOID" -> NeonGreen to NeonGreenDim
        "OUT", "SALE" -> DangerRed to DangerRedBg
        else -> WarningAmber to WarningAmberBg
    }
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = log.productName.ifBlank { log.productId },
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Text(
                    text = buildString {
                        append(FormatUtils.formatDateTimeDisplay(log.createdAt))
                        append(" • ")
                        append(log.createdBy.ifBlank { "-" })
                        if (resolvedSku.isNotBlank()) append(" • $resolvedSku")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            StatusChip(text = log.type, color = color, bgColor = bg)
        }
        Spacer(Modifier.height(6.dp))
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = log.notes.ifBlank { "Tanpa catatan" },
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
                modifier = Modifier.weight(1f)
            )
            val sign = if (log.qtyChange > 0) "+" else ""
            Text(
                text = "$sign${log.qtyChange} (${log.stockBefore} → ${log.stockAfter})",
                style = MaterialTheme.typography.labelMedium,
                fontFamily = JetBrainsMono,
                color = color
            )
        }
    }
}

@Composable
fun ProductFormModal(
    existing: Product?,
    isSubmitting: Boolean,
    onSave: (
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
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var sku by remember { mutableStateOf(existing?.sku.orEmpty()) }
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var category by remember { mutableStateOf(existing?.category.orEmpty()) }
    var costPrice by remember { mutableStateOf(existing?.costPrice?.toLong()?.toString().orEmpty()) }
    var sellPrice by remember { mutableStateOf(existing?.sellPrice?.toLong()?.toString().orEmpty()) }
    var stock by remember { mutableStateOf(existing?.stock?.toString() ?: "0") }
    var minStock by remember { mutableStateOf(existing?.minStock?.toString() ?: "5") }
    var unit by remember { mutableStateOf(existing?.unit ?: "pcs") }
    var isActive by remember { mutableStateOf(existing?.isActive ?: true) }
    var showSkuScanner by remember { mutableStateOf(false) }

    if (showSkuScanner) {
        BackHandler { showSkuScanner = false }
        BarcodeScannerOverlay(
            onCodeScanned = { scannedCode ->
                sku = scannedCode.trim()
                showSkuScanner = false
            },
            onDismiss = { showSkuScanner = false },
            manualSubmitLabel = "Gunakan"
        )
    } else {
        KasirModalDialog(
            title = if (existing == null) "Tambah Produk" else "Edit Produk",
            onDismiss = onDismiss
        ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            KasirTextField(
                value = sku,
                onValueChange = { sku = it },
                label = "SKU / Barcode",
                placeholder = "Contoh: BRG-001",
                modifier = Modifier.weight(1f),
                testTag = "product_sku_input"
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(SurfaceGlassBright)
                    .border(1.dp, NeonGreenBorder, RoundedCornerShape(14.dp))
                    .clickable { showSkuScanner = true }
                    .testTag("product_scan_barcode_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.QrCodeScanner,
                    contentDescription = "Scan Barcode SKU",
                    tint = NeonGreen,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        KasirTextField(value = name, onValueChange = { name = it }, label = "Nama Produk*")
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KasirTextField(value = category, onValueChange = { category = it }, label = "Kategori", modifier = Modifier.weight(1f))
            KasirTextField(value = unit, onValueChange = { unit = it }, label = "Satuan", modifier = Modifier.weight(0.7f))
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KasirTextField(
                value = costPrice,
                onValueChange = { costPrice = it.filter { c -> c.isDigit() } },
                label = "Harga Modal (Rp)",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
            KasirTextField(
                value = sellPrice,
                onValueChange = { sellPrice = it.filter { c -> c.isDigit() } },
                label = "Harga Jual (Rp)*",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KasirTextField(
                value = stock,
                onValueChange = { stock = it.filter { c -> c.isDigit() } },
                label = "Stok Awal",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
            KasirTextField(
                value = minStock,
                onValueChange = { minStock = it.filter { c -> c.isDigit() } },
                label = "Stok Minimum",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Produk Aktif", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
            Switch(
                checked = isActive,
                onCheckedChange = { isActive = it },
                colors = SwitchDefaults.colors(checkedThumbColor = OnNeonGreen, checkedTrackColor = NeonGreen)
            )
        }
        Spacer(Modifier.height(16.dp))
        NeonPrimaryButton(
            text = "Simpan Produk",
            isLoading = isSubmitting,
            onClick = {
                onSave(
                    existing?.id.orEmpty(),
                    sku,
                    name,
                    category,
                    costPrice.toDoubleOrNull() ?: 0.0,
                    sellPrice.toDoubleOrNull() ?: 0.0,
                    stock.toIntOrNull() ?: 0,
                    minStock.toIntOrNull() ?: 5,
                    unit,
                    isActive
                )
            },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun AdjustStockModal(
    product: Product,
    isSubmitting: Boolean,
    onSubmit: (type: String, qtyChange: Int, notes: String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedType by remember { mutableStateOf("IN") }
    var qtyText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    val parsedQty = qtyText.toIntOrNull()
    val opnameDiff = if (selectedType == "OPNAME" && parsedQty != null) {
        parsedQty - product.stock
    } else {
        null
    }

    KasirModalDialog(
        title = "Sesuaikan Stok",
        subtitle = "${product.name} (Stok saat ini: ${product.stock} ${product.unit})",
        onDismiss = onDismiss
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("IN" to "Masuk", "OUT" to "Keluar", "OPNAME" to "Opname").forEach { (code, label) ->
                CategoryChip(
                    label = label,
                    selected = selectedType == code,
                    onClick = { selectedType = code }
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        KasirTextField(
            value = qtyText,
            onValueChange = { qtyText = it.filter { c -> c.isDigit() } },
            label = if (selectedType == "OPNAME") "Stok Fisik Akhir (${product.unit})" else "Jumlah (${product.unit})",
            placeholder = if (selectedType == "OPNAME") "Contoh: ${product.stock.coerceAtLeast(0)}" else "",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            testTag = "adjust_stock_qty_input"
        )
        if (selectedType == "OPNAME" && parsedQty != null && opnameDiff != null) {
            Spacer(Modifier.height(10.dp))
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(12.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Stok Sistem",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Text(
                        text = "${product.stock} ${product.unit}",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = JetBrainsMono,
                        color = TextPrimary
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Stok Baru (Fisik Akhir)",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Text(
                        text = "$parsedQty ${product.unit}",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                        color = NeonGreen
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Selisih Stok",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    val diffPrefix = if (opnameDiff > 0) "+" else ""
                    val diffColor = when {
                        opnameDiff < 0 -> DangerRed
                        opnameDiff > 0 -> NeonGreen
                        else -> TextSecondary
                    }
                    Text(
                        text = "$diffPrefix$opnameDiff ${product.unit}",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                        color = diffColor
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        KasirTextField(
            value = notes,
            onValueChange = { notes = it },
            label = "Catatan Mutasi",
            placeholder = "Contoh: Restock supplier / selisih opname"
        )
        Spacer(Modifier.height(16.dp))
        NeonPrimaryButton(
            text = "Simpan Penyesuaian",
            isLoading = isSubmitting,
            enabled = parsedQty != null,
            onClick = {
                val qtyToSend = if (selectedType == "OPNAME") {
                    (parsedQty ?: 0) - product.stock
                } else {
                    parsedQty ?: 0
                }
                onSubmit(selectedType, qtyToSend, notes)
            },
            modifier = Modifier.fillMaxWidth(),
            testTag = "adjust_stock_submit_button"
        )
    }
}
