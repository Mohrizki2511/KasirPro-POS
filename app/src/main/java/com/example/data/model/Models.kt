package com.example.data.model

data class User(
    val id: String = "",
    val username: String = "",
    val fullName: String = "",
    val role: String = "kasir", // "admin" | "kasir"
    val isActive: Boolean = true
) {
    val isAdmin: Boolean
        get() = role.equals("admin", ignoreCase = true)
}

data class StoreSettings(
    val storeName: String = "KasirPro POS",
    val storeAddress: String = "",
    val storePhone: String = "",
    val receiptFooter: String = "Terima kasih atas kunjungan Anda!",
    val taxPercent: Double = 0.0,
    val pointsPerAmount: Double = 10000.0
)

data class Product(
    val id: String = "",
    val clientId: String? = null,
    val sku: String = "",
    val name: String = "",
    val category: String = "",
    val costPrice: Double = 0.0,
    val sellPrice: Double = 0.0,
    val stock: Int = 0,
    val minStock: Int = 5,
    val unit: String = "pcs",
    val isActive: Boolean = true
) {
    val isLowStock: Boolean
        get() = stock <= minStock
}

data class StockLog(
    val id: String = "",
    val productId: String = "",
    val productName: String = "",
    val sku: String = "",
    val type: String = "", // IN | OUT | OPNAME | SALE | VOID
    val qtyChange: Int = 0,
    val stockBefore: Int = 0,
    val stockAfter: Int = 0,
    val notes: String = "",
    val createdBy: String = "",
    val createdAt: String = ""
)

data class DailyStockMutationRow(
    val date: String,
    val productId: String,
    val productName: String,
    val sku: String = "",
    val openingStock: Int,
    val saleQty: Int,
    val inQty: Int,
    val outQty: Int,
    val opnameQty: Int,
    val voidQty: Int = 0,
    val closingStock: Int
)

data class Customer(
    val id: String = "",
    val clientId: String? = null,
    val name: String = "",
    val phone: String = "",
    val notes: String = "",
    val totalSpent: Double = 0.0,
    val loyaltyPoints: Int = 0,
    val transactionCount: Int = 0
)

data class Shift(
    val id: String = "",
    val clientId: String? = null,
    val userId: String = "",
    val cashierName: String = "",
    val status: String = "OPEN", // OPEN | CLOSED
    val openingCash: Double = 0.0,
    val expectedCash: Double = 0.0,
    val actualCash: Double = 0.0,
    val cashDifference: Double = 0.0,
    val totalSales: Double = 0.0,
    val cashSales: Double = 0.0,
    val nonCashSales: Double = 0.0,
    val transactionCount: Int = 0,
    val openedAt: String = "",
    val closedAt: String = "",
    val notes: String = ""
)

data class TransactionItem(
    val productId: String = "",
    val sku: String = "",
    val productName: String = "",
    val unit: String = "pcs",
    val qty: Int = 1,
    val price: Double = 0.0,
    val costPrice: Double = 0.0,
    val subtotal: Double = 0.0
)

data class Transaction(
    val id: String = "",
    val clientId: String? = null,
    val invoiceNumber: String = "",
    val shiftId: String = "",
    val cashierId: String = "",
    val cashierName: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val items: List<TransactionItem> = emptyList(),
    val subtotal: Double = 0.0,
    val discountAmount: Double = 0.0,
    val taxAmount: Double = 0.0,
    val grandTotal: Double = 0.0,
    val paymentMethod: String = "TUNAI", // TUNAI | QRIS | TRANSFER | DEBIT
    val amountPaid: Double = 0.0,
    val changeAmount: Double = 0.0,
    val status: String = "COMPLETED", // COMPLETED | VOID
    val voidReason: String = "",
    val notes: String = "",
    val createdAt: String = "",
    val isPendingSync: Boolean = false
)

data class Expense(
    val id: String = "",
    val clientId: String? = null,
    val expenseDate: String = "",
    val category: String = "",
    val description: String = "",
    val amount: Double = 0.0,
    val createdBy: String = "",
    val createdAt: String = "",
    val isPendingSync: Boolean = false
)

data class PaymentBreakdownItem(
    val method: String = "",
    val amount: Double = 0.0,
    val count: Int = 0
)

data class TopProductItem(
    val productId: String = "",
    val name: String = "",
    val qtySold: Int = 0,
    val revenue: Double = 0.0,
    val transactionCount: Int = 0
)

