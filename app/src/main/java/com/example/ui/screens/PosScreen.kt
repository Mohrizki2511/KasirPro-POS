package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Product
import com.example.ui.PosOverlay
import com.example.ui.PosUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassSecondaryButton
import com.example.ui.components.KasirTextField
import com.example.ui.components.NeonPrimaryButton
import com.example.ui.components.OnlineStatusBadge
import com.example.ui.components.SkeletonBox
import com.example.ui.components.StatusChip
import com.example.ui.theme.BgElevated
import com.example.ui.theme.BorderGlass
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DangerRedBg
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
fun PosScreen(
    state: PosUiState,
    onSearchChange: (String) -> Unit,
    onCategorySelect: (String) -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onProductTap: (Product) -> Unit,
    onOpenOverlay: (PosOverlay) -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top App Bar + Connection + Shift Status
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.storeSettings.storeName.ifBlank { "KasirPro POS" },
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Kasir: ${state.currentUser?.fullName?.ifBlank { state.currentUser.username } ?: "-"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (state.holdBills.isNotEmpty()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(SurfaceGlassBright)
                                    .border(1.dp, NeonGreenBorder, RoundedCornerShape(50))
                                    .clickable { onOpenOverlay(PosOverlay.HoldBillsSheet) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("hold_bills_chip")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bookmark,
                                    contentDescription = "Pesanan ditunda",
                                    tint = NeonGreen,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "${state.holdBills.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonGreen,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        OnlineStatusBadge(
                            isOnline = state.isOnline,
                            pendingCount = state.offlineQueue.size
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Active Shift Banner
                if (state.activeShift == null) {
                    GlassCard(
                        highlighted = false,
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Shift Kasir Belum Dibuka",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = WarningAmber
                                )
                                Text(
                                    text = "Input modal awal sebelum mulai transaksi.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            NeonPrimaryButton(
                                text = "Buka Shift",
                                icon = Icons.Rounded.LockOpen,
                                onClick = { onOpenOverlay(PosOverlay.OpenShiftModal) },
                                testTag = "open_shift_banner_button"
                            )
                        }
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(NeonGreenDim)
                            .border(1.dp, NeonGreenBorder, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Storefront,
                                contentDescription = null,
                                tint = NeonGreen,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Shift Aktif • ${state.activeShift.transactionCount} trx",
                                style = MaterialTheme.typography.labelMedium,
                                color = NeonGreen
                            )
                        }
                        Text(
                            text = FormatUtils.formatRupiah(state.activeShift.totalSales),
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = JetBrainsMono,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Search + Barcode Scan Button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    KasirTextField(
                        value = state.posSearchQuery,
                        onValueChange = onSearchChange,
                        label = "Cari produk / SKU",
                        placeholder = "Ketik nama atau kode...",
                        leadingIcon = Icons.Rounded.Search,
                        trailingContent = if (state.posSearchQuery.isNotEmpty()) {
                            {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Bersihkan", tint = TextSecondary)
                                }
                            }
                        } else null,
                        modifier = Modifier.weight(1f),
                        testTag = "pos_search_input"
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(SurfaceGlassBright)
                            .border(1.dp, NeonGreenBorder, RoundedCornerShape(14.dp))
                            .clickable { onOpenOverlay(PosOverlay.BarcodeScannerModal) }
                            .testTag("pos_scan_barcode_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.QrCodeScanner,
                            contentDescription = "Scan Barcode",
                            tint = NeonGreen,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Horizontal Category Chips
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    CategoryChip(
                        label = "Semua",
                        selected = state.posSelectedCategory.isBlank(),
                        onClick = { onCategorySelect("") }
                    )
                    state.posCategories.forEach { cat ->
                        CategoryChip(
                            label = cat,
                            selected = state.posSelectedCategory.equals(cat, ignoreCase = true),
                            onClick = { onCategorySelect(cat) }
                        )
                    }
                }
            }

            // Product Grid with Pull-to-Refresh
            PullToRefreshBox(
                isRefreshing = state.isRefreshingPos,
                onRefresh = onRefresh,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when {
                    state.isLoadingPosProducts -> {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 154.dp),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 4.dp,
                                bottom = if (state.cartItems.isNotEmpty()) 96.dp else 16.dp
                            ),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(6) {
                                SkeletonBox(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(136.dp)
                                )
                            }
                        }
                    }

                    state.posProducts.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp)
                        ) {
                            EmptyStateCard(
                                icon = Icons.Rounded.Inventory2,
                                title = "Belum Ada Produk",
                                subtitle = "Produk yang aktif akan tampil di sini. Muat ulang atau tambah produk di tab Produk.",
                                actionLabel = "Muat Ulang",
                                onAction = onRefresh
                            )
                        }
                    }

                    else -> {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 154.dp),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 4.dp,
                                bottom = if (state.cartItems.isNotEmpty()) 98.dp else 16.dp
                            ),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(state.posProducts, key = { it.id }) { product ->
                                val inCartQty = state.cartItems
                                    .firstOrNull { it.product.id == product.id }?.qty ?: 0
                                PosProductCard(
                                    product = product,
                                    inCartQty = inCartQty,
                                    isRecentlyTapped = state.lastTappedProductId == product.id,
                                    onTap = { onProductTap(product) }
                                )
                            }
                            if (state.posHasMore) {
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    GlassSecondaryButton(
                                        text = "Muat Lebih Banyak",
                                        onClick = onLoadMore,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Floating Cart Bar above Navigation Bar
        if (state.cartItems.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(NeonGreen)
                        .clickable { onOpenOverlay(PosOverlay.CartSheet) }
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .testTag("floating_cart_bar")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(OnNeonGreen.copy(alpha = 0.14f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ShoppingBag,
                                contentDescription = null,
                                tint = OnNeonGreen,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "${state.cartTotalCount} Item di Keranjang",
                                style = MaterialTheme.typography.labelLarge,
                                color = OnNeonGreen,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Ketuk untuk bayar",
                                style = MaterialTheme.typography.labelSmall,
                                color = OnNeonGreen.copy(alpha = 0.8f)
                            )
                        }
                    }
                    Text(
                        text = FormatUtils.formatRupiah(state.cartGrandTotal),
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = JetBrainsMono,
                        color = OnNeonGreen,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun CategoryChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) NeonGreenDim else SurfaceGlass)
            .border(
                1.dp,
                if (selected) NeonGreenBorder else BorderGlass,
                RoundedCornerShape(50)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) NeonGreen else TextSecondary,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun PosProductCard(
    product: Product,
    inCartQty: Int,
    isRecentlyTapped: Boolean,
    onTap: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (isRecentlyTapped) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "productTapScale"
    )

    GlassCard(
        highlighted = inCartQty > 0,
        onClick = onTap,
        contentPadding = PaddingValues(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .testTag("pos_product_card_${product.id}")
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            val stockColor = if (product.isLowStock) DangerRed else NeonGreen
            val stockBg = if (product.isLowStock) DangerRedBg else NeonGreenDim
            StatusChip(
                text = "Stok ${product.stock}",
                color = stockColor,
                bgColor = stockBg
            )
            if (inCartQty > 0) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(NeonGreen)
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "${inCartQty}x",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMono,
                        color = OnNeonGreen,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        Text(
            text = product.name,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.height(40.dp)
        )

        if (product.sku.isNotBlank()) {
            Text(
                text = product.sku,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMono,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.height(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = FormatUtils.formatRupiah(product.sellPrice),
                style = MaterialTheme.typography.titleMedium,
                fontFamily = JetBrainsMono,
                color = NeonGreen,
                fontWeight = FontWeight.Bold
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(BgElevated)
                    .border(1.dp, BorderGlass, RoundedCornerShape(9.dp))
            ) {
                Icon(
                    imageVector = Icons.Rounded.AddShoppingCart,
                    contentDescription = "Tambah ke keranjang",
                    tint = TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
