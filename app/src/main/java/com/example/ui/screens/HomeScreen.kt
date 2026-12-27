package com.example.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FormatUtils
import com.example.data.PocketBalance
import com.example.data.SyncState
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.ui.FinanceUiState
import com.example.ui.components.CupertinoCard
import com.example.ui.components.DoItAbieWordmark
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SyncStatusPill
import com.example.ui.components.TransactionRowItem
import com.example.ui.components.VisualCatalog
import com.example.ui.theme.DoItTheme
import com.example.ui.theme.JagoAmber
import com.example.ui.theme.JagoAmberDeep
import com.example.ui.theme.JagoNavy
import com.example.ui.theme.PlusJakartaSansFontFamily

@Composable
fun HomeScreen(
    state: FinanceUiState,
    isDark: Boolean,
    onToggleDarkMode: () -> Unit,
    onToggleHideBalances: () -> Unit,
    onQuickAdd: (TransactionType) -> Unit,
    onOpenChat: (String) -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onOpenReports: () -> Unit,
    onOpenTransactions: () -> Unit,
    onOpenPocketActivity: (String) -> Unit,
    onOpenSheetsSettings: () -> Unit,
    onCopyToast: (String) -> Unit,
    bottomBarPadding: androidx.compose.ui.unit.Dp = 0.dp
) {
    val clipboard = LocalClipboardManager.current
    val catMap = state.categories.associateBy { it.id }

    Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = bottomBarPadding + 92.dp)
    ) {
        // 1. Warm Jago-inspired Header + Pocket Card Carousel
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                DoItTheme.colors.headerGlowTop,
                                DoItTheme.colors.headerGlowMid,
                                MaterialTheme.colorScheme.background
                            )
                        )
                    )
                    .windowInsetsPadding(WindowInsets.statusBars)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Greeting + Brand Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${FormatUtils.greetingForCurrentHour()}, ${state.preferences.familyName.uppercase()}!",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.2.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            DoItAbieWordmark()
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SyncStatusPill(
                                status = state.syncStatus,
                                onClick = onOpenSheetsSettings
                            )
                            IconButton(
                                onClick = onToggleDarkMode,
                                modifier = Modifier.testTag("home_theme_toggle")
                            ) {
                                Icon(
                                    imageVector = if (isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                    contentDescription = if (isDark) "Mode Terang" else "Mode Gelap",
                                    tint = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    // Swipeable Hero Pocket Cards (Jago style!)
                    val pagerList = state.pocketBalances
                    if (pagerList.isNotEmpty()) {
                        val pagerState = rememberPagerState(pageCount = { pagerList.size })
                        HorizontalPager(
                            state = pagerState,
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            pageSpacing = 12.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) { page ->
                            val item = pagerList[page]
                            HeroPocketCard(
                                balance = item,
                                hideBalances = state.preferences.hideBalances,
                                onToggleHide = onToggleHideBalances,
                                onCopyLabel = {
                                    clipboard.setText(AnnotatedString("${item.pocket.name}: ${FormatUtils.formatRupiah(item.currentBalance)}"))
                                    onCopyToast("Saldo ${item.pocket.name} disalin")
                                },
                                onOpenActivity = { onOpenPocketActivity(item.pocket.id) }
                            )
                        }

                        Spacer(Modifier.height(12.dp))
                        // Carousel Dots Indicator
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(pagerList.size) { index ->
                                val active = pagerState.currentPage == index
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 3.dp)
                                        .height(7.dp)
                                        .width(if (active) 20.dp else 7.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (active) DoItTheme.colors.amberAccent
                                            else MaterialTheme.colorScheme.outline
                                        )
                                        .animateContentSize()
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                }
            }
        }

        // 2. Dual Pill Quick Action Buttons (just like Transfer & Bayar / Scan QRIS)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QuickActionPill(
                    label = "Catat Masuk",
                    icon = Icons.Rounded.ArrowDownward,
                    accent = DoItTheme.colors.income,
                    onClick = { onQuickAdd(TransactionType.INCOME) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_add_income")
                )
                QuickActionPill(
                    label = "Catat Keluar",
                    icon = Icons.Rounded.ArrowUpward,
                    accent = DoItTheme.colors.expense,
                    onClick = { onQuickAdd(TransactionType.EXPENSE) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_add_expense")
                )
            }
            Spacer(Modifier.height(18.dp))
        }

        // 3. Glowing Gold Recap Banner (inspired by "Yuk, cek Jago Recap 2026 di sini!")
        item {
            RecapBanner(
                monthLabel = state.currentMonthSummary.monthLabel,
                onClick = onOpenReports,
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .testTag("home_recap_banner")
            )
            Spacer(Modifier.height(24.dp))
        }

        // 4. Sorotan Keluarga (Horizontal Spotlight Carousel)
        item {
            SectionHeader(
                title = "Sorotan",
                actionLabel = "Lihat Semua",
                onActionClick = onOpenReports
            )
            Spacer(Modifier.height(12.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    SpotlightCashFlowCard(
                        monthLabel = state.currentMonthSummary.monthLabel,
                        totalBalance = state.totalBalance,
                        income = state.currentMonthSummary.totalIncome,
                        expense = state.currentMonthSummary.totalExpense,
                        hideBalances = state.preferences.hideBalances,
                        onClick = onOpenReports
                    )
                }
                item {
                    SpotlightBudgetCard(
                        budget = state.preferences.monthlyBudget,
                        spent = state.currentMonthSummary.totalExpense,
                        hideBalances = state.preferences.hideBalances,
                        onClick = onOpenReports
                    )
                }
                item {
                    SpotlightSheetsCard(
                        status = state.syncStatus,
                        spreadsheetName = state.preferences.spreadsheetName,
                        onClick = onOpenSheetsSettings
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }

        // 5. Transaksi Terbaru (Cupertino Grouped List)
        item {
            SectionHeader(
                title = "Transaksi Terbaru",
                actionLabel = "Lihat Semua",
                onActionClick = onOpenTransactions
            )
            Spacer(Modifier.height(12.dp))

            val recent = state.allTransactions.take(6)
            if (recent.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Rounded.ReceiptLong,
                    title = "Belum ada transaksi",
                    subtitle = "Catat lewat tombol di atas atau chat di bawah.",
                    actionLabel = "Catat",
                    onActionClick = { onQuickAdd(TransactionType.EXPENSE) },
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            } else {
                CupertinoCard(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Column {
                        recent.forEachIndexed { idx, tx ->
                            val cat = catMap[tx.categoryId]
                            TransactionRowItem(
                                tx = tx,
                                categoryIconKey = cat?.iconKey ?: "TAG",
                                categoryColorKey = cat?.colorKey ?: if (TransactionType.fromRaw(tx.type) == TransactionType.INCOME) "EMERALD" else "CORAL",
                                hideBalances = state.preferences.hideBalances,
                                onClick = { onEditTransaction(tx) }
                            )
                            if (idx < recent.lastIndex) {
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

    FloatingChatBar(
        onClick = { onOpenChat("") },
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(
                start = 20.dp,
                end = 20.dp,
                bottom = bottomBarPadding + 12.dp
            )
            .testTag("home_chat_entry_bar")
    )
    }
}

@Composable
private fun HeroPocketCard(
    balance: PocketBalance,
    hideBalances: Boolean,
    onToggleHide: () -> Unit,
    onCopyLabel: () -> Unit,
    onOpenActivity: () -> Unit
) {
    val baseColor = VisualCatalog.colorFor(balance.pocket.colorKey)
    val darkStrip = VisualCatalog.darkStripFor(balance.pocket.colorKey)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(166.dp),
        shape = RoundedCornerShape(22.dp),
        shadowElevation = if (DoItTheme.colors.isDark) 0.dp else 4.dp,
        color = baseColor
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        listOf(
                            baseColor,
                            baseColor.copy(alpha = 0.88f),
                            darkStrip.copy(alpha = 0.65f)
                        )
                    )
                )
        ) {
            // Subtle decorative arc
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.10f),
                    radius = size.height * 0.72f,
                    center = Offset(size.width * 0.92f, size.height * 0.1f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.06f),
                    radius = size.height * 0.45f,
                    center = Offset(size.width * 0.15f, size.height * 0.95f)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = VisualCatalog.iconFor(balance.pocket.iconKey),
                            contentDescription = balance.pocket.name,
                            tint = baseColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = balance.pocket.name,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = balance.pocket.accountLabel.ifBlank { "${balance.transactionCount} transaksi" },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.88f),
                                maxLines = 1
                            )
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Salin saldo",
                                tint = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier
                                    .size(14.dp)
                                    .clickable(onClick = onCopyLabel)
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = FormatUtils.formatRupiah(balance.currentBalance, hide = hideBalances),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.sp
                            ),
                            color = Color.White,
                            maxLines = 1
                        )
                        IconButton(
                            onClick = onToggleHide,
                            modifier = Modifier.testTag("toggle_hide_balance")
                        ) {
                            Icon(
                                imageVector = if (hideBalances) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                contentDescription = if (hideBalances) "Tampilkan saldo" else "Sembunyikan saldo",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Bottom dark translucent strip ("Aktivitas Terakhir v")
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenActivity),
                    color = darkStrip,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Aktivitas Terakhir",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(62.dp)
            .clip(RoundedCornerShape(32.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(32.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(0.75.dp, DoItTheme.colors.cardBorder),
        shadowElevation = if (DoItTheme.colors.isDark) 0.dp else 3.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun RecapBanner(
    monthLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(68.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        shadowElevation = if (DoItTheme.colors.isDark) 0.dp else 3.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xFF916714),
                            Color(0xFFC99221),
                            Color(0xFF9B721B)
                        )
                    )
                )
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Sparkle star accents on right side like Jago Recap
                val stars = listOf(
                    Triple(size.width * 0.82f, size.height * 0.30f, 9.dp.toPx()),
                    Triple(size.width * 0.90f, size.height * 0.65f, 12.dp.toPx()),
                    Triple(size.width * 0.75f, size.height * 0.74f, 6.dp.toPx())
                )
                stars.forEach { (cx, cy, r) ->
                    val path = Path().apply {
                        moveTo(cx, cy - r)
                        quadraticTo(cx, cy, cx + r, cy)
                        quadraticTo(cx, cy, cx, cy + r)
                        quadraticTo(cx, cy, cx - r, cy)
                        quadraticTo(cx, cy, cx, cy - r)
                        close()
                    }
                    drawPath(path, color = Color.White.copy(alpha = 0.22f))
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(
                            Brush.linearGradient(listOf(JagoAmber, Color(0xFFFFD875)))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BarChart,
                        contentDescription = "Laporan",
                        tint = JagoNavy,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Yuk, cek Laporan $monthLabel!",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Lihat grafik visual & ringkasan otomatis",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.88f),
                        maxLines = 1
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun SpotlightCashFlowCard(
    monthLabel: String,
    totalBalance: Long,
    income: Long,
    expense: Long,
    hideBalances: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(268.dp)
            .height(148.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        if (DoItTheme.colors.isDark) {
                            listOf(Color(0xFF1A2538), Color(0xFF282012))
                        } else {
                            listOf(Color(0xFFFFF4D6), Color(0xFFF3ECFF))
                        }
                    )
                )
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    color = JagoAmberDeep.copy(alpha = if (DoItTheme.colors.isDark) 0.35f else 0.14f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "Ringkasan $monthLabel",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (DoItTheme.colors.isDark) DoItTheme.colors.amberAccent else JagoAmberDeep,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Column {
                    Text(
                        text = "Total Saldo Keluarga",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = FormatUtils.formatRupiah(totalBalance, hide = hideBalances),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Masuk: ${if (hideBalances) "••" else FormatUtils.formatCompactRupiah(income)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = DoItTheme.colors.income
                    )
                    Text(
                        text = "Keluar: ${if (hideBalances) "••" else FormatUtils.formatCompactRupiah(expense)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = DoItTheme.colors.expense
                    )
                }
            }
        }
    }
}

@Composable
private fun SpotlightBudgetCard(
    budget: Long,
    spent: Long,
    hideBalances: Boolean,
    onClick: () -> Unit
) {
    val progress = if (budget > 0L) (spent.toFloat() / budget.toFloat()).coerceIn(0f, 1f) else 0f
    val overBudget = budget > 0L && spent > budget

    CupertinoCard(
        modifier = Modifier
            .width(232.dp)
            .height(148.dp),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(DoItTheme.colors.cyanAccent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Savings,
                        contentDescription = null,
                        tint = DoItTheme.colors.cyanAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = "Anggaran Bulan Ini",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (budget <= 0L) {
                Text(
                    text = "Belum ada target anggaran bulanan. Atur di menu Lainnya untuk pantau batas pengeluaran.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "${FormatUtils.formatRupiah(spent, hide = hideBalances)} / ${FormatUtils.formatCompactRupiah(budget)}",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (overBudget) DoItTheme.colors.expense else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                        color = if (overBudget) DoItTheme.colors.expense else DoItTheme.colors.cyanAccent,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    Text(
                        text = if (overBudget) "Melewati batas anggaran" else "${(progress * 100).toInt()}% terpakai",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (overBudget) DoItTheme.colors.expense else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SpotlightSheetsCard(
    status: com.example.data.SyncStatus,
    spreadsheetName: String,
    onClick: () -> Unit
) {
    val isConnected = status.state != SyncState.LOCAL_ONLY
    val tint = if (isConnected) DoItTheme.colors.income else DoItTheme.colors.amberAccent

    CupertinoCard(
        modifier = Modifier
            .width(232.dp)
            .height(148.dp),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(tint.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudSync,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = "Google Sheets",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = if (isConnected) {
                    spreadsheetName.ifBlank { "Terhubung via Apps Script" }
                } else {
                    "Hubungkan dengan Apps Script untuk backup otomatis ke Spreadsheet."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = if (isConnected) "Kelola Sinkronisasi" else "Atur Apps Script",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                    color = tint
                )
            }
        }
    }
}

@Composable
private fun FloatingChatBar(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(28.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            brush = Brush.horizontalGradient(
                listOf(
                    DoItTheme.colors.amberAccent.copy(alpha = 0.55f),
                    DoItTheme.colors.cyanAccent.copy(alpha = 0.45f)
                )
            )
        ),
        shadowElevation = if (DoItTheme.colors.isDark) 4.dp else 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 10.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(DoItTheme.colors.amberAccent, DoItTheme.colors.cyanAccent)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = "Catat via chat…",
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.Medium
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(DoItTheme.colors.amberAccent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = "Buka Chat",
                    tint = JagoNavy,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}


