package com.dhikr.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dhikr.app.data.SessionEntity
import com.dhikr.app.data.TasbeehTheme
import com.dhikr.app.data.goalReached
import com.dhikr.app.data.hasGoal
import com.dhikr.app.share.ShareCardData
import com.dhikr.app.ui.DhikrViewModel
import com.dhikr.app.ui.components.ContinueSessionFlow
import com.dhikr.app.ui.components.DeleteConfirmDialog
import com.dhikr.app.ui.components.DhikrTopBar
import com.dhikr.app.ui.components.EditDetailsDialog
import com.dhikr.app.ui.components.EmptyState
import com.dhikr.app.ui.components.ShareCardDialog
import com.dhikr.app.ui.components.StatusChip
import com.dhikr.app.ui.theme.Tajawal
import com.dhikr.app.util.ArabicText

@Composable
fun SessionDetailScreen(
    sessionId: Long,
    viewModel: DhikrViewModel,
    isDark: Boolean,
    onBack: () -> Unit,
    onGoHome: () -> Unit,
    onMessage: (String) -> Unit
) {
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val active by viewModel.active.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val session = sessions.firstOrNull { it.id == sessionId }

    var showEdit by rememberSaveable { mutableStateOf(false) }
    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }
    var showShare by rememberSaveable { mutableStateOf(false) }

    ContinueSessionFlow(
        viewModel = viewModel,
        onMessage = onMessage,
        onOpenHome = onGoHome
    ) { requestContinue ->
        Column(modifier = Modifier.fillMaxSize()) {
            DhikrTopBar(
                title = "تفاصيل الذكر",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "رجوع"
                        )
                    }
                }
            )

            if (session == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyState(
                        icon = Icons.Rounded.History,
                        title = "الجلسة غير موجودة",
                        body = "ربما تم حذف هذه الجلسة من السجل.",
                        actionLabel = "رجوع إلى السجل",
                        onAction = onBack,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                val isLinkedActive = active.linkedSessionId == session.id
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp)
                        .padding(top = 4.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SessionHero(session = session, isActive = isLinkedActive)
                    SessionInfoCard(session = session)
                    SessionActions(
                        session = session,
                        isLinkedActive = isLinkedActive,
                        onContinue = {
                            if (isLinkedActive) {
                                onGoHome()
                            } else {
                                requestContinue(session)
                            }
                        },
                        onShare = { showShare = true },
                        onEdit = { showEdit = true },
                        onDelete = { showDeleteConfirm = true }
                    )
                }
            }
        }

        if (showEdit && session != null) {
            EditDetailsDialog(
                heading = "تعديل بيانات الجلسة",
                subtitle = "يمكنك تغيير الاسم والوصف فقط؛ العدد والتواريخ تبقى كما هي.",
                initialTitle = session.title,
                initialDescription = session.description,
                confirmLabel = "حفظ التعديلات",
                onDismiss = { showEdit = false },
                onConfirm = { title, description ->
                    showEdit = false
                    viewModel.updateSessionDetails(session.id, title, description) { updated ->
                        onMessage(if (updated) "تم تحديث بيانات الجلسة" else "تعذّر تحديث الجلسة")
                    }
                }
            )
        }

        if (showDeleteConfirm && session != null) {
            val title = session.title.ifBlank { "ذكر بلا عنوان" }
            DeleteConfirmDialog(
                onConfirm = {
                    showDeleteConfirm = false
                    viewModel.deleteSession(session.id) {
                        onMessage("تم حذف الجلسة «$title» من السجل")
                        onBack()
                    }
                },
                onDismiss = { showDeleteConfirm = false }
            )
        }

        if (showShare && session != null) {
            ShareCardDialog(
                data = ShareCardData(
                    title = session.title,
                    description = session.description,
                    count = session.count,
                    target = session.target,
                    timestamp = session.lastActivityAt.takeIf { it > 0L } ?: session.savedAt,
                    theme = settings?.tasbeehTheme ?: TasbeehTheme.CLASSIC,
                    isDark = isDark
                ),
                onDismiss = { showShare = false },
                onMessage = onMessage
            )
        }
    }
}

