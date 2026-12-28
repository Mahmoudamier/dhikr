package com.dhikr.app.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dhikr.app.ScreenOffActivity
import com.dhikr.app.data.ActiveSessionEntity
import com.dhikr.app.data.AdhkarCatalog
import com.dhikr.app.data.AdhkarGoal
import com.dhikr.app.data.AdhkarItem
import com.dhikr.app.data.AppSettings
import com.dhikr.app.data.countOptionLabel
import com.dhikr.app.data.goalCountPhrase
import com.dhikr.app.data.goalReached
import com.dhikr.app.data.hasTarget
import com.dhikr.app.data.progressFraction
import com.dhikr.app.share.ShareCardData
import com.dhikr.app.ui.DhikrViewModel
import com.dhikr.app.ui.components.AdhkarGoalPickerDialog
import com.dhikr.app.ui.components.ConfirmDialog
import com.dhikr.app.ui.components.EditDetailsDialog
import com.dhikr.app.ui.components.SaveSessionDialog
import com.dhikr.app.ui.components.ShareCardDialog
import com.dhikr.app.ui.components.TargetPickerDialog
import com.dhikr.app.ui.components.TasbeehTapArea
import com.dhikr.app.ui.theme.Amiri
import com.dhikr.app.ui.theme.Tajawal
import com.dhikr.app.util.ArabicText
import com.dhikr.app.util.HijriDate
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: DhikrViewModel,
    isDark: Boolean,
    onMessage: (String) -> Unit
) {
    val active by viewModel.active.collectAsStateWithLifecycle()
    val settingsState by viewModel.settings.collectAsStateWithLifecycle()
    val settings = settingsState ?: return
    val context = LocalContext.current

    var showTargetPicker by rememberSaveable { mutableStateOf(false) }
    var showSaveDialog by rememberSaveable { mutableStateOf(false) }
    var showResetConfirm by rememberSaveable { mutableStateOf(false) }
    var showNewConfirm by rememberSaveable { mutableStateOf(false) }
    var showEditTitle by rememberSaveable { mutableStateOf(false) }
    var showScreenOffInfo by rememberSaveable { mutableStateOf(false) }
    var showShare by rememberSaveable { mutableStateOf(false) }
    var menuExpanded by rememberSaveable { mutableStateOf(false) }
    var showGoalFromAdhkar by rememberSaveable { mutableStateOf(false) }
    var pendingDhikrId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingDhikrCount by rememberSaveable { mutableStateOf<Int?>(null) }

    val goalReached = active.goalReached()
    val linkedDhikr = AdhkarCatalog.byId(active.dhikrId)
    // The linked dhikr text is collapsed by default; expanding it turns the column scrollable so
    // long texts stay fully readable without squeezing the tap area away.
    var dhikrExpanded by rememberSaveable(linkedDhikr?.id) { mutableStateOf(false) }
    val homeScroll = rememberScrollState()
    LaunchedEffect(dhikrExpanded) {
        if (!dhikrExpanded) homeScroll.scrollTo(0)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surfaceContainerLow
                    )
                )
            )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                // No wordmark here: the home screen stays calm, with only the two actions on the
                // leading side (the end side in RTL) and the tasbeeh as the single focal point.
                title = {},
                actions = {
                    FilledTonalButton(
                        onClick = { showScreenOffInfo = true },
                        modifier = Modifier.height(38.dp),
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                    ) {
                        Icon(Icons.Rounded.Bedtime, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("وضع الذكر", style = MaterialTheme.typography.labelMedium)
                    }
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "المزيد من الخيارات")
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("تعديل عنوان الذكر", style = MaterialTheme.typography.bodyLarge) },
                                leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    showEditTitle = true
                                }
                            )
                            if (active.count > 0) {
                                DropdownMenuItem(
                                    text = { Text("مشاركة الإنجاز", style = MaterialTheme.typography.bodyLarge) },
                                    leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                                    onClick = {
                                        menuExpanded = false
                                        showShare = true
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("بدء ذكر جديد", style = MaterialTheme.typography.bodyLarge) },
                                leadingIcon = { Icon(Icons.Rounded.AddCircleOutline, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    val hasAnything = active.count > 0 || active.linkedSessionId != null ||
                                        active.title.isNotBlank() || active.description.isNotBlank()
                                    if (hasAnything) {
                                        showNewConfirm = true
                                    } else {
                                        viewModel.startNewSession(settings.defaultTarget) {
                                            onMessage("بدأ ذكر جديد")
                                        }
                                    }
                                }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent
                )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (dhikrExpanded) Modifier.verticalScroll(homeScroll) else Modifier)
                    .padding(horizontal = 20.dp)
            ) {
                // Optional title + description (hidden by default, controlled independently)
                AnimatedVisibility(
                    visible = settings.showTitle,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    TitleHeader(active = active, onClick = { showEditTitle = true })
                }

                // Optional Hijri date (hidden by default)
                AnimatedVisibility(
                    visible = settings.showHijriDate,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        HijriDatePill(offsetDays = settings.hijriOffsetDays)
                        Spacer(Modifier.height(6.dp))
                    }
                }

                // Linked adhkar card (only while the counter counts one of the adhkar)
                if (linkedDhikr != null) {
                    LinkedDhikrCard(
                        item = linkedDhikr,
                        active = active,
                        expanded = dhikrExpanded,
                        onToggle = { dhikrExpanded = !dhikrExpanded },
                        onNavigate = { target ->
                            viewModel.applyDhikrGoal(
                                dhikrId = target.id,
                                title = target.title,
                                description = target.period.title,
                                target = target.counts.firstOrNull()
                            ) {
                                onMessage("تم ربط الهدف بذكر «${target.title}»")
                            }
                        }
                    )
                    Spacer(Modifier.height(8.dp))
                }

                // The entire remaining area counts on tap, not only the circle.
                TasbeehTapArea(
                    theme = settings.tasbeehTheme,
                    count = active.count,
                    target = active.target,
                    isDark = isDark,
                    modifier = if (dhikrExpanded) {
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 260.dp)
                            .padding(vertical = 4.dp)
                    } else {
                        Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(vertical = 4.dp)
                    },
                    showHint = active.count == 0,
                    onTap = { viewModel.handleTap(settings) }
                )

                AnimatedVisibility(
                    visible = goalReached,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    GoalBanner(onShare = { showShare = true })
                }

                if (goalReached) Spacer(Modifier.height(12.dp))

                if (active.hasTarget()) {
                    ProgressSection(active = active)
                    Spacer(Modifier.height(14.dp))
                }

                HomeActionRow(
                    active = active,
                    onReset = { showResetConfirm = true },
                    onTarget = { showTargetPicker = true },
                    onSave = { showSaveDialog = true }
                )
                Spacer(Modifier.height(14.dp))
            }
        }
    }

    if (showTargetPicker) {
        TargetPickerDialog(
            currentTarget = active.target,
            onDismiss = { showTargetPicker = false },
            onConfirm = { target ->
                showTargetPicker = false
                viewModel.updateTarget(target)
                onMessage(
                    if (target == null) "تم إلغاء العدد المستهدف"
                    else "تم تحديد الهدف: ${ArabicText.formatNumber(target)}"
                )
            },
            linkedDhikrTitle = linkedDhikr?.title,
            onPickFromAdhkar = {
                showTargetPicker = false
                showGoalFromAdhkar = true
            }
        )
    }

    if (showGoalFromAdhkar) {
        AdhkarGoalPickerDialog(
            linkedId = active.dhikrId,
            linkedTarget = active.target,
            onDismiss = { showGoalFromAdhkar = false },
            onSelect = { goal ->
                showGoalFromAdhkar = false
                if (active.count > 0 && active.dhikrId != goal.item.id) {
                    // Switching to a different dhikr starts from zero; confirm so progress is kept.
                    pendingDhikrId = goal.item.id
                    pendingDhikrCount = goal.count
                } else {
                    viewModel.applyDhikrGoal(
                        dhikrId = goal.item.id,
                        title = goal.item.title,
                        description = goal.item.period.title,
                        target = goal.count
                    ) {
                        onMessage("تم ربط الهدف بذكر «${goal.item.title}»")
                    }
                }
            }
        )
    }

    val pendingGoal = AdhkarCatalog.byId(pendingDhikrId)?.let { item ->
        pendingDhikrCount?.let { count -> AdhkarGoal(item, count) }
    }
    if (pendingGoal != null) {
        ConfirmDialog(
            title = "بدء عدّ «${pendingGoal.item.title}»؟",
            message = "سيُحفظ تقدّمك الحالي (${ArabicText.formatNumber(active.count)}) في السجل، ثم يبدأ عدّ هذا الذكر من الصفر ${goalCountPhrase(pendingGoal.count)}.",
            confirmLabel = "ابدأ العدّ",
            icon = Icons.AutoMirrored.Rounded.MenuBook,
            onConfirm = {
                pendingDhikrId = null
                pendingDhikrCount = null
                viewModel.applyDhikrGoal(
                    dhikrId = pendingGoal.item.id,
                    title = pendingGoal.item.title,
                    description = pendingGoal.item.period.title,
                    target = pendingGoal.count
                ) {
                    onMessage("تم ربط الهدف بذكر «${pendingGoal.item.title}»")
                }
            },
            onDismiss = {
                pendingDhikrId = null
                pendingDhikrCount = null
            }
        )
    }

    if (showSaveDialog) {
        val wasLinked = active.linkedSessionId != null
        SaveSessionDialog(
            initialTitle = active.title,
            initialDescription = active.description,
            count = active.count,
            target = active.target,
            isLinked = wasLinked,
            onDismiss = { showSaveDialog = false },
            onSave = { title, description, asNew ->
                showSaveDialog = false
                viewModel.saveSession(title, description, asNew) { id ->
                    when {
                        id == 0L -> onMessage("تعذّر حفظ الجلسة، حاول مرة أخرى")
                        asNew -> onMessage("تم حفظ الذكر كجلسة جديدة في السجل")
                        wasLinked -> onMessage("تم تحديث الجلسة المحفوظة")
                        else -> onMessage("تم حفظ الذكر في السجل")
                    }
                }
            }
        )
    }

    if (showResetConfirm) {
        val savedTitle = active.title.ifBlank { "ذكر بلا عنوان" }
        ConfirmDialog(
            title = "تصفير العداد؟",
            message = if (active.linkedSessionId != null) {
                "سيُعاد العداد إلى الصفر لبدء جلسة جديدة. الجلسة المحفوظة «$savedTitle» ستبقى في السجل دون أي تغيير."
            } else {
                "سيُعاد العداد إلى الصفر. يمكنك مواصلة الذكر بعد ذلك."
            },
            confirmLabel = "تصفير",
            icon = Icons.Rounded.RestartAlt,
            onConfirm = {
                showResetConfirm = false
                viewModel.resetCounter { onMessage("تم تصفير العداد") }
            },
            onDismiss = { showResetConfirm = false }
        )
    }

    if (showNewConfirm) {
        ConfirmDialog(
            title = "بدء ذكر جديد؟",
            message = when {
                active.count > 0 && active.linkedSessionId == null ->
                    "سيُحفظ الذكر الجاري تلقائيًا في السجل، ثم يبدأ ذكر جديد بعداد صفر وعنوان فارغ."
                active.linkedSessionId != null ->
                    "سيبدأ ذكر جديد بعداد صفر وعنوان فارغ. الجلسات المحفوظة في السجل لن تتأثر."
                else ->
                    "سيبدأ ذكر جديد بعداد صفر وعنوان فارغ."
            },
            confirmLabel = "بدء ذكر جديد",
            icon = Icons.Rounded.AddCircleOutline,
            onConfirm = {
                showNewConfirm = false
                viewModel.startNewSession(settings.defaultTarget) { onMessage("بدأ ذكر جديد") }
            },
            onDismiss = { showNewConfirm = false }
        )
    }

    if (showEditTitle) {
        EditDetailsDialog(
            heading = "عنوان الذكر",
            subtitle = "يظهر أعلى المسبحة عند تفعيل «إظهار عنوان الذكر» من الإعدادات.",
            initialTitle = active.title,
            initialDescription = active.description,
            confirmLabel = "حفظ",
            onDismiss = { showEditTitle = false },
            onConfirm = { title, description ->
                showEditTitle = false
                viewModel.updateActiveDetails(title, description) {
                    onMessage("تم تحديث عنوان الذكر")
                }
            }
        )
    }

    if (showScreenOffInfo) {
        ConfirmDialog(
            title = "وضع الذكر — الشاشة السوداء",
            message = "استمر في الذكر دون النظر إلى الشاشة. ستتحول الشاشة إلى الأسود بأقل سطوع ممكن، ويمكنك الضغط في أي مكان لزيادة العداد.\n\nملاحظة تقنية: الشاشة تبقى مضاءة فعليًا بسطوع منخفض جدًا حتى تستقبل اللمسات، لذا يُفضّل استخدام هذا الوضع لفترات محدودة لتوفير البطارية.",
            confirmLabel = "تفعيل الوضع",
            icon = Icons.Rounded.Bedtime,
            onConfirm = {
                showScreenOffInfo = false
                context.startActivity(Intent(context, ScreenOffActivity::class.java))
            },
            onDismiss = { showScreenOffInfo = false }
        )
    }

    if (showShare && active.count > 0) {
        ShareCardDialog(
            data = ShareCardData(
                title = active.title,
                description = active.description,
                count = active.count,
                target = active.target,
                timestamp = active.lastActivityAt.takeIf { it > 0L } ?: System.currentTimeMillis(),
                theme = settings.tasbeehTheme,
                isDark = isDark
            ),
            onDismiss = { showShare = false },
            onMessage = onMessage
        )
    }
}

