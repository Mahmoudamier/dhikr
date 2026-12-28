package com.dhikr.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dhikr.app.data.TasbeehTheme
import com.dhikr.app.ui.DhikrViewModel
import com.dhikr.app.ui.components.DhikrTopBar
import com.dhikr.app.ui.components.TasbeehVisual

@Composable
fun ThemesScreen(
    viewModel: DhikrViewModel,
    isDark: Boolean,
    onBack: () -> Unit,
    onMessage: (String) -> Unit
) {
    val settingsState by viewModel.settings.collectAsStateWithLifecycle()
    val settings = settingsState ?: return
    var previewTheme by remember { mutableStateOf<TasbeehTheme?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        DhikrTopBar(
            title = "الثيمات",
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "رجوع",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = "اختر شكل مسبحتك. اضغط على أي ثيم لمعاينته قبل اعتماده، ويمكنك تغييره في أي وقت.",
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            items(TasbeehTheme.entries, key = { it.key }) { theme ->
                ThemeCard(
                    theme = theme,
                    selected = theme == settings.tasbeehTheme,
                    isDark = isDark,
                    onClick = { previewTheme = theme }
                )
            }
        }
    }

    previewTheme?.let { theme ->
        ThemePreviewDialog(
            theme = theme,
            selected = theme == settings.tasbeehTheme,
            isDark = isDark,
            onDismiss = { previewTheme = null },
            onSelect = {
                viewModel.setTasbeehTheme(theme)
                previewTheme = null
                onMessage("تم اختيار ثيم «${theme.title}»")
            }
        )
    }
}

@Composable
private fun ThemeCard(
    theme: TasbeehTheme,
    selected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(26.dp)
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        )
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(themePreviewBackground(theme, isDark)),
                contentAlignment = Alignment.Center
            ) {
                TasbeehVisual(
                    theme = theme,
                    count = 33,
                    target = 100,
                    isDark = isDark,
                    modifier = Modifier.fillMaxSize().padding(9.dp)
                )
                if (selected) {
                    Surface(
                        modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "الثيم المختار",
                            modifier = Modifier.padding(4.dp).size(14.dp),
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = theme.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = theme.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun ThemePreviewDialog(
    theme: TasbeehTheme,
    selected: Boolean,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onSelect: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 480.dp),
                shape = RoundedCornerShape(32.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shadowElevation = 18.dp
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = theme.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = theme.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(16.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.84f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(32.dp))
                            .background(themePreviewBackground(theme, isDark)),
                        contentAlignment = Alignment.Center
                    ) {
                        TasbeehVisual(
                            theme = theme,
                            count = 33,
                            target = 100,
                            isDark = isDark,
                            modifier = Modifier.fillMaxSize().padding(14.dp)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "معاينة تجريبية: العدد ٣٣ من هدف ١٠٠",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(16.dp))

                    if (selected) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Spacer(Modifier.size(6.dp))
                                Text(
                                    text = "هذا هو الثيم المختار حاليًا",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Text("إغلاق", style = MaterialTheme.typography.labelLarge)
                        }
                    } else {
                        Button(
                            onClick = onSelect,
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(19.dp))
                            Spacer(Modifier.size(8.dp))
                            Text("اختيار هذا الثيم", style = MaterialTheme.typography.labelLarge)
                        }
                        TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "إلغاء",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Decorative backdrop behind each miniature/large theme preview. */
private fun themePreviewBackground(theme: TasbeehTheme, isDark: Boolean): Brush {
    val colors: List<Color> = when (theme) {
        TasbeehTheme.CLASSIC -> if (isDark) listOf(Color(0xFF0A1914), Color(0xFF10251E))
        else listOf(Color(0xFFE6EFE8), Color(0xFFF4F0E4))

        TasbeehTheme.MINIMAL -> if (isDark) listOf(Color(0xFF15211D), Color(0xFF111A17))
        else listOf(Color(0xFFF1EFE8), Color(0xFFFAF8F2))

        TasbeehTheme.GEOMETRIC -> if (isDark) listOf(Color(0xFF101E19), Color(0xFF0B1512))
        else listOf(Color(0xFFF6EDDA), Color(0xFFEFE1C6))

        TasbeehTheme.GLASS -> if (isDark) listOf(Color(0xFF0E1D1A), Color(0xFF241D2F))
        else listOf(Color(0xFFD9ECE3), Color(0xFFF8EBD8))

        TasbeehTheme.LUXE -> if (isDark) listOf(Color(0xFF10100E), Color(0xFF050505))
        else listOf(Color(0xFFF7EDD8), Color(0xFFE8D7B5))

        TasbeehTheme.BEADS -> if (isDark) listOf(Color(0xFF0F1D18), Color(0xFF16261F))
        else listOf(Color(0xFFF6F0E5), Color(0xFFEDE3CF))

        TasbeehTheme.NIGHT -> if (isDark) listOf(Color(0xFF0B1226), Color(0xFF141E3C))
        else listOf(Color(0xFFDDE4F2), Color(0xFFF4EFE2))

        TasbeehTheme.ROSE -> if (isDark) listOf(Color(0xFF2A121C), Color(0xFF3A1B28))
        else listOf(Color(0xFFFBEAEE), Color(0xFFF9F1E6))

        TasbeehTheme.SEA -> if (isDark) listOf(Color(0xFF081E26), Color(0xFF0D2E39))
        else listOf(Color(0xFFDFF1F4), Color(0xFFF2F6EF))

        TasbeehTheme.SAND -> if (isDark) listOf(Color(0xFF1C1610), Color(0xFF2A2118))
        else listOf(Color(0xFFF7EDDA), Color(0xFFF1E2C8))
    }
    return Brush.linearGradient(colors)
}
