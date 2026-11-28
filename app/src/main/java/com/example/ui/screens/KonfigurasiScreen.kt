package com.example.ui.screens

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.SettingsSuggest
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.config.ApiConfig
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassSecondaryButton
import com.example.ui.components.KasirTextField
import com.example.ui.components.NeonPrimaryButton
import com.example.ui.components.OnlineStatusBadge
import com.example.ui.theme.BgPrimary
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DangerRedBg
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonGreenBorder
import com.example.ui.theme.NeonGreenDim
import com.example.ui.theme.SurfaceGlassBright
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun KonfigurasiScreen(
    initialUrl: String,
    isOnline: Boolean,
    isChecking: Boolean,
    configError: String?,
    canReturnToLogin: Boolean,
    onSaveAndConnect: (String) -> Unit,
    onBackToLogin: () -> Unit,
    onPreviewUi: () -> Unit
) {
    val context = LocalContext.current
    var urlInput by remember(initialUrl) {
        mutableStateOf(
            if (initialUrl == ApiConfig.PLACEHOLDER_URL) "" else initialUrl
        )
    }

    fun pasteFromClipboard() {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val clipText = clipboard?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim()
        if (!clipText.isNullOrBlank()) {
            urlInput = clipText
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(BgPrimary, Color(0xFF0E1626), BgPrimary)
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
            .imePadding()
            .padding(20.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "KasirPro POS",
                    style = MaterialTheme.typography.titleLarge,
                    color = NeonGreen,
                    fontWeight = FontWeight.Bold
                )
                OnlineStatusBadge(isOnline = isOnline)
            }

            Spacer(Modifier.height(20.dp))

            GlassCard(
                highlighted = true,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(NeonGreenDim)
                            .border(1.dp, NeonGreenBorder, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SettingsSuggest,
                            contentDescription = null,
                            tint = NeonGreen,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Konfigurasi Server Web App",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = "Tempel URL Google Apps Script (/exec)",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                KasirTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = "URL Web App (/exec)",
                    placeholder = "https://script.google.com/macros/s/.../exec",
                    leadingIcon = Icons.Rounded.Link,
                    singleLine = false,
                    maxLines = 3,
                    enabled = !isChecking,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (urlInput.isNotBlank()) onSaveAndConnect(urlInput)
                        }
                    ),
                    trailingContent = {
                        if (urlInput.isNotEmpty()) {
                            IconButton(onClick = { urlInput = "" }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Hapus URL",
                                    tint = TextSecondary
                                )
                            }
                        }
                    },
                    testTag = "config_api_url_input"
                )

                Spacer(Modifier.height(10.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(SurfaceGlassBright)
                            .border(1.dp, NeonGreenBorder, RoundedCornerShape(14.dp))
                            .clickable(enabled = !isChecking) { pasteFromClipboard() }
                            .padding(horizontal = 14.dp)
                            .testTag("paste_api_url_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentPaste,
                            contentDescription = "Tempel URL",
                            tint = NeonGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Tempel",
                            style = MaterialTheme.typography.labelLarge,
                            color = NeonGreen
                        )
                    }

                    NeonPrimaryButton(
                        text = if (isChecking) "Menghubungkan..." else "Simpan & Hubungkan",
                        icon = Icons.Rounded.CheckCircle,
                        isLoading = isChecking,
                        enabled = urlInput.isNotBlank(),
                        onClick = { onSaveAndConnect(urlInput) },
                        modifier = Modifier.weight(1f),
                        testTag = "save_api_url_button"
                    )
                }

                if (!configError.isNullOrBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(DangerRedBg)
                            .border(1.dp, DangerRed.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = configError,
                            style = MaterialTheme.typography.bodySmall,
                            color = DangerRed
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Cara Mendapatkan URL Web App:",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(Modifier.height(8.dp))
                StepItem("1", "Deploy proyek Google Apps Script Anda sebagai Web App (Execute as: Me, Who has access: Anyone).")
                StepItem("2", "Salin URL deployment yang berakhiran /exec.")
                StepItem("3", "Ketuk kotak URL di atas atau tekan tombol Tempel, lalu tekan Simpan & Hubungkan.")
                StepItem("4", "Pastikan APP_API_VERSION (${ApiConfig.APP_API_VERSION}) sesuai dengan backend.")

                Spacer(Modifier.height(16.dp))
                if (canReturnToLogin) {
                    GlassSecondaryButton(
                        text = "Kembali ke Layar Login",
                        onClick = onBackToLogin,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "back_to_login_button"
                    )
                } else {
                    GlassSecondaryButton(
                        text = "Pratinjau Antarmuka Login",
                        onClick = onPreviewUi,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "preview_ui_button"
                    )
                }
            }
        }
    }
}

@Composable
private fun StepItem(number: String, text: String) {
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier.padding(vertical = 4.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(NeonGreenDim)
                .border(1.dp, NeonGreenBorder, CircleShape)
        ) {
            Text(
                text = number,
                style = MaterialTheme.typography.labelSmall,
                color = NeonGreen,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            modifier = Modifier.weight(1f)
        )
    }
}
