package com.example.ui.today

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.SensorsOff
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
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
import com.example.ui.components.EmptyState
import com.example.ui.components.ErrorOrPermissionState
import com.example.ui.components.LoadingState
import com.example.ui.components.MultiRing
import com.example.ui.components.PulseButton
import com.example.ui.components.PulseCard
import com.example.ui.components.SleepLogDialog
import com.example.ui.components.StatTile
import com.example.ui.theme.LocalPulsePalette
import com.example.ui.theme.PulseTheme
import com.example.ui.theme.rememberAnimatedProgress
import com.example.ui.theme.rememberCountUpInt
import java.util.Locale

@Composable
fun TodayRoute(
    contentPadding: PaddingValues,
    viewModel: TodayViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        viewModel.refreshPermissionState()
    }

    TodayScreen(
        uiState = uiState,
        contentPadding = contentPadding,
        onGrantPermission = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                permissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
            }
        },
        onAddWater = viewModel::addWater250Ml,
        onAddManualSteps = { viewModel.addManualSteps(500) },
        onSaveSleep = viewModel::logSleep,
        onRetry = viewModel::refreshPermissionState,
    )
}

@Composable
fun TodayScreen(
    uiState: TodayUiState,
    contentPadding: PaddingValues,
    onGrantPermission: () -> Unit,
    onAddWater: () -> Unit,
    onAddManualSteps: () -> Unit,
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
                is TodayUiState.Loading -> {
                    LoadingState(modifier = Modifier.padding(top = 64.dp))
                }

                is TodayUiState.Error -> {
                    ErrorOrPermissionState(
                        title = stringResource(R.string.state_error_title),
                        description = uiState.message,
                        actionLabel = stringResource(R.string.state_retry),
                        onAction = onRetry,
                        modifier = Modifier.padding(top = 48.dp),
                    )
                }

                is TodayUiState.Ready -> {
                    // Header greeting + date
                    Column(modifier = Modifier.padding(top = 8.dp)) {
                        Text(
                            text = uiState.formattedDate,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.mutedText,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(uiState.greetingRes, uiState.userName),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }

                    // Permission prompt if sensor exists and ACTIVITY_RECOGNITION missing
                    if (uiState.hasStepSensor && !uiState.hasActivityPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        ErrorOrPermissionState(
                            icon = Icons.AutoMirrored.Rounded.DirectionsWalk,
                            accentColor = palette.stepsStart,
                            title = stringResource(R.string.today_permission_banner_title),
                            description = stringResource(R.string.today_permission_banner_desc),
                            actionLabel = stringResource(R.string.today_permission_grant),
                            onAction = onGrantPermission,
                        )
                    }

                    // Sensor unavailable fallback banner
                    if (!uiState.hasStepSensor) {
                        PulseCard(
                            containerColor = palette.cardElevated,
                            contentPadding = PaddingValues(16.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SensorsOff,
                                    contentDescription = null,
                                    tint = palette.stepsAmberOrStart(),
                                    modifier = Modifier.size(24.dp),
                                )
                                Text(
                                    text = stringResource(R.string.today_no_sensor_banner),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedButton(
                                onClick = onAddManualSteps,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("today_add_manual_steps_button"),
                            ) {
                                Text(
                                    text = stringResource(R.string.today_add_manual_steps),
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }

                    // Hero Triple Ring Card
                    val animatedSteps = rememberCountUpInt(uiState.steps)
                    val stepsProgress = uiState.steps.toFloat() / uiState.stepGoal.coerceAtLeast(1)
                    val waterProgress = uiState.waterMl.toFloat() / uiState.waterGoalMl.coerceAtLeast(1)
                    val sleepProgress = uiState.sleepMinutes.toFloat() / uiState.sleepGoalMinutes.coerceAtLeast(1)

                    PulseCard(contentPadding = PaddingValues(22.dp)) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            MultiRing(
                                stepsProgress = stepsProgress,
                                waterProgress = waterProgress,
                                sleepProgress = sleepProgress,
                                overallScore = uiState.overallScore,
                                size = 220.dp,
                            )

                            Spacer(modifier = Modifier.height(18.dp))

                            Text(
                                text = HealthMetricsCalculator.formatInteger(animatedSteps),
                                style = MaterialTheme.typography.displayLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "${stringResource(R.string.today_steps_label)} · ${HealthMetricsCalculator.formatInteger(uiState.stepGoal)} goal",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.mutedText,
                            )

                            Spacer(modifier = Modifier.height(18.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                            ) {
                                RingLegendPill(
                                    color = palette.stepsStart,
                                    label = stringResource(R.string.today_steps_label),
                                    percent = "${(stepsProgress.coerceIn(0f, 1f) * 100).toInt()}%",
                                )
                                RingLegendPill(
                                    color = palette.water,
                                    label = stringResource(R.string.today_water_label),
                                    percent = "${(waterProgress.coerceIn(0f, 1f) * 100).toInt()}%",
                                )
                                RingLegendPill(
                                    color = palette.sleep,
                                    label = stringResource(R.string.today_sleep_label),
                                    percent = "${(sleepProgress.coerceIn(0f, 1f) * 100).toInt()}%",
                                )
                            }
                        }
                    }

                    if (uiState.steps == 0 && uiState.waterMl == 0 && uiState.sleepMinutes == 0) {
                        EmptyState(
                            icon = Icons.Rounded.Spa,
                            title = stringResource(R.string.today_empty_title),
                            description = stringResource(R.string.today_empty_desc),
                            accentColor = palette.success,
                        )
                    }

                    // Stat row: Distance, Calories, Active Minutes
                    val animatedCal = rememberCountUpInt(uiState.caloriesKcal)
                    val animatedMin = rememberCountUpInt(uiState.activeMinutes)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        StatTile(
                            icon = Icons.Rounded.Route,
                            accentColor = palette.stepsEnd,
                            value = uiState.distanceValue,
                            unit = uiState.distanceUnit,
                            label = stringResource(R.string.today_distance_label),
                            modifier = Modifier.weight(1f),
                        )
                        StatTile(
                            icon = Icons.Rounded.LocalFireDepartment,
                            accentColor = palette.calories,
                            value = HealthMetricsCalculator.formatInteger(animatedCal),
                            unit = stringResource(R.string.unit_kcal),
                            label = stringResource(R.string.today_calories_label),
                            modifier = Modifier.weight(1f),
                        )
                        StatTile(
                            icon = Icons.Rounded.Bolt,
                            accentColor = palette.heart,
                            value = "$animatedMin",
                            unit = stringResource(R.string.unit_min),
                            label = stringResource(R.string.today_active_min_label),
                            modifier = Modifier.weight(1f),
                        )
                    }

                    // Water Hydration Card
                    PulseCard(contentPadding = PaddingValues(20.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            WaterFillGlass(
                                progress = waterProgress,
                                waterColor = palette.water,
                                trackColor = palette.cardElevated,
                                modifier = Modifier.size(width = 56.dp, height = 74.dp),
                            )

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.today_water_card_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                val currentWaterText = HealthMetricsCalculator.formatWaterAmount(
                                    uiState.waterMl,
                                    uiState.unitSystem,
                                )
                                val goalWaterText = HealthMetricsCalculator.formatWaterAmount(
                                    uiState.waterGoalMl,
                                    uiState.unitSystem,
                                )
                                Text(
                                    text = stringResource(
                                        R.string.today_water_goal_of,
                                        currentWaterText,
                                        goalWaterText,
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.mutedText,
                                )
                            }

                            PulseButton(
                                onClick = onAddWater,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.water,
                                    contentColor = Color.White,
                                ),
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                                modifier = Modifier.testTag("today_add_water_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WaterDrop,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (uiState.unitSystem == UnitSystem.METRIC) {
                                        stringResource(R.string.today_water_add_250)
                                    } else {
                                        stringResource(R.string.today_water_add_8oz)
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }

                    // Sleep Card
                    PulseCard(
                        onClick = { showSleepDialog = true },
                        contentPadding = PaddingValues(20.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(palette.sleep.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bedtime,
                                        contentDescription = stringResource(R.string.today_sleep_card_title),
                                        tint = palette.sleep,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = stringResource(R.string.today_sleep_card_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = String.format(
                                            Locale.getDefault(),
                                            stringResource(R.string.today_sleep_goal_fmt),
                                            uiState.sleepGoalMinutes / 60f,
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.mutedText,
                                    )
                                }
                            }

                            Text(
                                text = String.format(
                                    Locale.getDefault(),
                                    stringResource(R.string.today_sleep_hours_fmt),
                                    uiState.sleepMinutes / 60f,
                                ),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.sleep,
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        SleepBarVisual(
                            progress = sleepProgress,
                            sleepColor = palette.sleep,
                            trackColor = palette.cardElevated,
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = stringResource(R.string.today_sleep_log_cta),
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.sleep,
                        )
                    }

                    // Today's Tip Card
                    PulseCard(
                        containerColor = palette.cardElevated,
                        contentPadding = PaddingValues(18.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(palette.stepsEnd.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lightbulb,
                                    contentDescription = stringResource(R.string.today_tip_title),
                                    tint = palette.stepsEnd,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Column {
                                Text(
                                    text = stringResource(R.string.today_tip_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = stringResource(uiState.dailyTipRes),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.mutedText,
                                )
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
private fun com.example.ui.theme.PulseMetricsPalette.stepsAmberOrStart(): Color = stepsEnd

@Composable
private fun RingLegendPill(
    color: Color,
    label: String,
    percent: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "$label $percent",
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun WaterFillGlass(
    progress: Float,
    waterColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
) {
    val animatedLevel = rememberAnimatedProgress(progress, durationMillis = 700)
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val topInset = w * 0.08f
        val bottomInset = w * 0.18f
        val glassPath = Path().apply {
            moveTo(topInset, 4.dp.toPx())
            lineTo(w - topInset, 4.dp.toPx())
            lineTo(w - bottomInset, h - 4.dp.toPx())
            lineTo(bottomInset, h - 4.dp.toPx())
            close()
        }

        clipPath(glassPath) {
            drawRect(color = trackColor.copy(alpha = 0.6f))
            if (animatedLevel > 0.01f) {
                val fillTop = h - (h * animatedLevel.coerceIn(0f, 1f))
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(waterColor.copy(alpha = 0.78f), waterColor),
                    ),
                    topLeft = Offset(0f, fillTop),
                    size = Size(w, h - fillTop),
                )
            }
        }

        drawPath(
            path = glassPath,
            color = waterColor.copy(alpha = 0.65f),
            style = Stroke(width = 2.5.dp.toPx()),
        )
    }
}

@Composable
private fun SleepBarVisual(
    progress: Float,
    sleepColor: Color,
    trackColor: Color,
) {
    val animated = rememberAnimatedProgress(progress, durationMillis = 750)
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(14.dp),
    ) {
        val radius = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(
            color = trackColor,
            size = size,
            cornerRadius = radius,
        )
        if (animated > 0.01f) {
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    listOf(sleepColor.copy(alpha = 0.75f), sleepColor),
                ),
                size = Size(size.width * animated.coerceIn(0f, 1f), size.height),
                cornerRadius = radius,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun TodayLightPreview() {
    PulseTheme(themeMode = ThemeMode.LIGHT) {
        TodayScreen(
            uiState = TodayUiState.Ready(
                userName = "Maya",
                formattedDate = "Monday, Dec 7",
                greetingRes = R.string.greeting_morning,
                steps = 6420,
                stepGoal = 8000,
                waterMl = 1500,
                waterGoalMl = 2500,
                sleepMinutes = 450,
                sleepGoalMinutes = 480,
                overallScore = 78,
                distanceValue = "4.58",
                distanceUnit = "km",
                caloriesKcal = 257,
                activeMinutes = 64,
                unitSystem = UnitSystem.METRIC,
                hasStepSensor = true,
                hasActivityPermission = true,
                dailyTipRes = R.string.tip_1,
            ),
            contentPadding = PaddingValues(bottom = 96.dp),
            onGrantPermission = {},
            onAddWater = {},
            onAddManualSteps = {},
            onSaveSleep = { _, _, _, _ -> },
            onRetry = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun TodayDarkPreview() {
    PulseTheme(themeMode = ThemeMode.DARK) {
        TodayScreen(
            uiState = TodayUiState.Ready(
                userName = "Maya",
                formattedDate = "Monday, Dec 7",
                greetingRes = R.string.greeting_evening,
                steps = 9120,
                stepGoal = 8000,
                waterMl = 2250,
                waterGoalMl = 2500,
                sleepMinutes = 490,
                sleepGoalMinutes = 480,
                overallScore = 97,
                distanceValue = "6.51",
                distanceUnit = "km",
                caloriesKcal = 365,
                activeMinutes = 91,
                unitSystem = UnitSystem.METRIC,
                hasStepSensor = true,
                hasActivityPermission = true,
                dailyTipRes = R.string.tip_2,
            ),
            contentPadding = PaddingValues(bottom = 96.dp),
            onGrantPermission = {},
            onAddWater = {},
            onAddManualSteps = {},
            onSaveSleep = { _, _, _, _ -> },
            onRetry = {},
        )
    }
}
