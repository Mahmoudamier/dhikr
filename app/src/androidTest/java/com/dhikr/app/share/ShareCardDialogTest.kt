package com.dhikr.app.share

import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.provider.MediaStore
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.dhikr.app.ui.components.ShareCardDialog
import com.dhikr.app.ui.theme.DhikrTheme
import java.io.File
import java.io.FileOutputStream
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ShareCardDialogTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val savedNames = mutableListOf<String>()

    @After
    fun cleanUpGallery() {
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }
        savedNames.forEach { name ->
            context.contentResolver.delete(
                collection,
                "${MediaStore.Images.Media.DISPLAY_NAME}=?",
                arrayOf(name)
            )
        }
    }

    private fun data(count: Int = 33, target: Int? = 33) = ShareCardData(
        title = "ألفية الذكر من نافع",
        description = "جلسة الصباح مع الأذكار",
        count = count,
        target = target,
        timestamp = 1_800_000_000_000L
    )

    private fun setDialog(
        data: ShareCardData = data(),
        onDismiss: () -> Unit = {},
        onMessage: (String) -> Unit = {}
    ) {
        compose.setContent {
            DhikrTheme(darkTheme = false) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    ShareCardDialog(data = data, onDismiss = onDismiss, onMessage = onMessage)
                }
            }
        }
    }

    @Test
    fun showsPreviewAndBothActions() {
        var dismissed = false
        setDialog(onDismiss = { dismissed = true })

        compose.onNodeWithText("مشاركة الإنجاز").assertIsDisplayed()
        compose.onNodeWithText("مشاركة الصورة").assertIsDisplayed()
        compose.onNodeWithText("حفظ في المعرض").assertIsDisplayed()
        compose.onNodeWithText("تُحفظ الصورة في مجلد Pictures/ذِكْر").assertIsDisplayed()

        compose.onNodeWithText("إغلاق").performClick()
        assertTrue(dismissed)
    }

    @Test
    fun savingFromTheDialogWritesToGalleryAndConfirmsInUi() {
        var message: String? = null
        setDialog(onMessage = { message = it })

        val before = System.currentTimeMillis()
        compose.onNodeWithText("حفظ في المعرض").performClick()
        compose.waitForIdle()

        assertEquals("تم حفظ الصورة في المعرض", message)
        compose.onNodeWithText("تم الحفظ في المعرض").assertIsDisplayed()

        // Track the freshly written file so the test can delete it from MediaStore afterwards.
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }
        val projection = arrayOf(
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.DATE_ADDED
        )
        var foundName: String? = null
        context.contentResolver.query(
            collection,
            projection,
            null,
            null,
            "${MediaStore.Images.Media.DATE_ADDED} DESC"
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                val name = cursor.getString(0)
                if (name != null && name.startsWith("dhikr-") && name.endsWith(".png")) {
                    foundName = name
                    break
                }
            }
        }
        assertNotNull("No dhikr card was written to MediaStore", foundName)
        savedNames += foundName!!
        assertTrue(foundName!!.matches(Regex("dhikr-\\d{8}-\\d{6}\\.png")))
        assertTrue(before > 0)
    }

    @Test
    fun capturesDialogScreenshotForVisualReview() {
        setDialog()

        compose.onNodeWithText("مشاركة الإنجاز").assertIsDisplayed()
        val bitmap = compose.onNode(isDialog()).captureToImage().asAndroidBitmap()
        val out = File(
            InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null),
            "share_dialog.png"
        )
        FileOutputStream(out).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        assertTrue(out.exists())
    }

    @Test
    fun sessionWithoutGoalStillRendersAPreview() {
        setDialog(data = data(count = 7, target = null))

        compose.onNodeWithText("مشاركة الإنجاز").assertIsDisplayed()
        compose.onNodeWithText("حفظ في المعرض").assertIsDisplayed()
    }
}
