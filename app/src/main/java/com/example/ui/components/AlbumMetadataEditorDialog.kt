package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AlbumGroup

data class AlbumMetadataEdit(
    val albumName: String,
    val artist: String,
    val albumArtist: String,
    val year: Int,
    val genre: String,
    val coverUri: String?
)

@Composable
fun AlbumMetadataEditorDialog(
    album: AlbumGroup,
    pickedCoverUri: String?,
    isSaving: Boolean,
    onChooseCover: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (AlbumMetadataEdit) -> Unit
) {
    var albumName by remember(album.albumName) { mutableStateOf(album.albumName) }
    var artist by remember(album.albumName) { mutableStateOf(album.artist) }
    var albumArtist by remember(album.albumName) {
        mutableStateOf(album.tracks.firstOrNull()?.albumArtist.orEmpty())
    }
    var year by remember(album.albumName) {
        mutableStateOf(album.year?.takeIf { it > 0 }?.toString().orEmpty())
    }
    var genre by remember(album.albumName) { mutableStateOf(album.genre.orEmpty()) }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text(stringResource(R.string.dialog_edit_album_metadata_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AudioAlbumArtThumbnail(
                    audioUri = album.tracks.firstOrNull()?.contentUri.orEmpty(),
                    albumArtUri = pickedCoverUri ?: album.albumArtUri,
                    contentDescription = album.albumName,
                    modifier = Modifier
                        .size(104.dp)
                        .align(Alignment.CenterHorizontally)
                )
                OutlinedButton(
                    onClick = onChooseCover,
                    enabled = !isSaving,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(stringResource(R.string.action_choose_cover))
                }
                OutlinedTextField(
                    value = albumName,
                    onValueChange = { albumName = it },
                    label = { Text(stringResource(R.string.label_album_name)) },
                    singleLine = true,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = artist,
                    onValueChange = { artist = it },
                    label = { Text(stringResource(R.string.label_artist)) },
                    singleLine = true,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = albumArtist,
                    onValueChange = { albumArtist = it },
                    label = { Text(stringResource(R.string.label_album_artist)) },
                    singleLine = true,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = year,
                    onValueChange = { year = it.filter { character -> character.isDigit() }.take(4) },
                    label = { Text(stringResource(R.string.label_album_year)) },
                    singleLine = true,
                    enabled = !isSaving,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = genre,
                    onValueChange = { genre = it },
                    label = { Text(stringResource(R.string.label_album_genre)) },
                    singleLine = true,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth()
                )
                if (isSaving) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(stringResource(R.string.message_album_metadata_progress))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        AlbumMetadataEdit(
                            albumName = albumName.trim(),
                            artist = artist.trim(),
                            albumArtist = albumArtist.trim(),
                            year = year.toIntOrNull() ?: 0,
                            genre = genre.trim(),
                            coverUri = pickedCoverUri
                        )
                    )
                },
                enabled = !isSaving && albumName.isNotBlank()
            ) {
                Text(stringResource(R.string.action_save_album_metadata))
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, enabled = !isSaving) {
                Text(stringResource(R.string.action_cancel))
            }
        },
        containerColor = MaterialTheme.colorScheme.surface
    )
}
