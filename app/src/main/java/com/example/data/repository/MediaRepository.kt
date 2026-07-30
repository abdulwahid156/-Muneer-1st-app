package com.example.data.repository

import android.content.Context
import com.example.data.db.AppDatabase
import com.example.data.db.DownloadDao
import com.example.data.db.FavoriteDao
import com.example.data.db.RecentUrlDao
import com.example.data.model.*
import com.example.data.network.DownloadManagerEngine
import com.example.data.network.UrlAnalysisResult
import com.example.data.network.UrlAnalyzer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class StorageStats(
    val totalDownloadedBytes: Long,
    val completedCount: Int,
    val videoCount: Int,
    val audioCount: Int,
    val imageCount: Int,
    val docCount: Int
)

class MediaRepository(private val context: Context) {
    private val db = AppDatabase.getDatabase(context)
    private val downloadDao: DownloadDao = db.downloadDao()
    private val favoriteDao: FavoriteDao = db.favoriteDao()
    private val recentUrlDao: RecentUrlDao = db.recentUrlDao()

    private val downloadEngine = DownloadManagerEngine(context, downloadDao)

    val allDownloads: Flow<List<DownloadItem>> = downloadDao.getAllDownloads()
    val favoriteDownloads: Flow<List<DownloadItem>> = downloadDao.getFavoriteDownloads()
    val recentUrls: Flow<List<RecentUrl>> = recentUrlDao.getRecentUrls()
    val allFavorites: Flow<List<FavoriteItem>> = favoriteDao.getAllFavorites()

    val storageStats: Flow<StorageStats> = allDownloads.map { list ->
        val completed = list.filter { it.status == DownloadStatus.COMPLETED }
        StorageStats(
            totalDownloadedBytes = completed.sumOf { it.totalBytes },
            completedCount = completed.size,
            videoCount = completed.count { it.mediaType == MediaType.VIDEO },
            audioCount = completed.count { it.mediaType == MediaType.AUDIO },
            imageCount = completed.count { it.mediaType == MediaType.IMAGE },
            docCount = completed.count { it.mediaType == MediaType.DOCUMENT }
        )
    }

    suspend fun analyzeUrl(url: String): UrlAnalysisResult {
        val result = UrlAnalyzer.analyzeUrl(url)
        if (result.isAuthorizedSource && result.domain.isNotEmpty()) {
            recentUrlDao.insertRecentUrl(
                RecentUrl(
                    url = url,
                    title = result.title,
                    domain = result.domain
                )
            )
        }
        return result
    }

    suspend fun enqueueDownload(
        title: String,
        originalUrl: String,
        downloadUrl: String,
        mediaType: MediaType,
        format: String,
        resolution: String,
        totalBytes: Long,
        thumbnailUri: String,
        sourceDomain: String
    ): Long {
        val item = DownloadItem(
            title = title,
            originalUrl = originalUrl,
            downloadUrl = downloadUrl,
            mediaType = mediaType,
            format = format,
            resolution = resolution,
            totalBytes = totalBytes,
            thumbnailUri = thumbnailUri,
            sourceDomain = sourceDomain,
            status = DownloadStatus.QUEUED
        )
        val id = downloadDao.insertDownload(item)
        val newItem = item.copy(id = id)
        downloadEngine.startDownload(newItem)
        return id
    }

    suspend fun pauseDownload(id: Long) {
        downloadEngine.pauseDownload(id)
    }

    suspend fun resumeDownload(id: Long) {
        val item = downloadDao.getDownloadById(id) ?: return
        downloadEngine.resumeDownload(item)
    }

    suspend fun cancelDownload(id: Long) {
        downloadEngine.cancelDownload(id)
    }

    suspend fun retryDownload(id: Long) {
        val item = downloadDao.getDownloadById(id) ?: return
        downloadEngine.retryDownload(item)
    }

    suspend fun deleteDownload(id: Long) {
        downloadEngine.cancelDownload(id)
        downloadDao.deleteDownloadById(id)
    }

    suspend fun toggleFavorite(id: Long, currentIsFavorite: Boolean) {
        downloadDao.updateFavoriteStatus(id, !currentIsFavorite)
    }

    suspend fun clearHistory() {
        downloadDao.clearAllDownloads()
    }

    suspend fun clearRecentUrls() {
        recentUrlDao.clearRecentUrls()
    }
}
