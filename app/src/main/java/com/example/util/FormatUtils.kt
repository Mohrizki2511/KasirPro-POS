package com.example.util

import com.example.data.model.StoreSettings
import com.example.data.model.Transaction
import java.security.SecureRandom
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import kotlin.math.roundToLong

object FormatUtils {
    val localeId: Locale = Locale("id", "ID")
    private val secureRandom = SecureRandom()

    private val idrFormat: DecimalFormat by lazy {
        val symbols = DecimalFormatSymbols(localeId).apply {
            groupingSeparator = '.'
            decimalSeparator = ','
        }
        DecimalFormat("#,##0", symbols)
    }

    fun formatRupiah(amount: Double?): String {
        val safe = sanitizeNumber(amount)
        val rounded = safe.roundToLong()
        return if (rounded < 0) {
            "-Rp ${idrFormat.format(-rounded)}"
        } else {
            "Rp ${idrFormat.format(rounded)}"
        }
    }

    fun formatNumber(value: Double?): String {
        val safe = sanitizeNumber(value)
        return idrFormat.format(safe.roundToLong())
    }

    fun sanitizeNumber(value: Double?): Double {
        if (value == null || value.isNaN() || value.isInfinite()) return 0.0
        return value
    }

    fun parseNumber(raw: Any?): Double {
        return when (raw) {
            is Number -> sanitizeNumber(raw.toDouble())
            is String -> {
                val cleaned = raw.trim()
                    .replace("Rp", "", ignoreCase = true)
                    .replace(" ", "")
                if (cleaned.isEmpty()) 0.0
                else cleaned.toDoubleOrNull()?.let { sanitizeNumber(it) } ?: 0.0
            }
            else -> 0.0
        }
    }

    fun parseIntSafe(raw: Any?): Int {
        return when (raw) {
            is Number -> raw.toInt()
            is String -> raw.trim().toDoubleOrNull()?.toInt() ?: 0
            else -> 0
        }
    }

    fun generateClientId(): String {
        return try {
            UUID.randomUUID().toString()
        } catch (_: Throwable) {
            val bytes = ByteArray(16)
            secureRandom.nextBytes(bytes)
            bytes.joinToString("") { "%02x".format(it) }
        }
    }

    fun nowIsoString(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date())
    }

    fun todayApiDate(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }

    fun dateOffsetApiDate(daysAgo: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(cal.time)
    }

    fun monthStartApiDate(): String {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(cal.time)
    }

    fun formatDateDisplay(raw: String?): String {
        val date = parseFlexibleDate(raw) ?: return raw?.takeIf { it.isNotBlank() } ?: "-"
        return SimpleDateFormat("dd/MM/yyyy", localeId).format(date)
    }

    fun formatDateTimeDisplay(raw: String?): String {
        val date = parseFlexibleDate(raw) ?: return raw?.takeIf { it.isNotBlank() } ?: "-"
        return SimpleDateFormat("dd/MM/yyyy HH:mm", localeId).format(date)
    }

    fun formatMillisDisplay(millis: Long): String {
        return SimpleDateFormat("dd/MM/yyyy HH:mm", localeId).format(Date(millis))
    }

    fun apiDateToDisplay(apiDate: String): String {
        val date = parseFlexibleDate(apiDate) ?: return apiDate
        return SimpleDateFormat("dd/MM/yyyy", localeId).format(date)
    }

    fun millisToApiDate(millis: Long): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))
    }

    fun toApiDateKey(raw: String?): String {
        val date = parseFlexibleDate(raw)
        if (date != null) {
            return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date)
        }
        val trimmed = raw?.trim().orEmpty()
        return if (trimmed.length >= 10) trimmed.substring(0, 10) else trimmed
    }

    fun parseTimestampMillis(raw: String?): Long {
        return parseFlexibleDate(raw)?.time ?: 0L
    }

    private fun parseFlexibleDate(raw: String?): Date? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim()
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd",
            "dd/MM/yyyy HH:mm",
            "dd/MM/yyyy"
        )
        for (pattern in patterns) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US)
                if (pattern.endsWith("'Z'")) {
                    sdf.timeZone = TimeZone.getTimeZone("UTC")
                }
                sdf.isLenient = false
                return sdf.parse(trimmed)
            } catch (_: Throwable) {
            }
        }
        val numeric = trimmed.toLongOrNull()
        if (numeric != null && numeric > 0L) {
            return Date(numeric)
        }
        return null
    }

    fun buildWhatsAppReceiptText(tx: Transaction, settings: StoreSettings): String {
        val sb = StringBuilder()
        sb.append("*${settings.storeName.ifBlank { "KasirPro POS" }}*\n")
        if (settings.storeAddress.isNotBlank()) sb.append("${settings.storeAddress}\n")
        if (settings.storePhone.isNotBlank()) sb.append("Telp: ${settings.storePhone}\n")
        sb.append("--------------------------------\n")
        sb.append("No. Nota : ${tx.invoiceNumber.ifBlank { tx.id }}\n")
        sb.append("Tanggal  : ${formatDateTimeDisplay(tx.createdAt)}\n")
        sb.append("Kasir    : ${tx.cashierName.ifBlank { "-" }}\n")
        if (tx.customerName.isNotBlank()) {
            sb.append("Pelanggan: ${tx.customerName}\n")
        }
        if (tx.status.equals("VOID", ignoreCase = true)) {
            sb.append("Status   : *VOID* (${tx.voidReason})\n")
        }
        sb.append("--------------------------------\n")
        tx.items.forEach { item ->
            sb.append("${item.productName}\n")
            sb.append("  ${item.qty} x ${formatRupiah(item.price)} = ${formatRupiah(item.subtotal)}\n")
        }
        sb.append("--------------------------------\n")
        sb.append("Subtotal : ${formatRupiah(tx.subtotal)}\n")
        if (tx.discountAmount > 0.0) {
            sb.append("Diskon   : -${formatRupiah(tx.discountAmount)}\n")
        }
        if (tx.taxAmount > 0.0) {
            sb.append("Pajak    : ${formatRupiah(tx.taxAmount)}\n")
        }
        sb.append("*TOTAL   : ${formatRupiah(tx.grandTotal)}*\n")
        sb.append("Bayar (${tx.paymentMethod}): ${formatRupiah(tx.amountPaid)}\n")
        sb.append("Kembali  : ${formatRupiah(tx.changeAmount)}\n")
        if (tx.notes.isNotBlank()) {
            sb.append("Catatan  : ${tx.notes}\n")
        }
        sb.append("--------------------------------\n")
        sb.append(settings.receiptFooter.ifBlank { "Terima kasih atas kunjungan Anda!" })
        return sb.toString()
    }
}
