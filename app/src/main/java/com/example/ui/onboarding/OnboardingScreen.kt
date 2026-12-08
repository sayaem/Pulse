package com.example.ui.onboarding

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.HealthMetricsCalculator
import com.example.data.ThemeMode
import com.example.ui.components.PulseButton
import com.example.ui.components.PulseCard
import com.example.ui.theme.LocalPulsePalette
import com.example.ui.theme.PulseTheme
import kotlinx.coroutines.launch

@Composable
fun OnboardingRoute(
    onFinished: () -> Unit,
    viewModel: OnboardingViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val requiredPermissions = remember {
        buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(Manifest.permission.ACTIVITY_RECOGNITION)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(Unit) {
        val allGranted = requiredPermissions.all { perm ->
            ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
        }
        viewModel.setPermissionsGranted(allGranted)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { results ->
        val granted = requiredPermissions.all { perm ->
            results[perm] == true ||
                ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
        }
        viewModel.setPermissionsGranted(granted)
    }

    OnboardingScreen(
        uiState = uiState,
        onNameChange = viewModel::updateName,
        onAgeChange = viewModel::updateAge,
        onHeightChange = viewModel::updateHeight,
        onWeightChange = viewModel::updateWeight,
        onStepGoalChange = viewModel::updateStepGoal,
        onRequestPermissions = {
            if (requiredPermissions.isNotEmpty()) {
                permissionLauncher.launch(requiredPermissions.toTypedArray())
            } else {
                viewModel.setPermissionsGranted(true)
            }
        },
        onComplete = { viewModel.completeOnboarding(onFinished) },
    )
}

@Composable
fun OnboardingScreen(
    uiState: OnboardingUiState,
    onNameChange: (String) -> Unit,
    onAgeChange: (String) -> Unit,
    onHeightChange: (String) -> Unit,
    onWeightChange: (String) -> Unit,
    onStepGoalChange: (Int) -> Unit,
    onRequestPermissions: () -> Unit,
    onComplete: () -> Unit,
) {
    val pagerState = rememberPagerState(pageCount = { 3 })
    val scope = rememberCoroutineScope()
    val palette = LocalPulsePalette.current

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    if (pagerState.currentPage < 2) {
                        TextButton(
                            onClick = { scope.launch { pagerState.animateScrollToPage(2) } },
                            modifier = Modifier.testTag("onboarding_skip_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.onboarding_skip),
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.mutedText,
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.height(48.dp))
                    }
                }

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.weight(1f),
                ) { page ->
                    when (page) {
                        0 -> WelcomePage()
                        1 -> PermissionPage(
                            permissionsGranted = uiState.permissionsGranted,
                            onRequestPermissions = onRequestPermissions,
                        )
                        else -> SetupPage(
                            uiState = uiState,
                            onNameChange = onNameChange,
                            onAgeChange = onAgeChange,
                            onHeightChange = onHeightChange,
                            onWeightChange = onWeightChange,
                            onStepGoalChange = onStepGoalChange,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Dot indicator
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(3) { index ->
                        val selected = pagerState.currentPage == index
                        val width by animateDpAsState(
                            targetValue = if (selected) 28.dp else 8.dp,
                            label = "dotWidth",
                        )
                        val color by animateColorAsState(
                            targetValue = if (selected) MaterialTheme.colorScheme.primary else palette.subtleBorder,
                            label = "dotColor",
                        )
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .height(8.dp)
                                .width(width)
                                .clip(CircleShape)
                                .background(color),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                if (pagerState.currentPage < 2) {
                    PulseButton(
                        onClick = {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("onboarding_next_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.onboarding_next),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                } else {
                    PulseButton(
                        onClick = onComplete,
                        enabled = !uiState.isSaving,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("onboarding_finish_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.onboarding_get_started),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomePage() {
    val palette = LocalPulsePalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        // Custom Canvas hero emblem
        Box(
            modifier = Modifier.size(168.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 14.dp.toPx()
                drawArc(
                    brush = Brush.linearGradient(listOf(palette.stepsStart, palette.stepsEnd)),
                    startAngle = -140f,
                    sweepAngle = 290f,
                    useCenter = false,
                    topLeft = Offset(stroke, stroke),
                    size = Size(size.width - stroke * 2, size.height - stroke * 2),
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
                val innerInset = stroke * 2.4f
                drawArc(
                    color = palette.water,
                    startAngle = 30f,
                    sweepAngle = 240f,
                    useCenter = false,
                    topLeft = Offset(innerInset, innerInset),
                    size = Size(size.width - innerInset * 2, size.height - innerInset * 2),
                    style = Stroke(width = stroke * 0.72f, cap = StrokeCap.Round),
                )

                val midY = size.height / 2f
                val path = Path().apply {
                    moveTo(size.width * 0.24f, midY)
                    lineTo(size.width * 0.38f, midY)
                    lineTo(size.width * 0.45f, midY - size.height * 0.14f)
                    lineTo(size.width * 0.52f, midY + size.height * 0.16f)
                    lineTo(size.width * 0.59f, midY - size.height * 0.08f)
                    lineTo(size.width * 0.65f, midY)
                    lineTo(size.width * 0.76f, midY)
                }
                drawPath(
                    path = path,
                    color = palette.sleep,
                    style = Stroke(
                        width = 4.5.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = stringResource(R.string.onboarding_welcome_title),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = stringResource(R.string.onboarding_welcome_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = palette.mutedText,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(24.dp))

        PulseCard(contentPadding = PaddingValues(18.dp)) {
            FeatureRow(
                icon = Icons.AutoMirrored.Rounded.DirectionsWalk,
                color = palette.stepsStart,
                text = stringResource(R.string.onboarding_welcome_feature_steps),
            )
            Spacer(modifier = Modifier.height(14.dp))
            FeatureRow(
                icon = Icons.Rounded.WaterDrop,
                color = palette.water,
                text = stringResource(R.string.onboarding_welcome_feature_water),
            )
            Spacer(modifier = Modifier.height(14.dp))
            FeatureRow(
                icon = Icons.Rounded.Bedtime,
                color = palette.sleep,
                text = stringResource(R.string.onboarding_welcome_feature_sleep),
            )
        }
    }
}

@Composable
private fun FeatureRow(
    icon: ImageVector,
    color: Color,
    text: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun PermissionPage(
    permissionsGranted: Boolean,
    onRequestPermissions: () -> Unit,
) {
    val palette = LocalPulsePalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.onboarding_perm_title),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.onboarding_perm_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = palette.mutedText,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(24.dp))

        PulseCard(contentPadding = PaddingValues(18.dp)) {
            PermissionInfoRow(
                icon = Icons.AutoMirrored.Rounded.DirectionsWalk,
                color = palette.stepsStart,
                title = stringResource(R.string.onboarding_perm_activity_title),
                description = stringResource(R.string.onboarding_perm_activity_desc),
            )
            Spacer(modifier = Modifier.height(16.dp))
            PermissionInfoRow(
                icon = Icons.Rounded.NotificationsActive,
                color = palette.water,
                title = stringResource(R.string.onboarding_perm_notif_title),
                description = stringResource(R.string.onboarding_perm_notif_desc),
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        PulseButton(
            onClick = onRequestPermissions,
            enabled = !permissionsGranted,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (permissionsGranted) palette.success else palette.water,
                contentColor = Color.White,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("onboarding_allow_permissions_button"),
        ) {
            if (permissionsGranted) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.onboarding_perm_granted),
                    style = MaterialTheme.typography.labelLarge,
                )
            } else {
                Text(
                    text = stringResource(R.string.onboarding_perm_allow),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun PermissionInfoRow(
    icon: ImageVector,
    color: Color,
    title: String,
    description: String,
) {
    val palette = LocalPulsePalette.current
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = color,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = palette.mutedText,
            )
        }
    }
}

@Composable
private fun SetupPage(
    uiState: OnboardingUiState,
    onNameChange: (String) -> Unit,
    onAgeChange: (String) -> Unit,
    onHeightChange: (String) -> Unit,
    onWeightChange: (String) -> Unit,
    onStepGoalChange: (Int) -> Unit,
) {
    val palette = LocalPulsePalette.current
    val goalPresets = listOf(6000, 8000, 10000, 12000)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
    ) {
        Text(
            text = stringResource(R.string.onboarding_setup_title),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.onboarding_setup_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = palette.mutedText,
        )
        Spacer(modifier = Modifier.height(18.dp))

        PulseCard(contentPadding = PaddingValues(18.dp)) {
            OutlinedTextField(
                value = uiState.name,
                onValueChange = onNameChange,
                label = { Text(stringResource(R.string.field_name)) },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_name_input"),
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = uiState.age,
                    onValueChange = onAgeChange,
                    label = { Text(stringResource(R.string.field_age)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("onboarding_age_input"),
                )
                OutlinedTextField(
                    value = uiState.heightCm,
                    onValueChange = onHeightChange,
                    label = { Text(stringResource(R.string.field_height_cm)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("onboarding_height_input"),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = uiState.weightKg,
                onValueChange = onWeightChange,
                label = { Text(stringResource(R.string.field_weight_kg)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_weight_input"),
            )

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = stringResource(R.string.field_step_goal),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                goalPresets.forEach { preset ->
                    val selected = uiState.stepGoal == preset
                    FilterChip(
                        selected = selected,
                        onClick = { onStepGoalChange(preset) },
                        label = {
                            Text(
                                text = HealthMetricsCalculator.formatInteger(preset),
                                style = MaterialTheme.typography.labelMedium,
                            )
                        },
                        shape = RoundedCornerShape(50),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                            selectedLabelColor = MaterialTheme.colorScheme.primary,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun OnboardingLightPreview() {
    PulseTheme(themeMode = ThemeMode.LIGHT) {
        OnboardingScreen(
            uiState = OnboardingUiState(name = "Maya", permissionsGranted = true),
            onNameChange = {},
            onAgeChange = {},
            onHeightChange = {},
            onWeightChange = {},
            onStepGoalChange = {},
            onRequestPermissions = {},
            onComplete = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun OnboardingDarkPreview() {
    PulseTheme(themeMode = ThemeMode.DARK) {
        OnboardingScreen(
            uiState = OnboardingUiState(name = "Maya", permissionsGranted = false),
            onNameChange = {},
            onAgeChange = {},
            onHeightChange = {},
            onWeightChange = {},
            onStepGoalChange = {},
            onRequestPermissions = {},
            onComplete = {},
        )
    }
}
