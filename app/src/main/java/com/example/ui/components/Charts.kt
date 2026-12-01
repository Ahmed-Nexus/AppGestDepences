package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.DateTimeUtils
import com.example.domain.analytics.CategoryBreakdown
import com.example.domain.analytics.NecessityBreakdown
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.SpendPulseMonoStyles
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max

data class BarChartEntry(
    val label: String,
    val value: Double,
    val count: Int = 0
)

@Composable
fun InteractiveBarChart(
    entries: List<BarChartEntry>,
    currencySymbol: String,
    modifier: Modifier = Modifier,
    thresholdValue: Double? = null,
    thresholdLabel: String? = null
) {
    if (entries.isEmpty()) return

    var selectedIndex by remember(entries) {
        mutableIntStateOf(entries.indices.maxByOrNull { entries[it].value } ?: 0)
    }
    val progress = remember(entries) { Animatable(0f) }
    LaunchedEffect(entries) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(550, easing = FastOutSlowInEasing))
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val mutedBarColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val alertColor = LocalFinanceColors.current.impulse

    val maxData = entries.maxOfOrNull { it.value } ?: 0.0
    val maxScale = max(max(maxData, thresholdValue ?: 0.0) * 1.15, 10.0)
    val selected = entries.getOrNull(selectedIndex)

    Column(modifier = modifier.fillMaxWidth()) {
        // Selected Bar Inspector Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selected != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = selected.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = DateTimeUtils.formatCurrency(selected.value, currencySymbol),
                        style = SpendPulseMonoStyles.MediumFigure,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (selected.count > 0) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "(${selected.count})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (thresholdValue != null && thresholdLabel != null) {
                Text(
                    text = thresholdLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = alertColor
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(156.dp)
                .pointerInput(entries) {
                    detectTapGestures { offset ->
                        val slotWidth = size.width.toFloat() / entries.size
                        val idx = (offset.x / slotWidth).toInt().coerceIn(0, entries.lastIndex)
                        selectedIndex = idx
                    }
                }
        ) {
            val w = size.width
            val h = size.height
            val slotW = w / entries.size
            val barW = (slotW * 0.54f).coerceAtMost(44.dp.toPx())
            val radius = CornerRadius(8.dp.toPx(), 8.dp.toPx())

            // Subtle horizontal grid lines
            for (step in 0..2) {
                val y = h * (step / 2f)
                drawLine(
                    color = gridColor.copy(alpha = 0.55f),
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            // Bars
            entries.forEachIndexed { index, entry ->
                val left = index * slotW + (slotW - barW) / 2f
                // Full track
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(left, 0f),
                    size = Size(barW, h),
                    cornerRadius = radius
                )

                val ratio = ((entry.value / maxScale).toFloat().coerceIn(0f, 1f)) * progress.value
                val barH = (h * ratio).coerceAtLeast(if (entry.value > 0.0) 6.dp.toPx() else 0f)
                val isSelected = index == selectedIndex
                val overThreshold = thresholdValue != null && entry.value > thresholdValue
                val fill = when {
                    overThreshold && isSelected -> alertColor
                    overThreshold -> alertColor.copy(alpha = 0.65f)
                    isSelected -> primaryColor
                    else -> mutedBarColor
                }
                if (barH > 0f) {
                    drawRoundRect(
                        color = fill,
                        topLeft = Offset(left, h - barH),
                        size = Size(barW, barH),
                        cornerRadius = radius
                    )
                }
            }

            // Threshold dashed line (e.g., daily budget target or weekly budget)
            if (thresholdValue != null && thresholdValue > 0.0 && thresholdValue <= maxScale) {
                val y = h - (h * (thresholdValue / maxScale).toFloat())
                drawLine(
                    color = alertColor.copy(alpha = 0.85f),
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            entries.forEachIndexed { index, entry ->
                val isSelected = index == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { selectedIndex = index }
                        .padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = entry.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Clip
                    )
                }
            }
        }
    }
}

