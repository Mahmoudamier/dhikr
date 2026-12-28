package com.dhikr.app.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dhikr.app.ui.theme.Tajawal
import com.dhikr.app.util.ArabicText

private val QUICK_MINUTES = listOf(0, 15, 30, 45)

/**
 * Arabic, right-to-left time picker used for the daily reminders. It replaces the platform clock
 * dial (which shows Latin digits and AM/PM) with the app's own stepper language: a large Arabic
 * preview, hour and minute steppers, a ص/م toggle and four quick-minute pills for common times.
 */
@Composable
fun ReminderTimePickerDialog(
    title: String,
    subtitle: String,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val initial = initialMinute.coerceIn(0, 1439)
    var hour12 by rememberSaveable { mutableIntStateOf(((initial / 60) % 12).let { if (it == 0) 12 else it }) }
    var minute by rememberSaveable { mutableIntStateOf(initial % 60) }
    var isPm by rememberSaveable { mutableStateOf(initial / 60 >= 12) }

    val hour24 = when {
        isPm && hour12 == 12 -> 12
        isPm -> hour12 + 12
        hour12 == 12 -> 0
        else -> hour12
    }
    val resultMinute = hour24 * 60 + minute

    AppDialog(onDismissRequest = onDismiss) {
        DialogHeading(icon = Icons.Rounded.Schedule, title = title, subtitle = subtitle)
        Spacer(Modifier.height(16.dp))

        // Live preview of the chosen time in the same wording used across Settings.
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        ) {
            Column(
                modifier = Modifier.padding(vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = ArabicText.formatTimeOfDay(resultMinute),
                    modifier = Modifier.testTag("time_preview"),
                    fontFamily = Tajawal,
                    fontWeight = FontWeight.Bold,
                    fontSize = 40.sp,
                    lineHeight = 46.sp,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "التذكير اليومي",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TimeStepper(
                label = "الساعة",
                value = ArabicText.formatNumber(hour12),
                upDescription = "زيادة الساعة",
                downDescription = "إنقاص الساعة",
                upTag = "time_hour_up",
                downTag = "time_hour_down",
                valueTag = "time_hour",
                onUp = { hour12 = if (hour12 == 12) 1 else hour12 + 1 },
                onDown = { hour12 = if (hour12 == 1) 12 else hour12 - 1 },
                modifier = Modifier.weight(1f)
            )
            TimeStepper(
                label = "الدقيقة",
                value = ArabicText.toArabicDigits(minute.toString().padStart(2, '0')),
                upDescription = "زيادة الدقيقة",
                downDescription = "إنقاص الدقيقة",
                upTag = "time_minute_up",
                downTag = "time_minute_down",
                valueTag = "time_minute",
                onUp = { minute = (minute + 1) % 60 },
                onDown = { minute = (minute + 59) % 60 },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(14.dp))

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = !isPm,
                onClick = { isPm = false },
                modifier = Modifier.testTag("time_period_am"),
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                icon = { Icon(Icons.Rounded.WbSunny, contentDescription = null, modifier = Modifier.size(16.dp)) }
            ) {
                Text("صباحًا", style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
            SegmentedButton(
                selected = isPm,
                onClick = { isPm = true },
                modifier = Modifier.testTag("time_period_pm"),
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                icon = { Icon(Icons.Rounded.NightsStay, contentDescription = null, modifier = Modifier.size(16.dp)) }
            ) {
                Text("مساءً", style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
        }

        Spacer(Modifier.height(14.dp))
        Text(
            text = "ضبط سريع للدقائق",
            modifier = Modifier.padding(horizontal = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QUICK_MINUTES.forEach { value ->
                val selected = minute == value
                Surface(
                    onClick = { minute = value },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("time_quick_$value"),
                    shape = RoundedCornerShape(50),
                    color = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    contentColor = if (selected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    border = if (selected) {
                        null
                    } else {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    }
                ) {
                    Text(
                        text = ArabicText.toArabicDigits(value.toString().padStart(2, '0')),
                        modifier = Modifier.padding(vertical = 9.dp),
                        style = MaterialTheme.typography.labelLarge,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(Modifier.height(22.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.weight(1f).height(50.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("إلغاء", style = MaterialTheme.typography.labelLarge)
            }
            Button(
                onClick = { onConfirm(resultMinute) },
                modifier = Modifier.weight(1f).height(50.dp).testTag("time_confirm"),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("اعتماد", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun TimeStepper(
    label: String,
    value: String,
    upDescription: String,
    downDescription: String,
    upTag: String,
    downTag: String,
    valueTag: String,
    onUp: () -> Unit,
    onDown: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        TimeStepButton(
            icon = Icons.Rounded.ExpandLess,
            description = upDescription,
            tag = upTag,
            onClick = onUp
        )
        Text(
            text = value,
            modifier = Modifier
                .padding(vertical = 2.dp)
                .testTag(valueTag),
            fontFamily = Tajawal,
            fontWeight = FontWeight.Bold,
            fontSize = 32.sp,
            lineHeight = 40.sp,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        TimeStepButton(
            icon = Icons.Rounded.ExpandMore,
            description = downDescription,
            tag = downTag,
            onClick = onDown
        )
    }
}

@Composable
private fun TimeStepButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.size(46.dp).testTag(tag),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = description,
                modifier = Modifier.size(22.dp),
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
