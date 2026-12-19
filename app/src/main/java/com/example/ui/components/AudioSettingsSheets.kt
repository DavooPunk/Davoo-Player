@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.example.ui.components

import androidx.compose.foundation.basicMarquee

import com.example.R
import androidx.compose.ui.res.stringResource
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AudioSettings
import com.example.model.AutoEqProfilesCatalog
import com.example.model.EqBandInfo
import com.example.model.EqPreset
import com.example.model.EqualizerProCalculator
import com.example.model.HeadphoneEqProfile
import com.example.model.TEN_BAND_CENTERS_HZ
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun EqualizerAndDspSheet(
    settings: AudioSettings,
    bands: List<EqBandInfo>,
    onUpdateSettings: (AudioSettings) -> Unit,
    onDismiss: () -> Unit,
    onUpdateSettingsThrottled: (AudioSettings, Boolean) -> Unit = { s, _ -> onUpdateSettings(s) },
    customProfiles: List<HeadphoneEqProfile> = emptyList(),
    onSaveCustomProfile: (name: String, AudioSettings) -> Unit = { _, _ -> },
    onRenameCustomProfile: (profileId: String, newName: String) -> Unit = { _, _ -> },
    onDeleteCustomProfile: (profileId: String) -> Unit = {},
    onImportAutoEqTxt: () -> Unit = {}
) {
    var draftSettings by remember { mutableStateOf(settings) }
    var isDraggingSlider by remember { mutableStateOf(false) }
    var headphoneQuery by remember { mutableStateOf("") }
    var showSaveProfileDialog by remember { mutableStateOf(false) }
    var customProfileNameDraft by remember { mutableStateOf("") }
    var renameTargetProfile by remember { mutableStateOf<HeadphoneEqProfile?>(null) }
    var renameProfileDraft by remember { mutableStateOf("") }
    var activeCurveBandIndex by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(settings) {
        if (!isDraggingSlider) {
            draftSettings = settings
        }
    }

    val commitImmediate: (AudioSettings) -> Unit = { next ->
        isDraggingSlider = false
        draftSettings = next
        onUpdateSettingsThrottled(next, true)
    }

    val commitDrag: (AudioSettings) -> Unit = { next ->
        isDraggingSlider = true
        draftSettings = next
        onUpdateSettingsThrottled(next, false)
    }

    val allProfiles = remember(customProfiles) {
        customProfiles + AutoEqProfilesCatalog.builtInProfiles
    }
    val filteredProfiles = remember(allProfiles, headphoneQuery) {
        val q = headphoneQuery.trim().lowercase()
        if (q.isEmpty()) {
            allProfiles
        } else {
            allProfiles.filter { p ->
                p.model.lowercase().contains(q) ||
                    p.brand.lowercase().contains(q) ||
                    p.formFactor.lowercase().contains(q)
            }
        }
    }

    val closeSheet: () -> Unit = {
        if (isDraggingSlider) {
            isDraggingSlider = false
            onUpdateSettingsThrottled(draftSettings, true)
        }
        onDismiss()
    }

    BackHandler(onBack = closeSheet)

    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Equalizer,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.label_eq_professional),
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = stringResource(R.string.label_eq_summary),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = closeSheet,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("close_equalizer_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.label_close_equalizer))
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp)
                    .padding(bottom = 24.dp)
                    .testTag("equalizer_dsp_sheet"),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {

            // Master EQ switch
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    1.dp,
                    if (draftSettings.eqEnabled) MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.label_eq_ten_band),
                            style = MaterialTheme.typography.titleSmall
                        )
                        val activeLabel = draftSettings.activeProfileName
                            ?: stringResource(draftSettings.eqPreset.labelRes)
                        Text(
                            text = if (draftSettings.eqEnabled) {
                                stringResource(
                                    R.string.label_eq_active_preamp,
                                    activeLabel,
                                    String.format(Locale.US, "%+.1f dB", draftSettings.preampDb)
                                )
                            } else {
                                stringResource(R.string.label_eq_disabled_flat_response)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (draftSettings.eqEnabled) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.basicMarquee()
                        )
                    }
                    Switch(
                        checked = draftSettings.eqEnabled,
                        onCheckedChange = { enabled ->
                            commitImmediate(draftSettings.copy(eqEnabled = enabled))
                        },
                        modifier = Modifier.testTag("eq_enabled_switch")
                    )
                }
            }

            // Dedicated Preamp slider (clipping prevention)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = if (draftSettings.eqEnabled) 0.35f else 0.16f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.label_preamp),
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = stringResource(R.string.label_preamp_clipping),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            TextButton(
                                onClick = {
                                    val autoPreamp = EqualizerProCalculator.recommendSafePreampDb(draftSettings.bandGainsMb)
                                    commitImmediate(draftSettings.copy(preampDb = autoPreamp))
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.testTag("preamp_auto_button")
                            ) {
                                Text(stringResource(R.string.label_equalizer_auto), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                            }
                            Text(
                                text = String.format(Locale.US, "%+.1f dB", draftSettings.preampDb),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("preamp_value_label")
                            )
                            IconButton(
                                onClick = {
                                    commitImmediate(draftSettings.copy(preampDb = 0f))
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("preamp_reset_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RestartAlt,
                                    contentDescription = stringResource(R.string.label_reset_preamp),
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Slider(
                        value = draftSettings.preampDb.coerceIn(-12f, 12f),
                        onValueChange = { value ->
                            val quantized = (value * 10f).roundToInt() / 10f
                            commitDrag(draftSettings.copy(preampDb = quantized.coerceIn(-12f, 12f)))
                        },
                        onValueChangeFinished = { commitImmediate(draftSettings) },
                        valueRange = -12f..12f,
                        enabled = draftSettings.eqEnabled,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.testTag("preamp_slider")
                    )
                }
            }

            // AutoEq Headphone & Custom Profiles Selector
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Headphones,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.label_headphone_profiles),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.basicMarquee()
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onImportAutoEqTxt,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("eq_import_txt_button")
                        ) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.action_import_txt), style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false, modifier = Modifier.basicMarquee())
                        }
                        OutlinedButton(
                            onClick = {
                                customProfileNameDraft = draftSettings.activeProfileName ?: ""
                                showSaveProfileDialog = true
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_custom_eq_profile_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.action_save_profile), style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false, modifier = Modifier.basicMarquee())
                        }
                    }

                    OutlinedTextField(
                        value = headphoneQuery,
                        onValueChange = { headphoneQuery = it },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.placeholder_headphone_model),
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                        trailingIcon = {
                            if (headphoneQuery.isNotEmpty()) {
                                IconButton(onClick = { headphoneQuery = "" }) {
                                    Icon(Icons.Rounded.Clear, contentDescription = stringResource(R.string.label_clear_headphone_filter))
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("eq_profile_search_input")
                    )

                    if (filteredProfiles.isEmpty()) {
                        Text(
                            text = stringResource(R.string.label_headphone_no_profiles, headphoneQuery),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 2.dp)
                        ) {
                            items(
                                items = filteredProfiles,
                                key = { it.id },
                                contentType = { "autoeq_profile" }
                            ) { profile ->
                                val isSelected = draftSettings.activeProfileId == profile.id
                                Surface(
                                    onClick = {
                                        commitImmediate(
                                            draftSettings.copy(
                                                eqEnabled = true,
                                                eqPreset = EqPreset.CUSTOM,
                                                bandGainsMb = EqPreset.normalizeToTenBands(profile.bandGainsMb),
                                                preampDb = profile.preampDb,
                                                activeProfileId = profile.id,
                                                activeProfileName = profile.fullName
                                            )
                                        )
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                    ),
                                    modifier = Modifier
                                        .width(if (profile.isCustom) 206.dp else 178.dp)
                                        .testTag("headphone_profile_chip_${profile.id}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                if (profile.isCustom) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.BookmarkAdded,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.secondary,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                                Text(
                                                    text = profile.brand,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (profile.isCustom) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier.basicMarquee()
                                                )
                                            }
                                            if (profile.isCustom) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    IconButton(
                                                        onClick = {
                                                            renameProfileDraft = profile.model
                                                            renameTargetProfile = profile
                                                        },
                                                        modifier = Modifier
                                                            .minimumInteractiveComponentSize()
                                                            .testTag("rename_custom_eq_profile_${profile.id}")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Edit,
                                                            contentDescription = stringResource(
                                                                R.string.label_rename_profile_dynamic,
                                                                profile.model
                                                            ),
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = { onDeleteCustomProfile(profile.id) },
                                                        modifier = Modifier
                                                            .minimumInteractiveComponentSize()
                                                            .testTag("delete_custom_eq_profile_${profile.id}")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.DeleteOutline,
                                                            contentDescription = stringResource(
                                                                R.string.label_delete_profile_dynamic,
                                                                profile.model
                                                            ),
                                                            tint = MaterialTheme.colorScheme.error,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        Text(
                                            text = profile.model,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.basicMarquee()
                                        )
                                        Text(
                                            text = stringResource(
                                                R.string.label_profile_preamp,
                                                profile.formFactor,
                                                String.format(Locale.US, "%+.1f dB", profile.preampDb)
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.basicMarquee()
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Classic preset selector
            LazyRow(
                modifier = Modifier.testTag("eq_preset_row"),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(
                    items = EqPreset.entries,
                    key = { it.name },
                    contentType = { "eq_preset" }
                ) { preset ->
                    val selected = draftSettings.eqPreset == preset && draftSettings.activeProfileId == null
                    FilterChip(
                        selected = selected,
                        onClick = {
                            val newGains = if (preset == EqPreset.CUSTOM) {
                                EqPreset.normalizeToTenBands(draftSettings.bandGainsMb)
                            } else {
                                preset.gainsMb
                            }
                            val nextPreamp = if (preset == EqPreset.CUSTOM) {
                                draftSettings.preampDb
                            } else {
                                preset.recommendedPreampDb
                            }
                            commitImmediate(
                                draftSettings.copy(
                                    eqEnabled = true,
                                    eqPreset = preset,
                                    bandGainsMb = newGains,
                                    preampDb = nextPreamp,
                                    activeProfileId = null,
                                    activeProfileName = null
                                )
                            )
                        },
                        label = { Text(stringResource(preset.labelRes)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f),
                            selectedLabelColor = MaterialTheme.colorScheme.secondary
                        ),
                        modifier = Modifier.testTag("eq_preset_${preset.name.lowercase()}")
                    )
                }
            }

            // 10-band visual response curve + sliders
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.label_interactive_curve),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        val activeBandLabel = activeCurveBandIndex?.let { bIdx ->
                            val hz = TEN_BAND_CENTERS_HZ.getOrElse(bIdx) { 1000 }
                            val freq = if (hz >= 1000) "${hz / 1000} kHz" else "$hz Hz"
                            val dbVal = draftSettings.bandGainsMb.getOrElse(bIdx) { 0 } / 100f
                            "$freq · ${String.format(Locale.US, "%+.1f dB", dbVal)}"
                        } ?: stringResource(R.string.label_swipe_chart)
                        Text(
                            text = activeBandLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (activeCurveBandIndex != null) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    EqFrequencyCurvePreview(
                        bandGainsMb = EqPreset.normalizeToTenBands(draftSettings.bandGainsMb),
                        preampDb = draftSettings.preampDb,
                        eqEnabled = draftSettings.eqEnabled,
                        highlightedBandIndex = activeCurveBandIndex,
                        onSculptBands = { updatedBands, touchedBand, finished ->
                            activeCurveBandIndex = if (finished) null else touchedBand
                            val nextSettings = draftSettings.copy(
                                eqEnabled = true,
                                eqPreset = EqPreset.CUSTOM,
                                bandGainsMb = updatedBands,
                                activeProfileId = null,
                                activeProfileName = null
                            )
                            if (finished) {
                                commitImmediate(nextSettings)
                            } else {
                                commitDrag(nextSettings)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(116.dp)
                            .testTag("eq_frequency_curve_canvas")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        listOf("31", "125", "500", "2k", "16k Hz").forEach { tick ->
                            Text(
                                text = tick,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    bands.forEach { band ->
                        val minF = band.minLevelMb.toFloat()
                        val maxF = band.maxLevelMb.toFloat().coerceAtLeast(minF + 1f)
                        val liveLevelMb = draftSettings.bandGainsMb
                            .getOrElse(band.index) { band.currentLevelMb }
                            .coerceIn(band.minLevelMb, band.maxLevelMb.coerceAtLeast(band.minLevelMb + 1))
                        val db = liveLevelMb / 100f
                        val freqLabel = if (band.centerFreqHz >= 1000) {
                            val khz = band.centerFreqHz / 1000.0
                            if (khz % 1.0 == 0.0) "${khz.toInt()} kHz" else String.format(Locale.US, "%.1f kHz", khz)
                        } else {
                            "${band.centerFreqHz} Hz"
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = freqLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(56.dp)
                            )
                            Slider(
                                value = liveLevelMb.toFloat().coerceIn(minF, maxF),
                                onValueChange = { newVal ->
                                    val updated = EqPreset.normalizeToTenBands(draftSettings.bandGainsMb).toMutableList()
                                    if (band.index in updated.indices) {
                                        updated[band.index] = newVal.roundToInt().coerceIn(band.minLevelMb, band.maxLevelMb)
                                    }
                                    commitDrag(
                                        draftSettings.copy(
                                            eqEnabled = true,
                                            eqPreset = EqPreset.CUSTOM,
                                            bandGainsMb = updated,
                                            activeProfileId = null,
                                            activeProfileName = null
                                        )
                                    )
                                },
                                onValueChangeFinished = {
                                    commitImmediate(draftSettings)
                                },
                                valueRange = minF..maxF,
                                enabled = draftSettings.eqEnabled,
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.secondary,
                                    activeTrackColor = MaterialTheme.colorScheme.secondary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("eq_band_slider_${band.index}")
                            )
                            Text(
                                text = String.format(Locale.US, "%+.1f dB", db),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (draftSettings.eqEnabled) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(56.dp)
                            )
                        }
                    }
                }
            }

            // Volume Normalization integrated directly in Equalizer & DSP menu
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (draftSettings.replayGainEnabled) {
                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                },
                border = BorderStroke(
                    width = 1.dp,
                    color = if (draftSettings.replayGainEnabled) {
                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                    }
                ),
                modifier = Modifier.testTag("volume_normalization_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = if (draftSettings.replayGainEnabled) MaterialTheme.colorScheme.secondary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.label_normalize_volume),
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = if (draftSettings.replayGainEnabled) {
                                    stringResource(R.string.label_replaygain_enabled)
                                } else {
                                    stringResource(R.string.label_replaygain_disabled)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (draftSettings.replayGainEnabled) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = draftSettings.replayGainEnabled,
                        onCheckedChange = { enabled ->
                            commitImmediate(draftSettings.copy(replayGainEnabled = enabled))
                        },
                        modifier = Modifier.testTag("replaygain_switch")
                    )
                }
            }

            // Bass Boost & Virtualizer
            Text(
                text = stringResource(R.string.label_spatial_audio),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(stringResource(R.string.label_bass_boost), style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = stringResource(R.string.label_strength_percent, draftSettings.bassBoostStrength / 10),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = draftSettings.bassBoostStrength.toFloat().coerceIn(0f, 1000f),
                        onValueChange = { v ->
                            commitDrag(draftSettings.copy(bassBoostStrength = v.roundToInt().coerceIn(0, 1000)))
                        },
                        onValueChangeFinished = { commitImmediate(draftSettings) },
                        valueRange = 0f..1000f,
                        colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary, activeTrackColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.testTag("bass_boost_slider")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(stringResource(R.string.label_virtualizer), style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = stringResource(R.string.label_strength_percent, draftSettings.virtualizerStrength / 10),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Slider(
                        value = draftSettings.virtualizerStrength.toFloat().coerceIn(0f, 1000f),
                        onValueChange = { v ->
                            commitDrag(draftSettings.copy(virtualizerStrength = v.roundToInt().coerceIn(0, 1000)))
                        },
                        onValueChangeFinished = { commitImmediate(draftSettings) },
                        valueRange = 0f..1000f,
                        colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.secondary, activeTrackColor = MaterialTheme.colorScheme.secondary),
                        modifier = Modifier.testTag("virtualizer_slider")
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Crossfade & Speed & Stereo Balance
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text(stringResource(R.string.label_transition_speed_balance), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.label_crossfade), style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = if (draftSettings.crossfadeSeconds > 0) {
                                stringResource(R.string.label_crossfade_enabled, draftSettings.crossfadeSeconds)
                            } else {
                                stringResource(R.string.label_crossfade_disabled)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = if (draftSettings.crossfadeSeconds == 0) {
                            stringResource(R.string.label_off)
                        } else {
                            stringResource(R.string.label_crossfade_seconds, draftSettings.crossfadeSeconds)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (draftSettings.crossfadeSeconds > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("crossfade_value_label")
                    )
                }
                Slider(
                    value = draftSettings.crossfadeSeconds.toFloat().coerceIn(0f, 12f),
                    onValueChange = { raw ->
                        val sec = raw.roundToInt().coerceIn(0, 12)
                        commitDrag(draftSettings.copy(crossfadeSeconds = sec))
                    },
                    onValueChangeFinished = { commitImmediate(draftSettings) },
                    valueRange = 0f..12f,
                    steps = 11,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("crossfade_slider")
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(
                        items = listOf(0, 2, 5, 8, 12),
                        key = { it },
                        contentType = { "crossfade_chip" }
                    ) { sec ->
                        FilterChip(
                            selected = draftSettings.crossfadeSeconds == sec,
                            onClick = { commitImmediate(draftSettings.copy(crossfadeSeconds = sec)) },
                            label = {
                                Text(
                                    if (sec == 0) stringResource(R.string.label_off)
                                    else stringResource(R.string.label_seconds, sec)
                                )
                            },
                            modifier = Modifier.testTag("crossfade_chip_$sec")
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(stringResource(R.string.label_playback_speed), style = MaterialTheme.typography.bodyMedium)
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(
                        items = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f),
                        key = { it },
                        contentType = { "speed_chip" }
                    ) { spd ->
                        val isSel = kotlin.math.abs(draftSettings.playbackSpeed - spd) < 0.03f
                        FilterChip(
                            selected = isSel,
                            onClick = { commitImmediate(draftSettings.copy(playbackSpeed = spd)) },
                            label = { Text(stringResource(R.string.label_speed, spd)) },
                            modifier = Modifier.testTag("speed_chip_${spd}")
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.label_balance), style = MaterialTheme.typography.bodyMedium)
                    val balText = when {
                        draftSettings.stereoBalance < -0.05f -> stringResource(
                            R.string.label_stereo_balance_left,
                            (kotlin.math.abs(draftSettings.stereoBalance) * 100).roundToInt()
                        )
                        draftSettings.stereoBalance > 0.05f -> stringResource(
                            R.string.label_stereo_balance_right,
                            (draftSettings.stereoBalance * 100).roundToInt()
                        )
                        else -> stringResource(R.string.label_stereo_balance_center)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(balText, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        if (kotlin.math.abs(draftSettings.stereoBalance) > 0.01f) {
                            IconButton(
                                onClick = { commitImmediate(draftSettings.copy(stereoBalance = 0f)) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("stereo_balance_reset_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RestartAlt,
                                    contentDescription = stringResource(R.string.label_stereo_balance),
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                Slider(
                    value = draftSettings.stereoBalance.coerceIn(-1f, 1f),
                    onValueChange = { bal ->
                        val snapped = if (kotlin.math.abs(bal) < 0.06f) 0f else bal
                        commitDrag(draftSettings.copy(stereoBalance = snapped))
                    },
                    onValueChangeFinished = { commitImmediate(draftSettings) },
                    valueRange = -1f..1f,
                    modifier = Modifier.testTag("stereo_balance_slider")
                )
            }

            // Gapless Playback
            SettingToggleRow(
                title = stringResource(R.string.label_gapless),
                subtitle = stringResource(R.string.label_gapless_desc),
                checked = draftSettings.gaplessEnabled,
                onCheckedChange = { commitImmediate(draftSettings.copy(gaplessEnabled = it)) },
                testTag = "gapless_switch"
            )
            }
        }
    }

    if (showSaveProfileDialog) {
        AlertDialog(
            onDismissRequest = { showSaveProfileDialog = false },
            title = { Text(stringResource(R.string.dialog_save_eq_profile)) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.testTag("custom_eq_profile_dialog")
                ) {
                    Text(
                        text = stringResource(
                            R.string.label_save_profile_description,
                            String.format(Locale.US, "%+.1f dB", draftSettings.preampDb)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = customProfileNameDraft,
                        onValueChange = { customProfileNameDraft = it },
                        label = { Text(stringResource(R.string.label_equalizer_profile)) },
                        placeholder = { Text(stringResource(R.string.placeholder_equalizer_profile)) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_eq_profile_name_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = customProfileNameDraft.trim()
                        if (trimmed.isNotEmpty()) {
                            onSaveCustomProfile(trimmed, draftSettings)
                            showSaveProfileDialog = false
                        }
                    },
                    enabled = customProfileNameDraft.trim().isNotEmpty(),
                    modifier = Modifier.testTag("confirm_save_eq_profile_button")
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveProfileDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
    if (renameTargetProfile != null) {
        val target = renameTargetProfile
        AlertDialog(
            onDismissRequest = { renameTargetProfile = null },
            title = { Text(stringResource(R.string.action_rename_profile)) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.testTag("rename_custom_eq_profile_dialog")
                ) {
                    OutlinedTextField(
                        value = renameProfileDraft,
                        onValueChange = { renameProfileDraft = it },
                        label = { Text(stringResource(R.string.label_new_profile_name)) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rename_custom_eq_profile_name_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = EqualizerProCalculator.normalizeCustomProfileName(renameProfileDraft)
                        if (target != null && trimmed.isNotEmpty()) {
                            onRenameCustomProfile(target.id, trimmed)
                            renameTargetProfile = null
                        }
                    },
                    enabled = renameProfileDraft.trim().isNotEmpty(),
                    modifier = Modifier.testTag("confirm_rename_eq_profile_button")
                ) {
                    Text(stringResource(R.string.label_rename))
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTargetProfile = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun EqFrequencyCurvePreview(
    bandGainsMb: List<Int>,
    preampDb: Float,
    eqEnabled: Boolean,
    highlightedBandIndex: Int?,
    onSculptBands: (updatedBands: List<Int>, touchedBand: Int, finished: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val lineColor = if (eqEnabled) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
    val glowColor = if (eqEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    val preampColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.65f)
    val latestBands by rememberUpdatedState(bandGainsMb)
    val latestOnSculpt by rememberUpdatedState(onSculptBands)

    Box(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val padX = 14f
                    val padY = 12f
                    val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                    val usableH = (size.height - padY * 2f).coerceAtLeast(1f)
                    val normX = ((offset.x - padX) / usableW).coerceIn(0f, 1f)
                    val normY = ((offset.y - padY) / usableH).coerceIn(0f, 1f)
                    val (bandIdx, gainMb) = EqualizerProCalculator.mapTouchToBandAndGain(normX, normY)
                    val sculpted = EqualizerProCalculator.sculptBandsAlongDrag(
                        currentGainsMb = latestBands,
                        previousBandIdx = null,
                        targetBandIdx = bandIdx,
                        targetGainMb = gainMb
                    )
                    latestOnSculpt(sculpted, bandIdx, true)
                }
            }
            .pointerInput(Unit) {
                var prevBand: Int? = null
                var workingBands: List<Int> = latestBands
                detectDragGestures(
                    onDragStart = { startOffset ->
                        workingBands = latestBands
                        val padX = 14f
                        val padY = 12f
                        val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                        val usableH = (size.height - padY * 2f).coerceAtLeast(1f)
                        val normX = ((startOffset.x - padX) / usableW).coerceIn(0f, 1f)
                        val normY = ((startOffset.y - padY) / usableH).coerceIn(0f, 1f)
                        val (bandIdx, gainMb) = EqualizerProCalculator.mapTouchToBandAndGain(normX, normY)
                        workingBands = EqualizerProCalculator.sculptBandsAlongDrag(
                            currentGainsMb = workingBands,
                            previousBandIdx = null,
                            targetBandIdx = bandIdx,
                            targetGainMb = gainMb
                        )
                        prevBand = bandIdx
                        latestOnSculpt(workingBands, bandIdx, false)
                    },
                    onDragEnd = {
                        val endBand = prevBand ?: 0
                        prevBand = null
                        latestOnSculpt(workingBands, endBand, true)
                    },
                    onDragCancel = {
                        val endBand = prevBand ?: 0
                        prevBand = null
                        latestOnSculpt(workingBands, endBand, true)
                    }
                ) { change, _ ->
                    change.consume()
                    val padX = 14f
                    val padY = 12f
                    val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                    val usableH = (size.height - padY * 2f).coerceAtLeast(1f)
                    val normX = ((change.position.x - padX) / usableW).coerceIn(0f, 1f)
                    val normY = ((change.position.y - padY) / usableH).coerceIn(0f, 1f)
                    val (bandIdx, gainMb) = EqualizerProCalculator.mapTouchToBandAndGain(normX, normY)
                    workingBands = EqualizerProCalculator.sculptBandsAlongDrag(
                        currentGainsMb = workingBands,
                        previousBandIdx = prevBand,
                        targetBandIdx = bandIdx,
                        targetGainMb = gainMb
                    )
                    prevBand = bandIdx
                    latestOnSculpt(workingBands, bandIdx, false)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas

            val padX = 14f
            val padY = 12f
            val usableW = (w - padX * 2).coerceAtLeast(1f)
            val usableH = (h - padY * 2).coerceAtLeast(1f)
            val zeroY = padY + usableH / 2f

            // Zero dB baseline and ±6 dB / ±12 dB guides
            drawLine(gridColor, Offset(padX, zeroY), Offset(w - padX, zeroY), strokeWidth = 1.6f)
            drawLine(gridColor.copy(alpha = 0.25f), Offset(padX, padY + usableH * 0.25f), Offset(w - padX, padY + usableH * 0.25f), strokeWidth = 1f)
            drawLine(gridColor.copy(alpha = 0.25f), Offset(padX, padY + usableH * 0.75f), Offset(w - padX, padY + usableH * 0.75f), strokeWidth = 1f)

            // Preamp headroom reference dashed line
            if (kotlin.math.abs(preampDb) > 0.05f) {
                val preampMb = (preampDb * 100f).coerceIn(-1200f, 1200f)
                val preampNormY = (1f - (preampMb + 1200f) / 2400f).coerceIn(0f, 1f)
                val preampY = padY + preampNormY * usableH
                drawLine(
                    color = preampColor,
                    start = Offset(padX, preampY),
                    end = Offset(w - padX, preampY),
                    strokeWidth = 1.5f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                )
            }

            val points = (0 until 10).map { idx ->
                val gainMb = bandGainsMb.getOrElse(idx) { 0 }.coerceIn(-1200, 1200)
                val x = padX + (usableW * idx / 9f)
                val normY = (1f - (gainMb + 1200f) / 2400f).coerceIn(0f, 1f)
                val y = padY + normY * usableH
                Offset(x, y)
            }

            if (points.size >= 2) {
                val strokePath = Path().apply {
                    moveTo(points.first().x, points.first().y)
                    for (i in 0 until points.lastIndex) {
                        val p0 = points[i]
                        val p1 = points[i + 1]
                        val cx = (p0.x + p1.x) / 2f
                        cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                    }
                }
                val fillPath = Path().apply {
                    addPath(strokePath)
                    lineTo(points.last().x, zeroY)
                    lineTo(points.first().x, zeroY)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(lineColor.copy(alpha = 0.30f), glowColor.copy(alpha = 0.04f))
                    )
                )
                drawPath(
                    path = strokePath,
                    brush = Brush.horizontalGradient(listOf(glowColor, lineColor)),
                    style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            points.forEachIndexed { idx, pt ->
                val isActive = highlightedBandIndex == idx
                if (isActive) {
                    drawLine(
                        color = glowColor.copy(alpha = 0.35f),
                        start = Offset(pt.x, padY),
                        end = Offset(pt.x, h - padY),
                        strokeWidth = 2f
                    )
                    drawCircle(color = glowColor.copy(alpha = 0.25f), radius = 14f, center = pt)
                    drawCircle(color = lineColor, radius = 6.5f, center = pt)
                } else {
                    drawCircle(color = lineColor, radius = 4.5f, center = pt)
                }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f).padding(end = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (icon != null) {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
                Column {
                    Text(text = title, style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag(testTag)
            )
        }
    }
}

@Composable
fun SleepTimerSheet(
    remainingMs: Long?,
    stopAfterCurrentTrack: Boolean,
    onSelectMinutes: (Int) -> Unit,
    onSelectAfterTrack: () -> Unit,
    onCancelTimer: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler(onBack = onDismiss)
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 460.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .testTag("sleep_timer_sheet"),
                verticalArrangement = Arrangement.spacedBy(14.dp)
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
                        Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(stringResource(R.string.label_sleep_timer), style = MaterialTheme.typography.titleLarge)
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("close_sleep_timer_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.label_close_timer))
                    }
                }

            if (remainingMs != null || stopAfterCurrentTrack) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (stopAfterCurrentTrack) {
                                stringResource(R.string.label_sleep_timer_end_of_track)
                            } else {
                                stringResource(
                                    R.string.label_sleep_timer_remaining,
                                    formatDuration(remainingMs ?: 0L)
                                )
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        OutlinedButton(
                            onClick = {
                                onCancelTimer()
                                onDismiss()
                            },
                            modifier = Modifier.testTag("cancel_sleep_timer_button")
                        ) {
                            Text(stringResource(R.string.action_cancel))
                        }
                    }
                }
            }

            Text(
                text = stringResource(R.string.label_stop_playback_after),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(10, 15, 30).forEach { mins ->
                    OutlinedButton(
                        onClick = {
                            onSelectMinutes(mins)
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sleep_timer_${mins}m")
                    ) {
                        Text(stringResource(R.string.label_minute_count, mins))
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(45, 60, 90).forEach { mins ->
                    OutlinedButton(
                        onClick = {
                            onSelectMinutes(mins)
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sleep_timer_${mins}m")
                    ) {
                        Text(stringResource(R.string.label_minute_count, mins))
                    }
                }
            }

            Button(
                onClick = {
                    onSelectAfterTrack()
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sleep_timer_after_track")
            ) {
                Icon(Icons.Rounded.Bedtime, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.label_sleep_timer_finish))
            }
            }
        }
    }
}
