package com.example.data.db

import androidx.room.*
import com.example.data.model.FavoriteItem
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorite_items ORDER BY addedTimestamp DESC")
    fun getAllFavorites(): Flow<List<FavoriteItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(item: FavoriteItem): Long

    @Delete
    suspend fun deleteFavorite(item: FavoriteItem)

    @Query("DELETE FROM favorite_items WHERE url = :url")
    suspend fun deleteFavoriteByUrl(url: String)
}
