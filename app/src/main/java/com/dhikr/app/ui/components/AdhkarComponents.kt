package com.dhikr.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dhikr.app.data.AdhkarCatalog
import com.dhikr.app.data.AdhkarGoal
import com.dhikr.app.data.AdhkarItem
import com.dhikr.app.data.AdhkarPeriod
import com.dhikr.app.data.countOptionLabel
import com.dhikr.app.util.ArabicText

/** Pill switcher between أذكار الصباح and أذكار المساء, shared by the page and the goal picker. */
@Composable
fun PeriodSwitcher(
    selected: AdhkarPeriod,
    onSelect: (AdhkarPeriod) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            AdhkarPeriod.entries.forEach { period ->
                val isSelected = period == selected
                val container by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    label = "period_container"
                )
                val content by animateColorAsState(
                    targetValue = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    label = "period_content"
                )
                Surface(
                    onClick = { onSelect(period) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 46.dp)
                        .testTag("period_${period.key}"),
                    shape = RoundedCornerShape(50),
                    color = container,
                    contentColor = content
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (period == AdhkarPeriod.MORNING) {
                                Icons.Rounded.WbSunny
                            } else {
                                Icons.Rounded.NightsStay
                            },
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = period.shortLabel,
                            style = MaterialTheme.typography.labelLarge,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }
                }
            }
        }
    }
}

/**
 * Lets the user pick any adhkar (morning or evening, with its count) as the goal of the counter.
 * Multi-count adhkar such as at-tahleel appear once per allowed count.
 */
@Composable
fun AdhkarGoalPickerDialog(
    linkedId: String?,
    linkedTarget: Int?,
    onDismiss: () -> Unit,
    onSelect: (AdhkarGoal) -> Unit
) {
    var period by rememberSaveable { mutableStateOf(AdhkarPeriod.MORNING) }

    AppDialog(onDismissRequest = onDismiss) {
        DialogHeading(
            icon = Icons.AutoMirrored.Rounded.MenuBook,
            title = "هدف من الأذكار",
            subtitle = "اختر ذكرًا ليكون هدف المسبحة؛ سيُضبط العدد المستهدف تلقائيًا."
        )
        Spacer(Modifier.height(14.dp))
        PeriodSwitcher(selected = period, onSelect = { period = it })
        Spacer(Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            AdhkarCatalog.items(period).forEach { item ->
                item.counts.forEach { count ->
                    GoalRow(
                        item = item,
                        count = count,
                        selected = linkedId == item.id && linkedTarget == count,
                        onClick = { onSelect(AdhkarGoal(item, count)) }
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        TextButton(
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "إلغاء",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun GoalRow(
    item: AdhkarItem,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    val container = if (selected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
    } else {
        Color.Transparent
    }
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("goal_row_${item.id}_$count"),
        shape = RoundedCornerShape(16.dp),
        color = container
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (item.counts.size == 1) item.countLabel else countOptionLabel(count),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            Spacer(Modifier.width(8.dp))
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "الهدف الحالي",
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** "٣ من ٣" style summary for an adhkar goal. */
fun adhkarProgressLabel(count: Int, target: Int?): String =
    if (target != null && target > 0) ArabicText.formatProgress(count, target) else ArabicText.formatNumber(count)
