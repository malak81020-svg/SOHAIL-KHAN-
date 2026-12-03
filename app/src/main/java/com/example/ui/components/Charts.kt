package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.SecondaryPurple
import kotlin.math.atan2
import kotlin.math.roundToInt

data class ChartSlice(
    val label: String,
    val value: Float,
    val color: Color
)

data class BarEntry(
    val label: String,
    val value: Float,
    val color: Color
)

data class TrendPoint(
    val label: String,
    val value: Float
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DonutChartCard(
    title: String,
    subtitle: String,
    slices: List<ChartSlice>,
    centerLabel: String,
    modifier: Modifier = Modifier
) {
    val total = slices.sumOf { it.value.toDouble() }.toFloat()
    var selectedIndex by remember(slices) { mutableIntStateOf(-1) }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(16.dp))

            if (total <= 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "No records yet for this chart",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier.size(136.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(
                            modifier = Modifier
                                .size(132.dp)
                                .pointerInput(slices) {
                                    detectTapGestures { tap ->
                                        val cx = size.width / 2f
                                        val cy = size.height / 2f
                                        var angle = Math.toDegrees(atan2((tap.y - cy).toDouble(), (tap.x - cx).toDouble())).toFloat() + 90f
                                        if (angle < 0f) angle += 360f
                                        var acc = 0f
                                        slices.forEachIndexed { idx, s ->
                                            val sweep = (s.value / total) * 360f
                                            if (angle in acc..(acc + sweep)) {
                                                selectedIndex = if (selectedIndex == idx) -1 else idx
                                                return@detectTapGestures
                                            }
                                            acc += sweep
                                        }
                                    }
                                }
                        ) {
                            var startAngle = -90f
                            val strokeW = 24.dp.toPx()
                            slices.forEachIndexed { idx, slice ->
                                val sweep = (slice.value / total) * 360f
                                val activeStroke = if (selectedIndex == idx) strokeW + 6.dp.toPx() else strokeW
                                drawArc(
                                    color = slice.color,
                                    startAngle = startAngle,
                                    sweepAngle = (sweep - 2f).coerceAtLeast(1f),
                                    useCenter = false,
                                    style = Stroke(width = activeStroke, cap = StrokeCap.Butt)
                                )
                                startAngle += sweep
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            val active = slices.getOrNull(selectedIndex)
                            Text(
                                text = active?.value?.toInt()?.toString() ?: total.toInt().toString(),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = active?.label ?: centerLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    FlowRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        slices.forEachIndexed { idx, slice ->
                            val pct = ((slice.value / total) * 100f).roundToInt()
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selectedIndex == idx) slice.color.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.clickable {
                                    selectedIndex = if (selectedIndex == idx) -1 else idx
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(slice.color)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "${slice.label}: ${slice.value.toInt()} ($pct%)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface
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
fun BarChartCard(
    title: String,
    subtitle: String,
    entries: List<BarEntry>,
    maxValue: Float = 100f,
    unitSuffix: String = "%",
    modifier: Modifier = Modifier
) {
    var selectedIdx by remember(entries) { mutableIntStateOf(-1) }
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                val sel = entries.getOrNull(selectedIdx)
                if (sel != null) {
                    Surface(
                        color = sel.color.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "${sel.label}: ${sel.value.roundToInt()}$unitSuffix",
                            style = MaterialTheme.typography.labelMedium,
                            color = sel.color,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))

            if (entries.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No marks or performance data recorded yet", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .pointerInput(entries) {
                            detectTapGestures { tap ->
                                val count = entries.size.coerceAtLeast(1)
                                val slotW = size.width / count.toFloat()
                                val idx = (tap.x / slotW).toInt().coerceIn(0, count - 1)
                                selectedIdx = if (selectedIdx == idx) -1 else idx
                            }
                        }
                ) {
                    val safeMax = maxValue.coerceAtLeast(1f)
                    for (i in 0..3) {
                        val y = size.height * (i / 3f)
                        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                    }
                    val slotW = size.width / entries.size.toFloat()
                    val barW = (slotW * 0.52f).coerceAtMost(48.dp.toPx())
                    entries.forEachIndexed { idx, entry ->
                        val ratio = (entry.value / safeMax).coerceIn(0f, 1f)
                        val barH = (size.height - 8.dp.toPx()) * ratio
                        val left = idx * slotW + (slotW - barW) / 2f
                        val top = size.height - barH
                        drawRoundRect(
                            color = if (selectedIdx == -1 || selectedIdx == idx) entry.color else entry.color.copy(alpha = 0.35f),
                            topLeft = Offset(left, top),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    entries.forEachIndexed { idx, entry ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedIdx = if (selectedIdx == idx) -1 else idx }
                        ) {
                            Text(
                                text = entry.label.take(8),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                            Text(
                                text = "${entry.value.roundToInt()}$unitSuffix",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = entry.color
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EnrollmentTrendChartCard(
    title: String,
    subtitle: String,
    points: List<TrendPoint>,
    modifier: Modifier = Modifier
) {
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(14.dp))

            if (points.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No admissions trend data yet", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                val maxVal = (points.maxOfOrNull { it.value } ?: 1f).coerceAtLeast(1f)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                ) {
                    for (i in 0..2) {
                        val y = size.height * (i / 2f)
                        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                    }
                    val stepX = if (points.size > 1) size.width / (points.size - 1).toFloat() else size.width
                    val linePath = Path()
                    val fillPath = Path()
                    val coords = points.mapIndexed { idx, pt ->
                        val x = if (points.size == 1) size.width / 2f else idx * stepX
                        val y = size.height - ((pt.value / maxVal) * (size.height - 18.dp.toPx())) - 8.dp.toPx()
                        Offset(x, y)
                    }
                    coords.forEachIndexed { idx, c ->
                        if (idx == 0) {
                            linePath.moveTo(c.x, c.y)
                            fillPath.moveTo(c.x, size.height)
                            fillPath.lineTo(c.x, c.y)
                        } else {
                            linePath.lineTo(c.x, c.y)
                            fillPath.lineTo(c.x, c.y)
                        }
                    }
                    fillPath.lineTo(coords.last().x, size.height)
                    fillPath.close()

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            listOf(PrimaryPurple.copy(alpha = 0.25f), Color.Transparent)
                        )
                    )
                    drawPath(
                        path = linePath,
                        color = SecondaryPurple,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                    coords.forEach { c ->
                        drawCircle(color = PrimaryPurple, radius = 5.dp.toPx(), center = c)
                        drawCircle(color = Color.White, radius = 2.5.dp.toPx(), center = c)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    points.forEach { pt ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(pt.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${pt.value.toInt()}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = PrimaryPurple)
                        }
                    }
                }
            }
        }
    }
}
