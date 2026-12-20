// LibrarySongPicker.kt

package com.mochyy.mochymusic.ui.screens.library

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.mochyy.mochymusic.db.entities.Song
import com.mochyy.mochymusic.ui.component.LocalMenuState
import com.mochyy.mochymusic.ui.component.detail.PlaylistModeBar
import com.mochyy.mochymusic.ui.component.detail.PlaylistSelectTick
import com.mochyy.mochymusic.ui.menu.SelectionSongMenu

// pick many songs in a library list (all songs, recently added, genre) the way a playlist does:
// long press a song, tap more, then the dots take the whole pile to "Add to playlist", queue, like and so on
@Stable
class SongPicker internal constructor(initialActive: Boolean, initialIds: List<String>) {
    var active by mutableStateOf(initialActive)
        private set
    val ids = initialIds.toMutableStateList()

    fun has(id: String): Boolean = id in ids

    fun start(id: String) {
        active = true
        if (id !in ids) ids.add(id)
    }

    fun toggle(id: String) {
        if (!ids.remove(id)) ids.add(id)
    }

    fun exit() {
        active = false
        ids.clear()
    }
}

@Composable
fun rememberSongPicker(): SongPicker = rememberSaveable(
    saver = listSaver<SongPicker, String>(
        save = { listOf(it.active.toString()) + it.ids.toList() },
        restore = { SongPicker(it.firstOrNull()?.toBoolean() ?: false, it.drop(1)) },
    ),
) { SongPicker(false, emptyList()) }

// back leaves the picking first instead of leaving the screen
@Composable
fun SongPicker.ExitOnBack() {
    BackHandler(enabled = active) { exit() }
}

// the long press that starts picking, with the same buzz the playlists give
@Composable
fun SongPicker.longPress(): (String) -> Unit {
    val haptic = LocalHapticFeedback.current
    return { id ->
        if (!active) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            start(id)
        }
    }
}

// the tick on the right of a row while picking
fun SongPicker.trailing(id: String): (@Composable () -> Unit)? =
    if (active) {
        { PlaylistSelectTick(checked = has(id)) }
    } else {
        null
    }

// the select bar for the top of the page; [songs] are the rows currently shown, so select all follows the search
@Composable
fun SongPicker.modeBar(songs: List<Song>): PlaylistModeBar? {
    if (!active) return null
    val menuState = LocalMenuState.current
    return PlaylistModeBar.Select(
        count = ids.size,
        allSelected = songs.isNotEmpty() && songs.all { it.id in ids },
        onToggleAll = {
            val everyOne = !(songs.isNotEmpty() && songs.all { it.id in ids })
            ids.clear()
            if (everyOne) ids.addAll(songs.map { it.id })
        },
        onMore = {
            val picked = songs.filter { it.id in ids }
            menuState.show {
                SelectionSongMenu(
                    songSelection = picked,
                    onDismiss = menuState::dismiss,
                    clearAction = { exit() },
                )
            }
        },
        onClose = { exit() },
    )
}
