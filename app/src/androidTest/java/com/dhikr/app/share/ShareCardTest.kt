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

    /** Rows that contain ink (anything different from the plain vertical-gradient backdrop). */
    private fun inkRowSegments(bitmap: Bitmap): List<IntRange> {
        val rows = BooleanArray(bitmap.height)
        for (y in 0 until bitmap.height) {
            val backdrop = bitmap.getPixel(4, y)
            for (x in 40 until bitmap.width - 40 step 3) {
                val pixel = bitmap.getPixel(x, y)
                val delta = kotlin.math.abs(Color.red(pixel) - Color.red(backdrop)) +
                    kotlin.math.abs(Color.green(pixel) - Color.green(backdrop)) +
                    kotlin.math.abs(Color.blue(pixel) - Color.blue(backdrop))
                if (delta > 30) {
                    rows[y] = true
                    break
                }
            }
        }
        val segments = mutableListOf<IntRange>()
        var start = -1
        for (y in 0..bitmap.height) {
            val ink = y < bitmap.height && rows[y]
            if (ink && start < 0) start = y
            if (!ink && start >= 0) {
                if (segments.isNotEmpty() && start - segments.last().last <= 4) {
                    segments[segments.size - 1] = segments.last().first..(y - 1)
                } else {
                    segments += start until y
                }
                start = -1
            }
        }
        return segments
    }

    @Test
    fun rendersFullSizeCardWithBrandedBackground() {
        val data = sample()
        val bitmap = ShareCardRenderer.render(context, data)

        assertEquals(ShareCardRenderer.WIDTH, bitmap.width)
        assertEquals(ShareCardRenderer.heightFor(context, data), bitmap.height)
        // The counter area is painted (opaque), and the top/bottom of the gradient differ.
        assertNotEquals(0, bitmap.getPixel(540, bitmap.height / 2))
        assertNotEquals(bitmap.getPixel(540, 10), bitmap.getPixel(540, bitmap.height - 10))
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
            assertEquals(ShareCardRenderer.heightFor(context, data), bitmap.height)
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
        assertNotEquals(classicLight.getPixel(540, classicLight.height / 2), classicLight.getPixel(16, 16))
        // The backdrop is the app's own ivory gradient in light mode, not the old emerald card.
        assertTrue(Color.red(classicLight.getPixel(16, 16)) > 200)
        assertTrue(Color.red(classicDark.getPixel(16, 16)) < 60)
    }

    @Test
    fun blankTitleDrawsNoTextBetweenTheWordmarkAndTheMedallion() {
        val bitmap = ShareCardRenderer.render(context, sample().copy(title = "   ", description = "  "))
        val segments = inkRowSegments(bitmap)

        // The first tall ink block is the medallion. Before it only the wordmark (segment 0) and
        // possibly the thin ornament may appear; a repeated «ذكر» title would be a ~50px block.
        val medallionIndex = segments.indexOfFirst { it.last - it.first > 300 }
        assertTrue("medallion not found: $segments", medallionIndex in 1..2)
        for (index in 1 until medallionIndex) {
            val blockHeight = segments[index].last - segments[index].first + 1
            assertTrue("unexpected text between header and medallion: ${segments[index]}", blockHeight <= 30)
        }
    }

    @Test
    fun cardHeightFitsItsContentWithoutDeadSpace() {
        val minimalData = sample(count = 7, target = null).copy(title = "", description = "")
        val fullData = sample()
        val longData = sample(count = 999, target = 1000).copy(
            title = "ذكر طويل جدًا ".repeat(10),
            description = "وصف طويل ".repeat(24)
        )
        val minimal = ShareCardRenderer.render(context, minimalData)
        val full = ShareCardRenderer.render(context, fullData)
        val long = ShareCardRenderer.render(context, longData)

        assertEquals(ShareCardRenderer.heightFor(context, minimalData), minimal.height)
        assertTrue("minimal card should be nearly square, was ${minimal.height}", minimal.height in 940..1130)
        assertTrue("a titled card must be taller than a bare one", full.height > minimal.height + 150)
        assertTrue("a two-line title and description need more room", long.height > full.height + 60)

        // The card only grows to fit its content: the outer margins stay small on every variant.
        listOf(minimal, full, long).forEach { bitmap ->
            val segments = inkRowSegments(bitmap)
            val topMargin = segments.first().first
            val bottomMargin = bitmap.height - 1 - segments.last().last
            assertTrue("top margin too large: $topMargin", topMargin in 30..80)
            assertTrue("bottom margin too large: $bottomMargin", bottomMargin in 30..80)
        }
    }

    @Test
    fun footerPrintsTheDownloadLinkAtTheVeryBottom() {
        assertTrue(ShareCardRenderer.DOWNLOAD_URL.startsWith("https://github.com/Mahmoudamier/dhikr/"))
        assertTrue(ShareCardRenderer.DOWNLOAD_URL.endsWith("/Dhikr-release.apk"))
        val bitmap = ShareCardRenderer.render(context, sample())

        // The bottom strip carries the small download label and link: plenty of pixels differ from
        // the plain backdrop of the same row.
        var inkPixels = 0
        for (y in bitmap.height - 120 until bitmap.height - 16 step 2) {
            val backdrop = bitmap.getPixel(8, y)
            for (x in 60..1020 step 4) {
                if (bitmap.getPixel(x, y) != backdrop) inkPixels++
            }
        }
        assertTrue("footer looks empty ($inkPixels ink pixels)", inkPixels > 150)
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
                .copy(theme = TasbeehTheme.GEOMETRIC, title = "", description = ""),
            "card-light-notitle.png" to sample(count = 7, target = null)
                .copy(theme = TasbeehTheme.MINIMAL, title = "", description = ""),
            "card-light-progress.png" to sample(count = 22, target = 33).copy(title = "الاستغفار", description = ""),
            "card-light-long.png" to sample(count = 999, target = 1000).copy(
                theme = TasbeehTheme.NIGHT,
                title = "ذكر طويل جدًا ".repeat(10),
                description = "وصف طويل ".repeat(24)
            )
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
        assertEquals(ShareCardRenderer.heightFor(context, sample()), decoded.height)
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
