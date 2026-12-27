package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.CategoryEntity
import com.example.data.FamilyMemberEntity
import com.example.data.FormatUtils
import com.example.data.ThemeMode
import com.example.data.TransactionType
import com.example.ui.FinanceUiState
import com.example.ui.components.CupertinoCard
import com.example.ui.components.CupertinoSegmentedControl
import com.example.ui.components.SettingsNavigationRow
import com.example.ui.components.VisualCatalog
import com.example.ui.theme.DoItTheme
import java.util.UUID

@Composable
fun SettingsScreen(
    state: FinanceUiState,
    openSheetsInitially: Boolean = false,
    onClearOpenSheetsFlag: () -> Unit = {},
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetFamilyName: (String) -> Unit,
    onSetMonthlyBudget: (Long) -> Unit,
    onToggleHideBalances: () -> Unit,
    onSaveCategory: (CategoryEntity) -> Unit,
    onDeleteCategory: (CategoryEntity) -> Unit,
    onSaveMember: (FamilyMemberEntity) -> Unit,
    onDeleteMember: (FamilyMemberEntity) -> Unit,
    onSaveSheetsConfig: (url: String, token: String, autoSync: Boolean) -> Unit,
    onTestConnection: (url: String, token: String) -> Unit,
    onPushAll: () -> Unit,
    onPullAll: () -> Unit,
    onBuildCsv: () -> String,
    onCopyToast: (String) -> Unit
) {
    val context = LocalContext.current
    var showSheetsSheet by remember(openSheetsInitially) { mutableStateOf(openSheetsInitially) }
    var showCategoriesSheet by remember { mutableStateOf(false) }
    var showMembersSheet by remember { mutableStateOf(false) }
    var showFamilyDialog by remember { mutableStateOf(false) }
    var showBudgetDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Lainnya",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Pengaturan Do-IT abie & integrasi Google Sheets",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Theme Mode Card
        item {
            CupertinoCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = DoItTheme.colors.amberAccent)
                        Text("Tampilan & Tema", style = MaterialTheme.typography.titleMedium)
                    }
                    CupertinoSegmentedControl(
                        options = listOf("Sistem", "Terang", "Gelap"),
                        selectedIndex = when (state.preferences.themeMode) {
                            ThemeMode.SYSTEM -> 0
                            ThemeMode.LIGHT -> 1
                            ThemeMode.DARK -> 2
                        },
                        onSelected = { idx ->
                            onSetThemeMode(
                                when (idx) {
                                    1 -> ThemeMode.LIGHT
                                    2 -> ThemeMode.DARK
                                    else -> ThemeMode.SYSTEM
                                }
                            )
                        },
                        testTagPrefix = "settings_theme_segment"
                    )
                }
            }
        }

        // Google Sheets Backend Section
        item {
            CupertinoCard {
                SettingsNavigationRow(
                    icon = Icons.Rounded.CloudSync,
                    iconTint = DoItTheme.colors.income,
                    title = "Integrasi Google Sheets (Apps Script)",
                    subtitle = state.syncStatus.message,
                    onClick = { showSheetsSheet = true },
                    modifier = Modifier.testTag("settings_sheets_row")
                )
            }
        }

        // Family & Budget Management Section
        item {
            CupertinoCard {
                Column {
                    SettingsNavigationRow(
                        icon = Icons.Rounded.FamilyRestroom,
                        iconTint = DoItTheme.colors.amberAccent,
                        title = "Nama Keluarga",
                        subtitle = state.preferences.familyName,
                        onClick = { showFamilyDialog = true }
                    )
                    HorizontalDivider(modifier = Modifier.padding(start = 66.dp), thickness = 0.6.dp, color = DoItTheme.colors.subtleDivider)
                    SettingsNavigationRow(
                        icon = Icons.Rounded.Savings,
                        iconTint = DoItTheme.colors.cyanAccent,
                        title = "Target Anggaran Bulanan",
                        subtitle = if (state.preferences.monthlyBudget > 0L) {
                            FormatUtils.formatRupiah(state.preferences.monthlyBudget)
                        } else {
                            "Belum diatur"
                        },
                        onClick = { showBudgetDialog = true }
                    )
                    HorizontalDivider(modifier = Modifier.padding(start = 66.dp), thickness = 0.6.dp, color = DoItTheme.colors.subtleDivider)
                    SettingsNavigationRow(
                        icon = Icons.Rounded.VisibilityOff,
                        iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                        title = "Sembunyikan Saldo",
                        subtitle = "Privasi angka di Beranda & Laporan",
                        trailing = {
                            Switch(
                                checked = state.preferences.hideBalances,
                                onCheckedChange = { onToggleHideBalances() }
                            )
                        },
                        onClick = onToggleHideBalances
                    )
                }
            }
        }

        // Master Data: Categories & Family Members & CSV Export
        item {
            CupertinoCard {
                Column {
                    SettingsNavigationRow(
                        icon = Icons.Rounded.Category,
                        iconTint = DoItTheme.colors.expense,
                        title = "Kategori Pemasukan & Pengeluaran",
                        subtitle = "${state.categories.size} kategori aktif",
                        onClick = { showCategoriesSheet = true },
                        modifier = Modifier.testTag("settings_categories_row")
                    )
                    HorizontalDivider(modifier = Modifier.padding(start = 66.dp), thickness = 0.6.dp, color = DoItTheme.colors.subtleDivider)
                    SettingsNavigationRow(
                        icon = Icons.Rounded.Group,
                        iconTint = DoItTheme.colors.cyanAccent,
                        title = "Anggota Keluarga",
                        subtitle = state.members.joinToString(", ") { it.name }.ifBlank { "Belum ada anggota" },
                        onClick = { showMembersSheet = true },
                        modifier = Modifier.testTag("settings_members_row")
                    )
                    HorizontalDivider(modifier = Modifier.padding(start = 66.dp), thickness = 0.6.dp, color = DoItTheme.colors.subtleDivider)
                    SettingsNavigationRow(
                        icon = Icons.Rounded.Download,
                        iconTint = DoItTheme.colors.income,
                        title = "Ekspor Data ke CSV",
                        subtitle = "Bagikan ${state.allTransactions.size} transaksi ke Excel/Sheets",
                        onClick = {
                            val csv = onBuildCsv()
                            val sendIntent = Intent().apply {
                                action = Intent.ACTION_SEND
                                putExtra(Intent.EXTRA_TEXT, csv)
                                type = "text/plain"
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Ekspor CSV Do-IT abie"))
                        }
                    )
                }
            }
        }
    }

    if (showSheetsSheet) {
        SheetsIntegrationSheet(
            preferences = state.preferences,
            syncStatus = state.syncStatus,
            onDismiss = {
                showSheetsSheet = false
                onClearOpenSheetsFlag()
            },
            onSaveConfig = onSaveSheetsConfig,
            onTestConnection = onTestConnection,
            onPushAll = onPushAll,
            onPullAll = onPullAll,
            onCopyToast = onCopyToast
        )
    }

    if (showCategoriesSheet) {
        CategoryManagerSheet(
            categories = state.categories,
            onDismiss = { showCategoriesSheet = false },
            onSaveCategory = onSaveCategory,
            onDeleteCategory = onDeleteCategory
        )
    }

    if (showMembersSheet) {
        MemberManagerSheet(
            members = state.members,
            onDismiss = { showMembersSheet = false },
            onSaveMember = onSaveMember,
            onDeleteMember = onDeleteMember
        )
    }

    if (showFamilyDialog) {
        var nameInput by remember { mutableStateOf(state.preferences.familyName) }
        AlertDialog(
            onDismissRequest = { showFamilyDialog = false },
            title = { Text("Ubah Nama Keluarga") },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Nama Keluarga") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
            },
            confirmButton = {
                Button(onClick = {
                    onSetFamilyName(nameInput)
                    showFamilyDialog = false
                }) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showFamilyDialog = false }) { Text("Batal") }
            }
        )
    }

    if (showBudgetDialog) {
        var budgetInput by remember {
            mutableStateOf(state.preferences.monthlyBudget.takeIf { it > 0L }?.toString() ?: "")
        }
        AlertDialog(
            onDismissRequest = { showBudgetDialog = false },
            title = { Text("Anggaran Bulanan") },
            text = {
                OutlinedTextField(
                    value = budgetInput,
                    onValueChange = { budgetInput = it.filter { c -> c.isDigit() } },
                    label = { Text("Batas Pengeluaran (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
            },
            confirmButton = {
                Button(onClick = {
                    onSetMonthlyBudget(budgetInput.toLongOrNull() ?: 0L)
                    showBudgetDialog = false
                }) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showBudgetDialog = false }) { Text("Batal") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CategoryManagerSheet(
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onSaveCategory: (CategoryEntity) -> Unit,
    onDeleteCategory: (CategoryEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var activeType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var name by remember { mutableStateOf("") }
    var colorKey by remember { mutableStateOf("AMBER") }
    var iconKey by remember { mutableStateOf("TAG") }
    var editingId by remember { mutableStateOf<String?>(null) }

    val filtered = categories.filter { TransactionType.fromRaw(it.type) == activeType }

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Kelola Kategori", style = MaterialTheme.typography.headlineMedium)

            CupertinoSegmentedControl(
                options = listOf("Pengeluaran", "Pemasukan"),
                selectedIndex = if (activeType == TransactionType.EXPENSE) 0 else 1,
                onSelected = {
                    activeType = if (it == 0) TransactionType.EXPENSE else TransactionType.INCOME
                    editingId = null
                    name = ""
                }
            )

            // Add/Edit form
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(if (editingId == null) "Nama Kategori Baru" else "Ubah Nama Kategori") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        VisualCatalog.colorOptions.take(8).forEach { (k, c) ->
                            Surface(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .clickable { colorKey = k },
                                color = c,
                                border = if (colorKey == k) BorderStroke(2.5.dp, MaterialTheme.colorScheme.onSurface) else null,
                                shape = CircleShape
                            ) {}
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        VisualCatalog.iconOptions.take(10).forEach { (k, ic) ->
                            val selected = iconKey == k
                            val activeColor = VisualCatalog.colorFor(colorKey)
                            Surface(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { iconKey = k },
                                color = if (selected) activeColor.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(ic, contentDescription = k, tint = if (selected) activeColor else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    Button(
                        onClick = {
                            val clean = name.trim()
                            if (clean.isNotEmpty()) {
                                onSaveCategory(
                                    CategoryEntity(
                                        id = editingId ?: UUID.randomUUID().toString(),
                                        name = clean,
                                        type = activeType.name,
                                        iconKey = iconKey,
                                        colorKey = colorKey
                                    )
                                )
                                name = ""
                                editingId = null
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (editingId == null) "Tambah Kategori" else "Simpan Perubahan")
                    }
                }
            }

            filtered.forEach { cat ->
                val c = VisualCatalog.colorFor(cat.colorKey)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(c.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(VisualCatalog.iconFor(cat.iconKey), contentDescription = cat.name, tint = c, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = cat.name,
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = {
                        editingId = cat.id
                        name = cat.name
                        colorKey = cat.colorKey
                        iconKey = cat.iconKey
                    }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Ubah", modifier = Modifier.size(18.dp))
                    }
                    if (filtered.size > 1) {
                        IconButton(onClick = { onDeleteCategory(cat) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus", tint = DoItTheme.colors.expense, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MemberManagerSheet(
    members: List<FamilyMemberEntity>,
    onDismiss: () -> Unit,
    onSaveMember: (FamilyMemberEntity) -> Unit,
    onDeleteMember: (FamilyMemberEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("") }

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Anggota Keluarga", style = MaterialTheme.typography.headlineMedium)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama") },
                    placeholder = { Text("Mis. Kakak") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = role,
                    onValueChange = { role = it },
                    label = { Text("Peran") },
                    placeholder = { Text("Anak") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
            }
            Button(
                onClick = {
                    val clean = name.trim()
                    if (clean.isNotEmpty()) {
                        onSaveMember(
                            FamilyMemberEntity(
                                id = UUID.randomUUID().toString(),
                                name = clean,
                                role = role.trim().ifBlank { "Keluarga" }
                            )
                        )
                        name = ""
                        role = ""
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Tambah Anggota")
            }

            members.forEach { m ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(DoItTheme.colors.amberAccent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = m.name.take(1).uppercase(),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = DoItTheme.colors.amberAccent
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(m.name, style = MaterialTheme.typography.titleSmall)
                        Text(m.role, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (members.size > 1) {
                        IconButton(onClick = { onDeleteMember(m) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus", tint = DoItTheme.colors.expense, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}
