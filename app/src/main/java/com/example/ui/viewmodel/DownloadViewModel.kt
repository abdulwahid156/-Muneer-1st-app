package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.MediaAiAnalyzer
import com.example.data.network.MediaFormatOption
import com.example.data.network.UrlAnalysisResult
import com.example.data.repository.MediaRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class DownloadViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = MediaRepository(application)

    val urlInput = MutableStateFlow("")

    private val _isAnalyzing = MutableStateFlow(false)
    val isAnalyzing: StateFlow<Boolean> = _isAnalyzing.asStateFlow()

    private val _analysisResult = MutableStateFlow<UrlAnalysisResult?>(null)
    val analysisResult: StateFlow<UrlAnalysisResult?> = _analysisResult.asStateFlow()

    private val _selectedFormat = MutableStateFlow<MediaFormatOption?>(null)
    val selectedFormat: StateFlow<MediaFormatOption?> = _selectedFormat.asStateFlow()

    val customFileName = MutableStateFlow("")

    private val _aiThinkingResult = MutableStateFlow<String?>(null)
    val aiThinkingResult: StateFlow<String?> = _aiThinkingResult.asStateFlow()

    private val _isAiThinking = MutableStateFlow(false)
    val isAiThinking: StateFlow<Boolean> = _isAiThinking.asStateFlow()

    fun onUrlInputChanged(newUrl: String) {
        urlInput.value = newUrl
    }

    fun analyzeInputUrl(overrideUrl: String? = null) {
        val targetUrl = overrideUrl ?: urlInput.value.trim()
        if (targetUrl.isEmpty()) return

        _isAnalyzing.value = true
        _aiThinkingResult.value = null

        viewModelScope.launch {
            val result = repository.analyzeUrl(targetUrl)
            _analysisResult.value = result
            _isAnalyzing.value = false
            if (result.availableFormats.isNotEmpty()) {
                _selectedFormat.value = result.availableFormats.first()
                customFileName.value = result.title
            }
        }
    }

    fun selectFormat(option: MediaFormatOption) {
        _selectedFormat.value = option
    }

    fun executeAiThinkingAnalysis() {
        val result = _analysisResult.value ?: return
        _isAiThinking.value = true
        viewModelScope.launch {
            val aiResponse = MediaAiAnalyzer.analyzeMediaContextWithThinking(
                urlOrTitle = result.title,
                prompt = "Analyze licensing, optimal format, content safety, and tags for this media source"
            )
            _aiThinkingResult.value = aiResponse
            _isAiThinking.value = false
        }
    }

    fun startDownload(): Boolean {
        val result = _analysisResult.value ?: return false
        val formatOption = _selectedFormat.value ?: return false
        val finalTitle = customFileName.value.ifBlank { result.title }

        viewModelScope.launch {
            repository.enqueueDownload(
                title = finalTitle,
                originalUrl = urlInput.value,
                downloadUrl = formatOption.downloadUrl,
                mediaType = formatOption.mediaType,
                format = formatOption.format,
                resolution = formatOption.resolutionOrQuality,
                totalBytes = formatOption.estimatedSizeBytes,
                thumbnailUri = result.thumbnailUri,
                sourceDomain = result.domain
            )
        }
        return true
    }

    fun resetState() {
        urlInput.value = ""
        _analysisResult.value = null
        _selectedFormat.value = null
        customFileName.value = ""
        _aiThinkingResult.value = null
    }
}
