package com.example.ui.profile

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.HealthMetricsCalculator
import com.example.data.ThemeMode
import com.example.data.UnitSystem
import com.example.data.UserPreferences
import com.example.ui.components.ErrorOrPermissionState
import com.example.ui.components.LoadingState
import com.example.ui.components.PulseButton
import com.example.ui.components.PulseCard
import com.example.ui.components.SegmentedToggle
import com.example.ui.theme.LocalPulsePalette
import com.example.ui.theme.PulseTheme
import java.util.Locale

@Composable
fun ProfileRoute(
    contentPadding: PaddingValues,
    viewModel: ProfileViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val ready = uiState as? ProfileUiState.Ready ?: return@rememberLauncherForActivityResult
        viewModel.updateNotifications(
            enabled = granted,
            hour = ready.preferences.reminderHour,
            minute = ready.preferences.reminderMinute,
        )
    }

    ProfileScreen(
        uiState = uiState,
        contentPadding = contentPadding,
        onSaveProfile = viewModel::saveProfile,
        onAdjustSteps = viewModel::adjustStepGoal,
        onAdjustWater = viewModel::adjustWaterGoal,
        onAdjustSleep = viewModel::adjustSleepGoal,
        onSelectUnitSystem = viewModel::setUnitSystem,
        onSelectThemeMode = viewModel::setThemeMode,
        onToggleNotifications = { enabled ->
            val ready = uiState as? ProfileUiState.Ready ?: return@ProfileScreen
            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val alreadyGranted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED
                if (!alreadyGranted) {
                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    return@ProfileScreen
                }
            }
            viewModel.updateNotifications(
                enabled = enabled,
                hour = ready.preferences.reminderHour,
                minute = ready.preferences.reminderMinute,
            )
        },
        onUpdateReminderTime = { hour, minute ->
            val ready = uiState as? ProfileUiState.Ready ?: return@ProfileScreen
            viewModel.updateNotifications(
                enabled = ready.preferences.notificationsEnabled,
                hour = hour,
                minute = minute,
            )
        },
        onClearAllData = viewModel::clearAllData,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    uiState: ProfileUiState,
    contentPadding: PaddingValues,
    onSaveProfile: (String, Int, Int, Float) -> Unit,
    onAdjustSteps: (Int) -> Unit,
    onAdjustWater: (Int) -> Unit,
    onAdjustSleep: (Int) -> Unit,
    onSelectUnitSystem: (UnitSystem) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onUpdateReminderTime: (Int, Int) -> Unit,
    onClearAllData: () -> Unit,
) {
    val palette = LocalPulsePalette.current
    var showEditSheet by remember { mutableStateOf(false) }
    var showReminderDialog by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }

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
                is ProfileUiState.Loading -> {
                    LoadingState(modifier = Modifier.padding(top = 64.dp))
                }

                is ProfileUiState.Error -> {
                    ErrorOrPermissionState(
                        title = stringResource(R.string.state_error_title),
                        description = uiState.message,
                        actionLabel = stringResource(R.string.state_retry),
                        onAction = {},
                        modifier = Modifier.padding(top = 48.dp),
                    )
                }

                is ProfileUiState.Ready -> {
                    val prefs = uiState.preferences

                    Text(
                        text = stringResource(R.string.profile_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(top = 8.dp),
                    )

                    // Profile Header Card
                    PulseCard(contentPadding = PaddingValues(20.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(listOf(palette.stepsStart, palette.stepsEnd)),
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = uiState.initials,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                )
                            }

                            Spacer(modifier = Modifier.width(16.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = prefs.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                val ageText = stringResource(R.string.profile_age_fmt, prefs.age)
                                val heightText = HealthMetricsCalculator.formatHeight(prefs.heightCm, prefs.unitSystem)
                                val weightText = HealthMetricsCalculator.formatWeight(prefs.weightKg, prefs.unitSystem)
                                Text(
                                    text = "$ageText · $heightText · $weightText",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.mutedText,
                                )
                            }

                            FilledTonalIconButton(
                                onClick = { showEditSheet = true },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("profile_edit_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = stringResource(R.string.profile_edit),
                                )
                            }
                        }
                    }

                    // Daily Goals Card
                    Text(
                        text = stringResource(R.string.profile_goals_section),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(top = 4.dp),
                    )

                    PulseCard(contentPadding = PaddingValues(18.dp)) {
                        GoalStepperRow(
                            icon = Icons.AutoMirrored.Rounded.DirectionsWalk,
                            accentColor = palette.stepsStart,
                            label = stringResource(R.string.profile_goal_steps),
                            valueText = HealthMetricsCalculator.formatInteger(prefs.stepGoal),
                            onDecrease = { onAdjustSteps(-500) },
                            onIncrease = { onAdjustSteps(500) },
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 12.dp),
                            color = palette.subtleBorder.copy(alpha = 0.5f),
                        )
                        GoalStepperRow(
                            icon = Icons.Rounded.WaterDrop,
                            accentColor = palette.water,
                            label = stringResource(R.string.profile_goal_water),
                            valueText = HealthMetricsCalculator.formatWaterAmount(prefs.waterGoalMl, prefs.unitSystem),
                            onDecrease = { onAdjustWater(-250) },
                            onIncrease = { onAdjustWater(250) },
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 12.dp),
                            color = palette.subtleBorder.copy(alpha = 0.5f),
                        )
                        GoalStepperRow(
                            icon = Icons.Rounded.Bedtime,
                            accentColor = palette.sleep,
                            label = stringResource(R.string.profile_goal_sleep),
                            valueText = String.format(
                                Locale.getDefault(),
                                "%.1f %s",
                                prefs.sleepGoalMinutes / 60f,
                                stringResource(R.string.unit_hrs),
                            ),
                            onDecrease = { onAdjustSleep(-30) },
                            onIncrease = { onAdjustSleep(30) },
                        )
                    }

                    // Preferences Section
                    Text(
                        text = stringResource(R.string.profile_preferences_section),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(top = 4.dp),
                    )

                    PulseCard(contentPadding = PaddingValues(18.dp)) {
                        Text(
                            text = stringResource(R.string.profile_units),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        val metricLabel = stringResource(R.string.units_metric)
                        val imperialLabel = stringResource(R.string.units_imperial)
                        SegmentedToggle(
                            options = UnitSystem.entries,
                            selectedOption = prefs.unitSystem,
                            onOptionSelected = onSelectUnitSystem,
                            labelProvider = { if (it == UnitSystem.METRIC) metricLabel else imperialLabel },
                            testTagPrefix = "profile_units",
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        Text(
                            text = stringResource(R.string.profile_theme),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        val sysLabel = stringResource(R.string.theme_system)
                        val lightLabel = stringResource(R.string.theme_light)
                        val darkLabel = stringResource(R.string.theme_dark)
                        SegmentedToggle(
                            options = ThemeMode.entries,
                            selectedOption = prefs.themeMode,
                            onOptionSelected = onSelectThemeMode,
                            labelProvider = { mode ->
                                when (mode) {
                                    ThemeMode.SYSTEM -> sysLabel
                                    ThemeMode.LIGHT -> lightLabel
                                    ThemeMode.DARK -> darkLabel
                                }
                            },
                            testTagPrefix = "profile_theme",
                        )

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 16.dp),
                            color = palette.subtleBorder.copy(alpha = 0.5f),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = palette.water,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = stringResource(R.string.profile_notifications),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Switch(
                                checked = prefs.notificationsEnabled,
                                onCheckedChange = onToggleNotifications,
                                modifier = Modifier.testTag("profile_notifications_switch"),
                            )
                        }

                        if (prefs.notificationsEnabled) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(palette.cardElevated)
                                    .clickable { showReminderDialog = true }
                                    .padding(horizontal = 14.dp, vertical = 14.dp)
                                    .testTag("profile_reminder_time_row"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = palette.mutedText,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = stringResource(R.string.profile_reminder_time),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                Text(
                                    text = formatClock(prefs.reminderHour, prefs.reminderMinute),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.water,
                                )
                            }
                        }
                    }

                    // Data & About Section
                    Text(
                        text = stringResource(R.string.profile_data_section),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(top = 4.dp),
                    )

                    PulseCard(contentPadding = PaddingValues(18.dp)) {
                        OutlinedButton(
                            onClick = { showClearDialog = true },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = palette.heart,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("profile_clear_data_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteForever,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.profile_clear_data),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 16.dp),
                            color = palette.subtleBorder.copy(alpha = 0.5f),
                        )

                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = stringResource(R.string.profile_about_title),
                                tint = palette.mutedText,
                                modifier = Modifier.size(20.dp),
                            )
                            Column {
                                Text(
                                    text = stringResource(R.string.profile_about_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.profile_about_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.mutedText,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (showEditSheet) {
                        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                        ModalBottomSheet(
                            onDismissRequest = { showEditSheet = false },
                            sheetState = sheetState,
                            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                        ) {
                            EditProfileSheetContent(
                                initialPrefs = prefs,
                                onCancel = { showEditSheet = false },
                                onSave = { name, age, heightCm, weightKg ->
                                    onSaveProfile(name, age, heightCm, weightKg)
                                    showEditSheet = false
                                },
                            )
                        }
                    }

                    if (showReminderDialog) {
                        ReminderTimeDialog(
                            initialHour = prefs.reminderHour,
                            initialMinute = prefs.reminderMinute,
                            onDismiss = { showReminderDialog = false },
                            onSave = { h, m ->
                                onUpdateReminderTime(h, m)
                                showReminderDialog = false
                            },
                        )
                    }

                    if (showClearDialog) {
                        AlertDialog(
                            onDismissRequest = { showClearDialog = false },
                            title = {
                                Text(
                                    text = stringResource(R.string.profile_clear_confirm_title),
                                    style = MaterialTheme.typography.titleLarge,
                                )
                            },
                            text = {
                                Text(
                                    text = stringResource(R.string.profile_clear_confirm_body),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            },
                            confirmButton = {
                                PulseButton(
                                    onClick = {
                                        onClearAllData()
                                        showClearDialog = false
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.heart,
                                        contentColor = Color.White,
                                    ),
                                ) {
                                    Text(stringResource(R.string.profile_clear_confirm_btn))
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showClearDialog = false }) {
                                    Text(stringResource(R.string.profile_cancel))
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GoalStepperRow(
    icon: ImageVector,
    accentColor: Color,
    label: String,
    valueText: String,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
) {
    val palette = LocalPulsePalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedText,
                )
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalIconButton(
                onClick = onDecrease,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = stringResource(R.string.action_decrease),
                )
            }
            FilledTonalIconButton(
                onClick = onIncrease,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.action_increase),
                )
            }
        }
    }
}

@Composable
private fun EditProfileSheetContent(
    initialPrefs: UserPreferences,
    onCancel: () -> Unit,
    onSave: (String, Int, Int, Float) -> Unit,
) {
    var name by remember { mutableStateOf(initialPrefs.name) }
    var age by remember { mutableStateOf(initialPrefs.age.toString()) }
    var height by remember { mutableStateOf(initialPrefs.heightCm.toString()) }
    var weight by remember { mutableStateOf(initialPrefs.weightKg.toInt().toString()) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.profile_edit),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(stringResource(R.string.field_name)) },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth(),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = age,
                onValueChange = { age = it.filter { ch -> ch.isDigit() }.take(3) },
                label = { Text(stringResource(R.string.field_age)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = height,
                onValueChange = { height = it.filter { ch -> ch.isDigit() }.take(3) },
                label = { Text(stringResource(R.string.field_height_cm)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.weight(1f),
            )
        }

        OutlinedTextField(
            value = weight,
            onValueChange = { weight = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5) },
            label = { Text(stringResource(R.string.field_weight_kg)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedButton(
                onClick = onCancel,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
            ) {
                Text(stringResource(R.string.profile_cancel))
            }
            PulseButton(
                onClick = {
                    onSave(
                        name.ifBlank { initialPrefs.name },
                        age.toIntOrNull() ?: initialPrefs.age,
                        height.toIntOrNull() ?: initialPrefs.heightCm,
                        weight.toFloatOrNull() ?: initialPrefs.weightKg,
                    )
                },
                modifier = Modifier.weight(1f),
            ) {
                Text(stringResource(R.string.profile_save))
            }
        }
    }
}

@Composable
private fun ReminderTimeDialog(
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onSave: (Int, Int) -> Unit,
) {
    val palette = LocalPulsePalette.current
    var totalMinutes by remember { mutableIntStateOf(initialHour * 60 + initialMinute) }
    val hour = (totalMinutes / 60) % 24
    val minute = totalMinutes % 60

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(R.string.profile_reminder_time),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = formatClock(hour, minute),
                    style = MaterialTheme.typography.displayMedium,
                    color = palette.water,
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FilledTonalIconButton(
                        onClick = { totalMinutes = (totalMinutes - 30 + 1440) % 1440 },
                        modifier = Modifier.size(52.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = stringResource(R.string.action_decrease),
                        )
                    }
                    FilledTonalIconButton(
                        onClick = { totalMinutes = (totalMinutes + 30) % 1440 },
                        modifier = Modifier.size(52.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.action_increase),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.profile_cancel))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    PulseButton(
                        onClick = { onSave(hour, minute) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.water,
                            contentColor = Color.White,
                        ),
                    ) {
                        Text(stringResource(R.string.profile_save))
                    }
                }
            }
        }
    }
}

