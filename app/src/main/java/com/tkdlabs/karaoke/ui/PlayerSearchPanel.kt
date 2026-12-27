package com.tkdlabs.karaoke.ui

import android.view.KeyEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.foundation.lazy.list.TvLazyColumn
import androidx.tv.foundation.lazy.list.items
import androidx.tv.foundation.lazy.list.itemsIndexed
import androidx.tv.material3.*
import coil.compose.AsyncImage
import com.tkdlabs.karaoke.data.KaraokeApi
import com.tkdlabs.karaoke.data.Song

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun PlayerSearchPanel(
    songs: List<Song>,
    currentSong: Song,
    queue: List<Song>,
    baseUrl: String,
    onQueueSong: (Song) -> Unit,
    onRemoveQueued: (Int) -> Unit,
    onClearQueue: () -> Unit,
    onSkipNext: (() -> Unit)? = null,
    onClose: () -> Unit,
    searchFocusRequester: FocusRequester,
    modifier: Modifier = Modifier,
    title: String = "Search & Queue",
    pickLabel: String = "+ Queue",
    emptyQueueText: String = "Select a song to queue it next",
    showQueue: Boolean = true,
    allowCurrentSelection: Boolean = false,
) {
    var query by remember { mutableStateOf("") }
    val results = remember(songs, query) { filterSongsByQuery(songs, query) }
    val queuedIds = remember(queue) { queue.map { it.id }.toSet() }
    val clearFocusRequester = remember { FocusRequester() }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .fillMaxWidth(1f / 3f)
            .background(
                color = Color.Black.copy(alpha = 0.9f),
                shape = RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp),
            )
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown &&
                    event.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_BACK
                ) {
                    onClose()
                    true
                } else {
                    false
                }
            }
            .padding(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
            )
            Text(
                text = "Back to close",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.7f),
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        SongSearchField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            focusRequester = searchFocusRequester,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Results (${results.size})",
            style = MaterialTheme.typography.labelLarge,
            color = Color.White.copy(alpha = 0.8f),
        )
        Spacer(modifier = Modifier.height(4.dp))
        if (results.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (query.isBlank()) "No songs available" else "No matches",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.7f),
                )
            }
        } else {
            TvLazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(results, key = { it.id }) { song ->
                    val isCurrent = song.id == currentSong.id
                    val isCurrentBlocked = isCurrent && !allowCurrentSelection
                    val isQueued = song.id in queuedIds
                    SearchResultCard(
                        song = song,
                        baseUrl = baseUrl,
                        isCurrent = isCurrentBlocked,
                        isQueued = isQueued,
                        pickLabel = pickLabel,
                        onClick = {
                            if (!isCurrentBlocked && !isQueued) onQueueSong(song)
                        },
                    )
                }
            }
        }
        if (showQueue) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Queue (${queue.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.weight(1f),
                )
                onSkipNext?.let { skip ->
                    Button(
                        onClick = {
                            runCatching { searchFocusRequester.requestFocus() }
                            skip()
                        },
                        enabled = queue.isNotEmpty(),
                    ) {
                        Text("Skip")
                    }
                }
                Button(
                    onClick = {
                        runCatching { searchFocusRequester.requestFocus() }
                        onClearQueue()
                    },
                    enabled = queue.isNotEmpty(),
                    modifier = Modifier.focusRequester(clearFocusRequester),
                ) {
                    Text("Clear")
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            if (queue.isEmpty()) {
                Text(
                    text = emptyQueueText,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            } else {
                TvLazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    itemsIndexed(queue, key = { _, song -> song.id }) { index, song ->
                        QueueRow(
                            position = index + 1,
                            song = song,
                            onRemove = {
                                // Keep focus inside the panel after the focused row disappears.
                                runCatching {
                                    if (queue.size > 1) clearFocusRequester.requestFocus()
                                    else searchFocusRequester.requestFocus()
                                }
                                onRemoveQueued(index)
                            },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun SearchResultCard(
    song: Song,
    baseUrl: String,
    isCurrent: Boolean,
    isQueued: Boolean,
    pickLabel: String,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        border = CardDefaults.border(
            focusedBorder = Border(
                border = BorderStroke(2.dp, Color.White),
            ),
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AsyncImage(
                model = KaraokeApi.thumbnailUrl(baseUrl, song.id),
                contentDescription = null,
                modifier = Modifier
                    .width(64.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(4.dp)),
                contentScale = ContentScale.Crop,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                song.artist?.let { artist ->
                    Text(
                        text = artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Text(
                text = when {
                    isCurrent -> "Playing"
                    isQueued -> "Queued ✓"
                    else -> pickLabel
                },
                style = MaterialTheme.typography.labelSmall,
                color = when {
                    isCurrent -> Color(0xFFFFD700)
                    isQueued -> Color(0xFF7CFC9A)
                    else -> MaterialTheme.colorScheme.primary
                },
                maxLines = 1,
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun QueueRow(
    position: Int,
    song: Song,
    onRemove: () -> Unit,
) {
    Card(
        onClick = onRemove,
        border = CardDefaults.border(
            focusedBorder = Border(
                border = BorderStroke(2.dp, Color.White),
            ),
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = position.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                song.artist?.let { artist ->
                    Text(
                        text = artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Text(
                text = "Remove",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
                maxLines = 1,
            )
        }
    }
}
