package com.dhikr.app.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.dhikr.app.BuildConfig
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Available(val info: UpdateInfo) : UpdateState
    data class Downloading(val info: UpdateInfo, val progress: Float?) : UpdateState
    data class ReadyToInstall(
        val info: UpdateInfo,
        val file: File,
        val needsPermission: Boolean = false
    ) : UpdateState

    data class Failed(val info: UpdateInfo?, val message: String) : UpdateState
}

enum class CheckOutcome { UP_TO_DATE, AVAILABLE, FAILED }

/**
 * Drives the whole in-app update flow: automatic check against the GitHub release feed, optional
 * manual check, download of the release APK with progress, and handing it to Android's installer.
 *
 * The user is never forced to update: an available release only shows a dialog that can be
 * postponed, and nothing is downloaded until the user taps "تحديث الآن".
 */
class UpdateManager(
    context: Context,
    private val apiUrl: String = UpdateChecker.latestReleaseApi()
) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    private var checkJob: Job? = null
    private var downloadJob: Job? = null

    val currentVersion: String get() = BuildConfig.VERSION_NAME

    /**
     * Called whenever the app comes to the foreground: re-checks the install permission after the
     * user returns from the system settings screen, then runs the throttled automatic check.
     */
    fun onForeground() {
        val current = _state.value
        if (current is UpdateState.ReadyToInstall && current.needsPermission &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            appContext.packageManager.canRequestPackageInstalls()
        ) {
            _state.value = current.copy(needsPermission = false)
        }
        autoCheck()
    }

    /**
     * Throttled automatic check: at most one request per hour so the GitHub API is never hammered
     * and a dismissed update does not pop up on every resume.
     */
    fun autoCheck() {
        val now = System.currentTimeMillis()
        if (now - prefs.getLong(KEY_LAST_CHECK, 0L) < AUTO_CHECK_INTERVAL_MS) return
        when (_state.value) {
            is UpdateState.Checking, is UpdateState.Available,
            is UpdateState.Downloading, is UpdateState.ReadyToInstall -> return
            else -> Unit
        }
        startCheck(manual = false, onOutcome = null)
    }

    /** Manual check from Settings. [onOutcome] reports the result so the screen can show a message. */
    fun checkNow(onOutcome: (CheckOutcome) -> Unit) {
        when (_state.value) {
            is UpdateState.Checking, is UpdateState.Downloading -> return
            else -> startCheck(manual = true, onOutcome = onOutcome)
        }
    }

    private fun startCheck(manual: Boolean, onOutcome: ((CheckOutcome) -> Unit)?) {
        checkJob?.cancel()
        checkJob = scope.launch {
            _state.value = UpdateState.Checking
            val result = UpdateChecker.check(currentVersion, apiUrl)
            prefs.edit().putLong(KEY_LAST_CHECK, System.currentTimeMillis()).apply()
            when (result) {
                is UpdateResult.Available -> {
                    // A previously downloaded APK for this version is reused instead of asking the
                    // user to download it again after they postponed the installation.
                    val existing = existingApk(result.info.version)
                    _state.value = if (existing != null) {
                        UpdateState.ReadyToInstall(result.info, existing)
                    } else {
                        UpdateState.Available(result.info)
                    }
                    onOutcome?.invoke(CheckOutcome.AVAILABLE)
                }
                UpdateResult.UpToDate -> {
                    _state.value = UpdateState.UpToDate
                    onOutcome?.invoke(CheckOutcome.UP_TO_DATE)
                }
                UpdateResult.Failed -> {
                    if (manual) {
                        _state.value = UpdateState.Failed(null, MESSAGE_CHECK_FAILED)
                        onOutcome?.invoke(CheckOutcome.FAILED)
                    } else {
                        // A background check while offline must stay completely silent.
                        _state.value = UpdateState.Idle
                    }
                }
            }
        }
    }

    /** Starts downloading the APK of the release currently on offer. */
    fun downloadUpdate() {
        val info = when (val current = _state.value) {
            is UpdateState.Available -> current.info
            is UpdateState.Failed -> current.info
            else -> null
        } ?: return
        val url = info.apkUrl ?: return
        if (downloadJob?.isActive == true) return

        downloadJob = scope.launch {
            _state.value = UpdateState.Downloading(info, null)
            try {
                val file = withContext(Dispatchers.IO) {
                    downloadApk(url, info.version) { progress ->
                        _state.value = UpdateState.Downloading(info, progress)
                    }
                }
                _state.value = UpdateState.ReadyToInstall(info, file)
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                _state.value = UpdateState.Failed(info, MESSAGE_DOWNLOAD_FAILED)
            }
        }
    }

    fun cancelDownload() {
        val current = _state.value as? UpdateState.Downloading ?: return
        downloadJob?.cancel()
        downloadJob = null
        _state.value = UpdateState.Available(current.info)
    }

    /** Launches Android's package installer for the downloaded APK. */
    fun install() {
        val current = _state.value as? UpdateState.ReadyToInstall ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !appContext.packageManager.canRequestPackageInstalls()
        ) {
            _state.value = current.copy(needsPermission = true)
            openInstallPermissionSettings()
            return
        }
        if (!launchInstaller(current.file)) {
            _state.value = UpdateState.Failed(
                current.info,
                "تعذّر فتح شاشة التثبيت. يمكنك فتح صفحة الإصدار لتثبيت التحديث يدويًا."
            )
        }
    }

    /** Opens the system screen that lets the user allow installing apps from ذِكْر. */
    fun openInstallPermissionSettings() {
        try {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${appContext.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            appContext.startActivity(intent)
        } catch (_: Exception) {
            // Some OEM builds do not expose this screen; the user can still allow it from settings.
        }
    }

    fun openReleasePage() {
        val info = when (val current = _state.value) {
            is UpdateState.Available -> current.info
            is UpdateState.Failed -> current.info
            else -> null
        }
        val url = info?.releaseUrl ?: UpdateChecker.releasesPage()
        try {
            appContext.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (_: Exception) {
            // No browser installed; nothing else to do.
        }
    }

    /** Hides the update dialog for now. The next check (after the throttle) offers it again. */
    fun dismiss() {
        when (_state.value) {
            is UpdateState.Available, is UpdateState.ReadyToInstall, is UpdateState.Failed ->
                _state.value = UpdateState.Idle
            else -> Unit
        }
    }

    private fun launchInstaller(file: File): Boolean = try {
        val uri = FileProvider.getUriForFile(
            appContext,
            "${appContext.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        appContext.startActivity(intent)
        true
    } catch (_: Exception) {
        false
    }

    private fun updatesDir(): File = File(appContext.filesDir, "updates").apply { mkdirs() }

    private fun apkFileFor(version: String): File {
        val safeVersion = version.replace(Regex("[^A-Za-z0-9._-]"), "_")
        return File(updatesDir(), "dhikr-$safeVersion.apk")
    }

    private fun existingApk(version: String): File? =
        apkFileFor(version).takeIf { it.isFile && it.length() > 0L }

    private suspend fun downloadApk(
        url: String,
        version: String,
        onProgress: (Float?) -> Unit
    ): File {
        val dir = updatesDir()
        val target = apkFileFor(version)
        val temp = File(dir, "${target.name}.tmp")
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 20_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "Dhikr-Android")
                setRequestProperty("Accept", "application/octet-stream")
            }
            val code = connection.responseCode
            if (code !in 200..299) throw IllegalStateException("HTTP $code")
            val total = connection.contentLengthLong
            connection.inputStream.use { input ->
                FileOutputStream(temp).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var copied = 0L
                    var lastEmit = 0L
                    while (true) {
                        coroutineContext.ensureActive()
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        copied += read
                        val now = System.currentTimeMillis()
                        if (now - lastEmit >= 120L) {
                            lastEmit = now
                            onProgress(
                                if (total > 0) (copied.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                                else null
                            )
                        }
                    }
                    output.flush()
                    if (copied <= 0L) throw IllegalStateException("empty download")
                    onProgress(1f)
                }
            }
            // A real APK is a ZIP archive; reject error pages or truncated files early.
            val head = ByteArray(2)
            FileInputStream(temp).use { stream -> stream.read(head) }
            if (head[0] != 'P'.code.toByte() || head[1] != 'K'.code.toByte()) {
                throw IllegalStateException("not an apk")
            }
            if (target.exists()) target.delete()
            if (!temp.renameTo(target)) {
                temp.copyTo(target, overwrite = true)
                temp.delete()
            }
            // Keep only the APK that is currently on offer.
            dir.listFiles()
                ?.filter { it.name != target.name && it.name.endsWith(".apk") }
                ?.forEach { it.delete() }
            return target
        } catch (e: Exception) {
            temp.delete()
            throw e
        } finally {
            connection?.disconnect()
        }
    }

    companion object {
        const val MESSAGE_CHECK_FAILED =
            "تعذّر الاتصال بخادم التحديثات. تحقق من اتصالك بالإنترنت وحاول مرة أخرى."
        const val MESSAGE_DOWNLOAD_FAILED =
            "تعذّر تنزيل التحديث. تحقق من اتصالك بالإنترنت وحاول مرة أخرى."

        private const val PREFS_NAME = "dhikr_update"
        private const val KEY_LAST_CHECK = "last_check_at"
        private const val AUTO_CHECK_INTERVAL_MS = 60 * 60 * 1000L
    }
}
