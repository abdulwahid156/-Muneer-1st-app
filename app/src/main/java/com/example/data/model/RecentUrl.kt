package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "recent_urls")
data class RecentUrl(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val url: String,
    val title: String = "",
    val domain: String = "",
    val lastVisited: Long = System.currentTimeMillis()
)