data class DashboardSummary(
    val totalRevenue: Double = 0.0,
    val totalCost: Double = 0.0,
    val grossProfit: Double = 0.0,
    val totalExpenses: Double = 0.0,
    val netProfit: Double = 0.0,
    val transactionCount: Int = 0,
    val avgBasketSize: Double = 0.0,
    val paymentBreakdown: List<PaymentBreakdownItem> = emptyList(),
    val topProducts: List<TopProductItem> = emptyList(),
    val lowStockProducts: List<Product> = emptyList()
)

data class CartItem(
    val product: Product,
    val qty: Int
) {
    val lineSubtotal: Double
        get() = product.sellPrice * qty
}

data class HoldBill(
    val id: String,
    val label: String,
    val customerId: String,
    val customerName: String,
    val discountAmount: Double,
    val notes: String,
    val items: List<CartItem>,
    val savedAt: Long
)

data class OfflineQueueItem(
    val id: String,
    val action: String,
    val payloadJson: String,
    val clientId: String,
    val label: String,
    val createdAt: Long
)

enum class MainTab(val title: String) {
    POS("Kasir"),
    TRANSACTIONS("Transaksi"),
    PRODUCTS("Produk"),
    REPORTS("Laporan"),
    MORE("Lainnya")
}

enum class DateRangeFilter(val label: String) {
    TODAY("Hari Ini"),
    LAST_7_DAYS("7 Hari Terakhir"),
    THIS_MONTH("Bulan Ini"),
    CUSTOM("Custom")
}

enum class StockDateFilter(val label: String) {
    ALL("Semua Tanggal"),
    TODAY("Hari Ini"),
    LAST_7_DAYS("7 Hari Terakhir"),
    THIS_MONTH("Bulan Ini"),
    CUSTOM("Pilih Tanggal")
}

enum class ToastType {
    INFO, SUCCESS, WARNING, ERROR
}

data class ToastMessage(
    val id: String,
    val message: String,
    val type: ToastType = ToastType.INFO
)

enum class PaymentMethod(val code: String, val label: String) {
    TUNAI("TUNAI", "Tunai"),
    QRIS("QRIS", "QRIS"),
    TRANSFER("TRANSFER", "Transfer"),
    DEBIT("DEBIT", "Debit")
}

data class BluetoothPrinterDevice(
    val name: String,
    val address: String
)

data class BluetoothPrinterConfig(
    val deviceName: String = "",
    val deviceAddress: String = "",
    val paperWidthMm: Int = 58,
    val autoPrintOnPayment: Boolean = true
) {
    val isConnected: Boolean
        get() = deviceAddress.isNotBlank()
}

enum class ExportReportType(
    val title: String,
    val subtitle: String,
    val usesDateRange: Boolean = true
) {
    SALES_DETAIL(
        title = "Laporan Detail Penjualan",
        subtitle = "Rincian item produk terjual, qty, HPP & laba per nota",
        usesDateRange = true
    ),
    FINANCIAL(
        title = "Laporan Keuangan",
        subtitle = "Omzet, HPP, laba kotor/bersih, metode bayar & pengeluaran",
        usesDateRange = true
    ),
    TRANSACTIONS(
        title = "Laporan Transaksi",
        subtitle = "Daftar nota transaksi, diskon, pajak, metode bayar & status",
        usesDateRange = true
    ),
    CASHIER_SALES(
        title = "Laporan Penjualan Kasir",
        subtitle = "Rekap omzet per kasir dan rincian shift kasir",
        usesDateRange = true
    ),
    STOCK_MUTATION(
        title = "Laporan Mutasi Stok Harian",
        subtitle = "Saldo awal, penjualan, masuk, keluar, opname & saldo akhir",
        usesDateRange = true
    ),
    PRODUCT_STOCK(
        title = "Laporan Stok & Aset Produk",
        subtitle = "Daftar produk, harga modal/jual, stok & nilai aset",
        usesDateRange = false
    ),
    EXPENSES(
        title = "Laporan Pengeluaran",
        subtitle = "Daftar biaya operasional dan total pengeluaran",
        usesDateRange = true
    )
}

enum class ExportFileFormat(
    val label: String,
    val extension: String,
    val mimeType: String
) {
    EXCEL(
        label = "Excel (.xlsx)",
        extension = "xlsx",
        mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    ),
    PDF(
        label = "PDF (.pdf)",
        extension = "pdf",
        mimeType = "application/pdf"
    ),
    CSV(
        label = "CSV (.csv)",
        extension = "csv",
        mimeType = "text/csv"
    ),
    IMAGE(
        label = "Gambar (.png)",
        extension = "png",
        mimeType = "image/png"
    )
}

