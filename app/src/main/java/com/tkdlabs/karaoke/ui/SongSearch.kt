package com.tkdlabs.karaoke.ui

import android.view.KeyEvent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import com.tkdlabs.karaoke.data.Song
import com.tkdlabs.karaoke.ui.theme.LocalKaraokeSkin

private val WHITESPACE = Regex("\\s+")

fun filterSongsByQuery(songs: List<Song>, query: String): List<Song> {
    val tokens = query.trim().lowercase().split(WHITESPACE).filter { it.isNotEmpty() }
    if (tokens.isEmpty()) return songs
    return songs.filter { song ->
        val haystack = buildString {
            append(song.title)
            song.artist?.let { append(' ').append(it) }
        }.lowercase()
        tokens.all { haystack.contains(it) }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun SongSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search songs or artists",
    focusRequester: FocusRequester? = null,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val skin = LocalKaraokeSkin.current
    val defaultFocusRequester = remember { FocusRequester() }
    val fieldFocusRequester = focusRequester ?: defaultFocusRequester
    val colors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = skin.onSurface,
        unfocusedTextColor = skin.onSurface,
        cursorColor = skin.primary,
        focusedBorderColor = skin.primary,
        unfocusedBorderColor = skin.onSurfaceMuted.copy(alpha = 0.55f),
        focusedContainerColor = skin.surfaceElevated.copy(alpha = 0.80f),
        unfocusedContainerColor = skin.surface.copy(alpha = 0.70f),
        focusedPlaceholderColor = skin.onSurfaceMuted,
        unfocusedPlaceholderColor = skin.onSurfaceMuted,
    )

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .weight(1f)
                .focusRequester(fieldFocusRequester)
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (event.nativeKeyEvent.keyCode) {
                        KeyEvent.KEYCODE_DPAD_CENTER -> {
                            fieldFocusRequester.requestFocus()
                            keyboardController?.show()
                            true
                        }
                        // On TV, move focus out of the field instead of letting the
                        // text field consume Up/Down for cursor movement.
                        KeyEvent.KEYCODE_DPAD_DOWN -> {
                            focusManager.moveFocus(FocusDirection.Down)
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_UP -> {
                            focusManager.moveFocus(FocusDirection.Up)
                            true
                        }
                        else -> false
                    }
                },
            placeholder = {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = skin.onSurfaceMuted,
                )
            },
            shape = skin.chipShape,
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { keyboardController?.hide() }),
            colors = colors,
        )
        if (value.isNotEmpty()) {
            Button(
                onClick = {
                    runCatching { fieldFocusRequester.requestFocus() }
                    onValueChange("")
                },
            ) {
                Text("Clear")
            }
        }
    }
}
