package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.FormatUtils
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.ui.FinanceUiState
import com.example.ui.TransactionFilterState
import com.example.ui.components.CupertinoCard
import com.example.ui.components.CupertinoSegmentedControl
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.TransactionRowItem
import com.example.ui.theme.DoItTheme
import com.example.ui.theme.PlusJakartaSansFontFamily

@Composable
fun TransactionsScreen(
    state: FinanceUiState,
    onUpdateFilter: ((TransactionFilterState) -> TransactionFilterState) -> Unit,
    onAddTransaction: () -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit
) {
    val filter = state.txFilter
    val catMap = state.categories.associateBy { it.id }
    val filtered = state.filteredTransactions
    val grouped = filtered.groupBy { it.dateIso }.toSortedMap(compareByDescending { it })
    val totalIncome = filtered.filter { TransactionType.fromRaw(it.type) == TransactionType.INCOME }.sumOf { it.amount }
    val totalExpense = filtered.filter { TransactionType.fromRaw(it.type) == TransactionType.EXPENSE }.sumOf { it.amount }
    val hasActiveFilter = filter.pocketId != null || filter.memberName != null || filter.categoryId != null || filter.selectedMonth != null || filter.typeFilter != null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 12.dp, top = 14.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Transaksi",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            IconButton(
                onClick = onAddTransaction,
                modifier = Modifier.testTag("tx_screen_add_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Tambah transaksi",
                    tint = DoItTheme.colors.amberAccent,
                    modifier = Modifier.size(26.dp)
                )
            }
        }

        // Search Bar
        OutlinedTextField(
            value = filter.searchQuery,
            onValueChange = { q -> onUpdateFilter { it.copy(searchQuery = q) } },
            placeholder = { Text("Cari kategori, catatan, anggota…") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (filter.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onUpdateFilter { it.copy(searchQuery = "") } }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Hapus pencarian")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = DoItTheme.colors.amberAccent,
                unfocusedBorderColor = DoItTheme.colors.cardBorder
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .testTag("tx_search_input")
        )

        Spacer(Modifier.height(10.dp))

        // Segmented type filter
        CupertinoSegmentedControl(
            options = listOf("Semua", "Pemasukan", "Pengeluaran"),
            selectedIndex = when (filter.typeFilter) {
                null -> 0
                TransactionType.INCOME -> 1
                TransactionType.EXPENSE -> 2
            },
            onSelected = { idx ->
                onUpdateFilter {
                    it.copy(
                        typeFilter = when (idx) {
                            1 -> TransactionType.INCOME
                            2 -> TransactionType.EXPENSE
                            else -> null
                        }
                    )
                }
            },
            modifier = Modifier.padding(horizontal = 20.dp),
            testTagPrefix = "tx_filter_type"
        )

        // Filter Chips row (Kantong & Anggota & Reset)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (hasActiveFilter) {
                item {
                    FilterChip(
                        selected = false,
                        onClick = { onUpdateFilter { TransactionFilterState(searchQuery = it.searchQuery) } },
                        label = { Text("Reset") },
                        leadingIcon = { Icon(Icons.Rounded.Clear, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }
            }
            items(state.pockets, key = { "p_${it.id}" }) { p ->
                val selected = filter.pocketId == p.id
                FilterChip(
                    selected = selected,
                    onClick = { onUpdateFilter { it.copy(pocketId = if (selected) null else p.id) } },
                    label = { Text(p.name) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = DoItTheme.colors.amberAccent.copy(alpha = 0.2f),
                        selectedLabelColor = MaterialTheme.colorScheme.onSurface
                    )
                )
            }
            items(state.members, key = { "m_${it.id}" }) { m ->
                val selected = filter.memberName.equals(m.name, ignoreCase = true)
                FilterChip(
                    selected = selected,
                    onClick = { onUpdateFilter { it.copy(memberName = if (selected) null else m.name) } },
                    label = { Text(m.name) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = DoItTheme.colors.cyanAccent.copy(alpha = 0.2f),
                        selectedLabelColor = MaterialTheme.colorScheme.onSurface
                    )
                )
            }
        }

        // Totals strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MiniTotalPill(
                label = "Masuk",
                value = FormatUtils.formatRupiah(totalIncome, hide = state.preferences.hideBalances),
                color = DoItTheme.colors.income,
                modifier = Modifier.weight(1f)
            )
            MiniTotalPill(
                label = "Keluar",
                value = FormatUtils.formatRupiah(totalExpense, hide = state.preferences.hideBalances),
                color = DoItTheme.colors.expense,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(6.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (grouped.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.ReceiptLong,
                        title = "Tidak ada transaksi ditemukan",
                        subtitle = if (hasActiveFilter || filter.searchQuery.isNotBlank()) {
                            "Coba ubah kata kunci pencarian atau reset filter di atas."
                        } else {
                            "Catatan pemasukan dan pengeluaran harian keluarga akan tampil rapi di sini."
                        },
                        actionLabel = "Catat Transaksi",
                        onActionClick = onAddTransaction
                    )
                }
            } else {
                grouped.forEach { (dateIso, dayItems) ->
                    item(key = "group_$dateIso") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = FormatUtils.dateDisplayLabel(dateIso),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                val dayNet = dayItems.sumOf {
                                    if (TransactionType.fromRaw(it.type) == TransactionType.INCOME) it.amount else -it.amount
                                }
                                Text(
                                    text = FormatUtils.formatRupiah(dayNet, hide = state.preferences.hideBalances, showSign = true),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = PlusJakartaSansFontFamily,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = if (dayNet >= 0) DoItTheme.colors.income else DoItTheme.colors.expense
                                )
                            }
                            CupertinoCard {
                                Column {
                                    dayItems.forEachIndexed { idx, tx ->
                                        val cat = catMap[tx.categoryId]
                                        TransactionRowItem(
                                            tx = tx,
                                            categoryIconKey = cat?.iconKey ?: "TAG",
                                            categoryColorKey = cat?.colorKey ?: if (TransactionType.fromRaw(tx.type) == TransactionType.INCOME) "EMERALD" else "CORAL",
                                            hideBalances = state.preferences.hideBalances,
                                            onClick = { onEditTransaction(tx) }
                                        )
                                        if (idx < dayItems.lastIndex) {
                                            HorizontalDivider(
                                                modifier = Modifier.padding(start = 70.dp, end = 16.dp),
                                                thickness = 0.6.dp,
                                                color = DoItTheme.colors.subtleDivider
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniTotalPill(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = color.copy(alpha = 0.11f),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = color
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = color,
                maxLines = 1
            )
        }
    }
}
