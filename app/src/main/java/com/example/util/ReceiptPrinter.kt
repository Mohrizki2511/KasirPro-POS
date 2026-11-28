package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.print.PrintAttributes
import android.print.PrintManager
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.content.FileProvider
import com.example.data.model.StoreSettings
import com.example.data.model.Transaction
import java.io.File
import java.io.FileOutputStream

object ReceiptPrinter {

    fun shareReceipt(context: Context, tx: Transaction, settings: StoreSettings): Boolean {
        return try {
            val bitmap = renderReceiptBitmap(tx, settings)
            val sharedDir = File(context.cacheDir, "shared").apply { mkdirs() }
            // Keep cache tidy by trimming older temporary receipt images
            sharedDir.listFiles()
                ?.sortedByDescending { it.lastModified() }
                ?.drop(15)
                ?.forEach { runCatching { it.delete() } }

            val safeName = tx.invoiceNumber.ifBlank { tx.id }
                .replace(Regex("[^A-Za-z0-9._-]"), "_")
                .ifBlank { "transaksi" }
            val imageFile = File(sharedDir, "struk_$safeName.png")
            FileOutputStream(imageFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            bitmap.recycle()

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                imageFile
            )
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                clipData = ClipData.newRawUri("Struk Transaksi", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val shareIntent = Intent.createChooser(sendIntent, "Bagikan Gambar Struk")
            shareIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            context.startActivity(shareIntent)
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun copyReceiptToClipboard(context: Context, tx: Transaction, settings: StoreSettings) {
        val text = FormatUtils.buildWhatsAppReceiptText(tx, settings)
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Struk KasirPro", text))
    }

    private fun renderReceiptBitmap(tx: Transaction, settings: StoreSettings): Bitmap {
        val width = 760
        val padX = 40f
        val padY = 42f
        val contentWidth = (width - padX * 2).toInt()

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 32f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 21f
            typeface = Typeface.DEFAULT
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 22f
            typeface = Typeface.DEFAULT
        }
        val bodyBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 23f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val monoPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 21f
            typeface = Typeface.MONOSPACE
        }
        val monoMutedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 20f
            typeface = Typeface.MONOSPACE
        }
        val totalLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#065F46")
            textSize = 27f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val totalValuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#065F46")
            textSize = 27f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val voidTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B91C1C")
            textSize = 21f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 20f
            typeface = Typeface.DEFAULT
        }
        val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            strokeWidth = 2f
            style = Paint.Style.STROKE
            pathEffect = DashPathEffect(floatArrayOf(10f, 8f), 0f)
        }

        val drawOps = mutableListOf<(Canvas) -> Unit>()
        var y = padY

        fun addCenteredBlock(text: String, paint: TextPaint, spacingBottom: Float = 4f) {
            if (text.isBlank()) return
            val layout = StaticLayout.Builder
                .obtain(text, 0, text.length, paint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(4f, 1f)
                .build()
            val top = y
            drawOps.add { canvas ->
                canvas.save()
                canvas.translate(padX, top)
                layout.draw(canvas)
                canvas.restore()
            }
            y += layout.height + spacingBottom
        }

        fun addLeftBlock(text: String, paint: TextPaint, spacingBottom: Float = 4f) {
            if (text.isBlank()) return
            val layout = StaticLayout.Builder
                .obtain(text, 0, text.length, paint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(4f, 1f)
                .build()
            val top = y
            drawOps.add { canvas ->
                canvas.save()
                canvas.translate(padX, top)
                layout.draw(canvas)
                canvas.restore()
            }
            y += layout.height + spacingBottom
        }

        fun addDivider(marginY: Float = 14f) {
            y += marginY
            val lineY = y
            drawOps.add { canvas ->
                canvas.drawLine(padX, lineY, width - padX, lineY, dashPaint)
            }
            y += marginY
        }

        fun addKeyValueRow(
            label: String,
            value: String,
            lPaint: TextPaint = bodyPaint,
            vPaint: TextPaint = monoPaint,
            spacingBottom: Float = 8f
        ) {
            val valWidth = vPaint.measureText(value)
            val maxLabelWidth = (contentWidth - valWidth - 16f).toInt().coerceAtLeast(120)
            val labelLayout = StaticLayout.Builder
                .obtain(label, 0, label.length, lPaint, maxLabelWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .build()
            val rowHeight = maxOf(labelLayout.height.toFloat(), vPaint.textSize + 4f)
            val top = y
            drawOps.add { canvas ->
                canvas.save()
                canvas.translate(padX, top)
                labelLayout.draw(canvas)
                canvas.restore()
                val baseY = top - vPaint.ascent()
                canvas.drawText(value, width - padX - valWidth, baseY, vPaint)
            }
            y += rowHeight + spacingBottom
        }

        // Header
        addCenteredBlock(settings.storeName.ifBlank { "KasirPro POS" }, titlePaint, 6f)
        if (settings.storeAddress.isNotBlank()) {
            addCenteredBlock(settings.storeAddress, subPaint, 4f)
        }
        if (settings.storePhone.isNotBlank()) {
            addCenteredBlock("Telp: ${settings.storePhone}", subPaint, 4f)
        }

        if (tx.status.equals("VOID", ignoreCase = true)) {
            y += 6f
            val voidText = "** TRANSAKSI VOID **\n${tx.voidReason}".trim()
            val layout = StaticLayout.Builder
                .obtain(voidText, 0, voidText.length, voidTextPaint, contentWidth - 24)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .build()
            val boxTop = y
            val boxBottom = boxTop + layout.height + 16f
            val boxBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FEE2E2")
                style = Paint.Style.FILL
            }
            val boxBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#DC2626")
                style = Paint.Style.STROKE
                strokeWidth = 2f
            }
            drawOps.add { canvas ->
                val rect = RectF(padX, boxTop, width - padX, boxBottom)
                canvas.drawRoundRect(rect, 10f, 10f, boxBg)
                canvas.drawRoundRect(rect, 10f, 10f, boxBorder)
                canvas.save()
                canvas.translate(padX + 12f, boxTop + 8f)
                layout.draw(canvas)
                canvas.restore()
            }
            y = boxBottom + 6f
        }

        addDivider()

        // Metadata
        addKeyValueRow("No. Nota", tx.invoiceNumber.ifBlank { tx.id })
        addKeyValueRow("Tanggal", FormatUtils.formatDateTimeDisplay(tx.createdAt))
        addKeyValueRow("Kasir", tx.cashierName.ifBlank { "-" })
        if (tx.customerName.isNotBlank()) {
            addKeyValueRow("Pelanggan", tx.customerName)
        }

        addDivider()

        // Items
        tx.items.forEach { item ->
            addLeftBlock(item.productName, bodyBoldPaint, 3f)
            addKeyValueRow(
                label = "${item.qty} x ${FormatUtils.formatRupiah(item.price)}",
                value = FormatUtils.formatRupiah(item.subtotal),
                lPaint = monoMutedPaint,
                vPaint = monoPaint,
                spacingBottom = 10f
            )
        }

        addDivider()

        // Totals
        addKeyValueRow("Subtotal", FormatUtils.formatRupiah(tx.subtotal))
        if (tx.discountAmount > 0.0) {
            addKeyValueRow("Diskon", "-${FormatUtils.formatRupiah(tx.discountAmount)}")
        }
        if (tx.taxAmount > 0.0) {
            addKeyValueRow("Pajak", FormatUtils.formatRupiah(tx.taxAmount))
        }
        y += 4f
        addKeyValueRow(
            label = "GRAND TOTAL",
            value = FormatUtils.formatRupiah(tx.grandTotal),
            lPaint = totalLabelPaint,
            vPaint = totalValuePaint,
            spacingBottom = 10f
        )
        addKeyValueRow("Bayar (${tx.paymentMethod})", FormatUtils.formatRupiah(tx.amountPaid))
        addKeyValueRow("Kembalian", FormatUtils.formatRupiah(tx.changeAmount))

        if (tx.notes.isNotBlank()) {
            addDivider(10f)
            addLeftBlock("Catatan: ${tx.notes}", subPaint, 4f)
        }

        addDivider()
        addCenteredBlock(
            settings.receiptFooter.ifBlank { "Terima kasih atas kunjungan Anda!" },
            footerPaint,
            8f
        )

        val totalHeight = (y + padY).toInt().coerceAtLeast(320)
        val bitmap = Bitmap.createBitmap(width, totalHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)

        // Subtle outer border for neat sharing preview
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRect(1.5f, 1.5f, width - 1.5f, totalHeight - 1.5f, borderPaint)

        drawOps.forEach { it(canvas) }
        return bitmap
    }

    fun printThermalReceipt(context: Context, tx: Transaction, settings: StoreSettings) {
        val html = buildThermalHtml(tx, settings)
        val webView = WebView(context)
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String) {
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                    ?: return
                val jobName = "Struk_${tx.invoiceNumber.ifBlank { tx.id }}"
                val printAdapter = view.createPrintDocumentAdapter(jobName)
                val attributes = PrintAttributes.Builder()
                    .setMediaSize(
                        PrintAttributes.MediaSize(
                            "THERMAL_58_80",
                            "Thermal 58mm/80mm",
                            2283, // ~58mm in mils
                            11690
                        )
                    )
                    .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                    .build()
                printManager.print(jobName, printAdapter, attributes)
            }
        }
        webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
    }

    private fun escapeHtml(raw: String): String = TextUtils.htmlEncode(raw)

    private fun buildThermalHtml(tx: Transaction, settings: StoreSettings): String {
        val itemsRows = buildString {
            tx.items.forEach { item ->
                append(
                    """
                    <div class="item">
                      <div class="item-name">${escapeHtml(item.productName)}</div>
                      <div class="row">
                        <span>${item.qty} x ${escapeHtml(FormatUtils.formatRupiah(item.price))}</span>
                        <span>${escapeHtml(FormatUtils.formatRupiah(item.subtotal))}</span>
                      </div>
                    </div>
                    """.trimIndent()
                )
            }
        }

        val discountRow = if (tx.discountAmount > 0.0) {
            """<div class="row"><span>Diskon</span><span>-${escapeHtml(FormatUtils.formatRupiah(tx.discountAmount))}</span></div>"""
        } else ""

        val taxRow = if (tx.taxAmount > 0.0) {
            """<div class="row"><span>Pajak</span><span>${escapeHtml(FormatUtils.formatRupiah(tx.taxAmount))}</span></div>"""
        } else ""

        val customerRow = if (tx.customerName.isNotBlank()) {
            """<div class="row"><span>Pelanggan</span><span>${escapeHtml(tx.customerName)}</span></div>"""
        } else ""

        val voidBanner = if (tx.status.equals("VOID", ignoreCase = true)) {
            """<div class="void-box">** TRANSAKSI VOID **<br/>${escapeHtml(tx.voidReason)}</div>"""
        } else ""

        return """
            <!DOCTYPE html>
            <html>
            <head>
              <meta charset="utf-8" />
              <style>
                @page { margin: 4mm; }
                body {
                  font-family: monospace;
                  font-size: 11px;
                  color: #000;
                  width: 54mm;
                  max-width: 76mm;
                  margin: 0 auto;
                }
                .center { text-align: center; }
                .bold { font-weight: bold; }
                .title { font-size: 14px; font-weight: bold; margin-bottom: 2px; }
                .sep { border-top: 1px dashed #000; margin: 6px 0; }
                .row { display: flex; justify-content: space-between; margin: 2px 0; gap: 6px; }
                .item { margin: 4px 0; }
                .item-name { font-weight: bold; }
                .grand { font-size: 13px; font-weight: bold; margin: 4px 0; }
                .void-box { border: 1px solid #000; text-align: center; padding: 3px; font-weight: bold; margin: 4px 0; }
              </style>
            </head>
            <body>
              <div class="center">
                <div class="title">${escapeHtml(settings.storeName.ifBlank { "KasirPro POS" })}</div>
                ${if (settings.storeAddress.isNotBlank()) "<div>${escapeHtml(settings.storeAddress)}</div>" else ""}
                ${if (settings.storePhone.isNotBlank()) "<div>Telp: ${escapeHtml(settings.storePhone)}</div>" else ""}
              </div>
              <div class="sep"></div>
              <div class="row"><span>Nota</span><span>${escapeHtml(tx.invoiceNumber.ifBlank { tx.id })}</span></div>
              <div class="row"><span>Tgl</span><span>${escapeHtml(FormatUtils.formatDateTimeDisplay(tx.createdAt))}</span></div>
              <div class="row"><span>Kasir</span><span>${escapeHtml(tx.cashierName.ifBlank { "-" })}</span></div>
              $customerRow
              $voidBanner
              <div class="sep"></div>
              $itemsRows
              <div class="sep"></div>
              <div class="row"><span>Subtotal</span><span>${escapeHtml(FormatUtils.formatRupiah(tx.subtotal))}</span></div>
              $discountRow
              $taxRow
              <div class="row grand"><span>TOTAL</span><span>${escapeHtml(FormatUtils.formatRupiah(tx.grandTotal))}</span></div>
              <div class="row"><span>Bayar (${escapeHtml(tx.paymentMethod)})</span><span>${escapeHtml(FormatUtils.formatRupiah(tx.amountPaid))}</span></div>
              <div class="row"><span>Kembali</span><span>${escapeHtml(FormatUtils.formatRupiah(tx.changeAmount))}</span></div>
              ${if (tx.notes.isNotBlank()) "<div class='sep'></div><div>Cat: ${escapeHtml(tx.notes)}</div>" else ""}
              <div class="sep"></div>
              <div class="center">${escapeHtml(settings.receiptFooter.ifBlank { "Terima kasih!" })}</div>
            </body>
            </html>
        """.trimIndent()
    }
}