@Composable
fun InteractiveDonutChart(
    categories: List<CategoryBreakdown>,
    currencySymbol: String,
    modifier: Modifier = Modifier
) {
    if (categories.isEmpty()) return

    var selectedIndex by remember(categories) { mutableIntStateOf(0) }
    val sweepProgress = remember(categories) { Animatable(0f) }
    LaunchedEffect(categories) {
        sweepProgress.snapTo(0f)
        sweepProgress.animateTo(1f, animationSpec = tween(650, easing = FastOutSlowInEasing))
    }

    val total = categories.sumOf { it.amount }.coerceAtLeast(0.01)
    val selected = categories.getOrNull(selectedIndex) ?: categories.first()

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(196.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .size(196.dp)
                    .pointerInput(categories) {
                        detectTapGestures { offset ->
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val dx = offset.x - cx
                            val dy = offset.y - cy
                            val dist = hypot(dx, dy)
                            if (dist < size.width * 0.18f || dist > size.width * 0.5f) return@detectTapGestures
                            var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat() + 90f
                            if (angle < 0f) angle += 360f
                            var acc = 0f
                            categories.forEachIndexed { idx, cat ->
                                val sweep = (cat.amount / total * 360.0).toFloat()
                                if (angle in acc..(acc + sweep)) {
                                    selectedIndex = idx
                                    return@detectTapGestures
                                }
                                acc += sweep
                            }
                        }
                    }
            ) {
                val baseStroke = 24.dp.toPx()
                val selectedStroke = 30.dp.toPx()
                val pad = selectedStroke / 2f + 4.dp.toPx()
                val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
                var startAngle = -90f

                categories.forEachIndexed { index, cat ->
                    val rawSweep = (cat.amount / total * 360.0).toFloat()
                    val animatedSweep = (rawSweep * sweepProgress.value - 2f).coerceAtLeast(1.5f)
                    val isSelected = index == selectedIndex
                    drawArc(
                        color = Color(cat.colorHex).copy(alpha = if (isSelected) 1f else 0.72f),
                        startAngle = startAngle,
                        sweepAngle = animatedSweep,
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = arcSize,
                        style = Stroke(
                            width = if (isSelected) selectedStroke else baseStroke,
                            cap = StrokeCap.Butt
                        )
                    )
                    startAngle += rawSweep * sweepProgress.value
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = selected.name,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = DateTimeUtils.formatCurrency(selected.amount, currencySymbol),
                    style = SpendPulseMonoStyles.MediumFigure,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${selected.sharePercent.toInt()}% · ${selected.count} items",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(selected.colorHex)
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // Interactive Legend List
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            categories.take(6).forEachIndexed { idx, cat ->
                val isSelected = idx == selectedIndex
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { selectedIndex = idx }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(Color(cat.colorHex))
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = cat.name,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${cat.sharePercent.toInt()}%",
                            style = SpendPulseMonoStyles.SmallFigure,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = DateTimeUtils.formatCurrency(cat.amount, currencySymbol),
                            style = SpendPulseMonoStyles.SmallFigure,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun InteractiveTrendLineChart(
    points: List<BarChartEntry>,
    currencySymbol: String,
    modifier: Modifier = Modifier
) {
    if (points.size < 2) return

    var selectedIndex by remember(points) { mutableIntStateOf(points.lastIndex) }
    val primary = MaterialTheme.colorScheme.primary
    val grid = MaterialTheme.colorScheme.outlineVariant
    val surface = MaterialTheme.colorScheme.surface

    val maxVal = max(points.maxOfOrNull { it.value } ?: 0.0, 10.0) * 1.15
    val active = points.getOrNull(selectedIndex) ?: points.last()

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Point: ${active.label}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = DateTimeUtils.formatCurrency(active.value, currencySymbol),
                style = SpendPulseMonoStyles.MediumFigure,
                color = primary
            )
        }
        Spacer(Modifier.height(10.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        val stepX = size.width.toFloat() / (points.size - 1)
                        val idx = ((offset.x + stepX / 2f) / stepX).toInt().coerceIn(0, points.lastIndex)
                        selectedIndex = idx
                    }
                }
        ) {
            val w = size.width
            val h = size.height
            val padX = 14.dp.toPx()
            val padY = 12.dp.toPx()
            val chartW = (w - padX * 2).coerceAtLeast(1f)
            val chartH = (h - padY * 2).coerceAtLeast(1f)

            for (i in 0..2) {
                val y = padY + chartH * (i / 2f)
                drawLine(
                    color = grid.copy(alpha = 0.55f),
                    start = Offset(padX, y),
                    end = Offset(w - padX, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            val coords = points.mapIndexed { idx, pt ->
                val x = padX + chartW * (idx.toFloat() / (points.size - 1))
                val y = padY + chartH * (1f - (pt.value / maxVal).toFloat().coerceIn(0f, 1f))
                Offset(x, y)
            }

            val fillPath = Path().apply {
                moveTo(coords.first().x, h - padY)
                coords.forEach { lineTo(it.x, it.y) }
                lineTo(coords.last().x, h - padY)
                close()
            }
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(primary.copy(alpha = 0.28f), primary.copy(alpha = 0.0f)),
                    startY = padY,
                    endY = h - padY
                )
            )

            val strokePath = Path().apply {
                moveTo(coords.first().x, coords.first().y)
                for (i in 1 until coords.size) {
                    val prev = coords[i - 1]
                    val curr = coords[i]
                    val midX = (prev.x + curr.x) / 2f
                    cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                }
            }
            drawPath(
                path = strokePath,
                color = primary,
                style = Stroke(
                    width = 2.8.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            coords.forEachIndexed { idx, pos ->
                val isSelected = idx == selectedIndex
                if (isSelected) {
                    drawLine(
                        color = primary.copy(alpha = 0.35f),
                        start = Offset(pos.x, padY),
                        end = Offset(pos.x, h - padY),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    )
                    drawCircle(color = primary.copy(alpha = 0.22f), radius = 10.dp.toPx(), center = pos)
                }
                drawCircle(color = surface, radius = if (isSelected) 5.5.dp.toPx() else 4.dp.toPx(), center = pos)
                drawCircle(
                    color = primary,
                    radius = if (isSelected) 5.5.dp.toPx() else 4.dp.toPx(),
                    center = pos,
                    style = Stroke(width = 2.4.dp.toPx())
                )
            }
        }

        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.forEachIndexed { idx, pt ->
                Text(
                    text = pt.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (idx == selectedIndex) FontWeight.Bold else FontWeight.Normal,
                    color = if (idx == selectedIndex) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.clickable { selectedIndex = idx }
                )
            }
        }
    }
}

@Composable
fun NecessityRatioBar(
    breakdown: NecessityBreakdown,
    currencySymbol: String,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val total = breakdown.total.coerceAtLeast(0.01)
    val essWeight = (breakdown.essentialAmount / total).toFloat().coerceAtLeast(0f)
    val useWeight = (breakdown.usefulAmount / total).toFloat().coerceAtLeast(0f)
    val impWeight = (breakdown.impulseAmount / total).toFloat().coerceAtLeast(0f)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (essWeight > 0f) {
                Box(
                    modifier = Modifier
                        .weight(essWeight)
                        .height(12.dp)
                        .background(financeColors.essential)
                )
            }
            if (useWeight > 0f) {
                Box(
                    modifier = Modifier
                        .weight(useWeight)
                        .height(12.dp)
                        .background(financeColors.useful)
                )
            }
            if (impWeight > 0f) {
                Box(
                    modifier = Modifier
                        .weight(impWeight)
                        .height(12.dp)
                        .background(financeColors.impulse)
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            NecessityMetricPill(
                label = "Essential",
                percent = breakdown.essentialPercent.toInt(),
                amount = DateTimeUtils.formatCompactCurrency(breakdown.essentialAmount, currencySymbol),
                color = financeColors.essential
            )
            NecessityMetricPill(
                label = "Useful",
                percent = breakdown.usefulPercent.toInt(),
                amount = DateTimeUtils.formatCompactCurrency(breakdown.usefulAmount, currencySymbol),
                color = financeColors.useful
            )
            NecessityMetricPill(
                label = "Impulse",
                percent = breakdown.impulsePercent.toInt(),
                amount = DateTimeUtils.formatCompactCurrency(breakdown.impulseAmount, currencySymbol),
                color = financeColors.impulse
            )
        }
    }
}

@Composable
private fun NecessityMetricPill(
    label: String,
    percent: Int,
    amount: String,
    color: Color
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = "$percent% · $amount",
            style = SpendPulseMonoStyles.SmallFigure,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
