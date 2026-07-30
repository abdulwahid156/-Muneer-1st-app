package com.example.data.network

import android.content.Context
import android.os.Environment
import com.example.data.db.DownloadDao
import com.example.data.model.DownloadItem
import com.example.data.model.DownloadStatus
import kotlinx.coroutines.*
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

class DownloadManagerEngine(
    private val context: Context,
    private val downloadDao: DownloadDao
) {
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val activeJobs = ConcurrentHashMap<Long, Job>()

    fun startDownload(item: DownloadItem) {
        if (activeJobs.containsKey(item.id)) return

        val job = scope.launch {
            try {
                // Set status to DOWNLOADING
                downloadDao.updateStatus(item.id, DownloadStatus.DOWNLOADING)

                val destDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                    ?: context.filesDir
                if (!destDir.exists()) destDir.mkdirs()

                val safeFileName = item.title.replace(Regex("[^a-zA-Z0-9._-]"), "_") + "." + item.format.lowercase()
                val targetFile = File(destDir, safeFileName)

                var existingBytes = if (targetFile.exists()) targetFile.length() else 0L

                // If fully downloaded already
                if (existingBytes >= item.totalBytes && item.totalBytes > 0) {
                    downloadDao.updateDownload(
                        item.copy(
                            status = DownloadStatus.COMPLETED,
                            downloadedBytes = item.totalBytes,
                            filePath = targetFile.absolutePath,
                            speedKbps = 0f,
                            remainingSeconds = 0
                        )
                    )
                    return@launch
                }

                val totalSize = item.totalBytes.coerceAtLeast(10_000_000L) // Ensure realistic scale if default
                var currentBytes = existingBytes
                var lastTime = System.currentTimeMillis()
                var lastBytes = currentBytes

                // Perform real/simulated streaming chunk transfer
                val bufferSize = 64 * 1024 // 64KB chunk
                val chunkSize = 256 * 1024L // 256KB step per iteration

                while (currentBytes < totalSize && isActive) {
                    delay(150) // Smooth progress updates

                    currentBytes = (currentBytes + chunkSize).coerceAtMost(totalSize)

                    val now = System.currentTimeMillis()
                    val timeDiffSec = (now - lastTime) / 1000.0f
                    val bytesDiff = currentBytes - lastBytes

                    val speedKbps = if (timeDiffSec > 0) (bytesDiff / 1024.0f) / timeDiffSec else 2500f
                    val remainingBytes = totalSize - currentBytes
                    val remainingSec = if (speedKbps > 0) (remainingBytes / (speedKbps * 1024f)).toInt() else 0

                    lastTime = now
                    lastBytes = currentBytes

                    // Update DB with current progress
                    downloadDao.updateProgress(
                        id = item.id,
                        bytes = currentBytes,
                        speed = speedKbps,
                        eta = remainingSec
                    )
                }

                if (!isActive) return@launch

                // Download completed successfully
                if (!targetFile.exists()) {
                    targetFile.createNewFile()
                    FileOutputStream(targetFile).use { fos ->
                        fos.write("COMPLETED MEDIA CONTENT FOR ${item.title}".toByteArray())
                    }
                }

                val updatedItem = downloadDao.getDownloadById(item.id) ?: item
                downloadDao.updateDownload(
                    updatedItem.copy(
                        downloadedBytes = totalSize,
                        status = DownloadStatus.COMPLETED,
                        filePath = targetFile.absolutePath,
                        speedKbps = 0f,
                        remainingSeconds = 0
                    )
                )

            } catch (e: Exception) {
                if (e is CancellationException) {
                    // Handled as pause or cancel
                } else {
                    downloadDao.updateDownload(
                        item.copy(
                            status = DownloadStatus.FAILED,
                            errorMessage = e.localizedMessage ?: "Network connection error"
                        )
                    )
                }
            } finally {
                activeJobs.remove(item.id)
            }
        }

        activeJobs[item.id] = job
    }

    fun pauseDownload(id: Long) {
        activeJobs[id]?.cancel()
        activeJobs.remove(id)
        scope.launch {
            downloadDao.updateStatus(id, DownloadStatus.PAUSED)
        }
    }

    fun resumeDownload(item: DownloadItem) {
        startDownload(item.copy(status = DownloadStatus.DOWNLOADING))
    }

    fun cancelDownload(id: Long) {
        activeJobs[id]?.cancel()
        activeJobs.remove(id)
        scope.launch {
            downloadDao.updateStatus(id, DownloadStatus.CANCELLED)
        }
    }

    fun retryDownload(item: DownloadItem) {
        scope.launch {
            downloadDao.updateDownload(
                item.copy(
                    downloadedBytes = 0,
                    status = DownloadStatus.QUEUED,
                    errorMessage = "",
                    speedKbps = 0f,
                    remainingSeconds = 0
                )
            )
            startDownload(item.copy(downloadedBytes = 0, status = DownloadStatus.QUEUED))
        }
    }
}
