package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DownloadItem
import com.example.data.model.DownloadStatus
import com.example.ui.components.DownloadItemCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.viewmodel.HomeViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueScreen(
    viewModel: HomeViewModel,
    onPlayMedia: (DownloadItem) -> Unit
) {
    val downloads by viewModel.downloads.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Active Queue, 1 = Completed

    val activeList = downloads.filter {
        it.status == DownloadStatus.QUEUED ||
        it.status == DownloadStatus.DOWNLOADING ||
        it.status == DownloadStatus.PAUSED ||
        it.status == DownloadStatus.FAILED
    }

    val completedList = downloads.filter { it.status == DownloadStatus.COMPLETED }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Download Queue & History", fontWeight = FontWeight.Bold) }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Active Queue (${activeList.size})") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Completed (${completedList.size})") }
                )
            }

            val currentDisplayList = if (selectedTab == 0) activeList else completedList

            if (currentDisplayList.isEmpty()) {
                EmptyStateCard(
                    title = if (selectedTab == 0) "Queue Empty" else "No Completed Downloads",
                    description = if (selectedTab == 0) "No downloads currently in progress or queued." else "Downloaded files will appear here once finished.",
                    icon = Icons.Default.Download,
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    items(currentDisplayList, key = { it.id }) { item ->
                        DownloadItemCard(
                            item = item,
                            onPauseClick = { viewModel.pauseDownload(item.id) },
                            onResumeClick = { viewModel.resumeDownload(item.id) },
                            onCancelClick = { viewModel.cancelDownload(item.id) },
                            onRetryClick = { viewModel.retryDownload(item.id) },
                            onDeleteClick = { viewModel.deleteDownload(item.id) },
                            onFavoriteClick = { viewModel.toggleFavorite(item) },
                            onPlayClick = { onPlayMedia(item) }
                        )
                    }
                }
            }
        }
    }
}