private fun formatClock(hour: Int, minute: Int): String {
    val amPm = if (hour < 12) "AM" else "PM"
    val h = when {
        hour == 0 -> 12
        hour > 12 -> hour - 12
        else -> hour
    }
    return String.format(Locale.getDefault(), "%d:%02d %s", h, minute, amPm)
}

@Preview(showBackground = true)
@Composable
private fun ProfileLightPreview() {
    PulseTheme(themeMode = ThemeMode.LIGHT) {
        ProfileScreen(
            uiState = ProfileUiState.Ready(
                preferences = UserPreferences(
                    name = "Maya Lin",
                    age = 27,
                    heightCm = 168,
                    weightKg = 62f,
                    stepGoal = 9000,
                    waterGoalMl = 2500,
                    sleepGoalMinutes = 480,
                ),
                initials = "ML",
            ),
            contentPadding = PaddingValues(bottom = 96.dp),
            onSaveProfile = { _, _, _, _ -> },
            onAdjustSteps = {},
            onAdjustWater = {},
            onAdjustSleep = {},
            onSelectUnitSystem = {},
            onSelectThemeMode = {},
            onToggleNotifications = {},
            onUpdateReminderTime = { _, _ -> },
            onClearAllData = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ProfileDarkPreview() {
    PulseTheme(themeMode = ThemeMode.DARK) {
        ProfileScreen(
            uiState = ProfileUiState.Ready(
                preferences = UserPreferences(
                    name = "Maya Lin",
                    age = 27,
                    heightCm = 168,
                    weightKg = 62f,
                    unitSystem = UnitSystem.IMPERIAL,
                    themeMode = ThemeMode.DARK,
                ),
                initials = "ML",
            ),
            contentPadding = PaddingValues(bottom = 96.dp),
            onSaveProfile = { _, _, _, _ -> },
            onAdjustSteps = {},
            onAdjustWater = {},
            onAdjustSleep = {},
            onSelectUnitSystem = {},
            onSelectThemeMode = {},
            onToggleNotifications = {},
            onUpdateReminderTime = { _, _ -> },
            onClearAllData = {},
        )
    }
}
