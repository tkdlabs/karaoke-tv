package com.tkdlabs.karaoke.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.foundation.lazy.grid.TvGridCells
import androidx.tv.foundation.lazy.grid.TvLazyVerticalGrid
import androidx.tv.foundation.lazy.grid.items
import androidx.tv.material3.*
import coil.compose.AsyncImage
import com.tkdlabs.karaoke.data.KaraokeApi
import com.tkdlabs.karaoke.data.Song
import com.tkdlabs.karaoke.ui.theme.LocalKaraokeSkin
import com.tkdlabs.karaoke.ui.theme.SkinArtwork
import com.tkdlabs.karaoke.ui.theme.SkinChip
import com.tkdlabs.karaoke.ui.theme.SkinEqualizer
import com.tkdlabs.karaoke.ui.theme.SkinPanel
import com.tkdlabs.karaoke.ui.theme.SkinPulseArtwork

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun SongGridScreen(
  state: SongsState,
  baseUrl: String,
  onSongSelected: (Song) -> Unit,
  onSettingsClick: () -> Unit,
  onRetry: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val skin = LocalKaraokeSkin.current
  var query by rememberSaveable { mutableStateOf("") }

  Column(modifier = modifier.fillMaxSize().padding(24.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        SkinPulseArtwork(
          skin = skin,
          modifier = Modifier.size(56.dp),
          durationMs = 2_600,
        )
        Text(
          text = "Karaoke TV",
          style = MaterialTheme.typography.headlineLarge,
          color = skin.onSurface,
        )
      }
      Button(onClick = { onSettingsClick() }) {
        Text("Settings")
      }
    }

    when (state) {
      is SongsState.Setup -> SetupScreen(onSettingsClick = onSettingsClick)
      is SongsState.Loading -> LoadingScreen()
      is SongsState.Error -> ErrorScreen(
        message = state.message,
        baseUrl = baseUrl,
        onRetry = onRetry,
        onSettingsClick = onSettingsClick,
      )
      is SongsState.Success -> {
        val playable = remember(state.songs) { state.songs.filter { it.isPlayable } }
        if (playable.isEmpty()) {
          EmptyScreen()
        } else {
          val filtered = remember(playable, query) { filterSongsByQuery(playable, query) }
          SongSearchField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
          )
          if (filtered.isEmpty()) {
            NoMatchesScreen(query = query)
          } else {
            TvLazyVerticalGrid(
              columns = TvGridCells.Adaptive(200.dp),
              modifier = Modifier.fillMaxWidth().weight(1f),
              contentPadding = PaddingValues(8.dp),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              items(filtered, key = { it.id }) { song ->
                SongCard(
                  song = song,
                  baseUrl = baseUrl,
                  onClick = { onSongSelected(song) },
                )
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun SetupScreen(onSettingsClick: () -> Unit) {
  val skin = LocalKaraokeSkin.current
  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
    SkinPanel(modifier = Modifier.widthIn(max = 620.dp)) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        SkinPulseArtwork(skin = skin, modifier = Modifier.size(110.dp))
        Spacer(modifier = Modifier.height(16.dp))
        Text(
          text = "Welcome to Karaoke TV",
          style = MaterialTheme.typography.headlineMedium,
          color = skin.onSurface,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = "Connect to your karaoke backend to get started.",
          style = MaterialTheme.typography.bodyLarge,
          color = skin.onSurfaceMuted,
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(onClick = onSettingsClick) {
          Text("Open Settings")
        }
      }
    }
  }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun LoadingScreen() {
  val skin = LocalKaraokeSkin.current
  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      SkinPulseArtwork(
        skin = skin,
        modifier = Modifier.size(96.dp),
        durationMs = 1_200,
      )
      Spacer(modifier = Modifier.height(16.dp))
      Text(
        text = "Loading songs…",
        style = MaterialTheme.typography.titleLarge,
        color = skin.onSurface,
      )
      Spacer(modifier = Modifier.height(10.dp))
      SkinEqualizer(
        modifier = Modifier.width(72.dp).height(26.dp),
        skin = skin,
      )
    }
  }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun ErrorScreen(
  message: String,
  baseUrl: String,
  onRetry: () -> Unit,
  onSettingsClick: () -> Unit,
) {
  val skin = LocalKaraokeSkin.current
  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      SkinArtwork(skin = skin, modifier = Modifier.size(96.dp))
      Spacer(modifier = Modifier.height(16.dp))
      Text(
        text = "Could not reach server",
        style = MaterialTheme.typography.titleLarge,
        color = skin.onSurface,
      )
      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = baseUrl,
        style = MaterialTheme.typography.bodyMedium,
        color = skin.onSurfaceMuted,
      )
      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = message,
        style = MaterialTheme.typography.bodySmall,
        color = skin.onSurfaceMuted,
        textAlign = TextAlign.Center,
        modifier = Modifier.widthIn(max = 600.dp),
      )
      Spacer(modifier = Modifier.height(24.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(onClick = onRetry) {
          Text("Retry")
        }
        Button(onClick = onSettingsClick) {
          Text("Settings")
        }
      }
    }
  }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun EmptyScreen() {
  val skin = LocalKaraokeSkin.current
  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
    Text(
      text = "No songs found",
      color = skin.onSurfaceMuted,
    )
  }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun NoMatchesScreen(query: String) {
  val skin = LocalKaraokeSkin.current
  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
    Text(
      text = "No songs match “${query.trim()}”",
      style = MaterialTheme.typography.bodyLarge,
      color = skin.onSurfaceMuted,
      textAlign = TextAlign.Center,
    )
  }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun SongCard(
  song: Song,
  baseUrl: String,
  onClick: () -> Unit,
) {
  val skin = LocalKaraokeSkin.current
  Card(
    onClick = onClick,
    border = CardDefaults.border(
      focusedBorder = Border(
        border = BorderStroke(3.dp, skin.focusRing),
      ),
    ),
    colors = CardDefaults.colors(
      containerColor = skin.surface.copy(alpha = 0.94f),
      contentColor = skin.onSurface,
    ),
  ) {
    Column {
      Box {
        AsyncImage(
          model = KaraokeApi.thumbnailUrl(baseUrl, song.id),
          contentDescription = song.title,
          modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f),
          contentScale = ContentScale.Crop,
        )
        Box(
          modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(8.dp),
        ) {
          SkinChip(
            text = song.durationFormatted,
            color = skin.accent,
            skin = skin,
          )
        }
      }
      Column(modifier = Modifier.padding(10.dp)) {
        Text(
          text = song.title,
          style = MaterialTheme.typography.titleSmall,
          color = skin.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        song.artist?.let {
          Text(
            text = it,
            style = MaterialTheme.typography.bodySmall,
            color = skin.onSurfaceMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}
