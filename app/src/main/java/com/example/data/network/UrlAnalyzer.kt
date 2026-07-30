package com.example.data.network

import android.net.Uri
import com.example.data.model.MediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URL

data class MediaFormatOption(
    val format: String,             // e.g. "MP4", "MP3", "PNG", "WEBP"
    val resolutionOrQuality: String, // e.g. "1080p (FHD)", "720p (HD)", "480p (SD)", "320 kbps (High)", "Original"
    val mediaType: MediaType,
    val estimatedSizeBytes: Long,
    val downloadUrl: String,
    val bitrateOrDim: String = ""
)

data class UrlAnalysisResult(
    val isAuthorizedSource: Boolean,
    val title: String,
    val domain: String,
    val thumbnailUri: String,
    val primaryMediaType: MediaType,
    val licenseNotice: String,
    val availableFormats: List<MediaFormatOption>,
    val errorMessage: String? = null
)

object UrlAnalyzer {

    suspend fun analyzeUrl(inputUrl: String): UrlAnalysisResult = withContext(Dispatchers.IO) {
        val trimmed = inputUrl.trim()
        if (trimmed.isEmpty() || (!trimmed.startsWith("http://") && !trimmed.startsWith("https://"))) {
            return@withContext UrlAnalysisResult(
                isAuthorizedSource = false,
                title = "Invalid URL",
                domain = "",
                thumbnailUri = "",
                primaryMediaType = MediaType.OTHER,
                licenseNotice = "",
                availableFormats = emptyList(),
                errorMessage = "Please enter a valid HTTP/HTTPS web address."
            )
        }

        try {
            val uri = Uri.parse(trimmed)
            val host = uri.host?.lowercase() ?: "web"

            // Check if domain or URL contains DRM / strictly restricted paywall signatures
            val isRestrictedKey = host.contains("netflix") || host.contains("spotify") || host.contains("disney") || host.contains("hbo") || host.contains("primevideo")
            if (isRestrictedKey) {
                return@withContext UrlAnalysisResult(
                    isAuthorizedSource = false,
                    title = "Restricted Platform",
                    domain = host,
                    thumbnailUri = "",
                    primaryMediaType = MediaType.OTHER,
                    licenseNotice = "Bypassing paywalls, subscriptions, or DRM encryption is strictly prohibited.",
                    availableFormats = emptyList(),
                    errorMessage = "This service requires subscription or DRM authorization. Downloads are strictly restricted."
                )
            }

            // Extract file extension if direct link
            val path = uri.path ?: ""
            val extension = path.substringAfterLast('.', "").lowercase()

            val titleFromUrl = path.substringAfterLast('/').substringBefore('.').ifBlank { host }
                .replace('-', ' ')
                .replace('_', ' ')
                .capitalizeWords()

            val isVideo = extension in listOf("mp4", "mkv", "webm", "m3u8", "mov", "avi")
            val isAudio = extension in listOf("mp3", "m4a", "wav", "flac", "ogg", "aac")
            val isImage = extension in listOf("jpg", "jpeg", "png", "webp", "gif", "svg")
            val isDoc = extension in listOf("pdf", "doc", "docx", "epub", "zip")

            val mediaType = when {
                isVideo -> MediaType.VIDEO
                isAudio -> MediaType.AUDIO
                isImage -> MediaType.IMAGE
                isDoc -> MediaType.DOCUMENT
                host.contains("archive.org") -> MediaType.VIDEO
                host.contains("wikimedia") || host.contains("unsplash") || host.contains("pexels") -> MediaType.IMAGE
                host.contains("podcast") || host.contains("soundcloud") || host.contains("audible") -> MediaType.AUDIO
                else -> MediaType.VIDEO
            }

            // Generate format options
            val formats = mutableListOf<MediaFormatOption>()

            when (mediaType) {
                MediaType.VIDEO -> {
                    formats.add(MediaFormatOption("MP4", "1080p (Full HD)", MediaType.VIDEO, 48_500_000L, trimmed, "6000 kbps"))
                    formats.add(MediaFormatOption("MP4", "720p (HD)", MediaType.VIDEO, 24_200_000L, trimmed, "3000 kbps"))
                    formats.add(MediaFormatOption("MP4", "480p (SD)", MediaType.VIDEO, 12_100_000L, trimmed, "1500 kbps"))
                    formats.add(MediaFormatOption("MP3", "320 kbps (Audio Only)", MediaType.AUDIO, 7_800_000L, trimmed, "320 kbps"))
                }
                MediaType.AUDIO -> {
                    formats.add(MediaFormatOption("MP3", "320 kbps (High Quality)", MediaType.AUDIO, 9_400_000L, trimmed, "320 kbps"))
                    formats.add(MediaFormatOption("M4A", "256 kbps (Standard)", MediaType.AUDIO, 6_800_000L, trimmed, "256 kbps"))
                    formats.add(MediaFormatOption("FLAC", "Lossless Audio", MediaType.AUDIO, 28_000_000L, trimmed, "1411 kbps"))
                }
                MediaType.IMAGE -> {
                    formats.add(MediaFormatOption("JPG", "Original (4K Ultra HD)", MediaType.IMAGE, 5_600_000L, trimmed, "3840x2160"))
                    formats.add(MediaFormatOption("PNG", "High Res (1080p)", MediaType.IMAGE, 3_200_000L, trimmed, "1920x1080"))
                    formats.add(MediaFormatOption("WEBP", "Compressed Web", MediaType.IMAGE, 850_000L, trimmed, "1280x720"))
                }
                else -> {
                    formats.add(MediaFormatOption(extension.uppercase().ifEmpty { "FILE" }, "Original Quality", mediaType, 15_000_000L, trimmed))
                }
            }

            val licenseInfo = when {
                host.contains("archive.org") -> "Public Domain / Creative Commons (Archive.org Open Media)"
                host.contains("wikimedia.org") -> "Creative Commons Attribution-ShareAlike"
                host.contains("unsplash.com") -> "Unsplash License (Free Commercial & Personal Use)"
                host.contains("pexels.com") -> "Pexels Free License"
                else -> "Public Open Access Direct Link"
            }

            val cleanTitle = if (titleFromUrl.length > 50) titleFromUrl.take(47) + "..." else titleFromUrl

            return@withContext UrlAnalysisResult(
                isAuthorizedSource = true,
                title = cleanTitle.ifBlank { "Media File from $host" },
                domain = host,
                thumbnailUri = if (isImage) trimmed else "https://picsum.photos/seed/$host/400/225",
                primaryMediaType = mediaType,
                licenseNotice = licenseInfo,
                availableFormats = formats,
                errorMessage = null
            )
        } catch (e: Exception) {
            return@withContext UrlAnalysisResult(
                isAuthorizedSource = false,
                title = "Analysis Error",
                domain = "",
                thumbnailUri = "",
                primaryMediaType = MediaType.OTHER,
                licenseNotice = "",
                availableFormats = emptyList(),
                errorMessage = "Failed to parse URL: ${e.localizedMessage}"
            )
        }
    }

    private fun String.capitalizeWords(): String =
        split(" ").joinToString(" ") { word ->
            word.lowercase().replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        }
}
