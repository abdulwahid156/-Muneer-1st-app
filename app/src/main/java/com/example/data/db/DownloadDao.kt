package com.example.data.db

import androidx.room.*
import com.example.data.model.DownloadItem
import com.example.data.model.DownloadStatus
import com.example.data.model.MediaType
import kotlinx.coroutines.flow.Flow

@Dao
interface DownloadDao {
    @Query("SELECT * FROM download_items ORDER BY timestamp DESC")
    fun getAllDownloads(): Flow<List<DownloadItem>>

    @Query("SELECT * FROM download_items WHERE status = :status ORDER BY timestamp DESC")
    fun getDownloadsByStatus(status: DownloadStatus): Flow<List<DownloadItem>>

    @Query("SELECT * FROM download_items WHERE mediaType = :mediaType ORDER BY timestamp DESC")
    fun getDownloadsByMediaType(mediaType: MediaType): Flow<List<DownloadItem>>

    @Query("SELECT * FROM download_items WHERE isFavorite = 1 ORDER BY timestamp DESC")
    fun getFavoriteDownloads(): Flow<List<DownloadItem>>

    @Query("SELECT * FROM download_items WHERE id = :id")
    suspend fun getDownloadById(id: Long): DownloadItem?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDownload(item: DownloadItem): Long

    @Update
    suspend fun updateDownload(item: DownloadItem)

    @Query("UPDATE download_items SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: DownloadStatus)

    @Query("UPDATE download_items SET downloadedBytes = :bytes, speedKbps = :speed, remainingSeconds = :eta WHERE id = :id")
    suspend fun updateProgress(id: Long, bytes: Long, speed: Float, eta: Int)

    @Query("UPDATE download_items SET isFavorite = :isFav WHERE id = :id")
    suspend fun updateFavoriteStatus(id: Long, isFav: Boolean)

    @Delete
    suspend fun deleteDownload(item: DownloadItem)

    @Query("DELETE FROM download_items WHERE id = :id")
    suspend fun deleteDownloadById(id: Long)

    @Query("DELETE FROM download_items")
    suspend fun clearAllDownloads()
}
