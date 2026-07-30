package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.DownloadItem
import com.example.data.model.RecentUrl
import com.example.data.repository.MediaRepository
import com.example.data.repository.StorageStats
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    val repository = MediaRepository(application)

    val downloads: StateFlow<List<DownloadItem>> = repository.allDownloads
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentUrls: StateFlow<List<RecentUrl>> = repository.recentUrls
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val storageStats: StateFlow<StorageStats> = repository.storageStats
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StorageStats(0, 0, 0, 0, 0, 0))

    val activeDownloadsCount: StateFlow<Int> = downloads.map { list ->
        list.count { it.status == com.example.data.model.DownloadStatus.DOWNLOADING || it.status == com.example.data.model.DownloadStatus.QUEUED }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    fun pauseDownload(id: Long) = viewModelScope.launch { repository.pauseDownload(id) }
    fun resumeDownload(id: Long) = viewModelScope.launch { repository.resumeDownload(id) }
    fun cancelDownload(id: Long) = viewModelScope.launch { repository.cancelDownload(id) }
    fun retryDownload(id: Long) = viewModelScope.launch { repository.retryDownload(id) }
    fun toggleFavorite(item: DownloadItem) = viewModelScope.launch { repository.toggleFavorite(item.id, item.isFavorite) }
    fun deleteDownload(id: Long) = viewModelScope.launch { repository.deleteDownload(id) }
}
