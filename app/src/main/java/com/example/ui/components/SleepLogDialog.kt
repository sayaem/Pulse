package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.HealthMetricsCalculator
import com.example.ui.theme.LocalPulsePalette
import java.util.Locale

@Composable
fun SleepLogDialog(
    onDismiss: () -> Unit,
    onSave: (bedHour: Int, bedMinute: Int, wakeHour: Int, wakeMinute: Int) -> Unit,
    initialBedHour: Int = 23,
    initialBedMinute: Int = 0,
    initialWakeHour: Int = 7,
    initialWakeMinute: Int = 0,
) {
    val palette = LocalPulsePalette.current
    var bedMinutes by remember { mutableIntStateOf(initialBedHour * 60 + initialBedMinute) }
    var wakeMinutes by remember { mutableIntStateOf(initialWakeHour * 60 + initialWakeMinute) }

    val bedH = (bedMinutes / 60) % 24
    val bedM = bedMinutes % 60
    val wakeH = (wakeMinutes / 60) % 24
    val wakeM = wakeMinutes % 60
    val durationMin = HealthMetricsCalculator.computeDurationMinutes(bedH, bedM, wakeH, wakeM)
    val durationHours = durationMin / 60
    val durationRemMin = durationMin % 60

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
            ) {
                Text(
                    text = stringResource(R.string.insights_log_sleep),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "${durationHours}h ${String.format(Locale.getDefault(), "%02d", durationRemMin)}m",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.sleep,
                )

                Spacer(modifier = Modifier.height(18.dp))

                TimeStepperRow(
                    icon = Icons.Rounded.Bedtime,
                    accentColor = palette.sleep,
                    label = stringResource(R.string.insights_bedtime),
                    timeText = formatTime24(bedH, bedM),
                    onDecrease = { bedMinutes = (bedMinutes - 15 + 1440) % 1440 },
                    onIncrease = { bedMinutes = (bedMinutes + 15) % 1440 },
                )

                Spacer(modifier = Modifier.height(14.dp))

                TimeStepperRow(
                    icon = Icons.Rounded.WbSunny,
                    accentColor = palette.stepsEnd,
                    label = stringResource(R.string.insights_wake_time),
                    timeText = formatTime24(wakeH, wakeM),
                    onDecrease = { wakeMinutes = (wakeMinutes - 15 + 1440) % 1440 },
                    onIncrease = { wakeMinutes = (wakeMinutes + 15) % 1440 },
                )

                Spacer(modifier = Modifier.height(22.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(
                            text = stringResource(R.string.profile_cancel),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    PulseButton(
                        onClick = { onSave(bedH, bedM, wakeH, wakeM) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.sleep,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier.testTag("sleep_dialog_save_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.insights_save_sleep),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TimeStepperRow(
    icon: ImageVector,
    accentColor: Color,
    label: String,
    timeText: String,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
) {
    val palette = LocalPulsePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(palette.cardElevated)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accentColor,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedText,
                )
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilledTonalIconButton(
                onClick = onDecrease,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = stringResource(R.string.action_decrease),
                )
            }
            FilledTonalIconButton(
                onClick = onIncrease,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.action_increase),
                )
            }
        }
    }
}

private fun formatTime24(hour: Int, minute: Int): String {
    val amPm = if (hour < 12) "AM" else "PM"
    val displayHour = when {
        hour == 0 -> 12
        hour > 12 -> hour - 12
        else -> hour
    }
    return String.format(Locale.getDefault(), "%d:%02d %s", displayHour, minute, amPm)
}