@Composable
private fun SessionHero(session: SessionEntity, isActive: Boolean) {
    val completed = session.goalReached()
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(30.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            Color.Transparent
                        )
                    )
                )
                .padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusChip(completed = completed)
                if (isActive) {
                    Spacer(Modifier.width(8.dp))
                    ActiveNowBadge()
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = session.title.ifBlank { "ذكر بلا عنوان" },
                style = MaterialTheme.typography.headlineSmall,
                color = if (session.title.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            if (session.description.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = session.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = ArabicText.formatNumber(session.count),
                    fontFamily = Tajawal,
                    fontWeight = FontWeight.Bold,
                    fontSize = 72.sp,
                    lineHeight = 80.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "مرة",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 14.dp)
                )
            }

            val target = session.target
            if (session.hasGoal() && target != null) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (completed) "تم بلوغ الهدف" else "التقدم نحو الهدف",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (completed) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = ArabicText.formatProgress(minOf(session.count, target), target),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(Modifier.height(7.dp))
                LinearProgressIndicator(
                    progress = { (session.count.toFloat() / target.toFloat()).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50)),
                    color = if (completed) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                )
                if (session.count > target) {
                    Spacer(Modifier.height(7.dp))
                    Text(
                        text = "تجاوزت الهدف بـ ${ArabicText.formatNumber(session.count - target)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun SessionInfoCard(session: SessionEntity) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) {
            InfoRow(
                icon = Icons.Rounded.CalendarMonth,
                label = "بدء الذكر",
                value = ArabicText.formatDateTime(session.startedAt)
            )
            InfoRow(
                icon = Icons.Rounded.Update,
                label = "آخر نشاط",
                value = ArabicText.formatDateTime(session.lastActivityAt)
            )
            InfoRow(
                icon = Icons.Rounded.Save,
                label = "آخر حفظ في السجل",
                value = ArabicText.formatDateTime(session.savedAt)
            )
            InfoRow(
                icon = Icons.Rounded.Flag,
                label = "العدد المستهدف",
                value = session.target?.let { ArabicText.formatNumber(it) } ?: "بلا هدف",
                showDivider = false
            )
        }
    }
}

@Composable
private fun InfoRow(
    icon: ImageVector,
    label: String,
    value: String,
    showDivider: Boolean = true
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(19.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.End
            )
        }
        if (showDivider) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
            )
        }
    }
}

@Composable
private fun SessionActions(
    session: SessionEntity,
    isLinkedActive: Boolean,
    onContinue: () -> Unit,
    onShare: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
            onClick = onContinue,
            // Minimum height only, so the label can wrap instead of being clipped when the
            // system font scale is large.
            modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
            shape = RoundedCornerShape(18.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = if (isLinkedActive) Icons.Rounded.EventAvailable else Icons.Rounded.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (isLinkedActive) "العودة إلى المسبحة" else "استكمال الذكر",
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center,
                maxLines = 2,
                modifier = Modifier.weight(1f, fill = false)
            )
        }
        if (!isLinkedActive) {
            Text(
                text = "سيُستعاد العدد والاسم والوصف والهدف، ويستمر الحفظ التلقائي في هذه الجلسة أثناء العدّ.",
                modifier = Modifier.padding(horizontal = 6.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        if (session.count > 0) {
            FilledTonalButton(
                onClick = onShare,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                shape = RoundedCornerShape(18.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "مشاركة الإنجاز",
                    style = MaterialTheme.typography.labelLarge,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
        }
        Row(
            // Both buttons keep the same height even when one label wraps onto a second line.
            modifier = Modifier.height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onEdit,
                modifier = Modifier.weight(1f).heightIn(min = 50.dp).fillMaxHeight(),
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "تعديل البيانات",
                    style = MaterialTheme.typography.labelLarge,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
            OutlinedButton(
                onClick = onDelete,
                modifier = Modifier.weight(1f).heightIn(min = 50.dp).fillMaxHeight(),
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f))
            ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "حذف الجلسة",
                    style = MaterialTheme.typography.labelLarge,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
        }
    }
}
