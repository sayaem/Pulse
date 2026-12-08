package com.example.ui.activity

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.HealthMetricsCalculator
import com.example.data.ThemeMode
import com.example.ui.components.BarChart
import com.example.ui.components.BarChartEntry
import com.example.ui.components.EmptyState
import com.example.ui.components.ErrorOrPermissionState
import com.example.ui.components.LoadingState
import com.example.ui.components.PulseCard
import com.example.ui.components.SegmentedToggle
import com.example.ui.theme.LocalPulsePalette
import com.example.ui.theme.PulseTheme
import com.example.ui.theme.rememberAnimatedProgress
import com.example.ui.theme.rememberCountUpInt

@Composable
fun ActivityRoute(
    contentPadding: PaddingValues,
    viewModel: ActivityViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ActivityScreen(
        uiState = uiState,
        contentPadding = contentPadding,
        onRangeSelected = viewModel::selectRange,
        onRetry = { viewModel.selectRange(ActivityRange.WEEK) },
    )
}

@Composable
fun ActivityScreen(
    uiState: ActivityUiState,
    contentPadding: PaddingValues,
    onRangeSelected: (ActivityRange) -> Unit,
    onRetry: () -> Unit,
) {
    val palette = LocalPulsePalette.current

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        when (uiState) {
            is ActivityUiState.Loading -> {
                LoadingState(modifier = Modifier.padding(contentPadding).padding(top = 64.dp))
            }

            is ActivityUiState.Error -> {
                ErrorOrPermissionState(
                    title = stringResource(R.string.state_error_title),
                    description = uiState.message,
                    actionLabel = stringResource(R.string.state_retry),
                    onAction = onRetry,
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .padding(contentPadding)
                        .padding(horizontal = 20.dp, vertical = 32.dp),
                )
            }

            is ActivityUiState.Ready -> {
                val dayLabel = stringResource(R.string.activity_day)
                val weekLabel = stringResource(R.string.activity_week)
                val monthLabel = stringResource(R.string.activity_month)

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 640.dp),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = contentPadding.calculateTopPadding() + 8.dp,
                        bottom = contentPadding.calculateBottomPadding() + 16.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    item {
                        Text(
                            text = stringResource(R.string.activity_title),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }

                    item {
                        SegmentedToggle(
                            options = ActivityRange.entries,
                            selectedOption = uiState.selectedRange,
                            onOptionSelected = onRangeSelected,
                            labelProvider = { range ->
                                when (range) {
                                    ActivityRange.DAY -> dayLabel
                                    ActivityRange.WEEK -> weekLabel
                                    ActivityRange.MONTH -> monthLabel
                                }
                            },
                            testTagPrefix = "activity_range",
                        )
                    }

                    item {
                        PulseCard(contentPadding = PaddingValues(20.dp)) {
                            BarChart(
                                entries = uiState.chartEntries,
                                goalValue = uiState.stepGoal.toFloat(),
                                startColor = palette.stepsStart,
                                endColor = palette.stepsEnd,
                                goalLabel = stringResource(
                                    R.string.activity_goal_line,
                                    HealthMetricsCalculator.formatInteger(uiState.stepGoal),
                                ),
                            )
                        }
                    }

                    item {
                        val animTotal = rememberCountUpInt(uiState.totalSteps)
                        val animAvg = rememberCountUpInt(uiState.averageSteps)
                        val animBest = rememberCountUpInt(uiState.bestDaySteps)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            ActivitySummaryCard(
                                label = stringResource(R.string.activity_total),
                                value = HealthMetricsCalculator.formatInteger(animTotal),
                                modifier = Modifier.weight(1f),
                            )
                            ActivitySummaryCard(
                                label = stringResource(R.string.activity_average),
                                value = HealthMetricsCalculator.formatInteger(animAvg),
                                modifier = Modifier.weight(1f),
                            )
                            ActivitySummaryCard(
                                label = stringResource(R.string.activity_best),
                                value = HealthMetricsCalculator.formatInteger(animBest),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    // Streak card
                    item {
                        PulseCard(contentPadding = PaddingValues(20.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(palette.stepsStart.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocalFireDepartment,
                                            contentDescription = stringResource(R.string.activity_streak_title),
                                            tint = palette.stepsStart,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = stringResource(R.string.activity_streak_title),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = stringResource(R.string.activity_streak_days, uiState.currentStreak),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = palette.mutedText,
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                uiState.streakDots.forEach { dot ->
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (dot.goalMet) {
                                                        Brush.linearGradient(
                                                            listOf(palette.stepsStart, palette.stepsEnd),
                                                        )
                                                    } else {
                                                        Brush.linearGradient(
                                                            listOf(palette.cardElevated, palette.cardElevated),
                                                        )
                                                    },
                                                ),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (dot.goalMet) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = dot.label,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.mutedText,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (!uiState.hasAnyActivity) {
                        item {
                            EmptyState(
                                icon = Icons.AutoMirrored.Rounded.DirectionsWalk,
                                title = stringResource(R.string.activity_empty_title),
                                description = stringResource(R.string.activity_empty_desc),
                                accentColor = palette.stepsStart,
                            )
                        }
                    } else {
                        item {
                            Text(
                                text = stringResource(R.string.activity_recent_days),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }

                        items(
                            items = uiState.recentDays,
                            key = { it.dateIso },
                        ) { item ->
                            RecentDayRow(item = item)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivitySummaryCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPulsePalette.current
    PulseCard(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = palette.mutedText,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

@Composable
private fun RecentDayRow(item: DayActivityItem) {
    val palette = LocalPulsePalette.current
    val animatedProgress = rememberAnimatedProgress(item.progress, durationMillis = 650)

    PulseCard(contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = item.displayDate,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(
                    R.string.activity_steps_fmt,
                    HealthMetricsCalculator.formatInteger(item.steps),
                ),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (item.goalMet) palette.stepsStart else MaterialTheme.colorScheme.onSurface,
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(palette.cardElevated),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress)
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.horizontalGradient(listOf(palette.stepsStart, palette.stepsEnd)),
                    ),
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ActivityLightPreview() {
    PulseTheme(themeMode = ThemeMode.LIGHT) {
        ActivityScreen(
            uiState = ActivityUiState.Ready(
                selectedRange = ActivityRange.WEEK,
                chartEntries = listOf(
                    BarChartEntry("Mon", 7200f, "7,200"),
                    BarChartEntry("Tue", 8600f, "8,600"),
                    BarChartEntry("Wed", 5400f, "5,400"),
                    BarChartEntry("Thu", 9100f, "9,100"),
                    BarChartEntry("Fri", 8200f, "8,200"),
                    BarChartEntry("Sat", 10400f, "10,400"),
                    BarChartEntry("Sun", 6420f, "6,420"),
                ),
                stepGoal = 8000,
                totalSteps = 55320,
                averageSteps = 7902,
                bestDaySteps = 10400,
                currentStreak = 3,
                streakDots = listOf(
                    StreakDayDot("M", false),
                    StreakDayDot("T", true),
                    StreakDayDot("W", false),
                    StreakDayDot("T", true),
                    StreakDayDot("F", true),
                    StreakDayDot("S", true),
                    StreakDayDot("S", false),
                ),
                recentDays = listOf(
                    DayActivityItem("2026-12-07", "Today", 6420, 0.8f, false),
                    DayActivityItem("2026-12-06", "Sun, Dec 6", 10400, 1f, true),
                ),
                hasAnyActivity = true,
            ),
            contentPadding = PaddingValues(bottom = 96.dp),
            onRangeSelected = {},
            onRetry = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ActivityDarkPreview() {
    PulseTheme(themeMode = ThemeMode.DARK) {
        ActivityScreen(
            uiState = ActivityUiState.Ready(
                selectedRange = ActivityRange.WEEK,
                chartEntries = emptyList(),
                stepGoal = 8000,
                totalSteps = 0,
                averageSteps = 0,
                bestDaySteps = 0,
                currentStreak = 0,
                streakDots = listOf(
                    StreakDayDot("M", false),
                    StreakDayDot("T", false),
                    StreakDayDot("W", false),
                    StreakDayDot("T", false),
                    StreakDayDot("F", false),
                    StreakDayDot("S", false),
                    StreakDayDot("S", false),
                ),
                recentDays = emptyList(),
                hasAnyActivity = false,
            ),
            contentPadding = PaddingValues(bottom = 96.dp),
            onRangeSelected = {},
            onRetry = {},
        )
    }
}
