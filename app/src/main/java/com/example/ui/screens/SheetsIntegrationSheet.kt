package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppPreferences
import com.example.data.AppsScriptTemplate
import com.example.data.SyncState
import com.example.data.SyncStatus
import com.example.ui.theme.DoItTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SheetsIntegrationSheet(
    preferences: AppPreferences,
    syncStatus: SyncStatus,
    onDismiss: () -> Unit,
    onSaveConfig: (url: String, token: String, autoSync: Boolean) -> Unit,
    onTestConnection: (url: String, token: String) -> Unit,
    onPushAll: () -> Unit,
    onPullAll: () -> Unit,
    onCopyToast: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val clipboard = LocalClipboardManager.current

    var url by remember(preferences.appsScriptUrl) { mutableStateOf(preferences.appsScriptUrl) }
    var token by remember(preferences.apiToken) { mutableStateOf(preferences.apiToken) }
    var autoSync by remember(preferences.autoSync) { mutableStateOf(preferences.autoSync) }
    var showCodePreview by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Integrasi Google Sheets",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Hubungkan Do-IT abie ke Google Spreadsheet pribadi keluarga menggunakan Google Apps Script Web App.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Live Status Banner
            val (statusColor, statusIcon) = when (syncStatus.state) {
                SyncState.SUCCESS, SyncState.IDLE_CONNECTED -> DoItTheme.colors.income to Icons.Rounded.CloudDone
                SyncState.SYNCING -> DoItTheme.colors.cyanAccent to Icons.Rounded.NetworkCheck
                SyncState.ERROR -> DoItTheme.colors.expense to Icons.Rounded.ErrorOutline
                SyncState.LOCAL_ONLY -> MaterialTheme.colorScheme.onSurfaceVariant to Icons.Rounded.CloudOff
            }
            Surface(
                color = statusColor.copy(alpha = 0.12f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(0.75.dp, statusColor.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (syncStatus.state == SyncState.SYNCING) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = statusColor
                        )
                    } else {
                        Icon(statusIcon, contentDescription = null, tint = statusColor, modifier = Modifier.size(20.dp))
                    }
                    Text(
                        text = syncStatus.message,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = statusColor
                    )
                }
            }

            OutlinedTextField(
                value = url,
                onValueChange = { url = it },
                label = { Text("Web App URL Apps Script") },
                placeholder = { Text("https://script.google.com/macros/s/.../exec") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sheets_url_input")
            )

            OutlinedTextField(
                value = token,
                onValueChange = { token = it },
                label = { Text("Token Keamanan (opsional)") },
                placeholder = { Text("Kosongkan jika API_TOKEN di Code.gs kosong") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Sinkron otomatis saat simpan", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Setiap transaksi baru langsung dikirim ke Google Sheets",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = autoSync, onCheckedChange = { autoSync = it })
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        onSaveConfig(url, token, autoSync)
                        onTestConnection(url, token)
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sheets_test_button")
                ) {
                    Text("Uji Koneksi")
                }
                Button(
                    onClick = { onSaveConfig(url, token, autoSync) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sheets_save_button")
                ) {
                    Text("Simpan URL")
                }
            }

            // Push / Pull manual sync actions
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onPushAll,
                    enabled = preferences.appsScriptUrl.isNotBlank() && syncStatus.state != SyncState.SYNCING,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DoItTheme.colors.income),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Unggah", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onPullAll,
                    enabled = preferences.appsScriptUrl.isNotBlank() && syncStatus.state != SyncState.SYNCING,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Tarik Data", maxLines = 1)
                }
            }

            // Step-by-step Indonesian deployment guide
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Cara Pasang Backend Apps Script (5 Langkah)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Text("1. Buat Google Spreadsheet baru di Google Drive.", style = MaterialTheme.typography.bodySmall)
                    Text("2. Buka menu Ekstensi → Apps Script.", style = MaterialTheme.typography.bodySmall)
                    Text("3. Salin kode di bawah lalu tempel menggantikan isi Code.gs.", style = MaterialTheme.typography.bodySmall)
                    Text("4. Klik Deploy → New deployment → pilih Web app (Execute as: Me, Who has access: Anyone).", style = MaterialTheme.typography.bodySmall)
                    Text("5. Salin Web App URL (/exec) lalu tempel di kolom di atas!", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                clipboard.setText(AnnotatedString(AppsScriptTemplate.CODE_GS))
                                onCopyToast("Kode Apps Script (Code.gs) disalin!")
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("copy_appscript_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Salin Kode", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { showCodePreview = !showCodePreview },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(if (showCodePreview) "Tutup" else "Lihat Kode")
                        }
                    }
                    if (showCodePreview) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = AppsScriptTemplate.CODE_GS,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    lineHeight = 14.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
