package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CategoryBreakdown
import com.example.data.DailyTrendPoint
import com.example.data.FormatUtils
import com.example.data.MonthlyBarPoint
import com.example.ui.theme.DoItTheme
import com.example.ui.theme.PlusJakartaSansFontFamily
import kotlin.math.max

/**
 * Interactive Donut Chart with animated sweep and center summary readout.
 */
@Composable
fun InteractiveDonutChart(
    breakdowns: List<CategoryBreakdown>,
    selectedCategoryId: String?,
    totalAmount: Long,
    centerLabel: String,
    hideBalances: Boolean,
    onSelectCategory: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val selected = breakdowns.firstOrNull { it.categoryId == selectedCategoryId }
    val sweepProgress by animateFloatAsState(
        targetValue = if (breakdowns.isNotEmpty()) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessLow),
        label = "donut_sweep"
    )
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(216.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(196.dp)) {
                val strokeWidth = 28.dp.toPx()
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)

                // Track ring
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                )

                var startAngle = -90f
                val gap = if (breakdowns.size > 1) 2.5f else 0f
                breakdowns.forEach { item ->
                    val rawSweep = (item.percentage / 100f) * 360f * sweepProgress
                    val drawSweep = max(0f, rawSweep - gap)
                    val isDimmed = selectedCategoryId != null && item.categoryId != selectedCategoryId
                    val sliceColor = VisualCatalog.colorFor(item.colorKey).copy(
                        alpha = if (isDimmed) 0.25f else 1f
                    )
                    val activeStroke = if (item.categoryId == selectedCategoryId) {
                        strokeWidth + 6.dp.toPx()
                    } else {
                        strokeWidth
                    }
                    if (drawSweep > 0.5f) {
                        drawArc(
                            color = sliceColor,
                            startAngle = startAngle,
                            sweepAngle = drawSweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = activeStroke, cap = StrokeCap.Round)
                        )
                    }
                    startAngle += rawSweep
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .padding(horizontal = 36.dp)
                    .clickable { if (selectedCategoryId != null) onSelectCategory(null) }
            ) {
                Text(
                    text = selected?.categoryName ?: centerLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = FormatUtils.formatRupiah(selected?.amount ?: totalAmount, hide = hideBalances),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (selected != null) {
                    Text(
                        text = "${String.format(java.util.Locale.US, "%.1f", selected.percentage)}% • Ketuk reset",
                        style = MaterialTheme.typography.labelSmall,
                        color = DoItTheme.colors.amberAccent
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Interactive Category Legend Rows
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            breakdowns.forEach { item ->
                val isSelected = item.categoryId == selectedCategoryId
                val color = VisualCatalog.colorFor(item.colorKey)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            onSelectCategory(if (isSelected) null else item.categoryId)
                        },
                    color = if (isSelected) color.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = item.categoryName,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${String.format(java.util.Locale.US, "%.0f", item.percentage)}%",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = color,
                            modifier = Modifier.padding(end = 10.dp)
                        )
                        Text(
                            text = FormatUtils.formatRupiah(item.amount, hide = hideBalances),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

/**
 * 6-Month Cash Flow Grouped Bar Chart (Pemasukan vs Pengeluaran). Tapping a month selects it!
 */
@Composable
fun SixMonthCashFlowChart(
    points: List<MonthlyBarPoint>,
    selectedMonthKey: String,
    hideBalances: Boolean,
    onSelectMonth: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val maxVal = max(1L, points.maxOfOrNull { max(it.income, it.expense) } ?: 1L)
    val incomeColor = DoItTheme.colors.income
    val expenseColor = DoItTheme.colors.expense

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot(color = incomeColor, label = "Pemasukan")
            LegendDot(color = expenseColor, label = "Pengeluaran")
        }
        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(156.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            points.forEach { pt ->
                val isSelected = pt.monthKey == selectedMonthKey
                val incRatio by animateFloatAsState(
                    targetValue = (pt.income.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f),
                    animationSpec = spring(stiffness = Spring.StiffnessLow),
                    label = "inc_bar_${pt.monthKey}"
                )
                val expRatio by animateFloatAsState(
                    targetValue = (pt.expense.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f),
                    animationSpec = spring(stiffness = Spring.StiffnessLow),
                    label = "exp_bar_${pt.monthKey}"
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isSelected) DoItTheme.colors.amberAccent.copy(alpha = 0.14f) else Color.Transparent
                        )
                        .clickable { onSelectMonth(pt.monthKey) }
                        .padding(vertical = 6.dp, horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    val topText = if (hideBalances) "••" else FormatUtils.formatCompactRupiah(max(pt.income, pt.expense))
                    Text(
                        text = if (pt.income == 0L && pt.expense == 0L) "-" else topText,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(6.dp))
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp)
                            .padding(horizontal = 4.dp)
                    ) {
                        val barWidth = (size.width - 4.dp.toPx()) / 2f
                        val minBarH = 4.dp.toPx()

                        val incH = if (pt.income > 0L) max(minBarH, size.height * incRatio) else minBarH * 0.5f
                        val expH = if (pt.expense > 0L) max(minBarH, size.height * expRatio) else minBarH * 0.5f

                        drawRoundRect(
                            color = if (isSelected) incomeColor else incomeColor.copy(alpha = 0.65f),
                            topLeft = Offset(0f, size.height - incH),
                            size = Size(barWidth, incH),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                        drawRoundRect(
                            color = if (isSelected) expenseColor else expenseColor.copy(alpha = 0.65f),
                            topLeft = Offset(barWidth + 4.dp.toPx(), size.height - expH),
                            size = Size(barWidth, expH),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = pt.shortLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (isSelected) DoItTheme.colors.amberAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Daily cumulative spending area curve for the selected month.
 */
@Composable
fun DailySpendingAreaChart(
    points: List<DailyTrendPoint>,
    hideBalances: Boolean,
    modifier: Modifier = Modifier
) {
    val lineColor = DoItTheme.colors.cyanAccent
    val gridColor = DoItTheme.colors.subtleDivider
    val maxExpense = max(1L, points.maxOfOrNull { it.cumulativeExpense } ?: 1L)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Akumulasi Pengeluaran Harian",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = FormatUtils.formatRupiah(points.lastOrNull()?.cumulativeExpense ?: 0L, hide = hideBalances),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = lineColor
            )
        }
        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val h = size.height - 12.dp.toPx()
                val w = size.width
                // Horizontal hairline grid
                for (i in 0..2) {
                    val y = 6.dp.toPx() + (h * i / 2f)
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }
                if (points.size < 2) return@Canvas

                val stepX = w / (points.size - 1).toFloat()
                val linePath = Path()
                val areaPath = Path()

                points.forEachIndexed { idx, pt ->
                    val x = idx * stepX
                    val y = 6.dp.toPx() + h * (1f - (pt.cumulativeExpense.toFloat() / maxExpense.toFloat()))
                    if (idx == 0) {
                        linePath.moveTo(x, y)
                        areaPath.moveTo(x, size.height)
                        areaPath.lineTo(x, y)
                    } else {
                        linePath.lineTo(x, y)
                        areaPath.lineTo(x, y)
                    }
                }
                areaPath.lineTo(w, size.height)
                areaPath.close()

                drawPath(
                    path = areaPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(lineColor.copy(alpha = 0.28f), Color.Transparent)
                    )
                )
                drawPath(
                    path = linePath,
                    color = lineColor,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                )
                val lastPt = points.last()
                val lastY = 6.dp.toPx() + h * (1f - (lastPt.cumulativeExpense.toFloat() / maxExpense.toFloat()))
                drawCircle(color = lineColor, radius = 4.5.dp.toPx(), center = Offset(w, lastY))
                drawCircle(color = Color.White, radius = 2.dp.toPx(), center = Offset(w, lastY))
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Tgl 1", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Tgl ${points.size / 2}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Tgl ${points.size}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
