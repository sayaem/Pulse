package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalPulsePalette
import com.example.ui.theme.rememberAnimatedProgress
import kotlin.math.max

data class BarChartEntry(
    val label: String,
    val value: Float,
    val formattedValue: String,
)

@Composable
fun BarChart(
    entries: List<BarChartEntry>,
    goalValue: Float,
    modifier: Modifier = Modifier,
    height: Dp = 180.dp,
    startColor: Color = LocalPulsePalette.current.stepsStart,
    endColor: Color = LocalPulsePalette.current.stepsEnd,
    goalLabel: String? = null,
) {
    val palette = LocalPulsePalette.current
    val animFactor = rememberAnimatedProgress(1f, durationMillis = 850)
    var selectedIndex by remember(entries) { mutableIntStateOf(-1) }

    val maxData = entries.maxOfOrNull { it.value } ?: 0f
    val chartMax = max(max(maxData, goalValue), 1f) * 1.15f

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp),
            contentAlignment = Alignment.CenterEnd,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (goalLabel != null && goalValue > 0f) {
                    Text(
                        text = goalLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedText,
                    )
                } else {
                    Spacer(modifier = Modifier)
                }

                AnimatedVisibility(
                    visible = selectedIndex in entries.indices,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    val selected = entries.getOrNull(selectedIndex)
                    if (selected != null) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = palette.cardElevated,
                        ) {
                            Text(
                                text = "${selected.label}: ${selected.formattedValue}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .pointerInput(entries) {
                    detectTapGestures { offset ->
                        if (entries.isEmpty()) return@detectTapGestures
                        val slotWidth = size.width.toFloat() / entries.size
                        val tapped = (offset.x / slotWidth).toInt().coerceIn(0, entries.lastIndex)
                        selectedIndex = if (selectedIndex == tapped) -1 else tapped
                    }
                },
        ) {
            if (entries.isEmpty()) return@Canvas

            val chartHeight = size.height
            val slotWidth = size.width / entries.size
            val barWidth = (slotWidth * 0.56f).coerceIn(6.dp.toPx(), 28.dp.toPx())
            val cornerRadiusPx = (barWidth / 2f).coerceAtMost(10.dp.toPx())

            // Dashed goal line
            if (goalValue > 0f) {
                val goalY = chartHeight - ((goalValue / chartMax).coerceIn(0f, 1f) * chartHeight)
                drawLine(
                    color = palette.mutedText.copy(alpha = 0.55f),
                    start = Offset(0f, goalY),
                    end = Offset(size.width, goalY),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f),
                )
            }

            entries.forEachIndexed { index, entry ->
                val centerX = slotWidth * index + slotWidth / 2f
                val left = centerX - barWidth / 2f
                val ratio = ((entry.value / chartMax).coerceIn(0f, 1f)) * animFactor
                val barHeight = (ratio * chartHeight).coerceAtLeast(if (entry.value > 0f) 4.dp.toPx() else 2.dp.toPx())
                val top = chartHeight - barHeight

                // Track pill behind bar
                drawRoundRect(
                    color = palette.cardElevated.copy(alpha = 0.45f),
                    topLeft = Offset(left, 0f),
                    size = Size(barWidth, chartHeight),
                    cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
                )

                val isSelected = index == selectedIndex
                val alpha = if (selectedIndex == -1 || isSelected) 1f else 0.45f
                val barBrush = if (entry.value <= 0f) {
                    Brush.verticalGradient(
                        listOf(
                            palette.mutedText.copy(alpha = 0.25f),
                            palette.mutedText.copy(alpha = 0.25f),
                        ),
                    )
                } else {
                    Brush.verticalGradient(
                        listOf(
                            endColor.copy(alpha = alpha),
                            startColor.copy(alpha = alpha),
                        ),
                    )
                }

                drawRoundRect(
                    brush = barBrush,
                    topLeft = Offset(left, top),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (entries.isNotEmpty()) {
            val showEveryNth = when {
                entries.size <= 8 -> 1
                entries.size <= 16 -> 2
                else -> 5
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                entries.forEachIndexed { index, entry ->
                    val visible = index % showEveryNth == 0 || index == entries.lastIndex
                    Text(
                        text = if (visible) entry.label else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (index == selectedIndex) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            palette.mutedText
                        },
                        fontWeight = if (index == selectedIndex) FontWeight.SemiBold else FontWeight.Normal,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
