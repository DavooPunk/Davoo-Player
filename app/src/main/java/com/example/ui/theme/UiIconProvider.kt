package com.example.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.sharp.PlaylistAdd
import androidx.compose.material.icons.automirrored.sharp.QueueMusic
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Lyrics
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.RepeatOne
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.sharp.Album
import androidx.compose.material.icons.sharp.BarChart
import androidx.compose.material.icons.sharp.Favorite
import androidx.compose.material.icons.sharp.FavoriteBorder
import androidx.compose.material.icons.sharp.LibraryMusic
import androidx.compose.material.icons.sharp.Lyrics
import androidx.compose.material.icons.sharp.MoreVert
import androidx.compose.material.icons.sharp.Pause
import androidx.compose.material.icons.sharp.PlayArrow
import androidx.compose.material.icons.sharp.Repeat
import androidx.compose.material.icons.sharp.RepeatOne
import androidx.compose.material.icons.sharp.Search
import androidx.compose.material.icons.sharp.Settings
import androidx.compose.material.icons.sharp.Shuffle
import androidx.compose.material.icons.sharp.SkipNext
import androidx.compose.material.icons.sharp.SkipPrevious
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.model.NavTabId
import com.example.model.TransportButtonShape
import com.example.model.UiCustomizationConfig
import com.example.model.UiIconStyle

val LocalUiCustomization = staticCompositionLocalOf { UiCustomizationConfig() }
val LocalDesignTokens = staticCompositionLocalOf { DesignPresetVisualTokens() }

object UiIconProvider {

    fun transportButtonShape(shape: TransportButtonShape): Shape = when (shape) {
        TransportButtonShape.CIRCLE, TransportButtonShape.OUTLINED -> CircleShape
        TransportButtonShape.SQUIRCLE -> RoundedCornerShape(18.dp)
        TransportButtonShape.PLAIN -> RectangleShape
    }

    fun navTabIcon(tabId: NavTabId, style: UiIconStyle, selected: Boolean): ImageVector {
        return when (tabId) {
            NavTabId.LIBRARY -> when (style) {
                UiIconStyle.OUTLINED -> Icons.Outlined.LibraryMusic
                UiIconStyle.FILLED -> if (selected) Icons.Filled.LibraryMusic else Icons.Outlined.LibraryMusic
                UiIconStyle.ROUNDED -> if (selected) Icons.Rounded.LibraryMusic else Icons.Outlined.LibraryMusic
                UiIconStyle.SHARP -> if (selected) Icons.Sharp.LibraryMusic else Icons.Outlined.LibraryMusic
            }
            NavTabId.ALBUMS -> when (style) {
                UiIconStyle.OUTLINED -> Icons.Outlined.Album
                UiIconStyle.FILLED -> if (selected) Icons.Filled.Album else Icons.Outlined.Album
                UiIconStyle.ROUNDED -> if (selected) Icons.Rounded.Album else Icons.Outlined.Album
                UiIconStyle.SHARP -> if (selected) Icons.Sharp.Album else Icons.Outlined.Album
            }
            NavTabId.PLAYLISTS -> when (style) {
                UiIconStyle.OUTLINED -> Icons.AutoMirrored.Outlined.QueueMusic
                UiIconStyle.FILLED -> if (selected) Icons.AutoMirrored.Filled.QueueMusic else Icons.AutoMirrored.Outlined.QueueMusic
                UiIconStyle.ROUNDED -> if (selected) Icons.AutoMirrored.Rounded.QueueMusic else Icons.AutoMirrored.Outlined.QueueMusic
                UiIconStyle.SHARP -> if (selected) Icons.AutoMirrored.Sharp.QueueMusic else Icons.AutoMirrored.Outlined.QueueMusic
            }
            NavTabId.STATISTICS -> when (style) {
                UiIconStyle.OUTLINED -> Icons.Outlined.BarChart
                UiIconStyle.FILLED -> if (selected) Icons.Filled.BarChart else Icons.Outlined.BarChart
                UiIconStyle.ROUNDED -> if (selected) Icons.Rounded.BarChart else Icons.Outlined.BarChart
                UiIconStyle.SHARP -> if (selected) Icons.Sharp.BarChart else Icons.Outlined.BarChart
            }
        }
    }

    fun play(style: UiIconStyle): ImageVector = when (style) {
        UiIconStyle.OUTLINED -> Icons.Outlined.PlayArrow
        UiIconStyle.FILLED -> Icons.Filled.PlayArrow
        UiIconStyle.ROUNDED -> Icons.Rounded.PlayArrow
        UiIconStyle.SHARP -> Icons.Sharp.PlayArrow
    }

    fun pause(style: UiIconStyle): ImageVector = when (style) {
        UiIconStyle.OUTLINED -> Icons.Outlined.Pause
        UiIconStyle.FILLED -> Icons.Filled.Pause
        UiIconStyle.ROUNDED -> Icons.Rounded.Pause
        UiIconStyle.SHARP -> Icons.Sharp.Pause
    }

