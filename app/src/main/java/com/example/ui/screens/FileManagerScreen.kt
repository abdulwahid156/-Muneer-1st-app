package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MediaType
import com.example.ui.components.DownloadItemCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.viewmodel.FileManagerViewModel
import com.example.ui.viewmodel.SortOption

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileManagerScreen(
    viewModel: FileManagerViewModel,
    onPlayMedia: (com.example.data.model.DownloadItem) -> Unit
) {
    val downloads by viewModel.downloads.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedFilter by viewModel.selectedMediaTypeFilter.collectAsState()
    val sortOption by viewModel.sortOption.collectAsState()
    val selectedIds by viewModel.selectedItemIds.collectAsState()
    val isSelectionMode by viewModel.isSelectionMode.collectAsState()

    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isSelectionMode) "${selectedIds.size} Selected" else "File Manager", fontWeight = FontWeight.Bold) },
                actions = {
                    if (isSelectionMode) {
                        IconButton(onClick = {
                            val itemsToShare = downloads.filter { selectedIds.contains(it.id) }
                            if (itemsToShare.isNotEmpty()) {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "*/*"
                                    putExtra(Intent.EXTRA_TEXT, "Sharing downloaded media files via First App by Muneer")
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share Media Files"))
                            }
                        }) {
                            Icon(Icons.Default.Share, contentDescription = "Share")
                        }

                        IconButton(onClick = { viewModel.deleteSelected() }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete")
                        }

                        IconButton(onClick = { viewModel.clearSelection() }) {
                            Icon(Icons.Default.Close, contentDescription = "Cancel")
                        }
                    } else {
                        // Sort menu dropdown
                        var showMenu by remember { mutableStateOf(false) }
                        IconButton(onClick = { showMenu = true }) {
                            Icon(Icons.Default.Sort, contentDescription = "Sort")
                        }
                        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Newest First") },
                                onClick = { viewModel.sortOption.value = SortOption.DATE_DESC; showMenu = false }
                            )
                            DropdownMenuItem(
                                text = { Text("Oldest First") },
                                onClick = { viewModel.sortOption.value = SortOption.DATE_ASC; showMenu = false }
                            )
                            DropdownMenuItem(
                                text = { Text("Largest File Size") },
                                onClick = { viewModel.sortOption.value = SortOption.SIZE_DESC; showMenu = false }
                            )
                            DropdownMenuItem(
                                text = { Text("Name (A-Z)") },
                                onClick = { viewModel.sortOption.value = SortOption.NAME_ASC; showMenu = false }
                            )
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Search Input
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.searchQuery.value = it },
                placeholder = { Text("Search videos, audio, images...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.searchQuery.value = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = null)
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(14.dp),
                singleLine = true
            )

            // Category Filter Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedFilter == null,
                        onClick = { viewModel.selectedMediaTypeFilter.value = null },
                        label = { Text("All Files") },
                        shape = RoundedCornerShape(12.dp)
                    )
                }
                item {
                    FilterChip(
                        selected = selectedFilter == MediaType.VIDEO,
                        onClick = { viewModel.selectedMediaTypeFilter.value = MediaType.VIDEO },
                        label = { Text("Videos") },
                        leadingIcon = { Icon(Icons.Default.Movie, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        shape = RoundedCornerShape(12.dp)
                    )
                }
                item {
                    FilterChip(
                        selected = selectedFilter == MediaType.AUDIO,
                        onClick = { viewModel.selectedMediaTypeFilter.value = MediaType.AUDIO },
                        label = { Text("Audio") },
                        leadingIcon = { Icon(Icons.Default.MusicNote, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        shape = RoundedCornerShape(12.dp)
                    )
                }
                item {
                    FilterChip(
                        selected = selectedFilter == MediaType.IMAGE,
                        onClick = { viewModel.selectedMediaTypeFilter.value = MediaType.IMAGE },
                        label = { Text("Images") },
                        leadingIcon = { Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        shape = RoundedCornerShape(12.dp)
                    )
                }
                item {
                    FilterChip(
                        selected = selectedFilter == MediaType.DOCUMENT,
                        onClick = { viewModel.selectedMediaTypeFilter.value = MediaType.DOCUMENT },
                        label = { Text("Documents") },
                        leadingIcon = { Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            if (downloads.isEmpty()) {
                EmptyStateCard(
                    title = "No Local Files Found",
                    description = "Completed media downloads will appear here in your local library.",
                    icon = Icons.Outlined.FolderZip,
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(downloads, key = { it.id }) { file ->
                        val isSelected = selectedIds.contains(file.id)

                        Box(modifier = Modifier.fillMaxWidth()) {
                            DownloadItemCard(
                                item = file,
                                onPauseClick = {},
                                onResumeClick = {},
                                onCancelClick = {},
                                onRetryClick = {},
                                onDeleteClick = { viewModel.deleteItem(file.id) },
                                onFavoriteClick = { viewModel.toggleFavorite(file) },
                                onPlayClick = {
                                    if (isSelectionMode) {
                                        viewModel.toggleSelection(file.id)
                                    } else {
                                        onPlayMedia(file)
                                    }
                                }
                            )

                            if (isSelectionMode) {
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = { viewModel.toggleSelection(file.id) },
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(start = 20.dp, top = 20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
