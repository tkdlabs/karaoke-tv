package com.tkdlabs.karaoke.ui

import android.view.KeyEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Brush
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
import com.tkdlabs.karaoke.ui.theme.LocalKaraokeSkin
import com.tkdlabs.karaoke.ui.theme.SkinArtwork
import com.tkdlabs.karaoke.ui.theme.SkinChip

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
    val skin = LocalKaraokeSkin.current
    val panelShape = RoundedCornerShape(
        topStart = skin.cornerRadius,
        bottomStart = skin.cornerRadius,
    )
    val results = remember(songs, query) { filterSongsByQuery(songs, query) }
    val queuedIds = remember(queue) { queue.map { it.id }.toSet() }
    val clearFocusRequester = remember { FocusRequester() }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .fillMaxWidth(1f / 3f)
            .clip(panelShape)
            .background(
                brush = Brush.verticalGradient(
                    listOf(
                        skin.surface.copy(alpha = 0.97f),
                        skin.backgroundBottom.copy(alpha = 0.96f),
                    ),
                ),
            )
            .border(
                width = 2.dp,
                brush = Brush.verticalGradient(
                    listOf(skin.primary.copy(alpha = 0.85f), skin.secondary.copy(alpha = 0.65f)),
                ),
                shape = panelShape,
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
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SkinArtwork(skin = skin, modifier = Modifier.size(30.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = skin.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = "Back to close",
                style = MaterialTheme.typography.bodySmall,
                color = skin.onSurfaceMuted,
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
            color = skin.secondary,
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
                    color = skin.onSurfaceMuted,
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
                    color = skin.secondary,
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
                    color = skin.onSurfaceMuted,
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
    val skin = LocalKaraokeSkin.current
    Card(
        onClick = onClick,
        border = CardDefaults.border(
            focusedBorder = Border(
                border = BorderStroke(2.dp, skin.focusRing),
            ),
        ),
        colors = CardDefaults.colors(
            containerColor = skin.surfaceElevated.copy(alpha = 0.88f),
            contentColor = skin.onSurface,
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
                    .clip(RoundedCornerShape(6.dp)),
                contentScale = ContentScale.Crop,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = skin.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                song.artist?.let { artist ->
                    Text(
                        text = artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = skin.onSurfaceMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            val badgeText: String
            val badgeColor: Color
            when {
                isCurrent -> {
                    badgeText = "PLAYING"
                    badgeColor = skin.accent
                }
                isQueued -> {
                    badgeText = "QUEUED ✓"
                    badgeColor = skin.success
                }
                else -> {
                    badgeText = pickLabel.uppercase()
                    badgeColor = skin.primary
                }
            }
            SkinChip(
                text = badgeText,
                color = badgeColor,
                skin = skin,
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
    val skin = LocalKaraokeSkin.current
    Card(
        onClick = onRemove,
        border = CardDefaults.border(
            focusedBorder = Border(
                border = BorderStroke(2.dp, skin.focusRing),
            ),
        ),
        colors = CardDefaults.colors(
            containerColor = skin.surface.copy(alpha = 0.86f),
            contentColor = skin.onSurface,
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SkinChip(
                text = position.toString(),
                color = skin.secondary,
                skin = skin,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = skin.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                song.artist?.let { artist ->
                    Text(
                        text = artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = skin.onSurfaceMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            SkinChip(
                text = "REMOVE",
                color = skin.danger,
                skin = skin,
            )
        }
    }
}
