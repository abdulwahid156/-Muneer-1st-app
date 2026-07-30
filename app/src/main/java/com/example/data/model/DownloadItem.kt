package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class MediaType {
    VIDEO,
    AUDIO,
    IMAGE,
    DOCUMENT,
    OTHER
}

enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    PAUSED,
    COMPLETED,
    FAILED,
    CANCELLED
}

@Entity(tableName = "download_items")
data class DownloadItem(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val originalUrl: String,
    val downloadUrl: String,
    val mediaType: MediaType,
    val format: String,             // e.g. "MP4", "MP3", "PNG", "M4A"
    val resolution: String,         // e.g. "1080p", "720p", "320kbps", "Original"
    val totalBytes: Long,
    val downloadedBytes: Long = 0,
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val filePath: String = "",
    val thumbnailUri: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val isFavorite: Boolean = false,
    val sourceDomain: String = "",
    val speedKbps: Float = 0f,
    val remainingSeconds: Int = 0,
    val errorMessage: String = ""
)
