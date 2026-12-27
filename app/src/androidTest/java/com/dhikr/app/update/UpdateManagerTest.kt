package com.dhikr.app.update

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dhikr.app.ui.components.shouldShowDialog
import java.io.Closeable
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UpdateManagerTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    private fun releaseJson(tag: String, apkUrl: String?, apkSize: Long?): String {
        val assets = if (apkUrl != null) {
            """[{"name":"Dhikr-$tag-release.apk","size":${apkSize ?: 0L},"browser_download_url":"$apkUrl"}]"""
        } else {
            "[]"
        }
        return """{"tag_name":"$tag","body":"ملاحظات الإصدار","html_url":"https://example.com/release","assets":$assets}"""
    }

    private fun awaitState(
        manager: UpdateManager,
        timeoutMs: Long = 10_000L,
        predicate: (UpdateState) -> Boolean
    ): UpdateState {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            val state = manager.state.value
            if (predicate(state)) return state
            Thread.sleep(30)
        }
        fail("Timed out waiting for update state; last=${manager.state.value}")
        error("unreachable")
    }

    @Test
    fun checkFindsNewerReleaseAndDownloadPreparesInstallableFile() {
        val apkBytes = ByteArray(96 * 1024) { index ->
            when (index) {
                0 -> 0x50; 1 -> 0x4B; 2 -> 0x03; 3 -> 0x04
                else -> (index % 251).toByte()
            }
        }
        val server = TinyHttpServer()
        server.serve("/latest", releaseJson("v9.9.9", server.baseUrl + "/app.apk", apkBytes.size.toLong()))
        server.serve("/app.apk", apkBytes)
        try {
            val manager = UpdateManager(context, server.baseUrl + "/latest")

            val latch = CountDownLatch(1)
            var outcome: CheckOutcome? = null
            manager.checkNow {
                outcome = it
                latch.countDown()
            }
            assertTrue("checkNow did not report an outcome", latch.await(10, TimeUnit.SECONDS))
            assertEquals(CheckOutcome.AVAILABLE, outcome)

            val available = manager.state.value as UpdateState.Available
            assertEquals("9.9.9", available.info.version)
            assertEquals("v9.9.9", available.info.tag)
            assertEquals("ملاحظات الإصدار", available.info.notes)
            assertEquals(apkBytes.size.toLong(), available.info.sizeBytes)
            assertEquals(server.baseUrl + "/app.apk", available.info.apkUrl)
            assertTrue(available.info.releaseUrl.isNotBlank())

            manager.downloadUpdate()
            val ready = awaitState(manager) { it is UpdateState.ReadyToInstall } as UpdateState.ReadyToInstall
            assertTrue(ready.file.exists())
            assertEquals(apkBytes.size.toLong(), ready.file.length())
            assertFalse(ready.needsPermission)
            assertEquals("dhikr-9.9.9.apk", ready.file.name)
            ready.file.delete()
        } finally {
            server.close()
        }
    }

    @Test
    fun checkReportsUpToDateWhenPublishedTagIsNotNewer() {
        val server = TinyHttpServer()
        server.serve("/latest", releaseJson("v0.0.1", null, null))
        try {
            val manager = UpdateManager(context, server.baseUrl + "/latest")

            val latch = CountDownLatch(1)
            var outcome: CheckOutcome? = null
            manager.checkNow {
                outcome = it
                latch.countDown()
            }
            assertTrue(latch.await(10, TimeUnit.SECONDS))
            assertEquals(CheckOutcome.UP_TO_DATE, outcome)
            assertEquals(UpdateState.UpToDate, manager.state.value)
        } finally {
            server.close()
        }
    }

    @Test
    fun checkFailsSilentlyForAutomaticChecksAndReportsForManualOnes() {
        // Make sure the automatic check is not skipped by the hourly throttle.
        context.getSharedPreferences("dhikr_update", Context.MODE_PRIVATE).edit().clear().commit()
        val server = TinyHttpServer() // no routes -> 404
        try {
            val manager = UpdateManager(context, server.baseUrl + "/latest")
            manager.autoCheck()
            Thread.sleep(800)
            // A background failure stays invisible: no dialog, no Failed state.
            assertEquals(UpdateState.Idle, manager.state.value)

            val latch = CountDownLatch(1)
            var outcome: CheckOutcome? = null
            manager.checkNow {
                outcome = it
                latch.countDown()
            }
            assertTrue(latch.await(10, TimeUnit.SECONDS))
            assertEquals(CheckOutcome.FAILED, outcome)
            val failed = manager.state.value as UpdateState.Failed
            assertEquals(UpdateManager.MESSAGE_CHECK_FAILED, failed.message)
            // A failed manual check without a known release must not pop the update dialog.
            assertFalse(failed.shouldShowDialog())
        } finally {
            server.close()
        }
    }

    @Test
    fun downloadFailureKeepsReleaseInfoAndOffersRetry() {
        val server = TinyHttpServer()
        server.serve("/latest", releaseJson("v5.0.0", server.baseUrl + "/missing.apk", 1000L))
        try {
            val manager = UpdateManager(context, server.baseUrl + "/latest")
            val latch = CountDownLatch(1)
            manager.checkNow { latch.countDown() }
            assertTrue(latch.await(10, TimeUnit.SECONDS))

            manager.downloadUpdate()
            val failed = awaitState(manager) { it is UpdateState.Failed } as UpdateState.Failed

            assertEquals(UpdateManager.MESSAGE_DOWNLOAD_FAILED, failed.message)
            assertNotNull(failed.info)
            assertEquals("5.0.0", failed.info?.version)
            // The downloaded file must not be left behind after a failed download.
            val leftovers = java.io.File(context.filesDir, "updates").listFiles()?.filter { it.name.contains("5.0.0") }
            assertTrue(leftovers.isNullOrEmpty())
        } finally {
            server.close()
        }
    }

    @Test
    fun dismissHidesAnAvailableUpdateUntilTheNextCheck() {
        val server = TinyHttpServer()
        server.serve("/latest", releaseJson("v3.0.0", null, null))
        try {
            val manager = UpdateManager(context, server.baseUrl + "/latest")
            val latch = CountDownLatch(1)
            manager.checkNow { latch.countDown() }
            assertTrue(latch.await(10, TimeUnit.SECONDS))
            assertTrue(manager.state.value is UpdateState.Available)

            manager.dismiss()

            assertEquals(UpdateState.Idle, manager.state.value)
        } finally {
            server.close()
        }
    }

    @Test
    fun postponedInstallationKeepsTheDownloadedApkForTheNextCheck() {
        val apkBytes = ByteArray(8 * 1024) { index ->
            when (index) {
                0 -> 0x50; 1 -> 0x4B; 2 -> 0x03; 3 -> 0x04
                else -> (index % 251).toByte()
            }
        }
        val server = TinyHttpServer()
        server.serve("/latest", releaseJson("v8.8.8", server.baseUrl + "/app.apk", apkBytes.size.toLong()))
        server.serve("/app.apk", apkBytes)
        try {
            val manager = UpdateManager(context, server.baseUrl + "/latest")
            val latch = CountDownLatch(1)
            manager.checkNow { latch.countDown() }
            assertTrue(latch.await(10, TimeUnit.SECONDS))
            manager.downloadUpdate()
            val ready = awaitState(manager) { it is UpdateState.ReadyToInstall } as UpdateState.ReadyToInstall
            val file = ready.file
            assertTrue(file.exists())

            // "لاحقًا" on the ready-to-install dialog must actually close it.
            manager.dismiss()
            assertEquals(UpdateState.Idle, manager.state.value)

            // The download route is gone: a new check must reuse the cached APK instead of failing.
            server.remove("/app.apk")
            val latch2 = CountDownLatch(1)
            manager.checkNow { latch2.countDown() }
            assertTrue(latch2.await(10, TimeUnit.SECONDS))

            val again = manager.state.value as UpdateState.ReadyToInstall
            assertEquals(file.absolutePath, again.file.absolutePath)
            assertFalse(again.needsPermission)
            file.delete()
        } finally {
            server.close()
        }
    }

    /** Minimal HTTP/1.1 server on 127.0.0.1 used to exercise the real network code paths. */
    private class TinyHttpServer : Closeable {
        private val server = ServerSocket(0, 8, InetAddress.getByName("127.0.0.1"))
        private val routes = java.util.concurrent.ConcurrentHashMap<String, ByteArray>()
        private val executor = Executors.newCachedThreadPool()
        @Volatile
        private var running = true

        val baseUrl: String get() = "http://127.0.0.1:${server.localPort}"

        init {
            Thread {
                while (running) {
                    try {
                        val socket = server.accept()
                        executor.execute { handle(socket) }
                    } catch (_: Exception) {
                        // Server socket closed.
                    }
                }
            }.apply { isDaemon = true; start() }
        }

        fun serve(path: String, body: String) {
            routes[path] = body.toByteArray(Charsets.UTF_8)
        }

        fun serve(path: String, body: ByteArray) {
            routes[path] = body
        }

        fun remove(path: String) {
            routes.remove(path)
        }

        private fun handle(socket: Socket) {
            socket.use { client ->
                val reader = client.getInputStream().bufferedReader(Charsets.UTF_8)
                val requestLine = reader.readLine() ?: return
                while (true) {
                    val line = reader.readLine() ?: break
                    if (line.isEmpty()) break
                }
                val path = requestLine.split(' ').getOrNull(1) ?: "/"
                val body = routes[path]
                val out = client.getOutputStream()
                if (body == null) {
                    out.write("HTTP/1.1 404 Not Found\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".toByteArray())
                } else {
                    val header = buildString {
                        append("HTTP/1.1 200 OK\r\n")
                        append("Content-Type: application/octet-stream\r\n")
                        append("Content-Length: ${body.size}\r\n")
                        append("Connection: close\r\n\r\n")
                    }
                    out.write(header.toByteArray())
                    out.write(body)
                }
                out.flush()
            }
        }

        override fun close() {
            running = false
            server.close()
            executor.shutdownNow()
        }
    }
}
