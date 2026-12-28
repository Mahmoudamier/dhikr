package com.dhikr.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dhikr.app.data.ActiveSessionEntity
import com.dhikr.app.data.AdhkarCatalog
import com.dhikr.app.data.AdhkarGoal
import com.dhikr.app.data.AdhkarItem
import com.dhikr.app.data.AdhkarPeriod
import com.dhikr.app.data.countOptionLabel
import com.dhikr.app.data.goalReached
import com.dhikr.app.ui.DhikrViewModel
import com.dhikr.app.ui.components.ConfirmDialog
import com.dhikr.app.ui.components.DhikrTopBar
import com.dhikr.app.ui.components.PeriodSwitcher
import com.dhikr.app.ui.theme.Amiri
import com.dhikr.app.ui.theme.Tajawal
import com.dhikr.app.util.ArabicText

/**
 * The adhkar page: morning and evening wirds in full, each with its count, meaning and virtue.
 * "ابدأ العدّ" links the dhikr to the live counter as its goal (title, target, and the dhikr card
 * shown on the home screen).
 */
@Composable
fun AdhkarScreen(
    viewModel: DhikrViewModel,
    onOpenHome: () -> Unit,
    onMessage: (String) -> Unit
) {
    val active by viewModel.active.collectAsStateWithLifecycle()
    var period by rememberSaveable { mutableStateOf(AdhkarPeriod.MORNING) }
    var pendingGoal by remember { mutableStateOf<AdhkarGoal?>(null) }
    val listState = rememberLazyListState()
    // Each wird starts from its first dhikr instead of keeping the other wird's scroll offset.
    LaunchedEffect(period) { listState.scrollToItem(0) }

    val startGoal: (AdhkarGoal) -> Unit = { goal ->
        viewModel.applyDhikrGoal(
            dhikrId = goal.item.id,
            title = goal.item.title,
            description = goal.item.period.title,
            target = goal.count
        ) {
            onMessage("تم ربط الهدف بذكر «${goal.item.title}»")
            onOpenHome()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        DhikrTopBar(title = "الأذكار")
        // Only the period switcher stays pinned; the intro and cards scroll like the other lists.
        PeriodSwitcher(
            selected = period,
            onSelect = { period = it },
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("adhkar_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "intro_${period.key}") {
                Text(
                    text = "${ArabicText.formatNumber(AdhkarCatalog.items(period).size)} ذكرًا في ورد ${period.shortLabel}.\n«ابدأ العدّ» يجعل الذكر هدف المسبحة.",
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            items(items = AdhkarCatalog.items(period), key = { it.id }) { item ->
                AdhkarCard(
                    item = item,
                    active = active,
                    onStart = { count ->
                        val linked = active.dhikrId == item.id
                        val reached = linked && active.goalReached()
                        when {
                            linked && reached && count == active.target -> {
                                viewModel.resetCounter {
                                    onMessage("أُعيد عدّ «${item.title}» من جديد")
                                    onOpenHome()
                                }
                            }
                            linked && count == active.target -> onOpenHome()
                            linked -> startGoal(AdhkarGoal(item, count))
                            active.count > 0 -> pendingGoal = AdhkarGoal(item, count)
                            else -> startGoal(AdhkarGoal(item, count))
                        }
                    }
                )
            }
        }
    }

    pendingGoal?.let { goal ->
        ConfirmDialog(
            title = "بدء عدّ «${goal.item.title}»؟",
            message = "سيُحفظ تقدّمك الحالي (${ArabicText.formatNumber(active.count)}) في السجل، ثم يبدأ عدّ هذا الذكر من الصفر بعدد ${ArabicText.formatNumber(goal.count)}.",
            confirmLabel = "ابدأ العدّ",
            icon = Icons.AutoMirrored.Rounded.MenuBook,
            onConfirm = {
                pendingGoal = null
                startGoal(goal)
            },
            onDismiss = { pendingGoal = null }
        )
    }
}

private val AdhkarTextStyle = TextStyle(
    fontFamily = Amiri,
    fontWeight = FontWeight.Normal,
    fontSize = 21.sp,
    lineHeight = 36.sp,
    letterSpacing = 0.sp
)

@Composable
private fun AdhkarCard(
    item: AdhkarItem,
    active: ActiveSessionEntity,
    onStart: (Int) -> Unit
) {
    val linked = active.dhikrId == item.id
    val reached = linked && active.goalReached()
    var expanded by rememberSaveable(item.id) { mutableStateOf(false) }
    var selectedCount by rememberSaveable(item.id) {
        val currentTarget = active.target
        mutableIntStateOf(
            if (linked && currentTarget != null && currentTarget in item.counts) currentTarget else item.defaultCount
        )
    }
    // Keep the selected count chip in sync when the goal was changed elsewhere (e.g. from home).
    LaunchedEffect(linked, active.target) {
        val target = active.target
        if (linked && target != null && target in item.counts) selectedCount = target
    }

    val willRestart = linked && reached && selectedCount == active.target
    val actionLabel = when {
        willRestart -> "إعادة العدّ"
        linked -> "متابعة العدّ"
        else -> "ابدأ العدّ"
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("adhkar_card_${item.id}"),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (linked) 1.5.dp else 1.dp,
            color = if (linked) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            }
        )
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Surface(
                    shape = CircleShape,
                    color = if (linked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = ArabicText.formatNumber(item.order),
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = Tajawal),
                            color = if (linked) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            }
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Repeat,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = item.countLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                if (linked) {
                    Spacer(Modifier.width(8.dp))
                    LinkedChip(reached = reached)
                }
            }

            Spacer(Modifier.height(14.dp))

            if (item.sections.isEmpty()) {
                Text(
                    text = item.body,
                    style = AdhkarTextStyle,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Start
                )
            } else {
                item.sections.forEachIndexed { index, section ->
                    if (index > 0) Spacer(Modifier.height(12.dp))
                    Text(
                        text = section.title,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = section.text,
                        style = AdhkarTextStyle,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Start
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Surface(
                onClick = { expanded = !expanded },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("adhkar_meaning_${item.id}"),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoStories,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "المعنى والفضل",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "إخفاء المعنى والفضل" else "عرض المعنى والفضل",
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        MeaningBlock(label = "المعنى", text = item.meaning)
                        Spacer(Modifier.height(12.dp))
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                        )
                        Spacer(Modifier.height(12.dp))
                        MeaningBlock(label = "الفضل", text = item.virtue)
                    }
                }
            }

            if (item.counts.size > 1) {
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item.counts.forEach { count ->
                        val isSelected = count == selectedCount
                        Surface(
                            onClick = { selectedCount = count },
                            modifier = Modifier.testTag("adhkar_count_${item.id}_$count"),
                            shape = RoundedCornerShape(50),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            contentColor = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            border = if (isSelected) {
                                null
                            } else {
                                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            }
                        ) {
                            Text(
                                text = countOptionLabel(count),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            AdhkarActionButton(
                label = actionLabel,
                restart = willRestart,
                linked = linked,
                onClick = { onStart(selectedCount) },
                modifier = Modifier.testTag("adhkar_start_${item.id}")
            )
        }
    }
}

/** A quiet block inside the meaning panel: a small gold dot, a strong label and muted body text. */
@Composable
private fun MeaningBlock(label: String, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondary)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
    Spacer(Modifier.height(4.dp))
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/**
 * The card's primary action. Only the dhikr that is currently linked to the counter uses the filled
 * primary button; every other dhikr uses the tonal style so the list stays calm and the active
 * goal stands out at a glance.
 */
@Composable
private fun AdhkarActionButton(
    label: String,
    restart: Boolean,
    linked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val buttonModifier = modifier
        .fillMaxWidth()
        .heightIn(min = 52.dp)
    val shape = RoundedCornerShape(16.dp)
    val contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
    val content: @Composable RowScope.() -> Unit = {
        Icon(
            imageVector = if (restart) Icons.Rounded.RestartAlt else Icons.Rounded.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(19.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center,
            maxLines = 2
        )
    }
    if (linked) {
        Button(
            onClick = onClick,
            modifier = buttonModifier,
            shape = shape,
            contentPadding = contentPadding,
            content = content
        )
    } else {
        // Material's default tonal button uses secondaryContainer (the gold accent); the emerald
        // primaryContainer keeps every action inside the cards on the brand's green scale.
        FilledTonalButton(
            onClick = onClick,
            modifier = buttonModifier,
            shape = shape,
            contentPadding = contentPadding,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ),
            content = content
        )
    }
}

@Composable
private fun LinkedChip(reached: Boolean) {
    val container = if (reached) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer
    val content = if (reached) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }
    Surface(shape = RoundedCornerShape(50), color = container) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (reached) Icons.Rounded.CheckCircle else Icons.Rounded.Flag,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = content
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = if (reached) "تم الهدف" else "قيد العدّ",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = Tajawal, fontWeight = FontWeight.Bold),
                color = content
            )
        }
    }
}
