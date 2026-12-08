package com.example.ui.insights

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.HealthMetricsCalculator
import com.example.data.ThemeMode
import com.example.data.UnitSystem
import com.example.ui.components.BarChart
import com.example.ui.components.BarChartEntry
import com.example.ui.components.EmptyState
import com.example.ui.components.ErrorOrPermissionState
import com.example.ui.components.LoadingState
import com.example.ui.components.ProgressRing
import com.example.ui.components.PulseButton
import com.example.ui.components.PulseCard
import com.example.ui.components.SleepLogDialog
import com.example.ui.theme.LocalPulsePalette
import com.example.ui.theme.PulseTheme
import com.example.ui.theme.rememberCountUpInt
import java.util.Locale
import kotlin.math.abs

@Composable
fun InsightsRoute(
    contentPadding: PaddingValues,
    viewModel: InsightsViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    InsightsScreen(
        uiState = uiState,
        contentPadding = contentPadding,
        onSaveSleep = viewModel::logSleep,
        onRetry = viewModel::retry,
    )
}

@Composable
fun InsightsScreen(
    uiState: InsightsUiState,
    contentPadding: PaddingValues,
    onSaveSleep: (Int, Int, Int, Int) -> Unit,
    onRetry: () -> Unit,
) {
    val palette = LocalPulsePalette.current
    var showSleepDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(contentPadding)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when (uiState) {
                is InsightsUiState.Loading -> {
                    LoadingState(modifier = Modifier.padding(top = 64.dp))
                }

                is InsightsUiState.Error -> {
                    ErrorOrPermissionState(
                        title = stringResource(R.string.state_error_title),
                        description = uiState.message,
                        actionLabel = stringResource(R.string.state_retry),
                        onAction = onRetry,
                        modifier = Modifier.padding(top = 48.dp),
                    )
                }

                is InsightsUiState.Ready -> {
                    Text(
                        text = stringResource(R.string.insights_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(top = 8.dp),
                    )

                    if (!uiState.hasAnyData) {
                        EmptyState(
                            icon = Icons.Rounded.AutoGraph,
                            title = stringResource(R.string.insights_empty_title),
                            description = stringResource(R.string.insights_empty_desc),
                            accentColor = palette.water,
                        )
                    }

                    // Weekly Report Card
                    val animThisWeek = rememberCountUpInt(uiState.thisWeekSteps)
                    val changeColor = if (uiState.isPositiveChange) palette.success else palette.heart
                    val changeText = "${if (uiState.isPositiveChange) "+" else "-"}${abs(uiState.weekChangePercent)}%"

                    PulseCard(contentPadding = PaddingValues(20.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.insights_weekly_report),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = changeColor.copy(alpha = 0.16f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = if (uiState.isPositiveChange) {
                                            Icons.AutoMirrored.Rounded.TrendingUp
                                        } else {
                                            Icons.AutoMirrored.Rounded.TrendingDown
                                        },
                                        contentDescription = null,
                                        tint = changeColor,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = changeText,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = changeColor,
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = HealthMetricsCalculator.formatInteger(animThisWeek),
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.insights_vs_last_week, changeText),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.mutedText,
                        )
                    }

                    // Sleep Section Card
                    PulseCard(contentPadding = PaddingValues(20.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.insights_sleep_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = String.format(
                                        Locale.getDefault(),
                                        stringResource(R.string.today_sleep_hours_fmt),
                                        uiState.lastNightSleepHours,
                                    ),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = palette.sleep,
                                )
                                Text(
                                    text = stringResource(R.string.insights_sleep_quality),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.mutedText,
                                )
                            }

                            ProgressRing(
                                progress = uiState.sleepQualityScore / 100f,
                                size = 76.dp,
                                strokeWidth = 8.dp,
                                startColor = palette.sleep,
                                endColor = palette.sleep.copy(alpha = 0.7f),
                            ) {
                                Text(
                                    text = "${uiState.sleepQualityScore}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        BarChart(
                            entries = uiState.sleepChartEntries,
                            goalValue = uiState.sleepGoalHours,
                            height = 140.dp,
                            startColor = palette.sleep,
                            endColor = palette.sleep.copy(alpha = 0.75f),
                            goalLabel = String.format(
                                Locale.getDefault(),
                                stringResource(R.string.today_sleep_goal_fmt),
                                uiState.sleepGoalHours,
                            ),
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        PulseButton(
                            onClick = { showSleepDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.sleep,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("insights_log_sleep_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bedtime,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.insights_log_sleep),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }

                    // Hydration 7-Day Section
                    PulseCard(contentPadding = PaddingValues(20.dp)) {
                        Text(
                            text = stringResource(R.string.insights_hydration_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        BarChart(
                            entries = uiState.waterChartEntries,
                            goalValue = uiState.waterGoalChartValue,
                            height = 140.dp,
                            startColor = palette.water,
                            endColor = palette.water.copy(alpha = 0.75f),
                        )
                    }

                    // Achievements Grid (2 columns)
                    Text(
                        text = stringResource(R.string.insights_achievements_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(top = 4.dp),
                    )

                    val badgeRows = uiState.badges.chunked(2)
                    badgeRows.forEach { rowBadges ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            rowBadges.forEach { badge ->
                                AchievementBadgeCard(
                                    badge = badge,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (rowBadges.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }

    if (showSleepDialog) {
        SleepLogDialog(
            onDismiss = { showSleepDialog = false },
            onSave = { bedH, bedM, wakeH, wakeM ->
                onSaveSleep(bedH, bedM, wakeH, wakeM)
                showSleepDialog = false
            },
        )
    }
}

@Composable
private fun AchievementBadgeCard(
    badge: AchievementBadge,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPulsePalette.current
    val (icon, accent) = badgeIconAndColor(badge.type)

    PulseCard(
        modifier = modifier.alpha(if (badge.unlocked) 1f else 0.55f),
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        if (badge.unlocked) accent.copy(alpha = 0.18f) else palette.cardElevated,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = stringResource(badge.titleRes),
                    tint = if (badge.unlocked) accent else palette.mutedText,
                    modifier = Modifier.size(24.dp),
                )
            }

            if (!badge.unlocked) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = palette.mutedText,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = stringResource(badge.titleRes),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(badge.descRes),
            style = MaterialTheme.typography.bodySmall,
            color = palette.mutedText,
        )
    }
}

@Composable
private fun badgeIconAndColor(type: BadgeType): Pair<ImageVector, Color> {
    val palette = LocalPulsePalette.current
    return when (type) {
        BadgeType.FIRST_5K -> Icons.Rounded.EmojiEvents to palette.stepsEnd
        BadgeType.TEN_K -> Icons.Rounded.MilitaryTech to palette.stepsStart
        BadgeType.STREAK_7 -> Icons.Rounded.LocalFireDepartment to palette.calories
        BadgeType.HYDRATION_HERO -> Icons.Rounded.WaterDrop to palette.water
        BadgeType.SLEEP_CHAMP -> Icons.Rounded.NightsStay to palette.sleep
        BadgeType.CENTURY_CLUB -> Icons.Rounded.AutoGraph to palette.success
    }
}

@Preview(showBackground = true)
@Composable
private fun InsightsLightPreview() {
    PulseTheme(themeMode = ThemeMode.LIGHT) {
        InsightsScreen(
            uiState = InsightsUiState.Ready(
                thisWeekSteps = 54200,
                lastWeekSteps = 48100,
                weekChangePercent = 13,
                isPositiveChange = true,
                lastNightSleepHours = 7.5f,
                sleepQualityScore = 88,
                sleepGoalHours = 8f,
                sleepChartEntries = listOf(
                    BarChartEntry("Mon", 7.0f, "7.0 hrs"),
                    BarChartEntry("Tue", 8.0f, "8.0 hrs"),
                    BarChartEntry("Wed", 6.5f, "6.5 hrs"),
                    BarChartEntry("Thu", 7.8f, "7.8 hrs"),
                    BarChartEntry("Fri", 7.2f, "7.2 hrs"),
                    BarChartEntry("Sat", 8.4f, "8.4 hrs"),
                    BarChartEntry("Sun", 7.5f, "7.5 hrs"),
                ),
                waterChartEntries = listOf(
                    BarChartEntry("Mon", 2000f, "2,000 ml"),
                    BarChartEntry("Tue", 2500f, "2,500 ml"),
                    BarChartEntry("Wed", 1750f, "1,750 ml"),
                    BarChartEntry("Thu", 2250f, "2,250 ml"),
                    BarChartEntry("Fri", 2500f, "2,500 ml"),
                    BarChartEntry("Sat", 2750f, "2,750 ml"),
                    BarChartEntry("Sun", 1500f, "1,500 ml"),
                ),
                waterGoalChartValue = 2500f,
                unitSystem = UnitSystem.METRIC,
                badges = listOf(
                    AchievementBadge(BadgeType.FIRST_5K, R.string.badge_first_5k_title, R.string.badge_first_5k_desc, true),
                    AchievementBadge(BadgeType.STREAK_7, R.string.badge_streak_7_title, R.string.badge_streak_7_desc, false),
                ),
                hasAnyData = true,
            ),
            contentPadding = PaddingValues(bottom = 96.dp),
            onSaveSleep = { _, _, _, _ -> },
            onRetry = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun InsightsDarkPreview() {
    PulseTheme(themeMode = ThemeMode.DARK) {
        InsightsScreen(
            uiState = InsightsUiState.Ready(
                thisWeekSteps = 54200,
                lastWeekSteps = 48100,
                weekChangePercent = 13,
                isPositiveChange = true,
                lastNightSleepHours = 7.5f,
                sleepQualityScore = 88,
                sleepGoalHours = 8f,
                sleepChartEntries = emptyList(),
                waterChartEntries = emptyList(),
                waterGoalChartValue = 2500f,
                unitSystem = UnitSystem.METRIC,
                badges = listOf(
                    AchievementBadge(BadgeType.FIRST_5K, R.string.badge_first_5k_title, R.string.badge_first_5k_desc, true),
                    AchievementBadge(BadgeType.HYDRATION_HERO, R.string.badge_hydration_hero_title, R.string.badge_hydration_hero_desc, false),
                ),
                hasAnyData = true,
            ),
            contentPadding = PaddingValues(bottom = 96.dp),
            onSaveSleep = { _, _, _, _ -> },
            onRetry = {},
        )
    }
}
