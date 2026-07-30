package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.DownloadItem
import com.example.data.model.MediaType
import com.example.data.repository.MediaRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class SortOption {
    DATE_DESC,
    DATE_ASC,
    SIZE_DESC,
    NAME_ASC
}

class FileManagerViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = MediaRepository(application)

    val searchQuery = MutableStateFlow("")
    val selectedMediaTypeFilter = MutableStateFlow<MediaType?>(null)
    val sortOption = MutableStateFlow(SortOption.DATE_DESC)

    val selectedItemIds = MutableStateFlow<Set<Long>>(emptySet())
    val isSelectionMode = selectedItemIds.map { it.isNotEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val downloads: StateFlow<List<DownloadItem>> = combine(
        repository.allDownloads,
        searchQuery,
        selectedMediaTypeFilter,
        sortOption
    ) { list, query, typeFilter, sort ->
        var filtered = list.filter { it.status == com.example.data.model.DownloadStatus.COMPLETED }

        if (typeFilter != null) {
            filtered = filtered.filter { it.mediaType == typeFilter }
        }

        if (query.isNotBlank()) {
            filtered = filtered.filter {
                it.title.contains(query, ignoreCase = true) ||
                it.format.contains(query, ignoreCase = true) ||
                it.sourceDomain.contains(query, ignoreCase = true)
            }
        }

        when (sort) {
            SortOption.DATE_DESC -> filtered.sortedByDescending { it.timestamp }
            SortOption.DATE_ASC -> filtered.sortedBy { it.timestamp }
            SortOption.SIZE_DESC -> filtered.sortedByDescending { it.totalBytes }
            SortOption.NAME_ASC -> filtered.sortedBy { it.title }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun toggleSelection(id: Long) {
        val current = selectedItemIds.value.toMutableSet()
        if (current.contains(id)) current.remove(id) else current.add(id)
        selectedItemIds.value = current
    }

    fun clearSelection() {
        selectedItemIds.value = emptySet()
    }

    fun deleteSelected() {
        viewModelScope.launch {
            selectedItemIds.value.forEach { id ->
                repository.deleteDownload(id)
            }
            clearSelection()
        }
    }

    fun deleteItem(id: Long) {
        viewModelScope.launch { repository.deleteDownload(id) }
    }

    fun toggleFavorite(item: DownloadItem) {
        viewModelScope.launch { repository.toggleFavorite(item.id, item.isFavorite) }
    }
}
