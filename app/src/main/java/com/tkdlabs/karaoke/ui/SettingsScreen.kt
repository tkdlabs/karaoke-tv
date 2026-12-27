package com.tkdlabs.karaoke.ui

import android.view.KeyEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.foundation.lazy.list.TvLazyRow
import androidx.tv.foundation.lazy.list.items
import androidx.tv.material3.*
import com.tkdlabs.karaoke.data.KaraokeApi
import com.tkdlabs.karaoke.data.Settings
import com.tkdlabs.karaoke.data.Song

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun SettingsScreen(
    currentUrl: String,
    currentVocalIndex: Int,
    currentLyricsMode: Int,
    currentLyricsSource: Int,
    playableSongs: List<Song>,
    currentFillerSongId: String?,
    currentShowGeneratedIntro: Boolean,
    currentStartCountdownSeconds: Int,
    onSaveUrl: (String) -> Unit,
    onSaveVocalIndex: (Int) -> Unit,
    onSaveLyricsMode: (Int) -> Unit,
    onSaveLyricsSource: (Int) -> Unit,
    onSaveFillerSongId: (String?) -> Unit,
    onSaveShowGeneratedIntro: (Boolean) -> Unit,
    onSaveStartCountdownSeconds: (Int) -> Unit,
    onBack: () -> Unit,
) {
    var editingUrl by remember { mutableStateOf(false) }
    var draftUrl by remember { mutableStateOf(currentUrl) }
    var urlError by remember { mutableStateOf<String?>(null) }
    val keyboardController = LocalSoftwareKeyboardController.current
    val urlCardFocusRequester = remember { FocusRequester() }
    val urlFieldFocusRequester = remember { FocusRequester() }

    fun saveDraftUrl() {
        val normalized = Settings.normalizeBackendUrl(draftUrl)
        if (normalized == null) {
            urlError = "Enter a valid http:// or https:// address"
            return
        }
        urlError = null
        editingUrl = false
        keyboardController?.hide()
        if (normalized != currentUrl) onSaveUrl(normalized)
    }

    fun cancelUrlEdit() {
        editingUrl = false
        urlError = null
        keyboardController?.hide()
    }

    LaunchedEffect(editingUrl) {
        if (editingUrl) {
            draftUrl = currentUrl
            urlError = null
            runCatching { urlFieldFocusRequester.requestFocus() }
        } else {
            runCatching { urlCardFocusRequester.requestFocus() }
        }
    }

    val urlFieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        cursorColor = MaterialTheme.colorScheme.primary,
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = Color.White.copy(alpha = 0.4f),
        focusedContainerColor = Color.Transparent,
        unfocusedContainerColor = Color.Transparent,
        focusedPlaceholderColor = Color.White.copy(alpha = 0.6f),
        unfocusedPlaceholderColor = Color.White.copy(alpha = 0.6f),
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 48.dp, vertical = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                )
                Button(onClick = { onBack() }) {
                    Text("Back")
                }
            }

            // Backend URL
            SettingsCard {
                SectionHeader(
                    title = "Backend URL",
                    description = "Address of the Karaoke backend, for example http://192.168.1.50:8001",
                )
                Card(
                    onClick = { editingUrl = true },
                    border = CardDefaults.border(
                        focusedBorder = Border(
                            border = BorderStroke(2.dp, Color.White),
                        ),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(urlCardFocusRequester),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = currentUrl.ifBlank { "Not set" },
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "Change",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.65f),
                        )
                    }
                }
            }

            // Settings options, two columns
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SettingsCard {
                        SectionHeader(title = "Default Vocal Level")
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            KaraokeApi.VOCALS.forEachIndexed { index, preset ->
                                ChoiceButton(
                                    label = preset.label,
                                    selected = index == currentVocalIndex,
                                    onClick = { onSaveVocalIndex(index) },
                                )
                            }
                        }
                    }

                    SettingsCard {
                        SectionHeader(title = "Default Lyrics")
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Settings.LYRICS_MODES.forEach { mode ->
                                ChoiceButton(
                                    label = mode.label,
                                    selected = mode.index == currentLyricsMode,
                                    onClick = { onSaveLyricsMode(mode.index) },
                                )
                            }
                        }
                    }

                    SettingsCard {
                        SectionHeader(
                            title = "AI-Generated Intro",
                            description = "Show 'AI GENERATED' / 'Fictional performers' when an AI video starts",
                        )
                        Switch(
                            checked = currentShowGeneratedIntro,
                            onCheckedChange = { onSaveShowGeneratedIntro(it) },
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SettingsCard {
                        SectionHeader(title = "Lyrics Source")
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Settings.LYRICS_SOURCES.forEach { source ->
                                ChoiceButton(
                                    label = source.label,
                                    selected = source.index == currentLyricsSource,
                                    onClick = { onSaveLyricsSource(source.index) },
                                )
                            }
                        }
                    }

                    SettingsCard {
                        SectionHeader(
                            title = "Start Countdown",
                            description = "Count down before each song starts",
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Settings.COUNTDOWN_OPTIONS.forEach { seconds ->
                                ChoiceButton(
                                    label = "${seconds}s",
                                    selected = seconds == currentStartCountdownSeconds,
                                    onClick = { onSaveStartCountdownSeconds(seconds) },
                                )
                            }
                        }
                    }

                    SettingsCard {
                        SectionHeader(
                            title = "Filler Song",
                            description = "Plays random 30-second clips when the queue is empty. Random switches songs each clip.",
                        )
                        val selectedFillerId = when {
                            currentFillerSongId == Settings.RANDOM_FILLER_SONG_ID ->
                                Settings.RANDOM_FILLER_SONG_ID
                            currentFillerSongId != null &&
                                playableSongs.any { it.id == currentFillerSongId } ->
                                currentFillerSongId
                            else -> null
                        }
                        TvLazyRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            item(key = "off") {
                                FillerOptionButton(
                                    label = "Off",
                                    selected = selectedFillerId == null,
                                    onClick = { onSaveFillerSongId(null) },
                                )
                            }
                            item(key = "random") {
                                FillerOptionButton(
                                    label = "Random",
                                    selected = selectedFillerId == Settings.RANDOM_FILLER_SONG_ID,
                                    onClick = { onSaveFillerSongId(Settings.RANDOM_FILLER_SONG_ID) },
                                )
                            }
                            items(playableSongs, key = { it.id }) { song ->
                                FillerOptionButton(
                                    label = song.title,
                                    selected = selectedFillerId == song.id,
                                    onClick = { onSaveFillerSongId(song.id) },
                                )
                            }
                        }
                    }
                }
            }
        }

        // URL editor overlay — saves on keyboard Done, Back cancels
        if (editingUrl) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.75f))
                    .onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown &&
                            event.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_BACK
                        ) {
                            cancelUrlEdit()
                            true
                        } else {
                            false
                        }
                    },
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier = Modifier
                        .padding(top = 48.dp)
                        .widthIn(max = 720.dp)
                        .background(
                            color = Color(0xFF1E1E24),
                            shape = RoundedCornerShape(20.dp),
                        )
                        .padding(horizontal = 28.dp, vertical = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Backend URL",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                    )
                    Text(
                        text = "Enter the address of the Karaoke backend, for example http://192.168.1.50:8001",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.65f),
                    )
                    OutlinedTextField(
                        value = draftUrl,
                        onValueChange = {
                            draftUrl = it
                            urlError = null
                        },
                        placeholder = {
                            androidx.compose.material3.Text(
                                text = "http://host:8001",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { saveDraftUrl() }),
                        colors = urlFieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(urlFieldFocusRequester)
                            .onPreviewKeyEvent { event ->
                                if (event.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_CENTER) {
                                    // Show the keyboard on release so the same key press can't
                                    // immediately activate a key on the newly opened IME.
                                    if (event.type == KeyEventType.KeyUp) {
                                        urlFieldFocusRequester.requestFocus()
                                        keyboardController?.show()
                                    }
                                    return@onPreviewKeyEvent true
                                }
                                false
                            },
                    )
                    urlError?.let { message ->
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    Text(
                        text = "Press Done on the keyboard to save • Back to cancel",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.65f),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun SettingsCard(
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = Color.White.copy(alpha = 0.06f),
                shape = RoundedCornerShape(16.dp),
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun SectionHeader(
    title: String,
    description: String? = null,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = Color.White.copy(alpha = 0.85f),
        )
        description?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.65f),
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun RowScope.ChoiceButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Button(
        onClick = if (selected) ({}) else onClick,
        colors = if (selected) {
            ButtonDefaults.colors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        } else {
            ButtonDefaults.colors()
        },
        modifier = Modifier.weight(1f),
    ) {
        Text(
            text = if (selected) "● $label" else label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun FillerOptionButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val modifier = Modifier.width(190.dp)
    if (selected) {
        Button(onClick = {}, modifier = modifier) {
            Text(
                text = "● $label",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    } else {
        WideButton(onClick = onClick, modifier = modifier) {
            Text(
                text = label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
