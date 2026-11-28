package com.example.util

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.data.model.ExportFileFormat
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class ExportCell(
    val text: String,
    val numericValue: Double? = null,
    val isBold: Boolean = false
)

data class ExportTableSection(
    val title: String,
    val headers: List<String>,
    val columnWeights: List<Float>,
    val rightAlignedCols: Set<Int> = emptySet(),
    val rows: List<List<ExportCell>>
)

data class ExportReportDocument(
    val fileNamePrefix: String,
    val title: String,
    val storeName: String,
    val periodLabel: String,
    val generatedAt: String,
    val summaryRows: List<Pair<String, String>> = emptyList(),
    val sections: List<ExportTableSection> = emptyList()
)

object ReportExporter {

    fun generateExportFile(
        context: Context,
        doc: ExportReportDocument,
        format: ExportFileFormat,
        dateSuffix: String
    ): File {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        // Clean older exported files to keep cache bounded
        exportDir.listFiles()
            ?.sortedByDescending { it.lastModified() }
            ?.drop(20)
            ?.forEach { runCatching { it.delete() } }

        val safePrefix = doc.fileNamePrefix.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val safeSuffix = dateSuffix.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val file = File(exportDir, "${safePrefix}_$safeSuffix.${format.extension}")

        when (format) {
            ExportFileFormat.EXCEL -> writeExcelXlsx(doc, file)
            ExportFileFormat.PDF -> writePdf(doc, file)
            ExportFileFormat.CSV -> writeCsv(doc, file)
            ExportFileFormat.IMAGE -> writeImagePng(doc, file)
        }
        return file
    }

