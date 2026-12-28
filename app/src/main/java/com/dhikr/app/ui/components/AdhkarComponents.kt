package com.dhikr.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.dhikr.app.data.AdhkarCatalog
import com.dhikr.app.data.AdhkarGoal
import com.dhikr.app.data.AdhkarItem
import com.dhikr.app.data.AdhkarPeriod
import com.dhikr.app.data.countOptionLabel

/** Pill switcher between the three adhkar sections, shared by the page and the goal picker. */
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
                        .heightIn(min = 48.dp)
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
                            imageVector = when (period) {
                                AdhkarPeriod.MORNING -> Icons.Rounded.WbSunny
                                AdhkarPeriod.EVENING -> Icons.Rounded.NightsStay
                                AdhkarPeriod.MISCELLANEOUS -> Icons.Rounded.CollectionsBookmark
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
 * Lets the user pick any adhkar (morning, evening or misc, with its count) as the goal of the
 * counter. Multi-count adhkar such as at-tahleel appear once per allowed count; open-ended adhkar
 * have no fixed number and therefore no entry here.
 *
 * The heading and the period switcher stay fixed while only the list scrolls, so the cancel action
 * is always visible and the dialog never grows taller than the space above the navigation bar.
 */
@Composable
fun AdhkarGoalPickerDialog(
    linkedId: String?,
    linkedTarget: Int?,
    onDismiss: () -> Unit,
    onSelect: (AdhkarGoal) -> Unit
) {
    var period by rememberSaveable { mutableStateOf(AdhkarPeriod.MORNING) }
    val listState = rememberLazyListState()
    // Switching the wird starts its list from the first dhikr instead of a shared scroll offset.
    LaunchedEffect(period) { listState.scrollToItem(0) }

    val goals = AdhkarCatalog.goals(period)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        // The dialog window spans the whole screen in edge-to-edge mode, so the sheet is capped to
        // most of that height and centred: the list scrolls inside it and "إلغاء" always stays on
        // screen, clear of the navigation bar and the status bar.
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            val maxSheetHeight = maxHeight * 0.86f
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 500.dp)
                    .heightIn(max = maxSheetHeight),
                shape = RoundedCornerShape(30.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shadowElevation = 16.dp
            ) {
                Column(modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 10.dp)) {
                    DialogHeading(
                        icon = Icons.AutoMirrored.Rounded.MenuBook,
                        title = "هدف من الأذكار",
                        subtitle = "اختر ذكرًا من الأقسام الثلاثة؛ سيُضبط العدد المستهدف تلقائيًا."
                    )
                    Spacer(Modifier.height(14.dp))
                    PeriodSwitcher(selected = period, onSelect = { period = it })
                    Spacer(Modifier.height(12.dp))

                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .testTag("goal_list"),
                        contentPadding = PaddingValues(vertical = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(items = goals, key = { "${it.item.id}_${it.count}" }) { goal ->
                            val count = goal.count ?: return@items
                            GoalRow(
                                item = goal.item,
                                count = count,
                                selected = linkedId == goal.item.id && linkedTarget == count,
                                onClick = { onSelect(AdhkarGoal(goal.item, count)) }
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))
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
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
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
