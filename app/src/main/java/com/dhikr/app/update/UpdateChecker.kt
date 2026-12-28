package com.dhikr.app.update

import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** A published GitHub release that is newer than the running build. */
data class UpdateInfo(
    val version: String,
    val tag: String,
    val notes: String,
    val apkUrl: String?,
    val releaseUrl: String,
    val sizeBytes: Long?
)

sealed interface UpdateResult {
    data object UpToDate : UpdateResult
    data class Available(val info: UpdateInfo) : UpdateResult
    data object Failed : UpdateResult
}

/**
 * Reads the latest public release of [REPO] from the GitHub Releases API.
 *
 * Publishing an update is just a matter of creating a release on GitHub with a tag such as
 * "v1.0.1" and attaching an APK asset; every installed copy of the app discovers it on its next
 * check and offers a one-tap in-app install.
 */
object UpdateChecker {

    const val REPO = "Mahmoudamier/dhikr"

    /** The update dialog never shows more than this many highlights. */
    const val MAX_UPDATE_BULLETS = 5

    /** Longest highlight (in characters) kept for the update dialog; longer lines are shortened. */
    const val MAX_BULLET_CHARS = 90

    fun latestReleaseApi(repo: String = REPO): String =
        "https://api.github.com/repos/$repo/releases/latest"

    fun releasesPage(repo: String = REPO): String = "https://github.com/$repo/releases"

    /** Network call. Returns [UpdateResult.Failed] for any connectivity or server problem. */
    suspend fun check(
        currentVersion: String,
        apiUrl: String = latestReleaseApi()
    ): UpdateResult = withContext(Dispatchers.IO) {
        try {
            val connection = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 15_000
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Dhikr-Android")
            }
            try {
                if (connection.responseCode != 200) return@withContext UpdateResult.Failed
                val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                parseRelease(body, currentVersion)
            } finally {
                connection.disconnect()
            }
        } catch (_: Exception) {
            UpdateResult.Failed
        }
    }

    /** Parses a GitHub "latest release" JSON payload. Pure and unit-tested. */
    fun parseRelease(json: String, currentVersion: String): UpdateResult {
        val root = try {
            JSONObject(json)
        } catch (_: Exception) {
            return UpdateResult.Failed
        }
        val tag = root.optString("tag_name").trim()
        if (tag.isBlank()) return UpdateResult.Failed

        val version = normalizeVersion(tag)
        if (!isNewer(version, currentVersion)) return UpdateResult.UpToDate

        val releaseUrl = root.optString("html_url").trim().ifBlank { releasesPage() }
        val apk = findApkAsset(root)
        return UpdateResult.Available(
            UpdateInfo(
                version = version,
                tag = tag,
                notes = cleanNotes(root.optString("body")),
                apkUrl = apk?.first,
                releaseUrl = releaseUrl,
                sizeBytes = apk?.second
            )
        )
    }

    /**
     * Turns the raw GitHub release body into plain text for the "ما الجديد" section: Markdown
     * images are dropped, links keep only their label, HTML tags and entities (such as the download
     * badge some releases carry at the top) are removed, and leftover blank lines are collapsed.
     */
    fun cleanNotes(raw: String): String {
        var text = raw.replace("\r\n", "\n").replace('\r', '\n')
        text = text.replace(Regex("!\\[[^\\]]*]\\([^)]*\\)"), "")
        text = text.replace(Regex("\\[([^\\]]+)]\\([^)]*\\)"), "$1")
        text = text.replace(Regex("<[^>]*>"), "")
        text = text.replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
        text = text.lines().joinToString("\n") { it.trim() }
        text = text.replace(Regex("\n{3,}"), "\n\n")
        return text.trim()
    }

    /**
     * Condenses raw release notes into the short list of highlights shown in the update dialog:
     * Markdown headings are skipped, bullet glyphs are stripped, and at most [maxBullets] lines are
     * kept, each shortened to [maxCharsPerBullet] characters at a word boundary. This keeps the
     * dialog readable even when a release body is long.
     */
    fun summarizeNotes(
        raw: String,
        maxBullets: Int = MAX_UPDATE_BULLETS,
        maxCharsPerBullet: Int = MAX_BULLET_CHARS
    ): List<String> {
        if (maxBullets <= 0 || maxCharsPerBullet <= 1) return emptyList()
        val bullets = mutableListOf<String>()
        for (rawLine in cleanNotes(raw).split('\n')) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue
            // Markdown headings are titles, not highlights.
            if (Regex("^#{1,6}\\s").containsMatchIn(line)) continue
            var text = line
                .replace(Regex("^([-*•·–—✓✔✅]|\\d+[.)])\\s*"), "")
                .replace(Regex("^[*_`]+|[*_`]+$"), "")
                .trim()
            if (text.isEmpty()) continue
            if (text.length > maxCharsPerBullet) text = shortenAtWord(text, maxCharsPerBullet)
            bullets += text
            if (bullets.size >= maxBullets) break
        }
        return bullets
    }

    private fun shortenAtWord(text: String, maxChars: Int): String {
        val cut = text.take(maxChars - 1)
        val lastSpace = cut.lastIndexOf(' ')
        val base = if (lastSpace >= maxChars / 2) cut.substring(0, lastSpace) else cut
        return base.trimEnd(' ', '،', '؛', ',', '.') + "…"
    }

    /**
     * Picks the APK asset to download. When several APKs are attached (for example a debug and a
     * release build), an asset whose name contains "release" wins; otherwise the first one is used.
     */
    private fun findApkAsset(root: JSONObject): Pair<String, Long?>? {
        val assets = root.optJSONArray("assets") ?: return null
        val candidates = mutableListOf<Triple<String, String, Long?>>()
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name")
            val url = asset.optString("browser_download_url").trim()
            if (name.endsWith(".apk", ignoreCase = true) && url.isNotBlank()) {
                val size = asset.optLong("size").takeIf { it > 0 }
                candidates += Triple(name, url, size)
            }
        }
        val chosen = candidates.firstOrNull { it.first.contains("release", ignoreCase = true) }
            ?: candidates.firstOrNull()
            ?: return null
        return chosen.second to chosen.third
    }

    /** True when [latest] is a strictly greater semantic version than [current]. */
    fun isNewer(latest: String, current: String): Boolean {
        val a = versionParts(latest)
        val b = versionParts(current)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    fun normalizeVersion(tag: String): String =
        tag.trim().trimStart('v', 'V').ifBlank { tag.trim() }

    private fun versionParts(version: String): List<Int> =
        normalizeVersion(version)
            .substringBefore('-')
            .substringBefore('+')
            .split('.')
            .map { part -> part.takeWhile { it.isDigit() }.toIntOrNull() ?: 0 }
}
