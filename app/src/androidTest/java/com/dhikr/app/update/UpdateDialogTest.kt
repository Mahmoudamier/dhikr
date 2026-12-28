package com.dhikr.app.update

import android.graphics.Bitmap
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
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.dhikr.app.ui.components.UpdateDialog
import com.dhikr.app.ui.components.shouldShowDialog
import com.dhikr.app.ui.theme.DhikrTheme
import java.io.File
import java.io.FileOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UpdateDialogTest {

    @get:Rule
    val compose = createComposeRule()

    private val info = UpdateInfo(
        version = "1.2.0",
        tag = "v1.2.0",
        notes = "• مشاركة صورة الإنجاز\n• تحسينات في المسافات والواجهة\n• تحديث تلقائي من GitHub",
        apkUrl = "https://github.com/Mahmoudamier/dhikr/releases/download/v1.2.0/Dhikr-v1.2.0-release.apk",
        releaseUrl = "https://github.com/Mahmoudamier/dhikr/releases/tag/v1.2.0",
        sizeBytes = 19_000_000L
    )

    private fun setDialog(
        state: UpdateState,
        onDismiss: () -> Unit = {},
        onDownload: () -> Unit = {},
        onCancelDownload: () -> Unit = {},
        onInstall: () -> Unit = {},
        onRetry: () -> Unit = {},
        onOpenRelease: () -> Unit = {}
    ) {
        compose.setContent {
            DhikrTheme(darkTheme = false) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    UpdateDialog(
                        state = state,
                        currentVersion = "1.0.1",
                        onDismiss = onDismiss,
                        onDownload = onDownload,
                        onCancelDownload = onCancelDownload,
                        onInstall = onInstall,
                        onRetry = onRetry,
                        onOpenRelease = onOpenRelease
                    )
                }
            }
        }
    }

    private fun saveDialogScreenshot(name: String) {
        val bitmap = compose.onNode(isDialog()).captureToImage().asAndroidBitmap()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val out = File(context.getExternalFilesDir(null), name)
        FileOutputStream(out).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        assertTrue(out.exists())
    }

    @Test
    fun availableUpdateShowsNotesAndActionsAndCanBePostponed() {
        var downloaded = false
        var dismissed = false
        var openedRelease = false
        setDialog(
            state = UpdateState.Available(info),
            onDismiss = { dismissed = true },
            onDownload = { downloaded = true },
            onOpenRelease = { openedRelease = true }
        )

        compose.onNodeWithText("يتوفر تحديث جديد").assertIsDisplayed()
        compose.onNodeWithText("الإصدار ١.٢.٠ • لديك ١.٠.١").assertIsDisplayed()
        compose.onNodeWithText("ما الجديد").assertIsDisplayed()
        compose.onNodeWithText("تحديث الآن").assertIsDisplayed().performClick()
        compose.onNodeWithText("فتح صفحة الإصدار").assertIsDisplayed().performClick()
        compose.onNodeWithText("لاحقًا").assertIsDisplayed().performClick()

        assertTrue(downloaded)
        assertTrue(openedRelease)
        assertTrue(dismissed)

        saveDialogScreenshot("update_dialog_available.png")
    }

    @Test
    fun downloadingUpdateShowsProgressAndCanBeCancelled() {
        var cancelled = false
        setDialog(
            state = UpdateState.Downloading(info, 0.42f),
            onCancelDownload = { cancelled = true }
        )

        compose.onNodeWithText("جارٍ تنزيل التحديث… ٤٢٪").assertIsDisplayed()
        compose.onNodeWithText("إلغاء التنزيل").assertIsDisplayed().performClick()
        assertTrue(cancelled)

        // The dialog is intentionally not dismissible while a download is running.
        compose.onNodeWithText("لاحقًا").assertDoesNotExist()

        saveDialogScreenshot("update_dialog_downloading.png")
    }

    @Test
    fun readyToInstallExplainsThePermissionStepAndInstalls() {
        var installed = false
        setDialog(
            state = UpdateState.ReadyToInstall(info, File("/tmp/none.apk"), needsPermission = true),
            onInstall = { installed = true }
        )

        compose.onNodeWithText("خطوة أخيرة").assertIsDisplayed()
        compose.onNodeWithText("تثبيت الآن").assertIsDisplayed().performClick()
        assertTrue(installed)

        saveDialogScreenshot("update_dialog_ready.png")
    }

    @Test
    fun readyToInstallWithoutPermissionHidesThePermissionHint() {
        setDialog(state = UpdateState.ReadyToInstall(info, File("/tmp/none.apk"), needsPermission = false))

        compose.onNodeWithText("تثبيت الآن").assertIsDisplayed()
        compose.onNodeWithText("خطوة أخيرة").assertDoesNotExist()
    }

    @Test
    fun failedDownloadOffersRetryAndReleasePage() {
        var retried = false
        var openedRelease = false
        setDialog(
            state = UpdateState.Failed(info, UpdateManager.MESSAGE_DOWNLOAD_FAILED),
            onRetry = { retried = true },
            onOpenRelease = { openedRelease = true }
        )

        compose.onNodeWithText(UpdateManager.MESSAGE_DOWNLOAD_FAILED).assertIsDisplayed()
        compose.onNodeWithText("إعادة المحاولة").assertIsDisplayed().performClick()
        compose.onNodeWithText("فتح صفحة الإصدار").assertIsDisplayed().performClick()

        assertTrue(retried)
        assertTrue(openedRelease)
    }

    @Test
    fun onlyActionableStatesAskForTheDialog() {
        assertFalse(UpdateState.Idle.shouldShowDialog())
        assertFalse(UpdateState.Checking.shouldShowDialog())
        assertFalse(UpdateState.UpToDate.shouldShowDialog())
        assertFalse(UpdateState.Failed(null, UpdateManager.MESSAGE_CHECK_FAILED).shouldShowDialog())
        assertTrue(UpdateState.Available(info).shouldShowDialog())
        assertTrue(UpdateState.Downloading(info, null).shouldShowDialog())
        assertTrue(UpdateState.ReadyToInstall(info, File("/tmp/none.apk")).shouldShowDialog())
        assertTrue(UpdateState.Failed(info, UpdateManager.MESSAGE_DOWNLOAD_FAILED).shouldShowDialog())
    }

    @Test
    fun longReleaseNotesAreReducedToFiveShortHighlights() {
        val longInfo = info.copy(
            notes = (1..7).joinToString("\n") { "• الميزة رقم $it في هذا الإصدار" }
        )
        setDialog(state = UpdateState.Available(longInfo))

        compose.onNodeWithText("ما الجديد").assertIsDisplayed()
        compose.onNodeWithText("الميزة رقم 1 في هذا الإصدار").assertIsDisplayed()
        compose.onNodeWithText("الميزة رقم 5 في هذا الإصدار").assertIsDisplayed()
        compose.onNodeWithText("الميزة رقم 6 في هذا الإصدار").assertDoesNotExist()
        compose.onNodeWithText("الميزة رقم 7 في هذا الإصدار").assertDoesNotExist()
        // The bullet is drawn separately, so the raw "• " prefix is no longer part of the line.
        compose.onNodeWithText("• الميزة رقم 1 في هذا الإصدار").assertDoesNotExist()
    }

    @Test
    fun updateInfoCarriesEveryFieldFromTheRelease() {
        assertEquals("1.2.0", info.version)
        assertEquals("v1.2.0", info.tag)
        assertTrue(info.apkUrl!!.endsWith("Dhikr-v1.2.0-release.apk"))
        assertEquals(19_000_000L, info.sizeBytes)
    }
}
