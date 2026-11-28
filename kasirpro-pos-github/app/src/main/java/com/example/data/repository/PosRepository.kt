package com.example.data.repository

import com.example.data.local.LocalStore
import com.example.data.model.CartItem
import com.example.data.model.Customer
import com.example.data.model.DashboardSummary
import com.example.data.model.Expense
import com.example.data.model.OfflineQueueItem
import com.example.data.model.Product
import com.example.data.model.Shift
import com.example.data.model.StockLog
import com.example.data.model.StoreSettings
import com.example.data.model.Transaction
import com.example.data.model.TransactionItem
import com.example.data.model.User
import com.example.data.remote.ApiClient
import com.example.data.remote.ApiException
import com.example.data.remote.JsonMappers
import com.example.util.FormatUtils
import org.json.JSONArray
import org.json.JSONObject

data class PagedResult<T>(
    val items: List<T>,
    val total: Int,
    val hasMore: Boolean,
    val categories: List<String> = emptyList()
)

data class PingResult(
    val apiVersion: String,
    val serverTime: String
)

data class LoginResult(
    val token: String,
    val user: User,
    val storeSettings: StoreSettings
)

data class CreateTxResult(
    val transaction: Transaction,
    val updatedProducts: List<Product>,
    val updatedCustomer: Customer?,
    val queuedOffline: Boolean
)

data class SyncResult(
    val syncedCount: Int,
    val remainingCount: Int,
    val failedMessage: String?
)