    fun shareExportFile(
        context: Context,
        file: File,
        format: ExportFileFormat,
        chooserTitle: String
    ): Boolean {
        return try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = format.mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, file.nameWithoutExtension)
                clipData = ClipData.newRawUri(file.name, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(sendIntent, chooserTitle)
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            context.startActivity(chooser)
            true
        } catch (_: Throwable) {
            false
        }
    }

    // ==================== CSV ====================

    private fun writeCsv(doc: ExportReportDocument, outFile: File) {
        val sb = StringBuilder()
        sb.append('\uFEFF') // UTF-8 BOM for Excel compatibility
        fun appendCsvRow(values: List<String>) {
            sb.append(values.joinToString(",") { escapeCsv(it) })
            sb.append("\r\n")
        }

        appendCsvRow(listOf(doc.title))
        appendCsvRow(listOf("Toko", doc.storeName))
        appendCsvRow(listOf("Periode", doc.periodLabel))
        appendCsvRow(listOf("Dicetak", doc.generatedAt))
        appendCsvRow(emptyList())

        if (doc.summaryRows.isNotEmpty()) {
            appendCsvRow(listOf("RINGKASAN"))
            doc.summaryRows.forEach { (k, v) ->
                appendCsvRow(listOf(k, v))
            }
            appendCsvRow(emptyList())
        }

        doc.sections.forEach { section ->
            if (section.title.isNotBlank()) {
                appendCsvRow(listOf(section.title))
            }
            if (section.headers.isNotEmpty()) {
                appendCsvRow(section.headers)
            }
            section.rows.forEach { row ->
                appendCsvRow(row.map { it.text })
            }
            appendCsvRow(emptyList())
        }

        outFile.writeText(sb.toString(), StandardCharsets.UTF_8)
    }

    private fun escapeCsv(raw: String): String {
        val needsQuotes = raw.contains(',') || raw.contains('"') || raw.contains('\n') || raw.contains('\r')
        val escaped = raw.replace("\"", "\"\"")
        return if (needsQuotes) "\"$escaped\"" else escaped
    }

    // ==================== EXCEL (.xlsx) ====================

    private fun writeExcelXlsx(doc: ExportReportDocument, outFile: File) {
        val maxCols = maxOf(
            2,
            doc.sections.maxOfOrNull { s ->
                maxOf(s.headers.size, s.rows.maxOfOrNull { it.size } ?: 0)
            } ?: 2
        )
        val colWidths = IntArray(maxCols) { 14 }
        fun trackWidth(colIdx: Int, text: String) {
            if (colIdx in 0 until maxCols) {
                colWidths[colIdx] = maxOf(colWidths[colIdx], (text.length + 4).coerceAtMost(46))
            }
        }

        data class SheetCell(
            val col: Int,
            val text: String,
            val numeric: Double? = null,
            val styleIdx: Int = 4
        )
        val sheetRows = mutableListOf<List<SheetCell>>()

        fun addMetaRow(label: String, value: String, style: Int = 0) {
            trackWidth(0, label)
            trackWidth(1, value)
            sheetRows.add(
                listOf(
                    SheetCell(0, label, styleIdx = style),
                    SheetCell(1, value, styleIdx = style)
                )
            )
        }

        trackWidth(0, doc.title)
        sheetRows.add(listOf(SheetCell(0, doc.title, styleIdx = 1)))
        addMetaRow("Toko", doc.storeName, style = 0)
        addMetaRow("Periode", doc.periodLabel, style = 0)
        addMetaRow("Dicetak", doc.generatedAt, style = 0)
        sheetRows.add(emptyList())

        if (doc.summaryRows.isNotEmpty()) {
            sheetRows.add(listOf(SheetCell(0, "RINGKASAN", styleIdx = 2)))
            doc.summaryRows.forEach { (k, v) ->
                addMetaRow(k, v, style = 4)
            }
            sheetRows.add(emptyList())
        }

        doc.sections.forEach { section ->
            if (section.title.isNotBlank()) {
                sheetRows.add(listOf(SheetCell(0, section.title, styleIdx = 2)))
            }
            if (section.headers.isNotEmpty()) {
                sheetRows.add(
                    section.headers.mapIndexed { idx, h ->
                        trackWidth(idx, h)
                        SheetCell(idx, h, styleIdx = 3)
                    }
                )
            }
            section.rows.forEach { row ->
                sheetRows.add(
                    row.mapIndexed { idx, cell ->
                        trackWidth(idx, cell.text)
                        val num = cell.numericValue?.takeIf { !it.isNaN() && !it.isInfinite() }
                        val style = when {
                            num != null && cell.isBold -> 7
                            num != null -> 6
                            cell.isBold -> 5
                            else -> 4
                        }
                        SheetCell(idx, cell.text, numeric = num, styleIdx = style)
                    }
                )
            }
            sheetRows.add(emptyList())
        }

        val sheetXml = buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
            append("<cols>")
            for (c in 0 until maxCols) {
                append("""<col min="${c + 1}" max="${c + 1}" width="${colWidths[c]}" customWidth="1"/>""")
            }
            append("</cols>")
            append("<sheetData>")
            sheetRows.forEachIndexed { rowIdx, cells ->
                val rowNum = rowIdx + 1
                append("""<row r="$rowNum">""")
                cells.forEach { cell ->
                    val ref = "${excelColName(cell.col)}$rowNum"
                    if (cell.numeric != null) {
                        val numStr = if (cell.numeric % 1.0 == 0.0) {
                            cell.numeric.toLong().toString()
                        } else {
                            cell.numeric.toString()
                        }
                        append("""<c r="$ref" s="${cell.styleIdx}" t="n"><v>$numStr</v></c>""")
                    } else {
                        val clean = escapeXml(cell.text)
                        append("""<c r="$ref" s="${cell.styleIdx}" t="inlineStr"><is><t xml:space="preserve">$clean</t></is></c>""")
                    }
                }
                append("</row>")
            }
            append("</sheetData></worksheet>")
        }

        val contentTypesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
</Types>""".trimIndent()

        val rootRelsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>""".trimIndent()

        val workbookXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="Laporan" sheetId="1" r:id="rId1"/>
  </sheets>
