@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.example.ui.components

import androidx.compose.foundation.basicMarquee

import com.example.R
import androidx.compose.ui.res.stringResource
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.BatchAutoTagUiState
import com.example.model.BatchItemOutcome
import com.example.model.BatchLyricsUiState
import com.example.model.ReplayGainScanUiState

@Composable
fun BatchAutoTagSheet(
    uiState: BatchAutoTagUiState,
    onToggleOnlyMissing: (Boolean) -> Unit,
    onToggleOverwriteArtwork: (Boolean) -> Unit,
    onStart: () -> Unit,
    onCancel: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler {
        if (!uiState.isRunning) onDismiss()
    }
    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .testTag("batch_autotag_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoFixHigh,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(stringResource(R.string.label_deezer_autotag), style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = stringResource(R.string.label_selected_local_batch, uiState.targetTracks.size),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (!uiState.isRunning) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.label_dismiss_autotag))
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            if (!uiState.isRunning && !uiState.completed) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stringResource(R.string.label_incomplete_tracks), style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = stringResource(R.string.label_skip_complete_tracks),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = uiState.onlyMissingMetadata,
                                onCheckedChange = onToggleOnlyMissing,
                                modifier = Modifier.testTag("batch_autotag_only_missing_switch")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stringResource(R.string.label_embed_hd_artwork), style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = stringResource(R.string.label_embed_artwork),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = uiState.overwriteArtwork,
                                onCheckedChange = onToggleOverwriteArtwork,
                                modifier = Modifier.testTag("batch_autotag_artwork_switch")
                            )
                        }
                    }
                }

                Button(
                    onClick = onStart,
                    enabled = uiState.targetTracks.isNotEmpty(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("batch_autotag_start_button")
                ) {
                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.label_autofill_metadata), fontWeight = FontWeight.SemiBold)
                }
            } else {
                val total = uiState.totalCount.coerceAtLeast(1)
                val progress = (uiState.processedCount.toFloat() / total.toFloat()).coerceIn(0f, 1f)

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = when {
                                    uiState.waitingForWritePermission -> stringResource(R.string.label_waiting_write_permission)
                                    uiState.isRunning -> stringResource(
                                        R.string.label_processing_progress,
                                        uiState.processedCount,
                                        uiState.totalCount
                                    )
                                    else -> stringResource(R.string.label_autotag_finished)
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stringResource(R.string.label_progress_percent, (progress * 100).toInt()),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("batch_autotag_progress")
                        )
                        if (uiState.currentTrackLabel.isNotBlank() && uiState.isRunning) {
                            Text(
                                text = uiState.currentTrackLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.basicMarquee()
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            BatchStatPill(stringResource(R.string.label_updated), uiState.updatedCount, MaterialTheme.colorScheme.primary)
                            BatchStatPill(stringResource(R.string.label_skipped), uiState.skippedCount, MaterialTheme.colorScheme.secondary)
                            BatchStatPill(stringResource(R.string.label_no_match), uiState.failedCount, MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                if (uiState.recentResults.isNotEmpty()) {
                    BatchOutcomeList(items = uiState.recentResults)
                }

                if (uiState.isRunning) {
                    FilledTonalButton(
                        onClick = onCancel,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("batch_autotag_cancel_button")
                    ) {
                        Text(stringResource(R.string.action_stop))
                    }
                } else {
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("batch_autotag_done_button")
                    ) {
                        Text(stringResource(R.string.action_done))
                    }
                }
            }
        }
    }
}

