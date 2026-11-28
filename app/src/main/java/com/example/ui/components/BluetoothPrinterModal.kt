package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SettingsBluetooth
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.dp
import com.example.data.model.BluetoothPrinterConfig
import com.example.data.model.BluetoothPrinterDevice
import com.example.ui.theme.BgElevated
import com.example.ui.theme.BorderGlass
import com.example.ui.theme.DangerRed
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonGreenBorder
import com.example.ui.theme.NeonGreenDim
import com.example.ui.theme.OnNeonGreen
import com.example.ui.theme.SurfaceGlassBright
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberBg
import com.example.util.BluetoothPrinterManager

@Composable
fun BluetoothPrinterModal(
    config: BluetoothPrinterConfig,
    pairedDevices: List<BluetoothPrinterDevice>,
    isPrinting: Boolean,
    onRefreshDevices: () -> Unit,
    onSelectDevice: (BluetoothPrinterDevice) -> Unit,
    onDisconnect: () -> Unit,
    onSelectPaperWidth: (Int) -> Unit,
    onToggleAutoPrint: (Boolean) -> Unit,
    onTestPrint: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf(BluetoothPrinterManager.hasConnectPermission(context))
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            result[Manifest.permission.BLUETOOTH_CONNECT] == true
        } else {
            true
        }
        if (hasPermission) {
            onRefreshDevices()
        }
    }

    LaunchedEffect(Unit) {
        if (hasPermission) {
            onRefreshDevices()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.BLUETOOTH_CONNECT,
                    Manifest.permission.BLUETOOTH_SCAN
                )
            )
        }
    }

    KasirModalDialog(
        title = "Printer Termal Bluetooth",
        subtitle = "Hubungkan printer ESC/POS 58mm atau 80mm.",
        onDismiss = onDismiss
    ) {
        // Active Printer Status
        GlassCard(highlighted = config.isConnected, modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (config.isConnected) Icons.Rounded.BluetoothConnected else Icons.Rounded.Bluetooth,
                        contentDescription = null,
                        tint = if (config.isConnected) NeonGreen else TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (config.isConnected) config.deviceName else "Belum Terhubung",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = if (config.isConnected) config.deviceAddress else "Pilih perangkat di daftar bawah",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = JetBrainsMono,
                            color = if (config.isConnected) NeonGreen else TextMuted
                        )
                    }
                }
                if (config.isConnected) {
                    IconButton(onClick = onDisconnect, modifier = Modifier.size(44.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.LinkOff,
                            contentDescription = "Putuskan printer",
                            tint = DangerRed
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Paper Width & Auto Print Settings
        Text(
            text = "Lebar Kertas Termal",
            style = MaterialTheme.typography.labelLarge,
            color = TextSecondary
        )
        Spacer(Modifier.height(8.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            listOf(58 to "58 mm", 80 to "80 mm").forEach { (widthMm, label) ->
                val selected = config.paperWidthMm == widthMm
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) NeonGreenDim else BgElevated)
                        .border(1.dp, if (selected) NeonGreenBorder else BorderGlass, RoundedCornerShape(12.dp))
                        .clickable { onSelectPaperWidth(widthMm) }
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) NeonGreen else TextSecondary,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Auto Cetak Saat Proses Bayar",
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextPrimary
                )
                Text(
                    text = "Struk langsung tercetak otomatis setelah bayar",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            Switch(
                checked = config.autoPrintOnPayment,
                onCheckedChange = onToggleAutoPrint,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = OnNeonGreen,
                    checkedTrackColor = NeonGreen
                )
            )
        }

        if (config.isConnected) {
            Spacer(Modifier.height(12.dp))
            NeonPrimaryButton(
                text = if (isPrinting) "Mencetak..." else "Tes Cetak Printer",
                icon = Icons.Rounded.Print,
                isLoading = isPrinting,
                onClick = onTestPrint,
                modifier = Modifier.fillMaxWidth(),
                testTag = "bt_test_print_button"
            )
        }

        Spacer(Modifier.height(14.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Perangkat Bluetooth Terpasang",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Row {
                IconButton(
                    onClick = {
                        context.startActivity(
                            Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    },
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SettingsBluetooth,
                        contentDescription = "Pengaturan Bluetooth HP",
                        tint = TextSecondary
                    )
                }
                IconButton(
                    onClick = {
                        if (hasPermission) {
                            onRefreshDevices()
                        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            permissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.BLUETOOTH_CONNECT,
                                    Manifest.permission.BLUETOOTH_SCAN
                                )
                            )
                        }
                    },
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Segarkan perangkat",
                        tint = NeonGreen
                    )
                }
            }
        }

        if (!hasPermission) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(WarningAmberBg)
                    .border(1.dp, WarningAmber.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                Column {
                    Text(
                        text = "Izin Bluetooth diperlukan untuk membaca daftar printer terpasang.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(8.dp))
                    GlassSecondaryButton(
                        text = "Izinkan Bluetooth",
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.BLUETOOTH_CONNECT,
                                        Manifest.permission.BLUETOOTH_SCAN
                                    )
                                )
                            }
                        }
                    )
                }
            }
        } else if (!BluetoothPrinterManager.isBluetoothEnabled(context)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(WarningAmberBg)
                    .border(1.dp, WarningAmber.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                Text(
                    text = "Bluetooth HP sedang mati. Aktifkan Bluetooth terlebih dahulu lalu tekan Refresh.",
                    style = MaterialTheme.typography.bodySmall,
                    color = WarningAmber
                )
            }
        } else if (pairedDevices.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(BgElevated)
                    .border(1.dp, BorderGlass, RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                Text(
                    text = "Belum ada perangkat terpasang. Pasangkan (Pair) printer termal Anda lewat Pengaturan Bluetooth HP terlebih dahulu.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                pairedDevices.forEach { device ->
                    val isSelected = config.deviceAddress == device.address
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isSelected) NeonGreenDim else SurfaceGlassBright.copy(alpha = 0.7f))
                            .border(
                                1.dp,
                                if (isSelected) NeonGreenBorder else BorderGlass,
                                RoundedCornerShape(14.dp)
                            )
                            .clickable { onSelectDevice(device) }
                            .padding(horizontal = 12.dp, vertical = 12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = device.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = device.address,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = JetBrainsMono,
                                color = TextMuted
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Terpilih",
                                tint = NeonGreen,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Text(
                                text = "Hubungkan",
                                style = MaterialTheme.typography.labelMedium,
                                color = NeonGreen
                            )
                        }
                    }
                }
            }
        }
    }
}