</workbook>""".trimIndent()

        val workbookRelsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>""".trimIndent()

        val stylesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="4">
    <font><sz val="11"/><name val="Calibri"/></font>
    <font><b/><sz val="14"/><color rgb="FF065F46"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FF0F172A"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
  </fonts>
  <fills count="4">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF065F46"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFF1F5F9"/></patternFill></fill>
  </fills>
  <borders count="2">
    <border><left/><right/><top/><bottom/><diagonal/></border>
    <border>
      <left style="thin"><color rgb="FFCBD5E1"/></left>
      <right style="thin"><color rgb="FFCBD5E1"/></right>
      <top style="thin"><color rgb="FFCBD5E1"/></top>
      <bottom style="thin"><color rgb="FFCBD5E1"/></bottom>
      <diagonal/>
    </border>
  </borders>
  <cellStyleXfs count="1">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
  </cellStyleXfs>
  <cellXfs count="8">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0" applyFont="1"/>
    <xf numFmtId="0" fontId="2" fillId="3" borderId="0" xfId="0" applyFont="1" applyFill="1"/>
    <xf numFmtId="0" fontId="3" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1"/>
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1"/>
    <xf numFmtId="0" fontId="2" fillId="3" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1"/>
    <xf numFmtId="3" fontId="0" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyBorder="1"/>
    <xf numFmtId="3" fontId="2" fillId="3" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1"/>
  </cellXfs>
