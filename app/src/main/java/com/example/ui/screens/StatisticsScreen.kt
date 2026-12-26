package com.example.ui.screens

import com.example.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.LocalStatistics
import com.example.data.local.PlayHistoryEntity
import com.example.data.local.StatisticsPeriod
import com.example.data.local.StatisticsSection
import com.example.model.AudioTrack
import com.example.playback.PlaybackUiState
import com.example.ui.components.SonoraFilterPill
import com.example.ui.components.TrackRow
import com.example.ui.components.formatDuration

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun StatisticsScreen(
    allTracks: List<AudioTrack>,
    favoriteTracks: List<AudioTrack>,
    playHistory: List<PlayHistoryEntity>,
    playbackState: PlaybackUiState,
    onPlayTracks: (List<AudioTrack>, Int) -> Unit,
    onPlayNext: (AudioTrack) -> Unit,
    onAddToQueue: (AudioTrack) -> Unit,
    onAddToPlaylist: (AudioTrack) -> Unit,
    onToggleFavorite: (AudioTrack) -> Unit,
    onShowLyrics: (AudioTrack) -> Unit,
    onEditTags: (AudioTrack) -> Unit,
    onShowMetadata: (AudioTrack) -> Unit,
    onClearHistory: () -> Unit,
    bottomContentPadding: PaddingValues
) {
    var selectedPeriodName by rememberSaveable { mutableStateOf(StatisticsPeriod.SEVEN_DAYS.name) }
    var selectedSectionName by rememberSaveable { mutableStateOf(StatisticsSection.TOP_TRACKS.name) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    val selectedPeriod = StatisticsPeriod.entries.firstOrNull { it.name == selectedPeriodName }
        ?: StatisticsPeriod.SEVEN_DAYS
    val selectedSection = StatisticsSection.entries.firstOrNull { it.name == selectedSectionName }
        ?: StatisticsSection.TOP_TRACKS
    val topTracks = remember(playHistory, allTracks, selectedPeriod) {
        LocalStatistics.topTracks(playHistory, allTracks, selectedPeriod)
    }
    val historyTracks = remember(playHistory, allTracks, selectedPeriod) {
        LocalStatistics.history(playHistory, allTracks, selectedPeriod)
    }
    val listState = rememberLazyListState()
    val topPlayableTracks = remember(topTracks) { topTracks.map { it.track } }
    val historyPlayableTracks = remember(historyTracks) { historyTracks.map { it.track } }
    val displayedCount = remember(selectedSection, topTracks, favoriteTracks, historyTracks) {
        when (selectedSection) {
            StatisticsSection.TOP_TRACKS -> topTracks.size
            StatisticsSection.FAVORITES -> favoriteTracks.size
            StatisticsSection.HISTORY -> historyTracks.size
        }
    }
    val totalDuration = remember(selectedSection, topTracks, favoriteTracks, historyTracks) {
        when (selectedSection) {
            StatisticsSection.TOP_TRACKS -> topTracks.sumOf { it.track.durationMs }
            StatisticsSection.FAVORITES -> favoriteTracks.sumOf { it.durationMs }
            StatisticsSection.HISTORY -> historyTracks.sumOf { it.track.durationMs }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("statistics_screen")
    ) {
        TopAppBar(
            title = {
                Column {
                    Text(stringResource(R.string.label_statistics), fontWeight = FontWeight.Bold)
                    Text(
                        text = stringResource(R.string.label_local_plays),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            navigationIcon = {
                Icon(
                    imageVector = Icons.Rounded.BarChart,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 16.dp, end = 12.dp)
                )
            },
            windowInsets = WindowInsets(0, 0, 0, 0),
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatisticsPeriod.entries.forEach { period ->
                SonoraFilterPill(
                    selected = selectedPeriod == period,
                    onClick = { selectedPeriodName = period.name },
                    label = stringResource(period.labelRes),
                    modifier = Modifier.testTag("statistics_period_${period.name.lowercase()}")
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatisticsSection.entries.forEach { section ->
                SonoraFilterPill(
                    selected = selectedSection == section,
                    onClick = { selectedSectionName = section.name },
                    label = stringResource(section.labelRes),
                    modifier = Modifier.testTag("statistics_section_${section.name.lowercase()}")
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.label_song_duration, displayedCount, formatDuration(totalDuration)),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            if (selectedSection == StatisticsSection.HISTORY && playHistory.isNotEmpty()) {
                FilledTonalButton(
                    onClick = { showClearHistoryDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("clear_play_history_button")
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_clear))
                }
            }
        }

        val isEmpty = displayedCount == 0
        if (isEmpty) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(bottom = bottomContentPadding.calculateBottomPadding()),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = when (selectedSection) {
                        StatisticsSection.TOP_TRACKS -> stringResource(R.string.label_statistics_empty_top_tracks)
                        StatisticsSection.FAVORITES -> stringResource(R.string.label_statistics_empty_favorites)
                        StatisticsSection.HISTORY -> stringResource(R.string.label_statistics_empty_history)
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(32.dp)
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("statistics_track_list"),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = bottomContentPadding.calculateBottomPadding() + 16.dp
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (selectedSection) {
                    StatisticsSection.TOP_TRACKS -> itemsIndexed(
                        items = topTracks,
                        key = { _, entry -> entry.track.id },
                        contentType = { _, _ -> "top_track" }
                    ) { index, entry ->
                        val track = entry.track
                        val isCurrent = playbackState.currentTrack?.id == track.id
                        TrackRow(
                            track = track,
                            isCurrentTrack = isCurrent,
                            isPlaying = isCurrent && playbackState.isPlaying,
                            onClick = { onPlayTracks(topPlayableTracks, index) },
                            onPlayNext = { onPlayNext(track) },
                            onAddToQueue = { onAddToQueue(track) },
                            onAddToPlaylist = { onAddToPlaylist(track) },
                            onShowMetadata = { onShowMetadata(track) },
                            onToggleFavorite = { onToggleFavorite(track) },
                            onShowLyrics = { onShowLyrics(track) },
                            onEditTags = { onEditTags(track) },
                            trailingExtraContent = {
                                Text(
                                    text = stringResource(R.string.label_play_count_times, entry.playCount),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )
                            }
                        )
                    }

                    StatisticsSection.FAVORITES -> itemsIndexed(
                        items = favoriteTracks,
                        key = { _, track -> track.id },
                        contentType = { _, _ -> "favorite_track" }
                    ) { index, track ->
                        val isCurrent = playbackState.currentTrack?.id == track.id
                        TrackRow(
                            track = track,
                            isCurrentTrack = isCurrent,
                            isPlaying = isCurrent && playbackState.isPlaying,
                            onClick = { onPlayTracks(favoriteTracks, index) },
                            onPlayNext = { onPlayNext(track) },
                            onAddToQueue = { onAddToQueue(track) },
                            onAddToPlaylist = { onAddToPlaylist(track) },
                            onShowMetadata = { onShowMetadata(track) },
                            onToggleFavorite = { onToggleFavorite(track) },
                            onShowLyrics = { onShowLyrics(track) },
                            onEditTags = { onEditTags(track) }
                        )
                    }

                    StatisticsSection.HISTORY -> itemsIndexed(
                        items = historyTracks,
                        key = { _, entry -> entry.eventId },
                        contentType = { _, _ -> "history_track" }
                    ) { index, entry ->
                        val track = entry.track.copy(playlistEntryId = entry.eventId)
                        val isCurrent = playbackState.currentTrack?.id == track.id
                        TrackRow(
                            track = track,
                            isCurrentTrack = isCurrent,
                            isPlaying = isCurrent && playbackState.isPlaying,
                            onClick = { onPlayTracks(historyPlayableTracks, index) },
                            onPlayNext = { onPlayNext(track) },
                            onAddToQueue = { onAddToQueue(track) },
                            onAddToPlaylist = { onAddToPlaylist(track) },
                            onShowMetadata = { onShowMetadata(track) },
                            onToggleFavorite = { onToggleFavorite(track) },
                            onShowLyrics = { onShowLyrics(track) },
                            onEditTags = { onEditTags(track) }
                        )
                    }
                }
            }
        }
    }

    if (showClearHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showClearHistoryDialog = false },
            title = { Text(stringResource(R.string.dialog_history_delete)) },
            text = { Text(stringResource(R.string.dialog_history_delete_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearHistoryDialog = false
                        onClearHistory()
                    },
                    modifier = Modifier.testTag("confirm_clear_play_history_button")
                ) {
                    Text(stringResource(R.string.action_clear))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}