    fun skipNext(style: UiIconStyle): ImageVector = when (style) {
        UiIconStyle.OUTLINED -> Icons.Outlined.SkipNext
        UiIconStyle.FILLED -> Icons.Filled.SkipNext
        UiIconStyle.ROUNDED -> Icons.Rounded.SkipNext
        UiIconStyle.SHARP -> Icons.Sharp.SkipNext
    }

    fun skipPrevious(style: UiIconStyle): ImageVector = when (style) {
        UiIconStyle.OUTLINED -> Icons.Outlined.SkipPrevious
        UiIconStyle.FILLED -> Icons.Filled.SkipPrevious
        UiIconStyle.ROUNDED -> Icons.Rounded.SkipPrevious
        UiIconStyle.SHARP -> Icons.Sharp.SkipPrevious
    }

    fun shuffle(style: UiIconStyle): ImageVector = when (style) {
        UiIconStyle.OUTLINED -> Icons.Outlined.Shuffle
        UiIconStyle.FILLED -> Icons.Filled.Shuffle
        UiIconStyle.ROUNDED -> Icons.Rounded.Shuffle
        UiIconStyle.SHARP -> Icons.Sharp.Shuffle
    }

    fun repeat(style: UiIconStyle, repeatOne: Boolean = false): ImageVector {
        return if (repeatOne) {
            when (style) {
                UiIconStyle.OUTLINED -> Icons.Outlined.RepeatOne
                UiIconStyle.FILLED -> Icons.Filled.RepeatOne
                UiIconStyle.ROUNDED -> Icons.Rounded.RepeatOne
                UiIconStyle.SHARP -> Icons.Sharp.RepeatOne
            }
        } else {
            when (style) {
                UiIconStyle.OUTLINED -> Icons.Outlined.Repeat
                UiIconStyle.FILLED -> Icons.Filled.Repeat
                UiIconStyle.ROUNDED -> Icons.Rounded.Repeat
                UiIconStyle.SHARP -> Icons.Sharp.Repeat
            }
        }
    }

    fun favorite(style: UiIconStyle, isFavorite: Boolean): ImageVector {
        return if (isFavorite) {
            when (style) {
                UiIconStyle.OUTLINED -> Icons.Outlined.Favorite
                UiIconStyle.FILLED -> Icons.Filled.Favorite
                UiIconStyle.ROUNDED -> Icons.Rounded.Favorite
                UiIconStyle.SHARP -> Icons.Sharp.Favorite
            }
        } else {
            when (style) {
                UiIconStyle.OUTLINED -> Icons.Outlined.FavoriteBorder
                UiIconStyle.FILLED -> Icons.Filled.FavoriteBorder
                UiIconStyle.ROUNDED -> Icons.Rounded.FavoriteBorder
                UiIconStyle.SHARP -> Icons.Sharp.FavoriteBorder
            }
        }
    }

    fun moreVert(style: UiIconStyle): ImageVector = when (style) {
        UiIconStyle.OUTLINED -> Icons.Outlined.MoreVert
        UiIconStyle.FILLED -> Icons.Filled.MoreVert
        UiIconStyle.ROUNDED -> Icons.Rounded.MoreVert
        UiIconStyle.SHARP -> Icons.Sharp.MoreVert
    }

    fun search(style: UiIconStyle): ImageVector = when (style) {
        UiIconStyle.OUTLINED -> Icons.Outlined.Search
        UiIconStyle.FILLED -> Icons.Filled.Search
        UiIconStyle.ROUNDED -> Icons.Rounded.Search
        UiIconStyle.SHARP -> Icons.Sharp.Search
    }

    fun settings(style: UiIconStyle): ImageVector = when (style) {
        UiIconStyle.OUTLINED -> Icons.Outlined.Settings
        UiIconStyle.FILLED -> Icons.Filled.Settings
        UiIconStyle.ROUNDED -> Icons.Rounded.Settings
        UiIconStyle.SHARP -> Icons.Sharp.Settings
    }

    fun lyrics(style: UiIconStyle): ImageVector = when (style) {
        UiIconStyle.OUTLINED -> Icons.Outlined.Lyrics
        UiIconStyle.FILLED -> Icons.Filled.Lyrics
        UiIconStyle.ROUNDED -> Icons.Rounded.Lyrics
        UiIconStyle.SHARP -> Icons.Sharp.Lyrics
    }

    fun queue(style: UiIconStyle): ImageVector = when (style) {
        UiIconStyle.OUTLINED -> Icons.AutoMirrored.Outlined.QueueMusic
        UiIconStyle.FILLED -> Icons.AutoMirrored.Filled.QueueMusic
        UiIconStyle.ROUNDED -> Icons.AutoMirrored.Rounded.QueueMusic
        UiIconStyle.SHARP -> Icons.AutoMirrored.Sharp.QueueMusic
    }

    fun playlistAdd(style: UiIconStyle): ImageVector = when (style) {
        UiIconStyle.OUTLINED -> Icons.AutoMirrored.Outlined.PlaylistAdd
        UiIconStyle.FILLED -> Icons.AutoMirrored.Filled.PlaylistAdd
        UiIconStyle.ROUNDED -> Icons.AutoMirrored.Rounded.PlaylistAdd
        UiIconStyle.SHARP -> Icons.AutoMirrored.Sharp.PlaylistAdd
    }
}