</styleSheet>""".trimIndent()

        ZipOutputStream(BufferedOutputStream(FileOutputStream(outFile))).use { zip ->
            fun putEntry(name: String, content: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray(StandardCharsets.UTF_8))
                zip.closeEntry()
            }
            putEntry("[Content_Types].xml", contentTypesXml)
            putEntry("_rels/.rels", rootRelsXml)
            putEntry("xl/workbook.xml", workbookXml)
            putEntry("xl/_rels/workbook.xml.rels", workbookRelsXml)
            putEntry("xl/styles.xml", stylesXml)
            putEntry("xl/worksheets/sheet1.xml", sheetXml)
        }
    }

    private fun excelColName(index: Int): String {
        var n = index
        val sb = StringBuilder()
        while (n >= 0) {
            sb.append(('A'.code + (n % 26)).toChar())
            n = n / 26 - 1
        }
        return sb.reverse().toString()
    }

    private fun escapeXml(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            val code = ch.code
            val valid = code == 0x9 || code == 0xA || code == 0xD || (code >= 0x20 && code != 0xFFFE && code != 0xFFFF)
            if (!valid) continue
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&apos;")
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    // ==================== PDF (.pdf) ====================

    private fun writePdf(doc: ExportReportDocument, outFile: File) {
        val maxCols = doc.sections.maxOfOrNull { it.headers.size } ?: 0
        val isLandscape = maxCols >= 6
        val pageWidth = if (isLandscape) 842 else 595
        val pageHeight = if (isLandscape) 595 else 842
        val margin = 28f
        val footerSpace = 24f
        val contentWidth = pageWidth - margin * 2

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#065F46")
            textSize = 15f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 9.5f
        }
        val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val headerTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 8.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val cellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 8.2f
        }
        val cellBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 8.4f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 8f
        }
        val headerBgPaint = Paint().apply { color = Color.parseColor("#065F46") }
        val zebraBgPaint = Paint().apply { color = Color.parseColor("#F8FAFC") }
        val totalBgPaint = Paint().apply { color = Color.parseColor("#ECFDF5") }
        val summaryBgPaint = Paint().apply { color = Color.parseColor("#F1F5F9") }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 0.7f
            style = Paint.Style.STROKE
        }

        val pdf = PdfDocument()
        var pageNum = 0
        var page: PdfDocument.Page? = null
        var canvas: Canvas? = null
        var y = margin

        fun finishCurrentPage() {
            val p = page ?: return
            val c = canvas ?: return
            c.drawText(
                "${doc.storeName} • Halaman $pageNum",
                margin,
                pageHeight - 12f,
                footerPaint
            )
            pdf.finishPage(p)
            page = null
            canvas = null
        }

        fun startNewPage(drawMainHeader: Boolean) {
            finishCurrentPage()
            pageNum++
            val info = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
            page = pdf.startPage(info)
            canvas = page!!.canvas
            canvas!!.drawColor(Color.WHITE)
            y = margin
            if (drawMainHeader) {
                canvas!!.drawText(doc.title, margin, y + 14f, titlePaint)
                y += 20f
                canvas!!.drawText(
                    "${doc.storeName}  |  Periode: ${doc.periodLabel}  |  Dicetak: ${doc.generatedAt}",
                    margin,
                    y + 9f,
                    subtitlePaint
                )
                y += 18f
                canvas!!.drawLine(margin, y, pageWidth - margin, y, borderPaint)
                y += 10f
            }
        }

        fun ensureSpace(needed: Float) {
            if (canvas == null) {
                startNewPage(drawMainHeader = true)
            } else if (y + needed > pageHeight - margin - footerSpace) {
                startNewPage(drawMainHeader = false)
            }
        }

        startNewPage(drawMainHeader = true)

        if (doc.summaryRows.isNotEmpty()) {
            val rowH = 16f
            val boxH = doc.summaryRows.size * rowH + 12f
            ensureSpace(boxH + 10f)
            val c = canvas!!
            val rect = RectF(margin, y, pageWidth - margin, y + boxH)
            c.drawRoundRect(rect, 6f, 6f, summaryBgPaint)
            c.drawRoundRect(rect, 6f, 6f, borderPaint)
            var sy = y + 16f
            doc.summaryRows.forEach { (k, v) ->
                c.drawText(k, margin + 10f, sy, cellPaint)
                val vw = cellBoldPaint.measureText(v)
                c.drawText(v, pageWidth - margin - 10f - vw, sy, cellBoldPaint)
                sy += rowH
            }
            y += boxH + 12f
        }

        doc.sections.forEach { section ->
            if (section.title.isNotBlank()) {
                ensureSpace(36f)
                canvas!!.drawText(section.title, margin, y + 11f, sectionPaint)
                y += 18f
            }

            if (section.headers.isEmpty()) return@forEach

            val colWidths = computeColumnWidths(section, contentWidth)

            fun drawTableHeader() {
                val cellPadX = 4f
                val layouts = section.headers.mapIndexed { idx, h ->
                    val w = (colWidths[idx] - cellPadX * 2).toInt().coerceAtLeast(16)
                    val align = if (idx in section.rightAlignedCols) {
                        Layout.Alignment.ALIGN_OPPOSITE
                    } else {
                        Layout.Alignment.ALIGN_NORMAL
                    }
                    StaticLayout.Builder.obtain(h, 0, h.length, headerTextPaint, w)
                        .setAlignment(align)
                        .build()
                }
                val rowH = (layouts.maxOfOrNull { it.height } ?: 12) + 10f
                ensureSpace(rowH)
                val c = canvas!!
                c.drawRect(margin, y, pageWidth - margin, y + rowH, headerBgPaint)
                var x = margin
                layouts.forEachIndexed { idx, layout ->
                    c.save()
                    c.translate(x + cellPadX, y + 5f)
                    layout.draw(c)
                    c.restore()
                    x += colWidths[idx]
                }
                y += rowH
            }

            drawTableHeader()

            section.rows.forEachIndexed { rowIdx, row ->
                val cellPadX = 4f
                val isBoldRow = row.any { it.isBold }
                val paint = if (isBoldRow) cellBoldPaint else cellPaint
                val layouts = section.headers.indices.map { idx ->
                    val txt = row.getOrNull(idx)?.text.orEmpty()
                    val w = (colWidths[idx] - cellPadX * 2).toInt().coerceAtLeast(16)
                    val align = if (idx in section.rightAlignedCols) {
                        Layout.Alignment.ALIGN_OPPOSITE
                    } else {
                        Layout.Alignment.ALIGN_NORMAL
                    }
                    StaticLayout.Builder.obtain(txt, 0, txt.length, paint, w)
                        .setAlignment(align)
                        .setLineSpacing(1.5f, 1f)
                        .build()
                }
                val rowH = (layouts.maxOfOrNull { it.height } ?: 10) + 8f
                if (y + rowH > pageHeight - margin - footerSpace) {
                    startNewPage(drawMainHeader = false)
                    drawTableHeader()
                }
                val c = canvas!!
                when {
                    isBoldRow -> c.drawRect(margin, y, pageWidth - margin, y + rowH, totalBgPaint)
                    rowIdx % 2 == 1 -> c.drawRect(margin, y, pageWidth - margin, y + rowH, zebraBgPaint)
                }
                var x = margin
                layouts.forEachIndexed { idx, layout ->
                    c.save()
                    c.translate(x + cellPadX, y + 4f)
                    layout.draw(c)
                    c.restore()
                    x += colWidths[idx]
                }
                c.drawLine(margin, y + rowH, pageWidth - margin, y + rowH, borderPaint)
                y += rowH
            }
            y += 14f
        }

        finishCurrentPage()
        FileOutputStream(outFile).use { out ->
            pdf.writeTo(out)
        }
        pdf.close()
    }

    // ==================== IMAGE (.png) ====================

    private fun writeImagePng(doc: ExportReportDocument, outFile: File) {
        val maxCols = doc.sections.maxOfOrNull { it.headers.size } ?: 0
        val width = if (maxCols >= 6) 1600 else 1140
        val margin = 44f
        val contentWidth = width - margin * 2
        val maxBitmapHeight = 14000f

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#065F46")
            textSize = 32f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 20f
        }
        val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val headerTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val cellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 17.5f
        }
        val cellBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val headerBgPaint = Paint().apply { color = Color.parseColor("#065F46") }
        val zebraBgPaint = Paint().apply { color = Color.parseColor("#F8FAFC") }
        val totalBgPaint = Paint().apply { color = Color.parseColor("#ECFDF5") }
        val summaryBgPaint = Paint().apply { color = Color.parseColor("#F1F5F9") }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 1.5f
            style = Paint.Style.STROKE
        }

        val drawOps = mutableListOf<(Canvas) -> Unit>()
        var y = margin
        var wasTruncated = false

        // Header
        val headerTitleTop = y
        drawOps.add { c -> c.drawText(doc.title, margin, headerTitleTop + 30f, titlePaint) }
        y += 42f
        val subText = "${doc.storeName}  |  Periode: ${doc.periodLabel}  |  Dicetak: ${doc.generatedAt}"
        val subLayout = StaticLayout.Builder.obtain(subText, 0, subText.length, subtitlePaint, contentWidth.toInt()).build()
        val subTop = y
        drawOps.add { c ->
            c.save()
            c.translate(margin, subTop)
            subLayout.draw(c)
            c.restore()
            c.drawLine(margin, subTop + subLayout.height + 12f, width - margin, subTop + subLayout.height + 12f, borderPaint)
        }
        y += subLayout.height + 28f

        // Summary box
        if (doc.summaryRows.isNotEmpty()) {
            val rowH = 34f
            val boxTop = y
            val boxH = doc.summaryRows.size * rowH + 24f
            drawOps.add { c ->
                val rect = RectF(margin, boxTop, width - margin, boxTop + boxH)
                c.drawRoundRect(rect, 12f, 12f, summaryBgPaint)
                c.drawRoundRect(rect, 12f, 12f, borderPaint)
                var sy = boxTop + 34f
                doc.summaryRows.forEach { (k, v) ->
                    c.drawText(k, margin + 20f, sy, cellPaint)
                    val vw = cellBoldPaint.measureText(v)
                    c.drawText(v, width - margin - 20f - vw, sy, cellBoldPaint)
                    sy += rowH
                }
            }
            y += boxH + 26f
        }

        // Sections
        outer@ for (section in doc.sections) {
            if (y > maxBitmapHeight - 160f) {
                wasTruncated = true
                break
            }
            if (section.title.isNotBlank()) {
                val stTop = y
                drawOps.add { c -> c.drawText(section.title, margin, stTop + 24f, sectionPaint) }
                y += 38f
            }
            if (section.headers.isEmpty()) continue

            val colWidths = computeColumnWidths(section, contentWidth)
            val cellPadX = 10f

            // Header row
            val headerLayouts = section.headers.mapIndexed { idx, h ->
                val w = (colWidths[idx] - cellPadX * 2).toInt().coerceAtLeast(30)
                val align = if (idx in section.rightAlignedCols) Layout.Alignment.ALIGN_OPPOSITE else Layout.Alignment.ALIGN_NORMAL
                StaticLayout.Builder.obtain(h, 0, h.length, headerTextPaint, w)
                    .setAlignment(align)
                    .build()
            }
            val headerRowH = (headerLayouts.maxOfOrNull { it.height } ?: 24) + 20f
            val hdrTop = y
            drawOps.add { c ->
                c.drawRect(margin, hdrTop, width - margin, hdrTop + headerRowH, headerBgPaint)
                var x = margin
                headerLayouts.forEachIndexed { idx, layout ->
                    c.save()
                    c.translate(x + cellPadX, hdrTop + 10f)
                    layout.draw(c)
                    c.restore()
                    x += colWidths[idx]
                }
            }
            y += headerRowH

            for ((rowIdx, row) in section.rows.withIndex()) {
                val isBoldRow = row.any { it.isBold }
                val paint = if (isBoldRow) cellBoldPaint else cellPaint
                val rowLayouts = section.headers.indices.map { idx ->
                    val txt = row.getOrNull(idx)?.text.orEmpty()
                    val w = (colWidths[idx] - cellPadX * 2).toInt().coerceAtLeast(30)
                    val align = if (idx in section.rightAlignedCols) Layout.Alignment.ALIGN_OPPOSITE else Layout.Alignment.ALIGN_NORMAL
                    StaticLayout.Builder.obtain(txt, 0, txt.length, paint, w)
                        .setAlignment(align)
                        .setLineSpacing(3f, 1f)
                        .build()
                }
                val rowH = (rowLayouts.maxOfOrNull { it.height } ?: 22) + 18f
                if (y + rowH > maxBitmapHeight - 70f) {
                    wasTruncated = true
                    break@outer
                }
                val rowTop = y
                drawOps.add { c ->
                    when {
                        isBoldRow -> c.drawRect(margin, rowTop, width - margin, rowTop + rowH, totalBgPaint)
                        rowIdx % 2 == 1 -> c.drawRect(margin, rowTop, width - margin, rowTop + rowH, zebraBgPaint)
                    }
                    var x = margin
                    rowLayouts.forEachIndexed { idx, layout ->
                        c.save()
                        c.translate(x + cellPadX, rowTop + 9f)
                        layout.draw(c)
                        c.restore()
                        x += colWidths[idx]
                    }
                    c.drawLine(margin, rowTop + rowH, width - margin, rowTop + rowH, borderPaint)
                }
                y += rowH
            }
            y += 28f
        }

        if (wasTruncated) {
            val noteTop = y + 8f
            drawOps.add { c ->
                c.drawText(
                    "* Sebagian data terpotong karena batas ukuran gambar. Gunakan PDF/Excel/CSV untuk seluruh baris.",
                    margin,
                    noteTop + 20f,
                    subtitlePaint
                )
            }
            y += 40f
        }

        val totalHeight = (y + margin).toInt().coerceIn(360, maxBitmapHeight.toInt())
        val bitmap = Bitmap.createBitmap(width, totalHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        drawOps.forEach { it(canvas) }

        FileOutputStream(outFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bitmap.recycle()
    }

    private fun computeColumnWidths(section: ExportTableSection, totalWidth: Float): List<Float> {
        val count = section.headers.size
        if (count == 0) return emptyList()
        val weights = if (section.columnWeights.size == count) {
            section.columnWeights
        } else {
            List(count) { 1f }
        }
        val sum = weights.sum().coerceAtLeast(1f)
        return weights.map { (it / sum) * totalWidth }
    }
}
