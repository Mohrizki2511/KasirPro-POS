package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import com.example.data.model.BluetoothPrinterConfig
import com.example.data.model.Customer
import com.example.data.model.Expense
import com.example.data.model.HoldBill
import com.example.data.model.OfflineQueueItem
import com.example.data.model.Product
import com.example.data.model.Shift
import com.example.data.model.StoreSettings
import com.example.data.model.Transaction
import com.example.data.model.User
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

class LocalStore(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("kasirpro_pos_store", Context.MODE_PRIVATE)

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val userAdapter = moshi.adapter(User::class.java)
    private val settingsAdapter = moshi.adapter(StoreSettings::class.java)
    private val shiftAdapter = moshi.adapter(Shift::class.java)
    private val btPrinterAdapter = moshi.adapter(BluetoothPrinterConfig::class.java)

    private val productListAdapter = moshi.adapter<List<Product>>(
        Types.newParameterizedType(List::class.java, Product::class.java)
    )
    private val stringListAdapter = moshi.adapter<List<String>>(
        Types.newParameterizedType(List::class.java, String::class.java)
    )
    private val customerListAdapter = moshi.adapter<List<Customer>>(
        Types.newParameterizedType(List::class.java, Customer::class.java)
    )
    private val txListAdapter = moshi.adapter<List<Transaction>>(
        Types.newParameterizedType(List::class.java, Transaction::class.java)
    )
    private val shiftListAdapter = moshi.adapter<List<Shift>>(
        Types.newParameterizedType(List::class.java, Shift::class.java)
    )
    private val expenseListAdapter = moshi.adapter<List<Expense>>(
        Types.newParameterizedType(List::class.java, Expense::class.java)
    )
    private val holdBillListAdapter = moshi.adapter<List<HoldBill>>(
        Types.newParameterizedType(List::class.java, HoldBill::class.java)
    )
    private val queueListAdapter = moshi.adapter<List<OfflineQueueItem>>(
        Types.newParameterizedType(List::class.java, OfflineQueueItem::class.java)
    )

    fun getToken(): String? = try {
        prefs.getString(KEY_TOKEN, null)?.takeIf { it.isNotBlank() }
    } catch (_: Throwable) {
        null
    }

    fun saveToken(token: String?) {
        try {
            prefs.edit().apply {
                if (token.isNullOrBlank()) remove(KEY_TOKEN) else putString(KEY_TOKEN, token)
            }.apply()
        } catch (_: Throwable) {
        }
    }

    fun getUser(): User? = try {
        prefs.getString(KEY_USER, null)?.let { userAdapter.fromJson(it) }
    } catch (_: Throwable) {
        null
    }

    fun saveUser(user: User?) {
        try {
            prefs.edit().apply {
                if (user == null) remove(KEY_USER) else putString(KEY_USER, userAdapter.toJson(user))
            }.apply()
        } catch (_: Throwable) {
        }
    }

    fun getStoreSettings(): StoreSettings = try {
        prefs.getString(KEY_SETTINGS, null)?.let { settingsAdapter.fromJson(it) } ?: StoreSettings()
    } catch (_: Throwable) {
        StoreSettings()
    }

    fun saveStoreSettings(settings: StoreSettings) {
        try {
            prefs.edit().putString(KEY_SETTINGS, settingsAdapter.toJson(settings)).apply()
        } catch (_: Throwable) {
        }
    }

    fun getCachedProducts(): List<Product> = try {
        prefs.getString(KEY_PRODUCTS, null)?.let { productListAdapter.fromJson(it) } ?: emptyList()
    } catch (_: Throwable) {
        emptyList()
    }

    fun saveCachedProducts(items: List<Product>) {
        try {
            prefs.edit().putString(KEY_PRODUCTS, productListAdapter.toJson(items)).apply()
        } catch (_: Throwable) {
        }
    }

    fun getCachedCategories(): List<String> = try {
        prefs.getString(KEY_CATEGORIES, null)?.let { stringListAdapter.fromJson(it) } ?: emptyList()
    } catch (_: Throwable) {
        emptyList()
    }

    fun saveCachedCategories(categories: List<String>) {
        try {
            prefs.edit().putString(KEY_CATEGORIES, stringListAdapter.toJson(categories)).apply()
        } catch (_: Throwable) {
        }
    }

    fun getCachedCustomers(): List<Customer> = try {
        prefs.getString(KEY_CUSTOMERS, null)?.let { customerListAdapter.fromJson(it) } ?: emptyList()
    } catch (_: Throwable) {
        emptyList()
    }

    fun saveCachedCustomers(items: List<Customer>) {
        try {
            prefs.edit().putString(KEY_CUSTOMERS, customerListAdapter.toJson(items)).apply()
        } catch (_: Throwable) {
        }
    }

    fun getCachedTransactions(): List<Transaction> = try {
        prefs.getString(KEY_TRANSACTIONS, null)?.let { txListAdapter.fromJson(it) } ?: emptyList()
    } catch (_: Throwable) {
        emptyList()
    }

    fun saveCachedTransactions(items: List<Transaction>) {
        try {
            prefs.edit().putString(KEY_TRANSACTIONS, txListAdapter.toJson(items.take(100))).apply()
        } catch (_: Throwable) {
        }
    }

    fun getActiveShift(): Shift? = try {
        prefs.getString(KEY_ACTIVE_SHIFT, null)?.let { shiftAdapter.fromJson(it) }
    } catch (_: Throwable) {
        null
    }

    fun saveActiveShift(shift: Shift?) {
        try {
            prefs.edit().apply {
                if (shift == null) remove(KEY_ACTIVE_SHIFT)
                else putString(KEY_ACTIVE_SHIFT, shiftAdapter.toJson(shift))
            }.apply()
        } catch (_: Throwable) {
        }
    }

    fun getCachedShifts(): List<Shift> = try {
        prefs.getString(KEY_SHIFTS, null)?.let { shiftListAdapter.fromJson(it) } ?: emptyList()
    } catch (_: Throwable) {
        emptyList()
    }

    fun saveCachedShifts(items: List<Shift>) {
        try {
            prefs.edit().putString(KEY_SHIFTS, shiftListAdapter.toJson(items.take(50))).apply()
        } catch (_: Throwable) {
        }
    }

    fun getCachedExpenses(): List<Expense> = try {
        prefs.getString(KEY_EXPENSES, null)?.let { expenseListAdapter.fromJson(it) } ?: emptyList()
    } catch (_: Throwable) {
        emptyList()
    }

    fun saveCachedExpenses(items: List<Expense>) {
        try {
            prefs.edit().putString(KEY_EXPENSES, expenseListAdapter.toJson(items.take(100))).apply()
        } catch (_: Throwable) {
        }
    }

    fun getHoldBills(): List<HoldBill> = try {
        prefs.getString(KEY_HOLD_BILLS, null)?.let { holdBillListAdapter.fromJson(it) } ?: emptyList()
    } catch (_: Throwable) {
        emptyList()
    }

    fun saveHoldBills(items: List<HoldBill>) {
        try {
            prefs.edit().putString(KEY_HOLD_BILLS, holdBillListAdapter.toJson(items)).apply()
        } catch (_: Throwable) {
        }
    }

    fun getOfflineQueue(): List<OfflineQueueItem> = try {
        prefs.getString(KEY_OFFLINE_QUEUE, null)?.let { queueListAdapter.fromJson(it) } ?: emptyList()
    } catch (_: Throwable) {
        emptyList()
    }

    fun saveOfflineQueue(items: List<OfflineQueueItem>) {
        try {
            prefs.edit().putString(KEY_OFFLINE_QUEUE, queueListAdapter.toJson(items)).apply()
        } catch (_: Throwable) {
        }
    }

    fun getLastSyncTime(): String? = try {
        prefs.getString(KEY_LAST_SYNC, null)
    } catch (_: Throwable) {
        null
    }

    fun saveLastSyncTime(serverTime: String?) {
        try {
            if (!serverTime.isNullOrBlank()) {
                prefs.edit().putString(KEY_LAST_SYNC, serverTime).apply()
            }
        } catch (_: Throwable) {
        }
    }

    fun getApiUrl(): String? = try {
        prefs.getString(KEY_API_URL, null)?.trim()?.takeIf { it.isNotBlank() }
    } catch (_: Throwable) {
        null
    }

    fun saveApiUrl(url: String?) {
        try {
            val cleaned = url?.trim().orEmpty()
            prefs.edit().apply {
                if (cleaned.isBlank()) remove(KEY_API_URL) else putString(KEY_API_URL, cleaned)
            }.apply()
        } catch (_: Throwable) {
        }
    }

    fun getBluetoothPrinterConfig(): BluetoothPrinterConfig = try {
        prefs.getString(KEY_BT_PRINTER, null)?.let { btPrinterAdapter.fromJson(it) }
            ?: BluetoothPrinterConfig()
    } catch (_: Throwable) {
        BluetoothPrinterConfig()
    }

    fun saveBluetoothPrinterConfig(config: BluetoothPrinterConfig) {
        try {
            prefs.edit().putString(KEY_BT_PRINTER, btPrinterAdapter.toJson(config)).apply()
        } catch (_: Throwable) {
        }
    }

    fun clearSession() {
        try {
            prefs.edit()
                .remove(KEY_TOKEN)
                .remove(KEY_USER)
                .apply()
        } catch (_: Throwable) {
        }
    }

    companion object {
        private const val KEY_API_URL = "custom_api_url"
        private const val KEY_BT_PRINTER = "bt_printer_config"
        private const val KEY_TOKEN = "auth_token"
        private const val KEY_USER = "auth_user"
        private const val KEY_SETTINGS = "store_settings"
        private const val KEY_PRODUCTS = "cached_products"
        private const val KEY_CATEGORIES = "cached_categories"
        private const val KEY_CUSTOMERS = "cached_customers"
        private const val KEY_TRANSACTIONS = "cached_transactions"
        private const val KEY_ACTIVE_SHIFT = "cached_active_shift"
        private const val KEY_SHIFTS = "cached_shifts"
        private const val KEY_EXPENSES = "cached_expenses"
        private const val KEY_HOLD_BILLS = "hold_bills"
        private const val KEY_OFFLINE_QUEUE = "offline_queue"
        private const val KEY_LAST_SYNC = "last_sync_time"
    }
}
