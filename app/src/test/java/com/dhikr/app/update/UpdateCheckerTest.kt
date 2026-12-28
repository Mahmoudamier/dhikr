package com.dhikr.app.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {

    private fun releaseJson(
        tag: String,
        body: String = "إصلاحات وتحسينات",
        htmlUrl: String = "https://github.com/Mahmoudamier/dhikr/releases/tag/$tag",
        assets: String = ""
    ): String = """
        {
          "tag_name": "$tag",
          "name": "ذِكْر $tag",
          "body": "$body",
          "html_url": "$htmlUrl",
          "assets": [$assets]
        }
    """.trimIndent()

    private fun asset(name: String, url: String, size: Long = 1234L): String =
        """{"name":"$name","size":$size,"browser_download_url":"$url"}"""

    @Test
    fun stripsLeadingVFromTags() {
        assertEquals("1.2.3", UpdateChecker.normalizeVersion("v1.2.3"))
        assertEquals("1.2.3", UpdateChecker.normalizeVersion("V1.2.3"))
        assertEquals("1.2.3", UpdateChecker.normalizeVersion(" 1.2.3 "))
        assertEquals("1.2.3", UpdateChecker.normalizeVersion("1.2.3"))
    }

    @Test
    fun comparesVersionsNumericallyNotAlphabetically() {
        assertTrue(UpdateChecker.isNewer("1.10.0", "1.9.0"))
        assertTrue(UpdateChecker.isNewer("2.0.0", "1.9.9"))
        assertTrue(UpdateChecker.isNewer("1.0.1", "1.0.0"))
        assertTrue(UpdateChecker.isNewer("1.0.0.1", "1.0.0"))
        assertFalse(UpdateChecker.isNewer("1.0.0", "1.0.0"))
        assertFalse(UpdateChecker.isNewer("1.0", "1.0.0"))
        assertFalse(UpdateChecker.isNewer("1.0.0", "1.0.1"))
        assertFalse(UpdateChecker.isNewer("v1.2.0", "1.2.0"))
    }

    @Test
    fun reportsNewerReleaseWithReleaseApkAsset() {
        val json = releaseJson(
            tag = "v1.2.0",
            body = "ميزة المشاركة والتحديث التلقائي",
            assets = listOf(
                asset("Dhikr-v1.2.0-debug.apk", "https://example.com/debug.apk", 111L),
                asset("Dhikr-v1.2.0-release.apk", "https://example.com/release.apk", 222L)
            ).joinToString(",")
        )

        val result = UpdateChecker.parseRelease(json, "1.0.1")

        assertTrue(result is UpdateResult.Available)
        val info = (result as UpdateResult.Available).info
        assertEquals("1.2.0", info.version)
        assertEquals("v1.2.0", info.tag)
        assertEquals("ميزة المشاركة والتحديث التلقائي", info.notes)
        assertEquals("https://example.com/release.apk", info.apkUrl)
        assertEquals(222L, info.sizeBytes)
        assertEquals("https://github.com/Mahmoudamier/dhikr/releases/tag/v1.2.0", info.releaseUrl)
    }

    @Test
    fun fallsBackToFirstApkWhenNoReleaseNamedAsset() {
        val json = releaseJson(
            tag = "v1.1.0",
            assets = listOf(
                asset("notes.txt", "https://example.com/notes.txt"),
                asset("Dhikr-1.1.0.apk", "https://example.com/only.apk", 99L)
            ).joinToString(",")
        )

        val info = (UpdateChecker.parseRelease(json, "1.0.1") as UpdateResult.Available).info

        assertEquals("https://example.com/only.apk", info.apkUrl)
        assertEquals(99L, info.sizeBytes)
    }

    @Test
    fun reportsUpToDateWhenTagIsNotNewer() {
        val json = releaseJson(tag = "v1.0.1", assets = asset("app.apk", "https://example.com/a.apk"))

        assertEquals(UpdateResult.UpToDate, UpdateChecker.parseRelease(json, "1.0.1"))
        assertEquals(UpdateResult.UpToDate, UpdateChecker.parseRelease(json, "1.2.0"))
    }

    @Test
    fun releaseWithoutApkStillOffersReleasePage() {
        val json = releaseJson(tag = "v2.0.0", htmlUrl = "https://github.com/Mahmoudamier/dhikr/releases/tag/v2.0.0")

        val result = UpdateChecker.parseRelease(json, "1.0.1")

        val info = (result as UpdateResult.Available).info
        assertNull(info.apkUrl)
        assertNull(info.sizeBytes)
        assertEquals("https://github.com/Mahmoudamier/dhikr/releases/tag/v2.0.0", info.releaseUrl)
    }

    @Test
    fun releaseWithoutHtmlUrlFallsBackToReleasesPage() {
        val json = """{"tag_name":"v2.0.0","assets":[]}"""

        val info = (UpdateChecker.parseRelease(json, "1.0.1") as UpdateResult.Available).info

        assertEquals(UpdateChecker.releasesPage(), info.releaseUrl)
        assertEquals("https://github.com/Mahmoudamier/dhikr/releases", info.releaseUrl)
    }

    @Test
    fun malformedOrTaglessPayloadFails() {
        assertEquals(UpdateResult.Failed, UpdateChecker.parseRelease("not json at all", "1.0.1"))
        assertEquals(UpdateResult.Failed, UpdateChecker.parseRelease("{}", "1.0.1"))
        assertEquals(UpdateResult.Failed, UpdateChecker.parseRelease("""{"tag_name":"   "}""", "1.0.1"))
    }

    @Test
    fun apiUrlTargetsTheConfiguredRepository() {
        assertEquals(
            "https://api.github.com/repos/Mahmoudamier/dhikr/releases/latest",
            UpdateChecker.latestReleaseApi()
        )
    }

    @Test
    fun notesAreStrippedOfHtmlAndMarkdownDecoration() {
        val raw = """
            <p align="center">
              <a href="https://example.com/app.apk">
                <img src="https://img.shields.io/badge/x" alt="Download" height="58">
              </a>
            </p>

            ## ذِكْر ١.٠.٢

            - إصلاح تكبير الخط &amp; تحسينات
            - [صفحة الإصدار](https://example.com)
        """.trimIndent()

        val notes = UpdateChecker.cleanNotes(raw)

        assertFalse(notes.contains("<"))
        assertFalse(notes.contains("shields.io"))
        assertFalse(notes.contains("href"))
        assertTrue(notes.startsWith("## ذِكْر ١.٠.٢"))
        assertTrue(notes.contains("إصلاح تكبير الخط & تحسينات"))
        assertTrue(notes.contains("صفحة الإصدار"))
        assertFalse(notes.contains("(https://example.com)"))
    }

    @Test
    fun plainNotesAreKeptAsWritten() {
        val plain = "## ما الجديد\n\n- تحسين السرعة\n- إصلاح الأخطاء"
        assertEquals(plain, UpdateChecker.cleanNotes(plain))
    }

    @Test
    fun parsedReleaseUsesCleanedNotes() {
        val json = releaseJson(tag = "v2.0.0", body = "<b>جديد</b>")
        val result = UpdateChecker.parseRelease(json, "1.0.2") as UpdateResult.Available
        assertEquals("جديد", result.info.notes)
    }

    @Test
    fun summaryKeepsOnlyShortHighlightsAndDropsHeadingsAndBullets() {
        val raw = """
            ## ذِكْر ٢.٠.٠

            - أول ميزة
            * ثاني ميزة
            • ثالث ميزة
            1. رابع ميزة
            - خامس ميزة
            - سادس ميزة يجب ألا تظهر

            **سابع ميزة**
        """.trimIndent()

        val summary = UpdateChecker.summarizeNotes(raw)

        assertEquals(listOf("أول ميزة", "ثاني ميزة", "ثالث ميزة", "رابع ميزة", "خامس ميزة"), summary)
    }

    @Test
    fun summaryShortensLongLinesAtAWordBoundaryWithEllipsis() {
        val longLine = "هذه جملة طويلة جدًا عن ميزة جديدة في التطبيق لا يحتاج المستخدم إلى قراءتها كاملة في نافذة التحديث"
        val summary = UpdateChecker.summarizeNotes("• $longLine", maxBullets = 5, maxCharsPerBullet = 40)

        assertEquals(1, summary.size)
        val line = summary.single()
        assertTrue("line was: $line", line.length <= 40)
        assertTrue(line.endsWith("…"))
        assertFalse("must not cut in the middle of a word", line.contains("التطب…"))
        // The shortened line must be a prefix of the original text (minus the ellipsis).
        assertTrue(longLine.startsWith(line.removeSuffix("…")))
    }

    @Test
    fun summaryIsEmptyWhenThereIsNothingToShow() {
        assertTrue(UpdateChecker.summarizeNotes("").isEmpty())
        assertTrue(UpdateChecker.summarizeNotes("   \n\n  ").isEmpty())
        assertTrue(UpdateChecker.summarizeNotes("## عنوان فقط\n### عنوان فرعي").isEmpty())
    }

    @Test
    fun summaryTurnsAPlainParagraphIntoOneShortLine() {
        val summary = UpdateChecker.summarizeNotes("تحسينات في الأداء والاستقرار.")
        assertEquals(listOf("تحسينات في الأداء والاستقرار."), summary)
    }
}
