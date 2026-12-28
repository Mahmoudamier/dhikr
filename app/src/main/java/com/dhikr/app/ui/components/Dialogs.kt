package com.dhikr.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.dhikr.app.data.DhikrLimits
import com.dhikr.app.ui.theme.Tajawal
import com.dhikr.app.util.ArabicText

@Composable
fun AppDialog(
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 500.dp),
                shape = RoundedCornerShape(30.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shadowElevation = 16.dp
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp),
                    content = content
                )
            }
        }
    }
}

@Composable
fun DialogHeading(icon: ImageVector, title: String, subtitle: String? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.padding(11.dp).size(22.dp),
                tint = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (subtitle != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun FormField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 4,
    isError: Boolean = false,
    supportingText: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label, style = MaterialTheme.typography.bodyMedium) },
        placeholder = placeholder?.let { { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)) } },
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        isError = isError,
        supportingText = supportingText?.let { { Text(it, style = MaterialTheme.typography.bodySmall) } },
        shape = RoundedCornerShape(18.dp),
        textStyle = MaterialTheme.typography.bodyLarge,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            cursorColor = MaterialTheme.colorScheme.primary,
            errorBorderColor = MaterialTheme.colorScheme.error
        )
    )
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = false,
    dismissLabel: String = "إلغاء",
    icon: ImageVector? = null
) {
    AppDialog(onDismissRequest = onDismiss) {
        if (icon != null) {
            Surface(
                shape = RoundedCornerShape(50),
                color = if (destructive) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.padding(13.dp).size(24.dp),
                    tint = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(14.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(24.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.weight(1f).height(50.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(dismissLabel, style = MaterialTheme.typography.labelLarge)
            }
            Button(
                onClick = onConfirm,
                modifier = Modifier.weight(1f).height(50.dp),
                shape = RoundedCornerShape(16.dp),
                colors = if (destructive) {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                } else {
                    ButtonDefaults.buttonColors()
                }
            ) {
                Text(confirmLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun EditDetailsDialog(
    heading: String,
    subtitle: String? = null,
    initialTitle: String,
    initialDescription: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit,
    icon: ImageVector = Icons.Rounded.Edit
) {
    var title by rememberSaveable { mutableStateOf(initialTitle) }
    var description by rememberSaveable { mutableStateOf(initialDescription) }

    AppDialog(onDismissRequest = onDismiss) {
        DialogHeading(icon = icon, title = heading, subtitle = subtitle)
        Spacer(Modifier.height(18.dp))
        FormField(
            value = title,
            onValueChange = { if (it.length <= DhikrLimits.MAX_TITLE) title = it },
            label = "اسم الذكر (اختياري)",
            placeholder = "مثال: ألفية الذكر من نافع"
        )
        Spacer(Modifier.height(10.dp))
        FormField(
            value = description,
            onValueChange = { if (it.length <= DhikrLimits.MAX_DESCRIPTION) description = it },
            label = "الوصف (اختياري)",
            placeholder = "ملاحظات عن الذكر أو الجلسة",
            singleLine = false,
            minLines = 2,
            maxLines = 4
        )
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = { onConfirm(title, description) },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(18.dp)
        ) {
            Text(confirmLabel, style = MaterialTheme.typography.labelLarge)
        }
        TextButton(
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("إلغاء", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun SaveSessionDialog(
    initialTitle: String,
    initialDescription: String,
    count: Int,
    target: Int?,
    isLinked: Boolean,
    onDismiss: () -> Unit,
    onSave: (title: String, description: String, asNew: Boolean) -> Unit
) {
    var title by rememberSaveable { mutableStateOf(initialTitle) }
    var description by rememberSaveable { mutableStateOf(initialDescription) }
    val completed = target != null && target > 0 && count >= target

    AppDialog(onDismissRequest = onDismiss) {
        DialogHeading(
            icon = Icons.Rounded.BookmarkAdd,
            title = "حفظ الذكر",
            subtitle = if (isLinked) "هذا الذكر مرتبط بجلسة محفوظة في السجل." else "احفظ الجلسة لتعود إليها وتستكملها متى شئت."
        )
        Spacer(Modifier.height(16.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "العدد الحالي",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = ArabicText.formatNumber(count),
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = Tajawal,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (target != null && target > 0) {
                            Text(
                                text = " من ${ArabicText.formatNumber(target)}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                StatusChip(completed = completed)
            }
        }

        Spacer(Modifier.height(16.dp))
        FormField(
            value = title,
            onValueChange = { if (it.length <= DhikrLimits.MAX_TITLE) title = it },
            label = "اسم الذكر (اختياري)",
            placeholder = "مثال: ألفية الذكر من نافع"
        )
        Spacer(Modifier.height(10.dp))
        FormField(
            value = description,
            onValueChange = { if (it.length <= DhikrLimits.MAX_DESCRIPTION) description = it },
            label = "الوصف (اختياري)",
            placeholder = "ملاحظات عن الذكر أو الجلسة",
            singleLine = false,
            minLines = 2,
            maxLines = 4
        )
        Spacer(Modifier.height(18.dp))

        Button(
            onClick = { onSave(title, description, false) },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(18.dp),
            enabled = count > 0
        ) {
            Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (isLinked) "تحديث الجلسة المحفوظة" else "حفظ في السجل",
                style = MaterialTheme.typography.labelLarge
            )
        }
        if (isLinked) {
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { onSave(title, description, true) },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(18.dp),
                enabled = count > 0
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(6.dp))
                Text("حفظ كجلسة جديدة", style = MaterialTheme.typography.labelLarge)
            }
        }
        TextButton(
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("إلغاء", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
        }
    }
}

private enum class TargetChoice { T33, T100, T1000, NONE, CUSTOM }

@Composable
fun TargetPickerDialog(
    currentTarget: Int?,
    onDismiss: () -> Unit,
    onConfirm: (Int?) -> Unit,
    linkedDhikrTitle: String? = null,
    onPickFromAdhkar: (() -> Unit)? = null
) {
    val initialChoice = remember(currentTarget) {
        when (currentTarget) {
            33 -> TargetChoice.T33
            100 -> TargetChoice.T100
            1000 -> TargetChoice.T1000
            null -> TargetChoice.NONE
            else -> TargetChoice.CUSTOM
        }
    }
    var choice by remember { mutableStateOf(initialChoice) }
    var customRaw by remember {
        mutableStateOf(
            if (initialChoice == TargetChoice.CUSTOM) currentTarget?.toString().orEmpty() else ""
        )
    }

    val parsedCustom = customRaw.toIntOrNull()
    val customValid = parsedCustom != null && parsedCustom in 1..DhikrLimits.MAX_TARGET
    val confirmEnabled = choice != TargetChoice.CUSTOM || customValid
    val resultingTarget: Int? = when (choice) {
        TargetChoice.T33 -> 33
        TargetChoice.T100 -> 100
        TargetChoice.T1000 -> 1000
        TargetChoice.NONE -> null
        TargetChoice.CUSTOM -> if (customValid) parsedCustom else null
    }

    AppDialog(onDismissRequest = onDismiss) {
        DialogHeading(
            icon = Icons.Rounded.Flag,
            title = "العدد المستهدف",
            subtitle = "اختر عددًا للوصول إليه، أو واصل الذكر دون هدف."
        )
        Spacer(Modifier.height(18.dp))

        if (onPickFromAdhkar != null) {
            Surface(
                onClick = onPickFromAdhkar,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("target_pick_from_adhkar"),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                            contentDescription = null,
                            modifier = Modifier.padding(8.dp).size(19.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "اختيار الهدف من الأذكار",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (linkedDhikrTitle != null) {
                                "المرتبط حاليًا: $linkedDhikrTitle"
                            } else {
                                "من الصباح والمساء والمتنوعة"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        // Presets as four large, selectable tiles (2 × 2) so the target is one clear tap away.
        Column(
            modifier = Modifier.selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TargetPresetTile(
                    label = "٣٣",
                    caption = "عدد قصير",
                    selected = choice == TargetChoice.T33,
                    onClick = { choice = TargetChoice.T33 },
                    modifier = Modifier.weight(1f).testTag("target_option_33")
                )
                TargetPresetTile(
                    label = "١٠٠",
                    caption = "عدد متوسط",
                    selected = choice == TargetChoice.T100,
                    onClick = { choice = TargetChoice.T100 },
                    modifier = Modifier.weight(1f).testTag("target_option_100")
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TargetPresetTile(
                    label = "١٬٠٠٠",
                    caption = "عدد كبير",
                    selected = choice == TargetChoice.T1000,
                    onClick = { choice = TargetChoice.T1000 },
                    modifier = Modifier.weight(1f).testTag("target_option_1000")
                )
                TargetPresetTile(
                    label = "بلا عدد",
                    caption = "بلا توقف",
                    selected = choice == TargetChoice.NONE,
                    onClick = { choice = TargetChoice.NONE },
                    modifier = Modifier.weight(1f).testTag("target_option_none"),
                    compactLabel = true
                )
            }
            TargetCustomTile(
                selected = choice == TargetChoice.CUSTOM,
                onClick = { choice = TargetChoice.CUSTOM },
                modifier = Modifier.testTag("target_option_custom")
            )
        }

        AnimatedVisibility(
            visible = choice == TargetChoice.CUSTOM,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Column {
                Spacer(Modifier.height(10.dp))
                FormField(
                    value = ArabicText.toArabicDigits(customRaw),
                    onValueChange = { input ->
                        customRaw = ArabicText.toAsciiDigits(input).filter { it in '0'..'9' }.take(7)
                    },
                    label = "العدد المخصص",
                    placeholder = "مثال: ٣١٣",
                    keyboardType = KeyboardType.Number,
                    isError = customRaw.isNotEmpty() && !customValid,
                    supportingText = if (customRaw.isNotEmpty() && !customValid) {
                        "أدخل عددًا من ١ إلى ١٬٠٠٠٬٠٠٠"
                    } else {
                        "من ١ إلى ١٬٠٠٠٬٠٠٠"
                    }
                )
            }
        }

        Spacer(Modifier.height(18.dp))
        Button(
            onClick = { onConfirm(resultingTarget) },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(18.dp),
            enabled = confirmEnabled
        ) {
            Text("اعتماد", style = MaterialTheme.typography.labelLarge)
        }
        TextButton(
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("إلغاء", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** A large preset tile: the number in bold with a short caption and a check badge when selected. */
@Composable
private fun TargetPresetTile(
    label: String,
    caption: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compactLabel: Boolean = false
) {
    val shape = RoundedCornerShape(20.dp)
    val container = if (selected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.70f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    }
    Box(
        modifier = modifier
            .clip(shape)
            .background(container, shape)
            .border(if (selected) 1.5.dp else 1.dp, borderColor, shape)
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .heightIn(min = 88.dp)
            .padding(horizontal = 10.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = label,
                style = (if (compactLabel) {
                    MaterialTheme.typography.titleLarge
                } else {
                    MaterialTheme.typography.headlineSmall
                }).copy(fontFamily = Tajawal, fontWeight = FontWeight.Bold),
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                softWrap = false
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = caption,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.80f)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1
            )
        }
        if (selected) {
            Surface(
                modifier = Modifier.align(Alignment.TopEnd),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "محدد",
                    modifier = Modifier.padding(3.dp).size(13.dp),
                    tint = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    }
}

/** Full-width tile that reveals the custom-number field when selected. */
@Composable
private fun TargetCustomTile(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(20.dp)
    val container = if (selected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.70f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(container, shape)
            .border(if (selected) 1.5.dp else 1.dp, borderColor, shape)
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .heightIn(min = 64.dp)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
        ) {
            Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = null,
                modifier = Modifier.padding(8.dp).size(19.dp),
                tint = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "عدد مخصص",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "اكتب العدد الذي تريده",
                style = MaterialTheme.typography.bodySmall,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.80f)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
        Spacer(Modifier.width(8.dp))
        // Radio-style indicator: hollow ring when idle, filled dot when selected.
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .border(
                    width = 2.dp,
                    color = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                    },
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(11.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
        }
    }
}

/** Small destructive confirmation with a delete icon, reused by session detail. */
@Composable
fun DeleteConfirmDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    ConfirmDialog(
        title = "حذف الجلسة؟",
        message = "لا يمكن التراجع عن حذف هذه الجلسة من السجل.",
        confirmLabel = "حذف",
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        destructive = true,
        icon = Icons.Rounded.DeleteOutline
    )
}
