package com.dhikr.app.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.os.Build
import android.provider.MediaStore
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.dhikr.app.data.TasbeehTheme
import java.io.File
import java.io.FileOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ShareCardTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    private fun sample(count: Int = 33, target: Int? = 33) = ShareCardData(
        title = "ألفية الذكر من نافع",
        description = "جلسة الصباح مع الأذكار",
        count = count,
        target = target,
        timestamp = 1_800_000_000_000L
    )

    @Test
    fun rendersFullSizeCardWithBrandedBackground() {
        val bitmap = ShareCardRenderer.render(context, sample())

        assertEquals(ShareCardRenderer.WIDTH, bitmap.width)
        assertEquals(ShareCardRenderer.HEIGHT, bitmap.height)
        // The counter area is painted (opaque), and the top/bottom of the gradient differ.
        assertNotEquals(0, bitmap.getPixel(540, 700))
        assertNotEquals(bitmap.getPixel(540, 10), bitmap.getPixel(540, ShareCardRenderer.HEIGHT - 10))
    }

    @Test
    fun rendersEveryVariantWithoutThrowing() {
        val variants = listOf(
            sample(count = 7, target = null).copy(title = "", description = ""),
            sample(count = 999, target = 1000).copy(
                title = "ذكر طويل جدًا ".repeat(12),
                description = "وصف طويل ".repeat(30)
            ),
            sample(count = 123_456, target = 100).copy(
                title = "Alfiyya Dhikr — Morning",
                description = "Morning Test"
            ),
            sample(count = 0, target = 33),
            sample(count = 33, target = 33).copy(title = "   ", description = "   ")
        )

        variants.forEach { data ->
            val bitmap = ShareCardRenderer.render(context, data)
            assertEquals(ShareCardRenderer.WIDTH, bitmap.width)
            assertEquals(ShareCardRenderer.HEIGHT, bitmap.height)
        }
    }

    @Test
    fun differentCountsProduceDifferentCards() {
        val a = ShareCardRenderer.render(context, sample(count = 33))
        val b = ShareCardRenderer.render(context, sample(count = 34))
        assertFalse(a.sameAs(b))
    }

    @Test
    fun rendersTheUsersOwnTasbeehThemeAndLightOrDarkBackdrop() {
        val classicLight = ShareCardRenderer.render(context, sample())
        val beadsLight = ShareCardRenderer.render(context, sample().copy(theme = TasbeehTheme.BEADS))
        val classicDark = ShareCardRenderer.render(context, sample().copy(isDark = true))
        val beadsDark = ShareCardRenderer.render(context, sample().copy(theme = TasbeehTheme.BEADS, isDark = true))

        assertFalse("the chosen tasbeeh theme must change the card", classicLight.sameAs(beadsLight))
        assertFalse("dark mode must change the backdrop", classicLight.sameAs(classicDark))
        assertFalse(classicDark.sameAs(beadsDark))
        // The medallion is painted in the middle while the corners stay the plain backdrop.
        assertNotEquals(classicLight.getPixel(540, 762), classicLight.getPixel(16, 16))
        // The backdrop is the app's own ivory gradient in light mode, not the old emerald card.
        assertTrue(Color.red(classicLight.getPixel(16, 16)) > 200)
        assertTrue(Color.red(classicDark.getPixel(16, 16)) < 60)
    }

    @Test
    fun writesSampleCardsForVisualReview() {
        val dir = InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null)
        val samples = linkedMapOf(
            "card-light-classic.png" to sample(),
            "card-dark-classic.png" to sample().copy(isDark = true),
            "card-light-beads.png" to sample(count = 33, target = null).copy(theme = TasbeehTheme.BEADS),
            "card-dark-luxe.png" to sample(count = 100, target = 100).copy(theme = TasbeehTheme.LUXE, isDark = true),
            "card-light-geometric.png" to sample(count = 1234, target = 1000)
                .copy(theme = TasbeehTheme.GEOMETRIC, title = "", description = "")
        )
        samples.forEach { (name, data) ->
            val bitmap = ShareCardRenderer.render(context, data)
            val out = File(dir, name)
            FileOutputStream(out).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            assertTrue(out.exists())
        }
    }

    @Test
    fun suggestedFileNameIsSafeAndTimestamped() {
        val name = ShareCardStore.suggestedFileName(1_800_000_000_000L)
        assertTrue(name, Regex("dhikr-\\d{8}-\\d{6}").matches(name))
    }

    @Test
    fun writesCardToCacheAndExposesReadableUri() {
        val bitmap = ShareCardRenderer.render(context, sample())
        val name = ShareCardStore.suggestedFileName(1_800_000_000_000L)

        val uri = ShareCardStore.writeToCache(context, bitmap, name)

        assertEquals("content", uri.scheme)
        val decoded = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
        assertNotNull(decoded)
        assertEquals(ShareCardRenderer.WIDTH, decoded!!.width)
        assertEquals(ShareCardRenderer.HEIGHT, decoded.height)
    }

    @Test
    fun savesCardToGalleryUnderPicturesFolder() {
        val bitmap = ShareCardRenderer.render(context, sample())
        val name = "dhikr-test-${System.currentTimeMillis()}"

        assertTrue(ShareCardStore.saveToGallery(context, bitmap, name))

        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }
        val projection = arrayOf(
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.RELATIVE_PATH
        )

        var relativePath: String? = null
        val deadline = System.currentTimeMillis() + 3_000L
        while (relativePath == null && System.currentTimeMillis() < deadline) {
            context.contentResolver.query(
                collection,
                projection,
                "${MediaStore.Images.Media.DISPLAY_NAME}=?",
                arrayOf("$name.png"),
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    relativePath = cursor.getString(cursor.getColumnIndexOrThrow(MediaStore.Images.Media.RELATIVE_PATH))
                }
            }
            if (relativePath == null) Thread.sleep(50)
        }

        assertNotNull("Saved image was not found in MediaStore", relativePath)
        assertTrue(relativePath!!.startsWith("Pictures/"))
        assertTrue(relativePath!!.contains("ذِكْر"))

        context.contentResolver.delete(
            collection,
            "${MediaStore.Images.Media.DISPLAY_NAME}=?",
            arrayOf("$name.png")
        )
    }
}
