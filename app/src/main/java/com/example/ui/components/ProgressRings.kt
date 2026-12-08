package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalPulsePalette
import com.example.ui.theme.rememberAnimatedProgress
import com.example.ui.theme.rememberCountUpInt

@Composable
fun ProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 80.dp,
    strokeWidth: Dp = 10.dp,
    startColor: Color = LocalPulsePalette.current.stepsStart,
    endColor: Color = LocalPulsePalette.current.stepsEnd,
    trackColor: Color = LocalPulsePalette.current.cardElevated,
    centerContent: @Composable (() -> Unit)? = null,
) {
    val animatedProgress = rememberAnimatedProgress(progress)

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            val topLeft = Offset(inset, inset)

            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )

            if (animatedProgress > 0.005f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(startColor, endColor, startColor),
                    ),
                    startAngle = -90f,
                    sweepAngle = 360f * animatedProgress,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
            }
        }
        centerContent?.invoke()
    }
}

@Composable
fun MultiRing(
    stepsProgress: Float,
    waterProgress: Float,
    sleepProgress: Float,
    overallScore: Int,
    modifier: Modifier = Modifier,
    size: Dp = 224.dp,
) {
    val palette = LocalPulsePalette.current
    val animSteps = rememberAnimatedProgress(stepsProgress, durationMillis = 900)
    val animWater = rememberAnimatedProgress(waterProgress, durationMillis = 1000)
    val animSleep = rememberAnimatedProgress(sleepProgress, durationMillis = 1100)
    val animatedScore = rememberCountUpInt(overallScore)

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val outerStroke = 16.dp.toPx()
            val gap = 7.dp.toPx()
            val trackAlpha = 0.85f

            fun drawRingLayer(
                ringIndex: Int,
                progress: Float,
                brush: Brush,
                trackColor: Color,
            ) {
                val offsetPx = (outerStroke / 2f) + ringIndex * (outerStroke + gap)
                val diameter = this.size.minDimension - (offsetPx * 2f)
                if (diameter <= 0f) return
                val topLeft = Offset(offsetPx, offsetPx)
                val arcSize = Size(diameter, diameter)

                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = outerStroke, cap = StrokeCap.Round),
                )

                if (progress > 0.005f) {
                    drawArc(
                        brush = brush,
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = outerStroke, cap = StrokeCap.Round),
                    )
                }
            }

            drawRingLayer(
                ringIndex = 0,
                progress = animSteps,
                brush = Brush.linearGradient(listOf(palette.stepsStart, palette.stepsEnd)),
                trackColor = palette.cardElevated.copy(alpha = trackAlpha),
            )
            drawRingLayer(
                ringIndex = 1,
                progress = animWater,
                brush = Brush.linearGradient(listOf(palette.water, palette.water.copy(alpha = 0.8f))),
                trackColor = palette.cardElevated.copy(alpha = trackAlpha),
            )
            drawRingLayer(
                ringIndex = 2,
                progress = animSleep,
                brush = Brush.linearGradient(listOf(palette.sleep, palette.sleep.copy(alpha = 0.85f))),
                trackColor = palette.cardElevated.copy(alpha = trackAlpha),
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$animatedScore",
                style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.today_overall_score),
                style = MaterialTheme.typography.bodySmall,
                color = palette.mutedText,
            )
        }
    }
}
