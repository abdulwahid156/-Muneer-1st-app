package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.MediaRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

enum class AppThemeMode {
    SYSTEM,
    DARK,
    LIGHT
}

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = MediaRepository(application)

    val themeMode = MutableStateFlow(AppThemeMode.DARK)
    val wifiOnlyDownload = MutableStateFlow(false)
    val maxConcurrentDownloads = MutableStateFlow(3)
    val downloadFolder = MutableStateFlow("Storage/Downloads/MuneerMedia")
    val autoResumeOnWifi = MutableStateFlow(true)
    val notifyOnComplete = MutableStateFlow(true)

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
            repository.clearRecentUrls()
        }
    }

    fun setTheme(mode: AppThemeMode) {
        themeMode.value = mode
    }

    fun setWifiOnly(wifiOnly: Boolean) {
        wifiOnlyDownload.value = wifiOnly
    }
}
