package com.example.data.db

import androidx.room.*
import com.example.data.model.RecentUrl
import kotlinx.coroutines.flow.Flow

@Dao
interface RecentUrlDao {
    @Query("SELECT * FROM recent_urls ORDER BY lastVisited DESC LIMIT 20")
    fun getRecentUrls(): Flow<List<RecentUrl>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecentUrl(url: RecentUrl): Long

    @Query("DELETE FROM recent_urls WHERE id = :id")
    suspend fun deleteRecentUrl(id: Long)

    @Query("DELETE FROM recent_urls")
    suspend fun clearRecentUrls()
}
