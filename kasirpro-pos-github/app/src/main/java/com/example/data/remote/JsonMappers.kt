package com.example.data.remote

import com.example.data.model.Customer
import com.example.data.model.DashboardSummary
import com.example.data.model.Expense
import com.example.data.model.PaymentBreakdownItem
import com.example.data.model.Product
import com.example.data.model.Shift
import com.example.data.model.StockLog
import com.example.data.model.StoreSettings
import com.example.data.model.TopProductItem
import com.example.data.model.Transaction
import com.example.data.model.TransactionItem
import com.example.data.model.User
import com.example.util.FormatUtils
import org.json.JSONArray
import org.json.JSONObject

object JsonMappers {

    private fun JSONObject.optDoubleSafe(key: String, default: Double = 0.0): Double {
        if (!has(key) || isNull(key)) return default
        return FormatUtils.parseNumber(opt(key))
    }

    private fun JSONObject.optIntSafe(key: String, default: Int = 0): Int {
        if (!has(key) || isNull(key)) return default
        return FormatUtils.parseIntSafe(opt(key))
    }

    private fun JSONObject.optBoolSafe(key: String, default: Boolean = true): Boolean {
        if (!has(key) || isNull(key)) return default
        return when (val v = opt(key)) {
            is Boolean -> v
            is String -> v.equals("true", ignoreCase = true) || v == "1"
            is Number -> v.toInt() != 0
            else -> default
        }
    }

    fun parseUser(obj: JSONObject): User = User(
        id = obj.optString("id", ""),
        username = obj.optString("username", ""),
        fullName = obj.optString("fullName", obj.optString("name", "")),
        role = obj.optString("role", "kasir"),
        isActive = obj.optBoolSafe("isActive", true)
    )

    fun parseStoreSettings(obj: JSONObject): StoreSettings = StoreSettings(
        storeName = obj.optString("storeName", "KasirPro POS").ifBlank { "KasirPro POS" },
        storeAddress = obj.optString("storeAddress", ""),
        storePhone = obj.optString("storePhone", ""),
        receiptFooter = obj.optString("receiptFooter", "Terima kasih atas kunjungan Anda!"),
        taxPercent = obj.optDoubleSafe("taxPercent", 0.0),
        pointsPerAmount = obj.optDoubleSafe("pointsPerAmount", 10000.0).let {
            if (it <= 0.0) 10000.0 else it
        }
    )

    fun parseProduct(obj: JSONObject): Product = Product(
        id = obj.optString("id", ""),
        clientId = obj.optString("clientId", "").takeIf { it.isNotBlank() },
        sku = obj.optString("sku", ""),
        name = obj.optString("name", ""),
        category = obj.optString("category", ""),
        costPrice = obj.optDoubleSafe("costPrice", 0.0),
        sellPrice = obj.optDoubleSafe("sellPrice", 0.0),
        stock = obj.optIntSafe("stock", 0),
        minStock = obj.optIntSafe("minStock", 5),
        unit = obj.optString("unit", "pcs").ifBlank { "pcs" },
        isActive = obj.optBoolSafe("isActive", true)
    )

    fun parseStockLog(obj: JSONObject): StockLog = StockLog(
        id = obj.optString("id", ""),
        productId = obj.optString("productId", ""),
        productName = obj.optString("productName", ""),
        sku = obj.optString("sku", ""),
        type = obj.optString("type", ""),
        qtyChange = obj.optIntSafe("qtyChange", 0),
        stockBefore = obj.optIntSafe("stockBefore", 0),
        stockAfter = obj.optIntSafe("stockAfter", 0),
        notes = obj.optString("notes", ""),
        createdBy = obj.optString("createdBy", ""),
        createdAt = obj.optString("createdAt", "")
    )

    fun parseCustomer(obj: JSONObject): Customer = Customer(
        id = obj.optString("id", ""),
        clientId = obj.optString("clientId", "").takeIf { it.isNotBlank() },
        name = obj.optString("name", ""),
        phone = obj.optString("phone", ""),
        notes = obj.optString("notes", ""),
        totalSpent = obj.optDoubleSafe("totalSpent", 0.0),
        loyaltyPoints = obj.optIntSafe("loyaltyPoints", 0),
        transactionCount = obj.optIntSafe("transactionCount", 0)
    )

    fun parseShift(obj: JSONObject): Shift = Shift(
        id = obj.optString("id", ""),
        clientId = obj.optString("clientId", "").takeIf { it.isNotBlank() },
        userId = obj.optString("userId", ""),
        cashierName = obj.optString("cashierName", "")
            .ifBlank { obj.optString("cashierUsername", "") }
            .ifBlank { obj.optString("fullName", "") },
        status = obj.optString("status", "OPEN"),
        openingCash = obj.optDoubleSafe("openingCash", 0.0),
        expectedCash = obj.optDoubleSafe("expectedCash", 0.0),
        actualCash = obj.optDoubleSafe("actualCash", 0.0),
        cashDifference = obj.optDoubleSafe("cashDifference", 0.0),
        totalSales = obj.optDoubleSafe("totalSales", 0.0),
        cashSales = obj.optDoubleSafe("cashSales", 0.0),
        nonCashSales = obj.optDoubleSafe("nonCashSales", 0.0),
        transactionCount = obj.optIntSafe("transactionCount", 0),
        openedAt = obj.optString("openedAt", ""),
        closedAt = obj.optString("closedAt", ""),
        notes = obj.optString("notes", "")
    )

