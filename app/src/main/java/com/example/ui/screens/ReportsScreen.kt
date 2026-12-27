package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FormatUtils
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.ui.FinanceUiState
import com.example.ui.ReportFilterState
import com.example.ui.components.CupertinoCard
import com.example.ui.components.CupertinoSegmentedControl
import com.example.ui.components.DailySpendingAreaChart
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InteractiveDonutChart
import com.example.ui.components.SixMonthCashFlowChart
import com.example.ui.components.TransactionRowItem
import com.example.ui.theme.DoItTheme
import com.example.ui.theme.JagoNavy
import com.example.ui.theme.PlusJakartaSansFontFamily
import kotlin.math.abs

@Composable
fun ReportsScreen(
    state: FinanceUiState,
    onUpdateFilter: ((ReportFilterState) -> ReportFilterState) -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onShareText: () -> String,
    onPushReportToSheets: () -> Unit,
    onAddTransaction: () -> Unit
) {
    val context = LocalContext.current
    val filter = state.reportFilter
    val summary = state.reportSummary
    val hide = state.preferences.hideBalances
    val catMap = state.categories.associateBy { it.id }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header with Share & Sheets Report Push
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Laporan Bulanan",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Rekap otomatis & filter visual grafik",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    if (state.preferences.appsScriptUrl.isNotBlank()) {
                        IconButton(
                            onClick = onPushReportToSheets,
                            modifier = Modifier.testTag("report_sync_sheets_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudUpload,
                                contentDescription = "Kirim laporan ke Sheets",
                                tint = DoItTheme.colors.income
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            val sendIntent = Intent().apply {
                                action = Intent.ACTION_SEND
                                putExtra(Intent.EXTRA_TEXT, onShareText())
                                type = "text/plain"
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Bagikan Laporan Bulanan"))
                        },
                        modifier = Modifier.testTag("report_share_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Bagikan laporan",
                            tint = DoItTheme.colors.amberAccent
                        )
                    }
                }
            }
        }

        // Month Picker Pill
        item {
            CupertinoCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = {
                            onUpdateFilter {
                                it.copy(
                                    selectedMonth = FormatUtils.shiftMonth(it.selectedMonth, -1),
                                    selectedCategoryId = null
                                )
                            }
                        },
                        modifier = Modifier.testTag("report_prev_month")
                    ) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "Bulan sebelumnya")
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = summary.monthLabel,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${summary.transactionCount} transaksi tercatat",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = {
                            onUpdateFilter {
                                it.copy(
                                    selectedMonth = FormatUtils.shiftMonth(it.selectedMonth, 1),
                                    selectedCategoryId = null
                                )
                            }
                        },
                        modifier = Modifier.testTag("report_next_month")
                    ) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "Bulan berikutnya")
                    }
                }
            }
        }

        // Auto Monthly Summary Hero Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = Color.Transparent
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                if (DoItTheme.colors.isDark) {
                                    listOf(Color(0xFF13263B), Color(0xFF1F2B40))
                                } else {
                                    listOf(JagoNavy, Color(0xFF1B456B))
                                }
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column {
                                Text(
                                    text = "Arus Kas Bersih",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.78f)
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = FormatUtils.formatRupiah(summary.netCashFlow, hide = hide, showSign = true),
                                    style = MaterialTheme.typography.displayMedium.copy(
                                        fontFamily = PlusJakartaSansFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 26.sp
                                    ),
                                    color = Color.White
                                )
                            }
                            Surface(
                                color = if (summary.savingRate >= 0f) Color(0xFF34D399).copy(alpha = 0.22f)
                                else Color(0xFFFF6B70).copy(alpha = 0.25f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "Tabung ${String.format(java.util.Locale.US, "%.0f", summary.savingRate)}%",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (summary.savingRate >= 0f) Color(0xFF6EE7B7) else Color(0xFFFFB4B8),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SummaryStatTile(
                                title = "Pemasukan",
                                value = FormatUtils.formatRupiah(summary.totalIncome, hide = hide),
                                icon = Icons.Rounded.TrendingUp,
                                tint = Color(0xFF34D399),
                                modifier = Modifier.weight(1f)
                            )
                            SummaryStatTile(
                                title = "Pengeluaran",
                                value = FormatUtils.formatRupiah(summary.totalExpense, hide = hide),
                                icon = Icons.Rounded.TrendingDown,
                                tint = Color(0xFFFF8A8E),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        summary.expenseDeltaPercent?.let { delta ->
                            val isHigher = delta > 0f
                            Text(
                                text = "Pengeluaran ${if (isHigher) "naik" else "turun"} ${String.format(java.util.Locale.US, "%.1f", abs(delta))}% dibanding bulan lalu.",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }
        }

        // Visual Filters (Type Segmented + Member / Pocket chips)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CupertinoSegmentedControl(
                    options = listOf("Pengeluaran", "Pemasukan"),
                    selectedIndex = if (filter.typeFilter == TransactionType.INCOME) 1 else 0,
                    onSelected = { idx ->
                        onUpdateFilter {
                            it.copy(
                                typeFilter = if (idx == 1) TransactionType.INCOME else TransactionType.EXPENSE,
                                selectedCategoryId = null
                            )
                        }
                    },
                    testTagPrefix = "report_type_segment"
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        FilterChip(
                            selected = filter.selectedMemberName == null && filter.selectedPocketId == null,
                            onClick = {
                                onUpdateFilter { it.copy(selectedMemberName = null, selectedPocketId = null, selectedCategoryId = null) }
                            },
                            label = { Text("Semua") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DoItTheme.colors.amberAccent.copy(alpha = 0.22f)
                            )
                        )
                    }
                    items(state.members, key = { "rm_${it.id}" }) { m ->
                        val active = filter.selectedMemberName == m.name
                        FilterChip(
                            selected = active,
                            onClick = {
                                onUpdateFilter {
                                    it.copy(
                                        selectedMemberName = if (active) null else m.name,
                                        selectedCategoryId = null
                                    )
                                }
                            },
                            label = { Text(m.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DoItTheme.colors.cyanAccent.copy(alpha = 0.22f)
                            )
                        )
                    }
                    items(state.pockets, key = { "rp_${it.id}" }) { p ->
                        val active = filter.selectedPocketId == p.id
                        FilterChip(
                            selected = active,
                            onClick = {
                                onUpdateFilter {
                                    it.copy(
                                        selectedPocketId = if (active) null else p.id,
                                        selectedCategoryId = null
                                    )
                                }
                            },
                            label = { Text(p.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DoItTheme.colors.income.copy(alpha = 0.2f)
                            )
                        )
                    }
                }
            }
        }

        // Interactive Donut Chart Card
        item {
            val activeType = filter.typeFilter ?: TransactionType.EXPENSE
            val totalForChart = if (activeType == TransactionType.INCOME) summary.totalIncome else summary.totalExpense

            if (state.reportBreakdowns.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Rounded.BarChart,
                    title = "Belum ada ${activeType.labelId.lowercase()} di ${summary.monthLabel}",
                    subtitle = "Catat transaksi untuk melihat proporsi kategori interaktif dan grafik tren.",
                    actionLabel = "Catat Transaksi",
                    onActionClick = onAddTransaction
                )
            } else {
                CupertinoCard {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Distribusi ${activeType.labelId}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Ketuk kategori untuk filter",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        InteractiveDonutChart(
                            breakdowns = state.reportBreakdowns,
                            selectedCategoryId = filter.selectedCategoryId,
                            totalAmount = totalForChart,
                            centerLabel = "Total ${activeType.labelId}",
                            hideBalances = hide,
                            onSelectCategory = { catId ->
                                onUpdateFilter { it.copy(selectedCategoryId = catId) }
                            }
                        )
                    }
                }
            }
        }

        // 6-Month Cash Flow Comparison Chart
        item {
            CupertinoCard {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Arus Kas 6 Bulan Terakhir",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Ketuk batang bulan untuk berpindah periode",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    SixMonthCashFlowChart(
                        points = state.sixMonthBars,
                        selectedMonthKey = filter.selectedMonth,
                        hideBalances = hide,
                        onSelectMonth = { mKey ->
                            onUpdateFilter { it.copy(selectedMonth = mKey, selectedCategoryId = null) }
                        }
                    )
                }
            }
        }

        // Daily Cumulative Spending Trend Curve
        item {
            CupertinoCard {
                Column(modifier = Modifier.padding(18.dp)) {
                    DailySpendingAreaChart(
                        points = state.reportDailyTrend,
                        hideBalances = hide
                    )
                }
            }
        }

        // Filtered Transactions matching chart selection
        if (state.reportFilteredTransactions.isNotEmpty()) {
            item {
                val activeCatName = filter.selectedCategoryId?.let { id ->
                    state.categories.firstOrNull { it.id == id }?.name
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (activeCatName != null) {
                            "Transaksi: $activeCatName (${state.reportFilteredTransactions.size})"
                        } else {
                            "Rincian Transaksi (${state.reportFilteredTransactions.size})"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    CupertinoCard {
                        Column {
                            state.reportFilteredTransactions.forEachIndexed { idx, tx ->
                                val cat = catMap[tx.categoryId]
                                TransactionRowItem(
                                    tx = tx,
                                    categoryIconKey = cat?.iconKey ?: "TAG",
                                    categoryColorKey = cat?.colorKey ?: "AMBER",
                                    hideBalances = hide,
                                    onClick = { onEditTransaction(tx) }
                                )
                                if (idx < state.reportFilteredTransactions.lastIndex) {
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

@Composable
private fun SummaryStatTile(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = Color.White.copy(alpha = 0.10f),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(16.dp))
            }
            Column {
                Text(title, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f))
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color.White,
                    maxLines = 1
                )
            }
        }
    }
}
