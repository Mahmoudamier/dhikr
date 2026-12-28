package com.dhikr.app.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dhikr.app.data.ActiveSessionEntity
import com.dhikr.app.data.AdhkarCatalog
import com.dhikr.app.data.AdhkarGoal
import com.dhikr.app.data.AdhkarItem
import com.dhikr.app.data.AdhkarPeriod
import com.dhikr.app.data.countOptionLabel
import com.dhikr.app.data.goalCountPhrase
import com.dhikr.app.data.goalReached
import com.dhikr.app.data.shareText
import com.dhikr.app.ui.DhikrViewModel
import com.dhikr.app.ui.components.ConfirmDialog
import com.dhikr.app.ui.components.DhikrTopBar
import com.dhikr.app.ui.components.PeriodSwitcher
import com.dhikr.app.ui.theme.Amiri
import com.dhikr.app.ui.theme.Tajawal
import com.dhikr.app.util.ArabicText

/**
 * The adhkar page: the morning and evening wirds in full plus the curated misc library, each with
 * its count, meaning and virtue (and, for the misc library, its occasion, source, grade and a
 * direct link to the narration). "ابدأ العدّ" links the dhikr to the live counter as its goal;
 * open-ended adhkar run the counter without a target. Every card offers copy and share.
 */
@Composable
fun AdhkarScreen(
    viewModel: DhikrViewModel,
    onOpenHome: () -> Unit,
    onMessage: (String) -> Unit
) {
    val active by viewModel.active.collectAsStateWithLifecycle()
    val requestedPeriod by viewModel.requestedPeriod.collectAsStateWithLifecycle()
    var period by rememberSaveable { mutableStateOf(AdhkarPeriod.MORNING) }
    var pendingGoal by remember { mutableStateOf<AdhkarGoal?>(null) }
    val listState = rememberLazyListState()
    // Each section starts from its first dhikr instead of keeping the previous section's offset.
    LaunchedEffect(period) { listState.scrollToItem(0) }
    // A reminder notification asks for a specific wird: select it, then clear the request.
    LaunchedEffect(requestedPeriod) {
        val requested = requestedPeriod
        if (requested != null) {
            period = requested
            viewModel.consumeRequestedPeriod()
        }
    }

    val periodItems = AdhkarCatalog.items(period)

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
                    text = when (period) {
                        AdhkarPeriod.MISCELLANEOUS ->
                            "${ArabicText.formatNumber(periodItems.size)} ذكرًا مختارًا من الكتاب والسنة الصحيحة، مع مصدر كل ذكر ودرجته.\n" +
                                "«ابدأ العدّ» يجعل الذكر هدف المسبحة، وما لا عدد محدد له يُعدّ بلا هدف."
                        else ->
                            "${ArabicText.formatNumber(periodItems.size)} ذكرًا في ورد ${period.shortLabel}.\n" +
                                "«ابدأ العدّ» يجعل الذكر هدف المسبحة."
                    },
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            items(items = periodItems, key = { it.id }) { item ->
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
                    },
                    onMessage = onMessage
                )
            }
        }
    }

    pendingGoal?.let { goal ->
        ConfirmDialog(
            title = "بدء عدّ «${goal.item.title}»؟",
            message = "سيُحفظ تقدّمك الحالي (${ArabicText.formatNumber(active.count)}) في السجل، ثم يبدأ عدّ هذا الذكر من الصفر ${goalCountPhrase(goal.count)}.",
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
    onStart: (Int?) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val uriHandler = LocalUriHandler.current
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

    // Open-ended adhkar (no fixed number in the Sunnah) run the counter without a target.
    val chosenCount: Int? = if (item.hasFixedCount) selectedCount else null
    val willRestart = linked && reached && chosenCount == active.target
    val actionLabel = when {
        willRestart -> "إعادة العدّ"
        linked -> "متابعة العدّ"
        else -> "ابدأ العدّ"
    }

    val copyDhikr: () -> Unit = {
        clipboard.setText(AnnotatedString(item.text))
        onMessage("تم نسخ الذكر")
    }
    val shareDhikr: () -> Unit = {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, item.title)
            putExtra(Intent.EXTRA_TEXT, item.shareText())
        }
        try {
            context.startActivity(Intent.createChooser(send, "مشاركة الذكر"))
        } catch (_: ActivityNotFoundException) {
            onMessage("تعذّرت المشاركة على هذا الجهاز")
        }
    }
    val openSource: () -> Unit = {
        val url = item.sourceUrl
        if (url != null) {
            try {
                uriHandler.openUri(url)
            } catch (_: Exception) {
                onMessage("تعذّر فتح رابط المصدر")
            }
        }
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

            // Misc library entries carry their grading and reference at a glance; tapping opens the
            // original narration. Morning/evening items have no source fields and skip this row.
            if (item.source != null) {
                Spacer(Modifier.height(14.dp))
                SourceSummaryRow(
                    item = item,
                    onClick = openSource,
                    modifier = Modifier.testTag("adhkar_source_${item.id}")
                )
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CardActionButton(
                    icon = Icons.Rounded.ContentCopy,
                    label = "نسخ الذكر",
                    onClick = copyDhikr,
                    modifier = Modifier.weight(1f).testTag("adhkar_copy_${item.id}")
                )
                CardActionButton(
                    icon = Icons.Rounded.Share,
                    label = "مشاركة الذكر",
                    onClick = shareDhikr,
                    modifier = Modifier.weight(1f).testTag("adhkar_share_${item.id}")
                )
            }

            Spacer(Modifier.height(12.dp))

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
                        if (!item.occasion.isNullOrBlank()) {
                            Spacer(Modifier.height(12.dp))
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                            )
                            Spacer(Modifier.height(12.dp))
                            MeaningBlock(label = "الوقت والمناسبة", text = item.occasion)
                        }
                        if (!item.source.isNullOrBlank()) {
                            Spacer(Modifier.height(12.dp))
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                            )
                            Spacer(Modifier.height(12.dp))
                            MeaningBlock(
                                label = "المصدر والدرجة",
                                text = buildString {
                                    append(item.source)
                                    if (!item.grade.isNullOrBlank()) {
                                        append("\nالدرجة: ").append(item.grade)
                                    }
                                }
                            )
                            if (item.sourceUrl != null) {
                                TextButton(
                                    onClick = openSource,
                                    modifier = Modifier
                                        .heightIn(min = 38.dp)
                                        .testTag("adhkar_source_link_${item.id}"),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Link,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "فتح المصدر الأصلي",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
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
                onClick = { onStart(chosenCount) },
                modifier = Modifier.testTag("adhkar_start_${item.id}")
            )
        }
    }
}

/** Grading chip ("صحيح" / "حسن") + reference line + link icon; tapping opens the narration. */
@Composable
private fun SourceSummaryRow(
    item: AdhkarItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GradeChip(grade = item.grade)
            Spacer(Modifier.width(8.dp))
            Text(
                text = item.source.orEmpty(),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Rounded.Link,
                contentDescription = "فتح المصدر",
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

/** Compact badge for the hadith grading; only the first word ("صحيح" or "حسن") is shown. */
@Composable
private fun GradeChip(grade: String?) {
    val text = grade?.trim()?.takeWhile { it.isLetter() }.orEmpty()
    if (text.isBlank()) return
    val excellent = text == "صحيح"
    Surface(
        shape = RoundedCornerShape(50),
        color = if (excellent) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.secondaryContainer
        }
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = Tajawal, fontWeight = FontWeight.Bold),
            color = if (excellent) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSecondaryContainer
            }
        )
    }
}

/** Quiet pill button used for the copy/share actions inside each dhikr card. */
@Composable
private fun CardActionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 40.dp),
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center,
                maxLines = 2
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