class PosRepository(
    val localStore: LocalStore,
    private val apiClient: ApiClient
) {

    suspend fun ping(): PingResult {
        val res = apiClient.apiCall("ping", JSONObject())
        val serverTime = res.data.optString("serverTime", "")
        localStore.saveLastSyncTime(serverTime)
        return PingResult(
            apiVersion = res.data.optString("apiVersion", ""),
            serverTime = serverTime
        )
    }

    suspend fun login(username: String, pin: String): LoginResult {
        val payload = JSONObject().apply {
            put("username", username.trim())
            put("pin", pin.trim())
        }
        val res = apiClient.apiCall("login", payload)
        val token = res.data.optString("token", "")
        val user = res.data.optJSONObject("user")?.let(JsonMappers::parseUser)
            ?: User(username = username, fullName = username, role = "kasir")
        val settings = res.data.optJSONObject("storeSettings")?.let(JsonMappers::parseStoreSettings)
            ?: localStore.getStoreSettings()

        localStore.saveToken(token)
        localStore.saveUser(user)
        localStore.saveStoreSettings(settings)
        return LoginResult(token = token, user = user, storeSettings = settings)
    }

    suspend fun logout() {
        try {
            if (localStore.getToken() != null) {
                apiClient.apiCall("logout", JSONObject())
            }
        } catch (_: Throwable) {
            // Clear local session regardless of network failure
        } finally {
            localStore.clearSession()
        }
    }

    suspend fun changePin(oldPin: String, newPin: String): Boolean {
        val payload = JSONObject().apply {
            put("oldPin", oldPin)
            put("newPin", newPin)
        }
        val res = apiClient.apiCall("changePin", payload)
        return res.data.optBoolean("changed", true)
    }

    suspend fun getUsers(): List<User> {
        val res = apiClient.apiCall("getUsers", JSONObject())
        return JsonMappers.parseArray(res.data.optJSONArray("items"), JsonMappers::parseUser)
    }

    suspend fun saveUser(
        id: String,
        username: String,
        fullName: String,
        pin: String,
        role: String,
        isActive: Boolean
    ): User {
        val payload = JSONObject().apply {
            put("id", id)
            put("username", username.trim())
            put("fullName", fullName.trim())
            put("pin", pin.trim())
            put("role", role)
            put("isActive", isActive)
        }
        val res = apiClient.apiCall("saveUser", payload)
        return res.data.optJSONObject("user")?.let(JsonMappers::parseUser)
            ?: User(id = id, username = username, fullName = fullName, role = role, isActive = isActive)
    }

    suspend fun deleteUser(id: String) {
        val payload = JSONObject().apply { put("id", id) }
        apiClient.apiCall("deleteUser", payload)
    }

    suspend fun getStoreSettings(): StoreSettings {
        val res = apiClient.apiCall("getStoreSettings", JSONObject())
        val settings = res.data.optJSONObject("settings")?.let(JsonMappers::parseStoreSettings)
            ?: StoreSettings()
        localStore.saveStoreSettings(settings)
        return settings
    }

    suspend fun saveStoreSettings(settings: StoreSettings): StoreSettings {
        val payload = JSONObject().apply {
            put("storeName", settings.storeName)
            put("storeAddress", settings.storeAddress)
            put("storePhone", settings.storePhone)
            put("receiptFooter", settings.receiptFooter)
            put("taxPercent", settings.taxPercent)
            put("pointsPerAmount", settings.pointsPerAmount)
        }
        val res = apiClient.apiCall("saveStoreSettings", payload)
        val updated = res.data.optJSONObject("settings")?.let(JsonMappers::parseStoreSettings) ?: settings
        localStore.saveStoreSettings(updated)
        return updated
    }

    suspend fun getProducts(
        limit: Int = 50,
        offset: Int = 0,
        keyword: String = "",
        category: String = "",
        lowStockOnly: Boolean = false,
        sort: String = "name_asc"
    ): PagedResult<Product> {
        val payload = JSONObject().apply {
            put("limit", limit)
            put("offset", offset)
            put("keyword", keyword)
            put("category", category)
            put("lowStockOnly", lowStockOnly)
            put("sort", sort)
        }
        val res = apiClient.apiCall("getProducts", payload)
        val items = JsonMappers.parseArray(res.data.optJSONArray("items"), JsonMappers::parseProduct)
        val total = res.data.optInt("total", items.size)
        val hasMore = res.data.optBoolean("hasMore", false)
        val categories = JsonMappers.parseStringArray(res.data.optJSONArray("categories"))

        if (offset == 0 && keyword.isBlank() && category.isBlank() && !lowStockOnly) {
            localStore.saveCachedProducts(items)
            if (categories.isNotEmpty()) {
                localStore.saveCachedCategories(categories)
            }
        }
        return PagedResult(items = items, total = total, hasMore = hasMore, categories = categories)
    }

    suspend fun saveProduct(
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
    ): Product {
        val clientId = FormatUtils.generateClientId()
        val payload = JSONObject().apply {
            put("id", id)
            put("clientId", clientId)
            put("sku", sku.trim())
            put("name", name.trim())
            put("category", category.trim())
            put("costPrice", costPrice)
            put("sellPrice", sellPrice)
            put("stock", stock)
            put("minStock", minStock)
            put("unit", unit.trim().ifBlank { "pcs" })
            put("isActive", isActive)
        }
        val res = apiClient.apiCall("saveProduct", payload)
        return res.data.optJSONObject("product")?.let(JsonMappers::parseProduct)
            ?: Product(
                id = id,
                clientId = clientId,
                sku = sku,
                name = name,
                category = category,
                costPrice = costPrice,
                sellPrice = sellPrice,
                stock = stock,
                minStock = minStock,
                unit = unit,
                isActive = isActive
            )
    }

    suspend fun deleteProduct(id: String) {
        val payload = JSONObject().apply { put("id", id) }
        apiClient.apiCall("deleteProduct", payload)
    }

    suspend fun adjustStock(
        productId: String,
        type: String,
        qtyChange: Int,
        notes: String
    ): Pair<Product?, StockLog?> {
        val clientId = FormatUtils.generateClientId()
        val payload = JSONObject().apply {
            put("clientId", clientId)
            put("productId", productId)
            put("type", type)
            put("qtyChange", qtyChange)
            put("notes", notes)
        }
        val res = apiClient.apiCall("adjustStock", payload)
        val product = res.data.optJSONObject("product")?.let(JsonMappers::parseProduct)
        val log = res.data.optJSONObject("stockLog")?.let(JsonMappers::parseStockLog)
        return product to log
    }

    suspend fun getStockLogs(
        limit: Int = 30,
        offset: Int = 0,
        productId: String = "",
        type: String = "",
        dateFrom: String = "",
        dateTo: String = ""
    ): PagedResult<StockLog> {
        val payload = JSONObject().apply {
            put("limit", limit)
            put("offset", offset)
            put("productId", productId)
            put("type", type)
            if (dateFrom.isNotBlank()) put("dateFrom", dateFrom)
            if (dateTo.isNotBlank()) put("dateTo", dateTo)
        }
        val res = apiClient.apiCall("getStockLogs", payload)
        val items = JsonMappers.parseArray(res.data.optJSONArray("items"), JsonMappers::parseStockLog)
        return PagedResult(
            items = items,
            total = res.data.optInt("total", items.size),
            hasMore = res.data.optBoolean("hasMore", false)
        )
    }

    suspend fun getCustomers(
        limit: Int = 50,
        offset: Int = 0,
        keyword: String = ""
    ): PagedResult<Customer> {
        val payload = JSONObject().apply {
            put("limit", limit)
            put("offset", offset)
            put("keyword", keyword)
        }
        val res = apiClient.apiCall("getCustomers", payload)
        val items = JsonMappers.parseArray(res.data.optJSONArray("items"), JsonMappers::parseCustomer)
        if (offset == 0 && keyword.isBlank()) {
            localStore.saveCachedCustomers(items)
        }
        return PagedResult(
            items = items,
            total = res.data.optInt("total", items.size),
            hasMore = res.data.optBoolean("hasMore", false)
        )
    }

    suspend fun saveCustomer(
        id: String,
        name: String,
        phone: String,
        notes: String,
        isOnline: Boolean
    ): Pair<Customer, Boolean> {
        val clientId = FormatUtils.generateClientId()
        val payload = JSONObject().apply {
            put("id", id)
            put("clientId", clientId)
            put("name", name.trim())
            put("phone", phone.trim())
            put("notes", notes.trim())
        }
        if (isOnline) {
            try {
                val res = apiClient.apiCall("saveCustomer", payload)
                val customer = res.data.optJSONObject("customer")?.let(JsonMappers::parseCustomer)
                    ?: Customer(id = id.ifBlank { clientId }, clientId = clientId, name = name, phone = phone, notes = notes)
                return customer to false
            } catch (e: ApiException) {
                if (!e.isNetworkError) throw e
            }
        }
        val offlineCustomer = Customer(
            id = id.ifBlank { "OFF-$clientId" },
            clientId = clientId,
            name = name.trim(),
            phone = phone.trim(),
            notes = notes.trim()
        )
        enqueueOffline("saveCustomer", payload, clientId, "Pelanggan: ${offlineCustomer.name}")
        return offlineCustomer to true
    }

    suspend fun deleteCustomer(id: String) {
        val payload = JSONObject().apply { put("id", id) }
        apiClient.apiCall("deleteCustomer", payload)
    }

    suspend fun getActiveShift(): Shift? {
        val res = apiClient.apiCall("getActiveShift", JSONObject())
        val shift = res.data.optJSONObject("shift")?.let(JsonMappers::parseShift)
        localStore.saveActiveShift(shift)
        return shift
    }

    suspend fun openShift(
        openingCash: Double,
        notes: String,
        cashierName: String,
        userId: String,
        isOnline: Boolean
    ): Pair<Shift, Boolean> {
        val clientId = FormatUtils.generateClientId()
        val payload = JSONObject().apply {
            put("clientId", clientId)
            put("openingCash", openingCash)
            put("notes", notes.trim())
        }
        if (isOnline) {
            try {
                val res = apiClient.apiCall("openShift", payload)
                val shift = res.data.optJSONObject("shift")?.let(JsonMappers::parseShift)
                    ?: Shift(
                        id = clientId,
                        clientId = clientId,
                        userId = userId,
                        cashierName = cashierName,
                        status = "OPEN",
                        openingCash = openingCash,
                        expectedCash = openingCash,
                        openedAt = FormatUtils.nowIsoString(),
                        notes = notes
                    )
                localStore.saveActiveShift(shift)
                return shift to false
            } catch (e: ApiException) {
                if (!e.isNetworkError) throw e
            }
        }
        val offlineShift = Shift(
            id = "SHIFT-$clientId",
            clientId = clientId,
            userId = userId,
            cashierName = cashierName,
            status = "OPEN",
            openingCash = openingCash,
            expectedCash = openingCash,
            openedAt = FormatUtils.nowIsoString(),
            notes = notes.trim()
        )
        localStore.saveActiveShift(offlineShift)
        enqueueOffline("openShift", payload, clientId, "Buka Shift (${FormatUtils.formatRupiah(openingCash)})")
        return offlineShift to true
    }

    suspend fun closeShift(
        shift: Shift,
        actualCash: Double,
        notes: String,
        isOnline: Boolean
    ): Pair<Shift, Boolean> {
        val clientId = FormatUtils.generateClientId()
        val payload = JSONObject().apply {
            put("shiftId", shift.id)
            if (!shift.clientId.isNullOrBlank()) {
                put("shiftClientId", shift.clientId)
            }
            put("actualCash", actualCash)
            put("notes", notes.trim())
        }
        if (isOnline && !shift.id.startsWith("SHIFT-")) {
            try {
                val res = apiClient.apiCall("closeShift", payload)
                val closed = res.data.optJSONObject("shift")?.let(JsonMappers::parseShift)
                    ?: shift.copy(
                        status = "CLOSED",
                        actualCash = actualCash,
                        cashDifference = actualCash - shift.expectedCash,
                        closedAt = FormatUtils.nowIsoString(),
                        notes = notes
                    )
                localStore.saveActiveShift(null)
                return closed to false
            } catch (e: ApiException) {
                if (!e.isNetworkError) throw e
            }
        }
        val expected = if (shift.expectedCash > 0.0) shift.expectedCash else shift.openingCash + shift.cashSales
        val offlineClosed = shift.copy(
            status = "CLOSED",
            expectedCash = expected,
            actualCash = actualCash,
            cashDifference = actualCash - expected,
            closedAt = FormatUtils.nowIsoString(),
            notes = notes.trim()
        )
        localStore.saveActiveShift(null)
        enqueueOffline("closeShift", payload, clientId, "Tutup Shift (${FormatUtils.formatRupiah(actualCash)})")
        return offlineClosed to true
    }

    suspend fun getShifts(limit: Int = 20, offset: Int = 0): PagedResult<Shift> {
        val payload = JSONObject().apply {
            put("limit", limit)
            put("offset", offset)
        }
        val res = apiClient.apiCall("getShifts", payload)
        val items = JsonMappers.parseArray(res.data.optJSONArray("items"), JsonMappers::parseShift)
        if (offset == 0) {
            localStore.saveCachedShifts(items)
        }
        return PagedResult(
            items = items,
            total = res.data.optInt("total", items.size),
            hasMore = res.data.optBoolean("hasMore", false)
        )
    }

    suspend fun createTransaction(
        shiftId: String,
        customerId: String,
        customerName: String,
        cartItems: List<CartItem>,
        discountAmount: Double,
        taxAmount: Double,
        paymentMethod: String,
        amountPaid: Double,
        notes: String,
        cashierId: String,
        cashierName: String,
        isOnline: Boolean
    ): CreateTxResult {
        val clientId = FormatUtils.generateClientId()
        val itemsArray = JSONArray().apply {
            cartItems.forEach { cartItem ->
                put(JSONObject().apply {
                    put("productId", cartItem.product.id)
                    put("sku", cartItem.product.sku)
                    put("productName", cartItem.product.name)
                    put("unit", cartItem.product.unit)
                    put("qty", cartItem.qty)
                    put("price", cartItem.product.sellPrice)
                    put("costPrice", cartItem.product.costPrice)
                    put("subtotal", cartItem.lineSubtotal)
                })
            }
        }

        val payload = JSONObject().apply {
            put("clientId", clientId)
            put("shiftId", shiftId)
            put("customerId", customerId)
            put("customerName", customerName)
            put("items", itemsArray)
            put("discountAmount", discountAmount)
            put("taxAmount", taxAmount)
            put("paymentMethod", paymentMethod)
            put("amountPaid", amountPaid)
            put("notes", notes.trim())
        }

        if (isOnline) {
            try {
                val res = apiClient.apiCall("createTransaction", payload)
                val rawTx = res.data.optJSONObject("transaction")?.let(JsonMappers::parseTransaction)
                val fallbackTx = buildLocalTransaction(
                    clientId, shiftId, customerId, customerName, cartItems,
                    discountAmount, taxAmount, paymentMethod, amountPaid, notes,
                    cashierId, cashierName, isPendingSync = false
                )
                val tx = if (rawTx != null) {
                    rawTx.copy(
                        items = rawTx.items.ifEmpty { fallbackTx.items },
                        cashierName = rawTx.cashierName.ifBlank { fallbackTx.cashierName },
                        customerName = rawTx.customerName.ifBlank { fallbackTx.customerName }
                    )
                } else {
                    fallbackTx
                }
                val updatedProducts = JsonMappers.parseArray(
                    res.data.optJSONArray("updatedProducts"),
                    JsonMappers::parseProduct
                )
                val updatedCustomer = res.data.optJSONObject("updatedCustomer")
                    ?.let(JsonMappers::parseCustomer)
                return CreateTxResult(
                    transaction = tx,
                    updatedProducts = updatedProducts,
                    updatedCustomer = updatedCustomer,
                    queuedOffline = false
                )
            } catch (e: ApiException) {
                if (!e.isNetworkError) throw e
            }
        }

        // Offline fallback: queue payload & apply optimistic local deductions
        val localTx = buildLocalTransaction(
            clientId, shiftId, customerId, customerName, cartItems,
            discountAmount, taxAmount, paymentMethod, amountPaid, notes,
            cashierId, cashierName, isPendingSync = true
        )
        enqueueOffline(
            action = "createTransaction",
            payload = payload,
            clientId = clientId,
            label = "Transaksi ${localTx.invoiceNumber} (${FormatUtils.formatRupiah(localTx.grandTotal)})"
        )
        val updatedLocalProducts = applyLocalStockDeduction(cartItems)
        val cachedTxs = listOf(localTx) + localStore.getCachedTransactions()
        localStore.saveCachedTransactions(cachedTxs)

        // Update active shift locally for offline consistency
        localStore.getActiveShift()?.let { active ->
            val cashDelta = if (paymentMethod == "TUNAI") localTx.grandTotal else 0.0
            val nonCashDelta = if (paymentMethod != "TUNAI") localTx.grandTotal else 0.0
            localStore.saveActiveShift(
                active.copy(
                    totalSales = active.totalSales + localTx.grandTotal,
                    cashSales = active.cashSales + cashDelta,
                    nonCashSales = active.nonCashSales + nonCashDelta,
                    expectedCash = active.expectedCash + cashDelta,
                    transactionCount = active.transactionCount + 1
                )
            )
        }

        return CreateTxResult(
            transaction = localTx,
            updatedProducts = updatedLocalProducts,
            updatedCustomer = null,
            queuedOffline = true
        )
    }

    private fun buildLocalTransaction(
        clientId: String,
        shiftId: String,
        customerId: String,
        customerName: String,
        cartItems: List<CartItem>,
        discountAmount: Double,
        taxAmount: Double,
        paymentMethod: String,
        amountPaid: Double,
        notes: String,
        cashierId: String,
        cashierName: String,
        isPendingSync: Boolean
    ): Transaction {
        val subtotal = cartItems.sumOf { it.lineSubtotal }
        val afterDiscount = (subtotal - discountAmount).coerceAtLeast(0.0)
        val grandTotal = afterDiscount + taxAmount
        val change = (amountPaid - grandTotal).coerceAtLeast(0.0)
        val invoiceShort = clientId.take(8).uppercase()
        return Transaction(
            id = "OFF-$invoiceShort",
            clientId = clientId,
            invoiceNumber = "INV-OFF-$invoiceShort",
            shiftId = shiftId,
            cashierId = cashierId,
            cashierName = cashierName,
            customerId = customerId,
            customerName = customerName,
            items = cartItems.map {
                TransactionItem(
                    productId = it.product.id,
                    sku = it.product.sku,
                    productName = it.product.name,
                    unit = it.product.unit,
                    qty = it.qty,
                    price = it.product.sellPrice,
                    costPrice = it.product.costPrice,
                    subtotal = it.lineSubtotal
                )
            },
            subtotal = subtotal,
            discountAmount = discountAmount,
            taxAmount = taxAmount,
            grandTotal = grandTotal,
            paymentMethod = paymentMethod,
            amountPaid = amountPaid,
            changeAmount = change,
            status = "COMPLETED",
            notes = notes,
            createdAt = FormatUtils.nowIsoString(),
            isPendingSync = isPendingSync
        )
    }

    private fun applyLocalStockDeduction(cartItems: List<CartItem>): List<Product> {
        val qtyMap = cartItems.associate { it.product.id to it.qty }
        val current = localStore.getCachedProducts()
        val updated = current.map { p ->
            val used = qtyMap[p.id] ?: 0
            if (used > 0) p.copy(stock = (p.stock - used).coerceAtLeast(0)) else p
        }
        localStore.saveCachedProducts(updated)
        return updated
    }

    suspend fun getTransactions(
        limit: Int = 30,
        offset: Int = 0,
        keyword: String = "",
        status: String = "",
        dateFrom: String = "",
        dateTo: String = "",
        shiftId: String = "",
        shiftClientId: String = ""
    ): PagedResult<Transaction> {
        val payload = JSONObject().apply {
            put("limit", limit)
            put("offset", offset)
            put("keyword", keyword)
            put("status", status)
            put("dateFrom", dateFrom)
            put("dateTo", dateTo)
            if (shiftId.isNotBlank()) put("shiftId", shiftId)
            if (shiftClientId.isNotBlank()) put("shiftClientId", shiftClientId)
        }
        val res = apiClient.apiCall("getTransactions", payload)
        val items = JsonMappers.parseArray(res.data.optJSONArray("items"), JsonMappers::parseTransaction)
        if (offset == 0 && keyword.isBlank() && status.isBlank() && dateFrom.isBlank() && dateTo.isBlank() && shiftId.isBlank() && shiftClientId.isBlank()) {
            localStore.saveCachedTransactions(items)
        }
        return PagedResult(
            items = items,
            total = res.data.optInt("total", items.size),
            hasMore = res.data.optBoolean("hasMore", false)
        )
    }

    suspend fun voidTransaction(id: String, voidReason: String): Transaction {
        val payload = JSONObject().apply {
            put("id", id)
            put("voidReason", voidReason.trim())
        }
        val res = apiClient.apiCall("voidTransaction", payload)
        return res.data.optJSONObject("transaction")?.let(JsonMappers::parseTransaction)
            ?: Transaction(id = id, status = "VOID", voidReason = voidReason)
    }

    suspend fun getExpenses(
        limit: Int = 30,
        offset: Int = 0,
        keyword: String = "",
        dateFrom: String = "",
        dateTo: String = ""
    ): PagedResult<Expense> {
        val payload = JSONObject().apply {
            put("limit", limit)
            put("offset", offset)
            put("keyword", keyword)
            put("dateFrom", dateFrom)
            put("dateTo", dateTo)
        }
        val res = apiClient.apiCall("getExpenses", payload)
        val items = JsonMappers.parseArray(res.data.optJSONArray("items"), JsonMappers::parseExpense)
        if (offset == 0 && keyword.isBlank()) {
            localStore.saveCachedExpenses(items)
        }
        return PagedResult(
            items = items,
            total = res.data.optInt("total", items.size),
            hasMore = res.data.optBoolean("hasMore", false)
        )
    }

    suspend fun saveExpense(
        id: String,
        expenseDate: String,
        category: String,
        description: String,
        amount: Double,
        isOnline: Boolean
    ): Pair<Expense, Boolean> {
        val clientId = FormatUtils.generateClientId()
        val payload = JSONObject().apply {
            put("id", id)
            put("clientId", clientId)
            put("expenseDate", expenseDate)
            put("category", category.trim())
            put("description", description.trim())
            put("amount", amount)
        }
        if (isOnline) {
            try {
                val res = apiClient.apiCall("saveExpense", payload)
                val expense = res.data.optJSONObject("expense")?.let(JsonMappers::parseExpense)
                    ?: Expense(
                        id = id.ifBlank { clientId },
                        clientId = clientId,
                        expenseDate = expenseDate,
                        category = category,
                        description = description,
                        amount = amount
                    )
                return expense to false
            } catch (e: ApiException) {
                if (!e.isNetworkError) throw e
            }
        }
        val offlineExpense = Expense(
            id = id.ifBlank { "EXP-$clientId" },
            clientId = clientId,
            expenseDate = expenseDate,
            category = category.trim(),
            description = description.trim(),
            amount = amount,
            createdAt = FormatUtils.nowIsoString(),
            isPendingSync = true
        )
        enqueueOffline(
            action = "saveExpense",
            payload = payload,
            clientId = clientId,
            label = "Pengeluaran ${offlineExpense.category} (${FormatUtils.formatRupiah(amount)})"
        )
        localStore.saveCachedExpenses(listOf(offlineExpense) + localStore.getCachedExpenses())
        return offlineExpense to true
    }

    suspend fun deleteExpense(id: String) {
        val payload = JSONObject().apply { put("id", id) }
        apiClient.apiCall("deleteExpense", payload)
    }

    suspend fun getDashboardSummary(dateFrom: String, dateTo: String): DashboardSummary {
        val payload = JSONObject().apply {
            put("dateFrom", dateFrom)
            put("dateTo", dateTo)
        }
        val res = apiClient.apiCall("getDashboardSummary", payload)
        return JsonMappers.parseDashboardSummary(res.data)
    }

    suspend fun syncOfflineQueueAndUpdates(): SyncResult {
        val queue = localStore.getOfflineQueue().toMutableList()
        var syncedCount = 0
        var lastError: String? = null

        val iterator = queue.iterator()
        val remaining = mutableListOf<OfflineQueueItem>()
        var stopOnNetwork = false

        while (iterator.hasNext()) {
            val item = iterator.next()
            if (stopOnNetwork) {
                remaining.add(item)
                continue
            }
            try {
                val payload = JSONObject(item.payloadJson)
                apiClient.apiCall(item.action, payload)
                syncedCount++
            } catch (e: ApiException) {
                if (e.isNetworkError) {
                    stopOnNetwork = true
                    remaining.add(item)
                    lastError = e.message
                } else if (e.code == "AUTH") {
                    remaining.add(item)
                    localStore.saveOfflineQueue(remaining + queue.drop(syncedCount + remaining.size))
                    throw e
                } else {
                    // Server rejected invalid item; drop or keep? Let's log error and drop non-network conflict
                    lastError = e.message
                }
            } catch (e: Throwable) {
                remaining.add(item)
                lastError = e.message
            }
        }

        localStore.saveOfflineQueue(remaining)

        if (!stopOnNetwork) {
            try {
                val since = localStore.getLastSyncTime().orEmpty()
                val res = apiClient.apiCall("getUpdates", JSONObject().apply { put("since", since) })
                val data = res.data
                data.optJSONObject("storeSettings")?.let {
                    localStore.saveStoreSettings(JsonMappers.parseStoreSettings(it))
                }
                data.optJSONArray("products")?.let { arr ->
                    if (arr.length() > 0) {
                        val updated = JsonMappers.parseArray(arr, JsonMappers::parseProduct)
                        mergeProductsIntoCache(updated)
                    }
                }
                data.optJSONArray("customers")?.let { arr ->
                    if (arr.length() > 0) {
                        val updated = JsonMappers.parseArray(arr, JsonMappers::parseCustomer)
                        mergeCustomersIntoCache(updated)
                    }
                }
                data.optJSONArray("transactions")?.let { arr ->
                    if (arr.length() > 0) {
                        val updated = JsonMappers.parseArray(arr, JsonMappers::parseTransaction)
                        mergeTransactionsIntoCache(updated)
                    }
                }
                data.optJSONArray("shifts")?.let { arr ->
                    if (arr.length() > 0) {
                        val updated = JsonMappers.parseArray(arr, JsonMappers::parseShift)
                        localStore.saveCachedShifts(updated)
                    }
                }
                data.optJSONArray("expenses")?.let { arr ->
                    if (arr.length() > 0) {
                        val updated = JsonMappers.parseArray(arr, JsonMappers::parseExpense)
                        localStore.saveCachedExpenses(updated)
                    }
                }
                localStore.saveLastSyncTime(data.optString("serverTime", ""))
            } catch (_: Throwable) {
                // Non-fatal if getUpdates fails after queue flush
            }
        }

        return SyncResult(
            syncedCount = syncedCount,
            remainingCount = remaining.size,
            failedMessage = lastError
        )
    }

    private fun mergeProductsIntoCache(updates: List<Product>) {
        val map = localStore.getCachedProducts().associateBy { it.id }.toMutableMap()
        updates.forEach { map[it.id] = it }
        localStore.saveCachedProducts(map.values.toList())
    }

    private fun mergeCustomersIntoCache(updates: List<Customer>) {
        val map = localStore.getCachedCustomers().associateBy { it.id }.toMutableMap()
        updates.forEach { map[it.id] = it }
        localStore.saveCachedCustomers(map.values.toList())
    }

    private fun mergeTransactionsIntoCache(updates: List<Transaction>) {
        val map = localStore.getCachedTransactions()
            .filterNot { it.isPendingSync }
            .associateBy { it.id }
            .toMutableMap()
        updates.forEach { map[it.id] = it }
        localStore.saveCachedTransactions(map.values.sortedByDescending { it.createdAt })
    }

    private fun enqueueOffline(action: String, payload: JSONObject, clientId: String, label: String) {
        val item = OfflineQueueItem(
            id = FormatUtils.generateClientId(),
            action = action,
            payloadJson = payload.toString(),
            clientId = clientId,
            label = label,
            createdAt = System.currentTimeMillis()
        )
        val current = localStore.getOfflineQueue()
        localStore.saveOfflineQueue(current + item)
    }
}
