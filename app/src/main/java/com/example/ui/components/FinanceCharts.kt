package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.core.TurkishFormatters
import com.example.data.model.CarProjectionPoint
import com.example.data.model.InstrumentComparison
import com.example.ui.theme.ChartBlue
import com.example.ui.theme.ChartCoral
import com.example.ui.theme.ChartPurple
import com.example.ui.theme.ChartSlate
import com.example.ui.theme.ChartTeal
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.NumericMediumStyle
import com.example.ui.theme.NumericSmallStyle
import kotlin.math.abs
import kotlin.math.max

data class DonutSlice(
    val label: String,
    val value: Double,
    val color: Color
)

val FinanceChartPalette = listOf(
    GoldAccent,
    ChartTeal,
    ChartBlue,
    ChartPurple,
    ChartCoral,
    ChartSlate
)

@Composable
fun InteractiveDonutChart(
    slices: List<DonutSlice>,
    centerTitle: String,
    centerValue: String,
    modifier: Modifier = Modifier
) {
    val total = slices.sumOf { it.value }.coerceAtLeast(0.0)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Box(
            modifier = Modifier.size(144.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(144.dp)) {
                val strokeWidth = 22.dp.toPx()
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)

                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth)
                )

                if (total > 0.0) {
                    var startAngle = -90f
                    slices.forEach { slice ->
                        val sweep = ((slice.value / total) * 360.0).toFloat()
                        if (sweep > 0.5f) {
                            drawArc(
                                color = slice.color,
                                startAngle = startAngle,
                                sweepAngle = (sweep - 1.5f).coerceAtLeast(1f),
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                            )
                            startAngle += sweep
                        }
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = centerTitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = centerValue,
                    style = NumericMediumStyle,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            slices.take(5).forEach { slice ->
                val pct = if (total > 0.0) (slice.value / total) * 100.0 else 0.0
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(slice.color)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = slice.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                    Text(
                        text = TurkishFormatters.formatPercent(pct, includeSign = false),
                        style = NumericSmallStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun RealReturnComparisonChart(
    items: List<InstrumentComparison>,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val maxMagnitude = items.maxOfOrNull { max(abs(it.nominalReturnPct), abs(it.realReturnPct)) }
        ?.coerceAtLeast(15.0) ?: 50.0

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items.forEach { item ->
            val realPositive = item.realReturnPct >= 0.0
            val realColor = if (realPositive) financeColors.positive else financeColors.negative
            val nominalFraction = (abs(item.nominalReturnPct) / maxMagnitude).toFloat().coerceIn(0.03f, 1f)
            val realFraction = (abs(item.realReturnPct) / maxMagnitude).toFloat().coerceIn(0.03f, 1f)

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Nom: ${TurkishFormatters.formatPercent(item.nominalReturnPct)}",
                            style = NumericSmallStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Reel: ${TurkishFormatters.formatPercent(item.realReturnPct)}",
                            style = NumericSmallStyle,
                            color = realColor
                        )
                    }
                }
                val trackBg = MaterialTheme.colorScheme.surfaceVariant
                val nominalBarColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(RoundedCornerShape(7.dp))
                ) {
                    drawRoundRect(
                        color = trackBg,
                        cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
                        size = size
                    )
                    drawRoundRect(
                        color = nominalBarColor,
                        cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
                        size = Size(size.width * nominalFraction, size.height)
                    )
                    drawRoundRect(
                        color = realColor,
                        cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
                        size = Size(size.width * realFraction, size.height * 0.52f),
                        topLeft = Offset(0f, size.height * 0.24f)
                    )
                }
            }
        }
    }
}

@Composable
fun CarGoalProjectionChart(
    points: List<CarProjectionPoint>,
    reachedMonth: Int?,
    modifier: Modifier = Modifier
) {
    val savingsColor = MaterialTheme.colorScheme.primary
    val carPriceColor = LocalFinanceColors.current.warning
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    val surfaceColor = MaterialTheme.colorScheme.surface

    if (points.size < 2) return

    val maxVal = points.maxOf { max(it.projectedSavingsTry, it.projectedCarPriceTry) }
        .coerceAtLeast(10_000.0)
    val maxMonth = points.last().monthIndex.coerceAtLeast(1)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .padding(top = 8.dp, bottom = 4.dp)
        ) {
            val padLeft = 10.dp.toPx()
            val padRight = 12.dp.toPx()
            val padTop = 12.dp.toPx()
            val padBottom = 12.dp.toPx()
            val chartW = (size.width - padLeft - padRight).coerceAtLeast(1f)
            val chartH = (size.height - padTop - padBottom).coerceAtLeast(1f)

            // Horizontal dashed gridlines
            for (i in 0..3) {
                val y = padTop + chartH * (i / 3f)
                drawLine(
                    color = gridColor,
                    start = Offset(padLeft, y),
                    end = Offset(padLeft + chartW, y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                )
            }

            fun xOf(month: Int): Float = padLeft + (month.toFloat() / maxMonth.toFloat()) * chartW
            fun yOf(value: Double): Float =
                padTop + chartH - ((value / maxVal).toFloat().coerceIn(0f, 1f) * chartH)

            val savingsPath = Path()
            val fillPath = Path()
            val carPath = Path()

            points.forEachIndexed { idx, pt ->
                val x = xOf(pt.monthIndex)
                val ySav = yOf(pt.projectedSavingsTry)
                val yCar = yOf(pt.projectedCarPriceTry)
                if (idx == 0) {
                    savingsPath.moveTo(x, ySav)
                    fillPath.moveTo(x, padTop + chartH)
                    fillPath.lineTo(x, ySav)
                    carPath.moveTo(x, yCar)
                } else {
                    savingsPath.lineTo(x, ySav)
                    fillPath.lineTo(x, ySav)
                    carPath.lineTo(x, yCar)
                }
            }
            fillPath.lineTo(xOf(points.last().monthIndex), padTop + chartH)
            fillPath.close()

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(savingsColor.copy(alpha = 0.28f), Color.Transparent),
                    startY = padTop,
                    endY = padTop + chartH
                )
            )

            drawPath(
                path = carPath,
                color = carPriceColor,
                style = Stroke(
                    width = 2.5.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
                )
            )

            drawPath(
                path = savingsPath,
                color = savingsColor,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )

            // Intersection marker
            if (reachedMonth != null) {
                val hitPoint = points.firstOrNull { it.monthIndex == reachedMonth }
                if (hitPoint != null) {
                    val cx = xOf(hitPoint.monthIndex)
                    val cy = yOf(hitPoint.projectedSavingsTry)
                    drawCircle(color = savingsColor, radius = 7.dp.toPx(), center = Offset(cx, cy))
                    drawCircle(color = surfaceColor, radius = 3.5.dp.toPx(), center = Offset(cx, cy))
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Bugün",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${maxMonth}. Ay (${TurkishFormatters.formatCompactTry(maxVal)})",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot(color = savingsColor, label = "Birikim Büyümesi")
            LegendDot(color = carPriceColor, label = "Enflasyonlu Hedef Tutar")
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .size(10.dp)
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