    fun parseTransactionItem(obj: JSONObject): TransactionItem {
        val qty = obj.optIntSafe("qty", 1)
        val price = obj.optDoubleSafe("price", obj.optDoubleSafe("sellPrice", 0.0))
        val subtotal = obj.optDoubleSafe("subtotal", price * qty)
        return TransactionItem(
            productId = obj.optString("productId", ""),
            sku = obj.optString("sku", ""),
            productName = obj.optString("productName", obj.optString("name", "")),
            unit = obj.optString("unit", "pcs"),
            qty = qty,
            price = price,
            costPrice = obj.optDoubleSafe("costPrice", 0.0),
            subtotal = subtotal
        )
    }

    fun parseTransaction(obj: JSONObject): Transaction {
        val rawItemsArr = obj.optJSONArray("items")
        val itemsArr = if (rawItemsArr != null && rawItemsArr.length() > 0) {
            rawItemsArr
        } else {
            val itemsJson = obj.optString("itemsJson", "").trim()
            if (itemsJson.startsWith("[")) {
                try {
                    JSONArray(itemsJson)
                } catch (_: Throwable) {
                    JSONArray()
                }
            } else {
                JSONArray()
            }
        }
        val parsedItems = buildList {
            for (i in 0 until itemsArr.length()) {
                itemsArr.optJSONObject(i)?.let { add(parseTransactionItem(it)) }
            }
        }
        return Transaction(
            id = obj.optString("id", ""),
            clientId = obj.optString("clientId", "").takeIf { it.isNotBlank() },
            invoiceNumber = obj.optString("invoiceNumber", "").ifBlank { obj.optString("id", "") },
            shiftId = obj.optString("shiftId", ""),
            cashierId = obj.optString("cashierId", ""),
            cashierName = obj.optString("cashierName", "").ifBlank { obj.optString("cashierUsername", "") },
            customerId = obj.optString("customerId", ""),
            customerName = obj.optString("customerName", ""),
            items = parsedItems,
            subtotal = obj.optDoubleSafe("subtotal", 0.0),
            discountAmount = obj.optDoubleSafe("discountAmount", 0.0),
            taxAmount = obj.optDoubleSafe("taxAmount", 0.0),
            grandTotal = obj.optDoubleSafe("grandTotal", 0.0),
            paymentMethod = obj.optString("paymentMethod", "TUNAI"),
            amountPaid = obj.optDoubleSafe("amountPaid", 0.0),
            changeAmount = obj.optDoubleSafe("changeAmount", 0.0),
            status = obj.optString("status", "COMPLETED"),
            voidReason = obj.optString("voidReason", ""),
            notes = obj.optString("notes", ""),
            createdAt = obj.optString("createdAt", "")
        )
    }

    fun parseExpense(obj: JSONObject): Expense = Expense(
        id = obj.optString("id", ""),
        clientId = obj.optString("clientId", "").takeIf { it.isNotBlank() },
        expenseDate = obj.optString("expenseDate", ""),
        category = obj.optString("category", ""),
        description = obj.optString("description", ""),
        amount = obj.optDoubleSafe("amount", 0.0),
        createdBy = obj.optString("createdBy", ""),
        createdAt = obj.optString("createdAt", "")
    )

    fun parseDashboardSummary(obj: JSONObject): DashboardSummary {
        val breakdownArr = obj.optJSONArray("paymentBreakdown") ?: JSONArray()
        val breakdown = buildList {
            for (i in 0 until breakdownArr.length()) {
                val item = breakdownArr.optJSONObject(i) ?: continue
                add(
                    PaymentBreakdownItem(
                        method = item.optString("method", item.optString("paymentMethod", "")),
                        amount = item.optDoubleSafe("amount", item.optDoubleSafe("total", 0.0)),
                        count = item.optIntSafe("count", 0)
                    )
                )
            }
        }

        val topArr = obj.optJSONArray("topProducts") ?: JSONArray()
        val topProducts = buildList {
            for (i in 0 until topArr.length()) {
                val item = topArr.optJSONObject(i) ?: continue
                add(
                    TopProductItem(
                        productId = item.optString("productId", ""),
                        name = item.optString("name", item.optString("productName", "")),
                        qtySold = item.optIntSafe("totalQty", item.optIntSafe("qtySold", item.optIntSafe("qty", 0))),
                        revenue = item.optDoubleSafe("totalRevenue", item.optDoubleSafe("revenue", item.optDoubleSafe("total", 0.0))),
                        transactionCount = item.optIntSafe(
                            "transactionCount",
                            item.optIntSafe("trxCount", item.optIntSafe("receiptCount", 0))
                        )
                    )
                )
            }
        }

        val lowArr = obj.optJSONArray("lowStockProducts") ?: JSONArray()
        val lowProducts = buildList {
            for (i in 0 until lowArr.length()) {
                lowArr.optJSONObject(i)?.let { add(parseProduct(it)) }
            }
        }

        return DashboardSummary(
            totalRevenue = obj.optDoubleSafe("totalRevenue", 0.0),
            totalCost = obj.optDoubleSafe("totalCost", 0.0),
            grossProfit = obj.optDoubleSafe("grossProfit", 0.0),
            totalExpenses = obj.optDoubleSafe("totalExpenses", 0.0),
            netProfit = obj.optDoubleSafe("netProfit", 0.0),
            transactionCount = obj.optIntSafe("transactionCount", 0),
            avgBasketSize = obj.optDoubleSafe("avgBasketSize", 0.0),
            paymentBreakdown = breakdown,
            topProducts = topProducts,
            lowStockProducts = lowProducts
        )
    }

    fun <T> parseArray(arr: JSONArray?, mapper: (JSONObject) -> T): List<T> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { add(mapper(it)) }
            }
        }
    }

    fun parseStringArray(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val s = arr.optString(i, "").trim()
                if (s.isNotBlank()) add(s)
            }
        }
    }
}
