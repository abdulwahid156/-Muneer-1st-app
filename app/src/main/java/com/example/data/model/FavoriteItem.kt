package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favorite_items")
data class FavoriteItem(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val url: String,
    val mediaType: MediaType,
    val thumbnailUri: String = "",
    val addedTimestamp: Long = System.currentTimeMillis()
)
