package com.dhikr.app.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.dhikr.app.share.ShareCardData
import com.dhikr.app.share.ShareCardRenderer
import com.dhikr.app.share.ShareCardStore
import com.dhikr.app.util.ArabicText

/**
 * Preview of the shareable session card with two actions: send it through the system share sheet
 * or save it to the gallery. Shown after reaching a goal and from the saved-session details.
 */
@Composable
fun ShareCardDialog(
    data: ShareCardData,
    onDismiss: () -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val bitmap = remember(data) { ShareCardRenderer.render(context, data) }
    var saved by remember { mutableStateOf(false) }

    val saveToGallery: () -> Unit = {
        if (ShareCardStore.saveToGallery(context, bitmap)) {
            saved = true
            onMessage("تم حفظ الصورة في المعرض")
        } else {
            onMessage("تعذّر حفظ الصورة، حاول مرة أخرى")
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            saveToGallery()
        } else {
            onMessage("يلزم السماح بالوصول إلى التخزين لحفظ الصورة")
        }
    }

    val shareText = buildString {
        append(data.title.trim().ifBlank { "ذكر" })
        append(" — ")
        append(ArabicText.formatNumber(data.count))
        append(" مرة")
        append("\nمن تطبيق ذِكْر")
    }

    AppDialog(onDismissRequest = onDismiss) {
        DialogHeading(
            icon = Icons.Rounded.Share,
            title = "مشاركة الإنجاز",
            subtitle = "بطاقة إنجاز بنفس شكل مسبحتك في الصفحة الرئيسية، جاهزة للمشاركة أو للحفظ."
        )
        Spacer(Modifier.height(16.dp))

        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "معاينة صورة جلسة الذكر",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(ShareCardRenderer.WIDTH.toFloat() / ShareCardRenderer.HEIGHT.toFloat())
                .clip(RoundedCornerShape(22.dp))
        )

        Spacer(Modifier.height(18.dp))

        Button(
            onClick = {
                if (!ShareCardStore.share(context, bitmap, shareText)) {
                    onMessage("تعذّرت المشاركة، حاول مرة أخرى")
                }
            },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(18.dp)
        ) {
            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(8.dp))
            Text("مشاركة الصورة", style = MaterialTheme.typography.labelLarge)
        }

        Spacer(Modifier.height(8.dp))

        OutlinedButton(
            onClick = {
                val needsLegacyPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.WRITE_EXTERNAL_STORAGE
                    ) != PackageManager.PERMISSION_GRANTED
                if (needsLegacyPermission) {
                    permissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                } else {
                    saveToGallery()
                }
            },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(18.dp)
        ) {
            Icon(
                imageVector = if (saved) Icons.Rounded.CheckCircle else Icons.Rounded.SaveAlt,
                contentDescription = null,
                modifier = Modifier.size(19.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (saved) "تم الحفظ في المعرض" else "حفظ في المعرض",
                style = MaterialTheme.typography.labelLarge
            )
        }

        Spacer(Modifier.height(4.dp))
        Text(
            text = "تُحفظ الصورة في مجلد Pictures/ذِكْر",
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        TextButton(
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "إغلاق",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