@Composable
fun BatchLyricsSheet(
    uiState: BatchLyricsUiState,
    hasDownloadedExportableLyrics: Boolean,
    onToggleSyncedOnly: (Boolean) -> Unit,
    onToggleOverwrite: (Boolean) -> Unit,
    onStart: () -> Unit,
    onCancel: () -> Unit,
    onExportToFolder: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler {
        if (!uiState.isRunning && !uiState.isExportingFolder) onDismiss()
    }
    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .testTag("batch_lyrics_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lyrics,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Column {
                        Text(stringResource(R.string.label_download_batch_lyrics), style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = stringResource(R.string.label_selected_lyrics_batch, uiState.targetTracks.size),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (!uiState.isRunning && !uiState.isExportingFolder) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.label_dismiss_lyrics_download))
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            if (!uiState.isRunning && !uiState.completed) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stringResource(R.string.label_synced_lyrics_only), style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = stringResource(R.string.label_lyrics_timestamps),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = uiState.syncedOnly,
                                onCheckedChange = onToggleSyncedOnly,
                                modifier = Modifier.testTag("batch_lyrics_synced_only_switch")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stringResource(R.string.label_overwrite_lyrics), style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = stringResource(R.string.label_lyrics_overwrite),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = uiState.overwriteExisting,
                                onCheckedChange = onToggleOverwrite,
                                modifier = Modifier.testTag("batch_lyrics_overwrite_switch")
                            )
                        }
                    }
                }

                Button(
                    onClick = onStart,
                    enabled = uiState.targetTracks.isNotEmpty(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("batch_lyrics_start_button")
                ) {
                    Icon(Icons.Rounded.Lyrics, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.label_search_save_lyrics), fontWeight = FontWeight.SemiBold)
                }
            } else {
                val total = uiState.totalCount.coerceAtLeast(1)
                val progress = (uiState.processedCount.toFloat() / total.toFloat()).coerceIn(0f, 1f)

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (uiState.isRunning) {
                                    stringResource(
                                        R.string.label_querying_lrclib,
                                        uiState.processedCount,
                                        uiState.totalCount
                                    )
                                } else {
                                    stringResource(R.string.label_lyrics_download_finished)
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stringResource(R.string.label_progress_percent, (progress * 100).toInt()),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("batch_lyrics_progress")
                        )
                        if (uiState.currentTrackLabel.isNotBlank() && uiState.isRunning) {
                            Text(
                                text = uiState.currentTrackLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.basicMarquee()
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BatchStatPill(stringResource(R.string.label_synced_lrc_short), uiState.syncedDownloadedCount, MaterialTheme.colorScheme.primary)
                            if (!uiState.syncedOnly || uiState.plainDownloadedCount > 0) {
                                BatchStatPill(stringResource(R.string.label_plain), uiState.plainDownloadedCount, MaterialTheme.colorScheme.secondary)
                            }
                            BatchStatPill(stringResource(R.string.label_skipped), uiState.skippedAlreadySyncedCount, MaterialTheme.colorScheme.onSurfaceVariant)
                            BatchStatPill(stringResource(R.string.label_no_lyrics), uiState.notFoundCount, MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                if (uiState.recentResults.isNotEmpty()) {
                    BatchOutcomeList(items = uiState.recentResults)
                }

                if (uiState.completed && hasDownloadedExportableLyrics) {
                    FilledTonalButton(
                        onClick = onExportToFolder,
                        enabled = !uiState.isExportingFolder,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("batch_lyrics_export_folder_button")
                    ) {
                        if (uiState.isExportingFolder) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.label_lrc_exporting))
                        } else {
                            Icon(Icons.Rounded.CreateNewFolder, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.label_export_lrc_folder))
                        }
                    }
                }

                if (uiState.isRunning) {
                    FilledTonalButton(
                        onClick = onCancel,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("batch_lyrics_cancel_button")
                    ) {
                        Text(stringResource(R.string.label_stop_download))
                    }
                } else {
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("batch_lyrics_done_button")
                    ) {
                        Text(stringResource(R.string.action_done))
                    }
                }
            }
        }
    }
}

@Composable
fun ReplayGainScanSheet(
    uiState: ReplayGainScanUiState,
    onToggleOnlyMissing: (Boolean) -> Unit,
    onStart: () -> Unit,
    onCancel: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler {
        if (!uiState.isRunning) onDismiss()
    }
    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .testTag("replaygain_scan_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(stringResource(R.string.label_replaygain_scanner), style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = stringResource(R.string.label_replaygain_calibrated, uiState.cachedTracksCount),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (!uiState.isRunning) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.label_close_replaygain_scanner))
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            if (!uiState.isRunning && !uiState.completed) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.label_replaygain_explain),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stringResource(R.string.label_tracks_without_replaygain), style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = stringResource(R.string.label_skip_replaygain),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = uiState.onlyMissing,
                                onCheckedChange = onToggleOnlyMissing,
                                modifier = Modifier.testTag("replaygain_only_missing_switch")
                            )
                        }
                    }
                }

                Button(
                    onClick = onStart,
                    enabled = uiState.totalCount > 0,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("replaygain_scan_start_button")
                ) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        stringResource(R.string.label_analyze_loudness, uiState.totalCount),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                val total = uiState.totalCount.coerceAtLeast(1)
                val progress = (uiState.processedCount.toFloat() / total.toFloat()).coerceIn(0f, 1f)

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (uiState.isRunning) {
                                    stringResource(
                                        R.string.label_analyzing_progress,
                                        uiState.processedCount,
                                        uiState.totalCount
                                    )
                                } else {
                                    stringResource(R.string.label_loudness_analysis_complete)
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stringResource(R.string.label_progress_percent, (progress * 100).toInt()),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("replaygain_scan_progress")
                        )
                        if (uiState.currentTrackLabel.isNotBlank() && uiState.isRunning) {
                            Text(
                                text = uiState.currentTrackLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.basicMarquee()
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            BatchStatPill(stringResource(R.string.label_analyzed), uiState.analyzedCount, MaterialTheme.colorScheme.primary)
                            BatchStatPill(stringResource(R.string.label_skipped), uiState.skippedCount, MaterialTheme.colorScheme.secondary)
                            BatchStatPill(stringResource(R.string.label_errors), uiState.failedCount, MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                if (uiState.isRunning) {
                    FilledTonalButton(
                        onClick = onCancel,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("replaygain_scan_cancel_button")
                    ) {
                        Text(stringResource(R.string.label_stop_analysis))
                    }
                } else {
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("replaygain_scan_done_button")
                    ) {
                        Text(stringResource(R.string.action_done))
                    }
                }
            }
        }
    }
}

@Composable
private fun BatchStatPill(
    label: String,
    count: Int,
    accent: androidx.compose.ui.graphics.Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = accent
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun BatchOutcomeList(items: List<BatchItemOutcome>) {
    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 260.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        itemsIndexed(
            items = items,
            key = { idx, item -> "${idx}_${item.trackTitle}_${item.detail}" },
            contentType = { _, _ -> "batch_outcome" }
        ) { _, outcome ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (outcome.isSuccess) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = if (outcome.isSuccess) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = outcome.trackTitle,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.weight(1f).basicMarquee()
                )
                Text(
                    text = outcome.detail,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}
