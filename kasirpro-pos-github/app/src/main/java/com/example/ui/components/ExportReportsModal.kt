package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.DateRangeFilter
import com.example.data.model.ExportFileFormat
import com.example.data.model.ExportReportType
import com.example.ui.theme.BorderGlass
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonGreenBorder
import com.example.ui.theme.NeonGreenDim
import com.example.ui.theme.SurfaceGlass
import com.example.ui.theme.SurfaceGlassBright
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.FormatUtils
import com.example.util.ReportExporter
import java.io.File

private class CreateDocumentWithMimeContract : ActivityResultContract<Pair<String, String>, Uri?>() {
    override fun createIntent(context: Context, input: Pair<String, String>): Intent {
        val (fileName, mimeType) = input
        return Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = mimeType
            putExtra(Intent.EXTRA_TITLE, fileName)
        }
    }

    override fun parseResult(resultCode: Int, intent: Intent?): Uri? {
        return if (resultCode == Activity.RESULT_OK) intent?.data else null
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportReportsModal(
    isExporting: Boolean,
    onExport: (
        reportType: ExportReportType,
        format: ExportFileFormat,
        dateFilter: DateRangeFilter,
        customFrom: String,
        customTo: String,
        onReady: (File, ExportFileFormat) -> Unit
    ) -> Unit,
    onNotify: (String, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var selectedType by remember { mutableStateOf(ExportReportType.SALES_DETAIL) }
    var selectedFormat by remember { mutableStateOf(ExportFileFormat.EXCEL) }
    var selectedDateFilter by remember { mutableStateOf(DateRangeFilter.TODAY) }
    var customFrom by remember { mutableStateOf(FormatUtils.todayApiDate()) }
    var customTo by remember { mutableStateOf(FormatUtils.todayApiDate()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var pendingSaveFile by remember { mutableStateOf<File?>(null) }

    val saveFileLauncher = rememberLauncherForActivityResult(
        contract = CreateDocumentWithMimeContract()
    ) { uri ->
        val source = pendingSaveFile
        pendingSaveFile = null
        if (uri != null && source != null && source.exists()) {
            val saved = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    source.inputStream().use { input -> input.copyTo(out) }
                } ?: error("Output stream null")
            }.isSuccess
            onNotify(
                if (saved) "Laporan berhasil disimpan (${source.name})."
                else "Gagal menyimpan file laporan.",
                saved
            )
        }
    }

    KasirModalDialog(
        title = "Export Laporan",
        subtitle = "Pilih jenis laporan, periode & format file.",
        onDismiss = onDismiss
    ) {
        Text(
            text = "1. Jenis Laporan",
            style = MaterialTheme.typography.labelLarge,
            color = TextPrimary,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ExportReportType.entries.forEach { reportType ->
                val isSelected = selectedType == reportType
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) NeonGreenDim else SurfaceGlass)
                        .border(
                            1.dp,
                            if (isSelected) NeonGreenBorder else BorderGlass,
                            RoundedCornerShape(12.dp)
                        )
                        .clickable(enabled = !isExporting) { selectedType = reportType }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (isSelected) NeonGreen else TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = reportType.title,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isSelected) NeonGreen else TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = reportType.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (selectedType.usesDateRange) {
            Spacer(Modifier.height(14.dp))
            Text(
                text = "2. Periode Tanggal",
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                DateRangeFilter.entries.forEach { df ->
                    val active = selectedDateFilter == df
                    val label = if (df == DateRangeFilter.CUSTOM && active) {
                        val f = FormatUtils.apiDateToDisplay(customFrom)
                        val t = FormatUtils.apiDateToDisplay(customTo)
                        if (f == t) f else "$f - $t"
                    } else if (df == DateRangeFilter.CUSTOM) {
                        "Pilih Tanggal"
                    } else {
                        df.label
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .height(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) NeonGreenDim else SurfaceGlassBright)
                            .border(
                                1.dp,
                                if (active) NeonGreen else BorderGlass,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable(enabled = !isExporting) {
                                if (df == DateRangeFilter.CUSTOM) {
                                    showDatePicker = true
                                } else {
                                    selectedDateFilter = df
                                }
                            }
                            .padding(horizontal = 12.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) NeonGreen else TextSecondary
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Text(
            text = if (selectedType.usesDateRange) "3. Format File (Pilih Salah Satu)" else "2. Format File (Pilih Salah Satu)",
            style = MaterialTheme.typography.labelLarge,
            color = TextPrimary,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))

        val formatRows = ExportFileFormat.entries.chunked(2)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            formatRows.forEach { rowItems ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    rowItems.forEach { fmt ->
                        val active = selectedFormat == fmt
                        val icon = when (fmt) {
                            ExportFileFormat.EXCEL -> Icons.Rounded.TableChart
                            ExportFileFormat.PDF -> Icons.Rounded.PictureAsPdf
                            ExportFileFormat.CSV -> Icons.Rounded.Description
                            ExportFileFormat.IMAGE -> Icons.Rounded.Image
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) NeonGreenDim else SurfaceGlassBright)
                                .border(
                                    1.dp,
                                    if (active) NeonGreen else BorderGlass,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable(enabled = !isExporting) { selectedFormat = fmt }
                                .padding(horizontal = 10.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (active) NeonGreen else TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = fmt.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) NeonGreen else TextPrimary,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        NeonPrimaryButton(
            text = if (isExporting) "Menyiapkan Laporan..." else "Export & Bagikan",
            icon = Icons.Rounded.Share,
            isLoading = isExporting,
            enabled = !isExporting,
            onClick = {
                onExport(
                    selectedType,
                    selectedFormat,
                    selectedDateFilter,
                    customFrom,
                    customTo
                ) { file, fmt ->
                    val ok = ReportExporter.shareExportFile(
                        context = context,
                        file = file,
                        format = fmt,
                        chooserTitle = "Bagikan ${selectedType.title}"
                    )
                    if (!ok) {
                        onNotify("Gagal membuka menu bagikan file.", false)
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            testTag = "export_share_button"
        )
        Spacer(Modifier.height(8.dp))
        GlassSecondaryButton(
            text = "Simpan ke Perangkat",
            icon = Icons.Rounded.SaveAlt,
            enabled = !isExporting,
            onClick = {
                onExport(
                    selectedType,
                    selectedFormat,
                    selectedDateFilter,
                    customFrom,
                    customTo
                ) { file, fmt ->
                    pendingSaveFile = file
                    saveFileLauncher.launch(file.name to fmt.mimeType)
                }
            },
            modifier = Modifier.fillMaxWidth(),
            testTag = "export_save_button"
        )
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
                    customFrom = start
                    customTo = end
                    selectedDateFilter = DateRangeFilter.CUSTOM
                    showDatePicker = false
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
                        Text(
                            text = " Pilih Periode Export",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            )
        }
    }
}