@Composable
private fun TitleHeader(active: ActiveSessionEntity, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClickLabel = "تعديل عنوان الذكر", onClick = onClick)
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (active.title.isBlank()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "أضف عنوانًا للذكر",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        } else {
            // The title itself sits exactly on the screen's centre axis: symmetric horizontal padding
            // reserves room for the edit pencil, which stays pinned to the end (left in RTL).
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 26.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = active.title,
                    modifier = Modifier.testTag("home_title"),
                    fontFamily = Amiri,
                    fontWeight = FontWeight.Bold,
                    fontSize = 25.sp,
                    lineHeight = 34.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "تعديل العنوان",
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(15.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                )
            }
        }
        if (active.description.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = active.description,
                modifier = Modifier.padding(horizontal = 8.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun HijriDatePill(offsetDays: Int) {
    val info by produceState(initialValue = HijriDate.today(offsetDays), key1 = offsetDays) {
        while (true) {
            value = HijriDate.today(offsetDays)
            delay(60_000L)
        }
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.CalendarMonth,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
                tint = MaterialTheme.colorScheme.secondary
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = HijriDate.format(info),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun GoalBanner(onShare: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.secondaryContainer
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "بلغت الهدف",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "يمكنك مواصلة الذكر أو مشاركة إنجازك وحفظه.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.82f)
                )
            }
            Spacer(Modifier.width(8.dp))
            FilledTonalButton(
                onClick = onShare,
                modifier = Modifier.height(38.dp),
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text("مشاركة", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun ProgressSection(active: ActiveSessionEntity) {
    val target = active.target ?: return
    val completed = active.goalReached()
    val shownCount = minOf(active.count, target)
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = if (completed) "تم بلوغ الهدف" else "التقدم نحو الهدف",
                style = MaterialTheme.typography.labelMedium,
                color = if (completed) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = ArabicText.formatProgress(shownCount, target),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(Modifier.height(7.dp))
        LinearProgressIndicator(
            progress = { active.progressFraction() },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(50)),
            color = if (completed) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
        )
        if (active.count > target) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "واصلت بعد الهدف بـ ${ArabicText.formatNumber(active.count - target)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun HomeActionRow(
    active: ActiveSessionEntity,
    onReset: () -> Unit,
    onTarget: () -> Unit,
    onSave: () -> Unit
) {
    val targetLabel = when (val target = active.target) {
        null -> "بلا هدف"
        1000 -> "الهدف ١٬٠٠٠"
        else -> "الهدف ${ArabicText.formatNumber(target)}"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            // Equal height for all three buttons: when a larger system font makes a label wrap
            // onto two lines, the row grows and the shorter buttons stretch to match.
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HomeActionButton(
            icon = Icons.Rounded.Refresh,
            label = "تصفير",
            onClick = onReset,
            enabled = active.count > 0,
            modifier = Modifier.weight(1f).fillMaxHeight().testTag("home_action_reset")
        )
        HomeActionButton(
            icon = Icons.Rounded.Flag,
            label = targetLabel,
            onClick = onTarget,
            modifier = Modifier.weight(1f).fillMaxHeight().testTag("home_action_target")
        )
        HomeActionButton(
            icon = Icons.Rounded.Save,
            label = "حفظ الذكر",
            onClick = onSave,
            enabled = active.count > 0,
            primary = true,
            modifier = Modifier.weight(1f).fillMaxHeight().testTag("home_action_save")
        )
    }
}

@Composable
private fun HomeActionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    primary: Boolean = false
) {
    val container = if (primary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow
    val content = if (primary) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            // Minimum height only: with a large font the label may wrap onto two lines and the
            // button grows instead of cutting the text off.
            .heightIn(min = 54.dp)
            .alpha(if (enabled) 1f else 0.42f),
        shape = RoundedCornerShape(18.dp),
        color = container,
        contentColor = content,
        border = if (primary) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
        }
    }
}

/**
 * Shown on the home screen while the counter is linked to one of the adhkar. Same card language as
 * the rest of the app (26dp corners, active primary border). The name, the section/count line,
 * the dhikr text and the previous/next controls all sit on one centred vertical axis, matching the
 * medallion and the hint below. The text is collapsed to three lines and only offers
 * "عرض النص كاملًا" when it is actually clipped; while expanded the home column scrolls so the
 * full text stays readable.
 */
@Suppress("DEPRECATION") // The app is RTL-only: plain left/right arrows are intended (no auto-mirroring).
@Composable
private fun LinkedDhikrCard(
    item: AdhkarItem,
    active: ActiveSessionEntity,
    expanded: Boolean,
    onToggle: () -> Unit,
    onNavigate: (AdhkarItem) -> Unit
) {
    val reached = active.goalReached()
    val previous = AdhkarCatalog.previous(item)
    val next = AdhkarCatalog.next(item)
    // For multi-count adhkar (e.g. at-tahleel: 10 or 100) show the count that is actually linked
    // instead of the generic "١٠ مرات أو ١٠٠ مرة" label. Open-ended adhkar keep "بدون عدد محدد".
    val countText = when {
        !item.hasFixedCount -> item.countLabel
        item.counts.size > 1 -> countOptionLabel(active.target ?: item.defaultCount)
        else -> item.countLabel
    }
    // Measured from the collapsed layout so short adhkar (which already fit in three lines) do not
    // show a pointless expand toggle.
    var textClipped by remember(item.id) { mutableStateOf(false) }
    val showToggle = textClipped || expanded
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("linked_dhikr_card"),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.75f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(30.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = item.title,
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = "${item.period.title} • $countText",
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (reached) {
                Spacer(Modifier.height(8.dp))
                LinkedGoalReachedChip()
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = item.text,
                modifier = Modifier.fillMaxWidth(),
                style = TextStyle(
                    fontFamily = Amiri,
                    fontWeight = FontWeight.Normal,
                    fontSize = 19.sp,
                    lineHeight = 33.sp,
                    letterSpacing = 0.sp
                ),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = if (expanded) Int.MAX_VALUE else 3,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { layout -> if (!expanded) textClipped = layout.hasVisualOverflow }
            )
            if (showToggle) {
                TextButton(
                    onClick = onToggle,
                    modifier = Modifier.heightIn(min = 40.dp).testTag("linked_dhikr_toggle"),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                ) {
                    Text(
                        text = if (expanded) "طيّ النص" else "عرض النص كاملًا",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            // Previous/next inside the same section. When the target is reached, "الذكر التالي"
            // is emphasised as the natural continuation of the wird.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LinkedNavButton(
                    label = "السابق",
                    icon = Icons.Rounded.KeyboardArrowRight,
                    enabled = previous != null,
                    onClick = { previous?.let(onNavigate) },
                    modifier = Modifier.testTag("linked_dhikr_prev")
                )
                LinkedNavButton(
                    label = if (reached && next != null) "الذكر التالي" else "التالي",
                    icon = Icons.Rounded.KeyboardArrowLeft,
                    iconAfter = true,
                    emphasized = reached && next != null,
                    enabled = next != null,
                    onClick = { next?.let(onNavigate) },
                    modifier = Modifier.testTag("linked_dhikr_next")
                )
            }
        }
    }
}

@Composable
private fun LinkedNavButton(
    label: String,
    icon: ImageVector,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconAfter: Boolean = false,
    emphasized: Boolean = false
) {
    val container = if (emphasized) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
    val content = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
        emphasized -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.primary
    }
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 40.dp),
        shape = RoundedCornerShape(50),
        color = container,
        contentColor = content
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (emphasized) 14.dp else 10.dp,
                vertical = 6.dp
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!iconAfter) {
                Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(2.dp))
            }
            Text(text = label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
            if (iconAfter) {
                Spacer(Modifier.width(2.dp))
                Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun LinkedGoalReachedChip() {
    Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.secondaryContainer) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = "تم الهدف",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = Tajawal, fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}
