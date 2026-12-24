package com.example.kplayer

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

enum class VideoSortOption(val label: String) {
    FOLDER("Folder"),
    NAME("Name (A-Z)"),
    DURATION("Longest")
}

@Composable
fun VideoBrowserScreen(
    videos: List<VideoItem>,
    onVideoClick: (VideoItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFolder by remember { mutableStateOf("All") }
    var sortOption by remember { mutableStateOf(VideoSortOption.FOLDER) }
    var showSortMenu by remember { mutableStateOf(false) }

    val folders = remember(videos) {
        listOf("All") + videos.map { it.folderName }.distinct().sorted()
    }

    val filteredAndSorted = remember(videos, searchQuery, selectedFolder, sortOption) {
        val filtered = videos.filter { item ->
            val matchesFolder = selectedFolder == "All" || item.folderName == selectedFolder
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                item.title.contains(q, ignoreCase = true) ||
                item.folderName.contains(q, ignoreCase = true)
            matchesFolder && matchesQuery
        }

        when (sortOption) {
            VideoSortOption.FOLDER -> filtered.sortedWith(
                compareBy<VideoItem> { it.folderName.lowercase() }
                    .thenBy { it.title.lowercase() }
            )
            VideoSortOption.NAME -> filtered.sortedBy { it.title.lowercase() }
            VideoSortOption.DURATION -> filtered.sortedByDescending { it.durationMs }
        }
    }

    val groupedByFolder = remember(filteredAndSorted, sortOption) {
        if (sortOption == VideoSortOption.FOLDER && selectedFolder == "All") {
            filteredAndSorted.groupBy { it.folderName }
        } else {
            mapOf(selectedFolder to filteredAndSorted)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(top = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.weight(1f),
                singleLine = true,
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear")
                        }
                    }
                },
                placeholder = { Text("Search videos or folders...") }
            )

            Row {
                IconButton(onClick = { showSortMenu = true }) {
                    Icon(Icons.Default.Sort, contentDescription = "Sort")
                }
                DropdownMenu(
                    expanded = showSortMenu,
                    onDismissRequest = { showSortMenu = false }
                ) {
                    VideoSortOption.entries.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option.label) },
                            onClick = {
                                sortOption = option
                                showSortMenu = false
                            }
                        )
                    }
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(folders) { folder ->
                FilterChip(
                    selected = selectedFolder == folder,
                    onClick = { selectedFolder = folder },
                    label = { Text(folder) }
                )
            }
        }

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            groupedByFolder.forEach { (folderTitle, itemsInFolder) ->
                if (sortOption == VideoSortOption.FOLDER && selectedFolder == "All") {
                    item(key = "header_$folderTitle") {
                        Text(
                            text = "$folderTitle (${itemsInFolder.size})",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                }

                items(itemsInFolder, key = { it.id }) { video ->
                    ListItem(
                        headlineContent = {
                            Text(
                                text = video.title,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        supportingContent = {
                            Text("${video.folderName} • ${formatBrowserDuration(video.durationMs)}")
                        },
                        modifier = Modifier.clickable { onVideoClick(video) }
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}

private fun formatBrowserDuration(durationMs: Long): String {
    val totalSec = (durationMs / 1000).coerceAtLeast(0)
    val hours = totalSec / 3600
    val minutes = (totalSec % 3600) / 60
    val seconds = totalSec % 60
    return if (hours > 0) {
        String.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }
}
