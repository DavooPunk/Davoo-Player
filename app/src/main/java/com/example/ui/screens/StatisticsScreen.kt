package com.example.ui.screens

import com.example.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.graphics.Color
import com.example.ui.components.liquidGlassSurface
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChipDefaults
import com.example.model.AudioTrack
import com.example.model.UiDesignPreset
import com.example.playback.PlaybackUiState
import com.example.ui.components.TrackRow
import com.example.ui.components.formatDuration
import com.example.ui.theme.LocalDesignTokens
import com.example.ui.theme.LocalUiCustomization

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

    val designPreset = LocalUiCustomization.current.designPreset
    val designTokens = LocalDesignTokens.current
    val isPillChrome = designPreset == UiDesignPreset.STREAM_GREEN ||
        designPreset == UiDesignPreset.DARK_TUBE ||
        designPreset == UiDesignPreset.LIQUID_GLASS
    val chipColors = when (designPreset) {
        UiDesignPreset.STREAM_GREEN -> FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            labelColor = MaterialTheme.colorScheme.onSurface,
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
        )
        UiDesignPreset.DARK_TUBE -> FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            labelColor = MaterialTheme.colorScheme.onSurface,
            selectedContainerColor = MaterialTheme.colorScheme.onSurface,
            selectedLabelColor = MaterialTheme.colorScheme.background
        )
        else -> FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
            selectedLabelColor = MaterialTheme.colorScheme.primary
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("statistics_screen")
    ) {
        TopAppBar(
            title = {
                Column {
                    Text(
                        text = stringResource(R.string.label_statistics),
                        style = when (designPreset) {
                            UiDesignPreset.LIQUID_GLASS -> MaterialTheme.typography.headlineMedium
                            UiDesignPreset.DARK_TUBE -> MaterialTheme.typography.titleLarge
                            else -> MaterialTheme.typography.titleLarge
                        },
                        fontWeight = FontWeight.Bold
                    )
                    if (designPreset != UiDesignPreset.DARK_TUBE) {
                        Text(
                            text = stringResource(R.string.label_local_plays),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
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
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StatisticsPeriod.entries.forEach { period ->
                val isSelected = selectedPeriod == period
                if (designPreset == UiDesignPreset.LIQUID_GLASS) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .liquidGlassSurface(
                                shape = RoundedCornerShape(100.dp),
                                tintColor = if (isSelected) Color(0xFFFA243C) else Color(0xFF1C1C20),
                                baseAlpha = if (isSelected) 0.28f else 0.72f,
                                topSheenAlpha = if (isSelected) 0.28f else 0.22f,
                                borderTopAlpha = if (isSelected) 0.58f else 0.44f
                            )
                            .clickable { selectedPeriodName = period.name }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("statistics_period_${period.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(period.labelRes),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isSelected) Color(0xFFFA243C) else Color.White,
                            maxLines = 1
                        )
                    }
                } else {
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedPeriodName = period.name },
                        label = { Text(stringResource(period.labelRes)) },
                        shape = if (isPillChrome) RoundedCornerShape(100.dp) else FilterChipDefaults.shape,
                        colors = chipColors,
                        border = if (designPreset == UiDesignPreset.STREAM_GREEN || designPreset == UiDesignPreset.DARK_TUBE) null else FilterChipDefaults.filterChipBorder(enabled = true, selected = isSelected),
                        modifier = Modifier.testTag("statistics_period_${period.name.lowercase()}")
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = if (designTokens.denseRows) 2.dp else 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatisticsSection.entries.forEach { section ->
                val isSelected = selectedSection == section
                if (designPreset == UiDesignPreset.LIQUID_GLASS) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .liquidGlassSurface(
                                shape = RoundedCornerShape(100.dp),
                                tintColor = if (isSelected) Color(0xFFFA243C) else Color(0xFF1C1C20),
                                baseAlpha = if (isSelected) 0.28f else 0.72f,
                                topSheenAlpha = if (isSelected) 0.28f else 0.22f,
                                borderTopAlpha = if (isSelected) 0.58f else 0.44f
                            )
                            .clickable { selectedSectionName = section.name }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("statistics_section_${section.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(section.labelRes),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isSelected) Color(0xFFFA243C) else Color.White,
                            maxLines = 1
                        )
                    }
                } else {
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedSectionName = section.name },
                        label = { Text(stringResource(section.labelRes)) },
                        shape = if (isPillChrome) RoundedCornerShape(100.dp) else FilterChipDefaults.shape,
                        colors = chipColors,
                        border = if (designPreset == UiDesignPreset.STREAM_GREEN || designPreset == UiDesignPreset.DARK_TUBE) null else FilterChipDefaults.filterChipBorder(enabled = true, selected = isSelected),
                        modifier = Modifier.testTag("statistics_section_${section.name.lowercase()}")
                    )
                }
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
                OutlinedButton(
                    onClick = { showClearHistoryDialog = true },
                    modifier = Modifier.testTag("clear_play_history_button")
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null)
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
                verticalArrangement = Arrangement.spacedBy(if (designTokens.denseRows) 6.dp else 8.dp)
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
