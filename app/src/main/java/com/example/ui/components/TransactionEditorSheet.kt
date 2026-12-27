package com.example.ui.components

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CategoryEntity
import com.example.data.FamilyMemberEntity
import com.example.data.FormatUtils
import com.example.data.PocketEntity
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.ui.theme.DoItTheme
import com.example.ui.theme.PlusJakartaSansFontFamily
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionEditorSheet(
    initialType: TransactionType,
    existingTransaction: TransactionEntity? = null,
    categories: List<CategoryEntity>,
    pockets: List<PocketEntity>,
    members: List<FamilyMemberEntity>,
    onDismiss: () -> Unit,
    onSave: (
        existingId: String?,
        dateIso: String,
        type: TransactionType,
        amount: Long,
        category: CategoryEntity,
        pocket: PocketEntity,
        memberName: String,
        note: String
    ) -> Unit,
    onDelete: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedType by remember {
        mutableStateOf(
            existingTransaction?.let { TransactionType.fromRaw(it.type) } ?: initialType
        )
    }
    var amountDigits by remember {
        mutableStateOf(existingTransaction?.amount?.toString() ?: "")
    }
    var dateIso by remember {
        mutableStateOf(existingTransaction?.dateIso ?: FormatUtils.todayIso())
    }
    val typeCategories = remember(categories, selectedType) {
        categories.filter { TransactionType.fromRaw(it.type) == selectedType }
    }
    var selectedCategoryId by remember(selectedType) {
        val initialId = existingTransaction?.categoryId?.takeIf { id ->
            typeCategories.any { it.id == id }
        } ?: typeCategories.firstOrNull()?.id.orEmpty()
        mutableStateOf(initialId)
    }
    var selectedPocketId by remember {
        mutableStateOf(existingTransaction?.pocketId ?: pockets.firstOrNull()?.id.orEmpty())
    }
    var selectedMemberName by remember {
        mutableStateOf(existingTransaction?.memberName ?: members.firstOrNull()?.name ?: "Ayah")
    }
    var note by remember { mutableStateOf(existingTransaction?.note ?: "") }
    var validationError by remember { mutableStateOf<String?>(null) }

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
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existingTransaction == null) "Catat Transaksi" else "Ubah Transaksi",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (existingTransaction != null && onDelete != null) {
                    IconButton(
                        onClick = {
                            onDelete(existingTransaction.id)
                            onDismiss()
                        },
                        modifier = Modifier.testTag("delete_transaction_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Hapus Transaksi",
                            tint = DoItTheme.colors.expense
                        )
                    }
                }
            }

            // Segmented Income / Expense toggle
            CupertinoSegmentedControl(
                options = listOf("Pengeluaran", "Pemasukan"),
                selectedIndex = if (selectedType == TransactionType.EXPENSE) 0 else 1,
                onSelected = { idx ->
                    selectedType = if (idx == 0) TransactionType.EXPENSE else TransactionType.INCOME
                },
                testTagPrefix = "tx_type_segment"
            )

            // Amount Input
            OutlinedTextField(
                value = amountDigits,
                onValueChange = { input ->
                    amountDigits = input.filter { it.isDigit() }.take(12)
                    validationError = null
                },
                label = { Text("Nominal (Rupiah)") },
                prefix = {
                    Text(
                        "Rp ",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (selectedType == TransactionType.INCOME) DoItTheme.colors.income else DoItTheme.colors.expense
                    )
                },
                supportingText = {
                    val formatted = FormatUtils.formatNumberInput(amountDigits)
                    if (formatted.isNotEmpty()) {
                        Text("Terbaca: Rp$formatted")
                    }
                },
                textStyle = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp
                ),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = if (selectedType == TransactionType.INCOME) DoItTheme.colors.income else DoItTheme.colors.expense,
                    unfocusedBorderColor = DoItTheme.colors.cardBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_amount_input")
            )

            // Date Picker row
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        val parts = dateIso.split("-")
                        val cal = Calendar.getInstance()
                        val y = parts.getOrNull(0)?.toIntOrNull() ?: cal.get(Calendar.YEAR)
                        val m = (parts.getOrNull(1)?.toIntOrNull() ?: (cal.get(Calendar.MONTH) + 1)) - 1
                        val d = parts.getOrNull(2)?.toIntOrNull() ?: cal.get(Calendar.DAY_OF_MONTH)
                        DatePickerDialog(context, { _, year, month, dayOfMonth ->
                            dateIso = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth)
                        }, y, m, d).show()
                    },
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarToday,
                        contentDescription = "Pilih tanggal",
                        tint = DoItTheme.colors.amberAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "${FormatUtils.dateDisplayLabel(dateIso)} ($dateIso)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Category Selection
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Kategori ${selectedType.labelId}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    typeCategories.forEach { cat ->
                        val isSelected = cat.id == selectedCategoryId
                        val catColor = VisualCatalog.colorFor(cat.colorKey)
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { selectedCategoryId = cat.id },
                            color = if (isSelected) catColor.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = if (isSelected) BorderStroke(1.5.dp, catColor) else null,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = VisualCatalog.iconFor(cat.iconKey),
                                    contentDescription = cat.name,
                                    tint = if (isSelected) catColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = cat.name,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Pocket Selection
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Kantong / Sumber Dana",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pockets.forEach { pocket ->
                        val isSelected = pocket.id == selectedPocketId
                        val pColor = VisualCatalog.colorFor(pocket.colorKey)
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { selectedPocketId = pocket.id },
                            color = if (isSelected) pColor else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) Color.White else pColor)
                                )
                                Text(
                                    text = pocket.name,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Family Member Selection
            if (members.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Dicatat oleh",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        members.forEach { member ->
                            val isSelected = member.name.equals(selectedMemberName, ignoreCase = true)
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { selectedMemberName = member.name },
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = member.name,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Note
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Catatan (opsional)") },
                placeholder = { Text("Mis. Belanja sayur di pasar pagi") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_note_input")
            )

            if (validationError != null) {
                Text(
                    text = validationError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = DoItTheme.colors.expense
                )
            }

            // Save button
            Button(
                onClick = {
                    val amount = amountDigits.toLongOrNull() ?: 0L
                    val cat = typeCategories.firstOrNull { it.id == selectedCategoryId } ?: typeCategories.firstOrNull()
                    val pocket = pockets.firstOrNull { it.id == selectedPocketId } ?: pockets.firstOrNull()
                    when {
                        amount <= 0L -> validationError = "Masukkan nominal lebih dari Rp0"
                        cat == null -> validationError = "Tambahkan kategori terlebih dahulu di Lainnya"
                        pocket == null -> validationError = "Tambahkan kantong terlebih dahulu"
                        else -> {
                            onSave(
                                existingTransaction?.id,
                                dateIso,
                                selectedType,
                                amount,
                                cat,
                                pocket,
                                selectedMemberName.ifBlank { "Keluarga" },
                                note
                            )
                            onDismiss()
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (selectedType == TransactionType.INCOME) DoItTheme.colors.income else DoItTheme.colors.expense,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("tx_save_button")
            ) {
                Text(
                    text = if (existingTransaction == null) "Simpan ${selectedType.labelId}" else "Simpan Perubahan",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}
