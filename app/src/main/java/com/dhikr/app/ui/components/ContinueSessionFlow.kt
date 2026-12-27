package com.dhikr.app.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dhikr.app.data.SessionEntity
import com.dhikr.app.ui.DhikrViewModel
import com.dhikr.app.util.ArabicText

/**
 * Shared "continue dhikr" logic for the history list and the session detail screen.
 *
 * Pressing استكمال loads the saved session into the main counter. If the current counter has
 * unsaved progress, the user is told it will be saved automatically first; no dhikr is ever lost.
 */
@Composable
fun ContinueSessionFlow(
    viewModel: DhikrViewModel,
    onMessage: (String) -> Unit,
    onOpenHome: () -> Unit,
    content: @Composable (requestContinue: (SessionEntity) -> Unit) -> Unit
) {
    val active by viewModel.active.collectAsStateWithLifecycle()
    var pendingSession by remember { mutableStateOf<SessionEntity?>(null) }

    val performContinue: (SessionEntity) -> Unit = { session ->
        viewModel.continueSession(session.id) { found ->
            if (found) {
                onMessage("تم استكمال الذكر: ${session.title.ifBlank { "ذكر بلا عنوان" }}")
                onOpenHome()
            } else {
                onMessage("لم تعد هذه الجلسة موجودة في السجل")
            }
        }
    }

    val requestContinue: (SessionEntity) -> Unit = { session ->
        val current = viewModel.active.value
        if (current.linkedSessionId == session.id || current.count <= 0) {
            performContinue(session)
        } else {
            pendingSession = session
        }
    }

    content(requestContinue)

    pendingSession?.let { session ->
        val current = active
        val sessionTitle = session.title.ifBlank { "ذكر بلا عنوان" }
        val message = if (current.linkedSessionId == null) {
            "لديك ذكر جارٍ بعدد ${ArabicText.formatNumber(current.count)} لم يُحفظ بعد. سيُحفظ تلقائيًا في السجل أولًا، ثم يُستكمل «$sessionTitle» من حيث توقفت."
        } else {
            "سيتم الانتقال إلى «$sessionTitle» واستكماله من حيث توقف. الذكر الجاري محفوظ بالفعل في السجل."
        }
        ConfirmDialog(
            title = "استكمال الذكر",
            message = message,
            confirmLabel = "استكمال",
            icon = Icons.Rounded.PlayArrow,
            onConfirm = {
                val target = session
                pendingSession = null
                performContinue(target)
            },
            onDismiss = { pendingSession = null }
        )
    }
}
