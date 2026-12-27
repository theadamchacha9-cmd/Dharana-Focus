package com.verdant.focus.ui.screens.sounds

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.verdant.focus.data.db.ImportedAudioEntity
import com.verdant.focus.data.model.BinauralBand
import com.verdant.focus.data.model.BuiltInSounds
import com.verdant.focus.data.model.SoundCategory
import com.verdant.focus.data.model.SoundTrack
import com.verdant.focus.domain.audio.BinauralState
import com.verdant.focus.domain.audio.MixerTrackState
import com.verdant.focus.ui.components.VerdantCard
import com.verdant.focus.ui.theme.EmeraldGreen
import com.verdant.focus.ui.theme.SoftGreen

@Composable
fun SoundsScreen(
    activeTracks: Map<String, MixerTrackState>,
    masterVolume: Float,
    isMasterPaused: Boolean,
    binauralState: BinauralState,
    importedAudio: List<ImportedAudioEntity>,
    totalFocusMinutes: Int,
    onToggleTrack: (SoundTrack) -> Unit,
    onSetTrackVolume: (String, Float) -> Unit,
    onSetMasterVolume: (Float) -> Unit,
    onTogglePauseAll: () -> Unit,
    onStopAll: () -> Unit,
    onToggleBinaural: (Boolean) -> Unit,
    onUpdateBinaural: (carrierHz: Float, beatHz: Float, volume: Float) -> Unit,
    onImportAudioClick: () -> Unit,
    onDeleteImportedAudio: (ImportedAudioEntity) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Focus Soundscape",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "Mix original offline ambient layers or optional binaural audio.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Master playback & mixer card
        VerdantCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = SoftGreen)
                    Spacer(Modifier.width(8.dp))
                    Text("Master Volume", style = MaterialTheme.typography.titleMedium)
                }
                Row {
                    IconButton(onClick = onTogglePauseAll, enabled = activeTracks.isNotEmpty()) {
                        Icon(
                            if (isMasterPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            contentDescription = if (isMasterPaused) "Resume" else "Pause"
                        )
                    }
                    IconButton(onClick = onStopAll, enabled = activeTracks.isNotEmpty() || binauralState.isPlaying) {
                        Icon(Icons.Rounded.Stop, contentDescription = "Stop All")
                    }
                }
            }
            Slider(
                value = masterVolume,
                onValueChange = onSetMasterVolume,
                colors = SliderDefaults.colors(thumbColor = EmeraldGreen, activeTrackColor = EmeraldGreen)
            )
            Text(
                text = "Keep playback at a comfortable volume for longer sessions.",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Binaural Beat Generator (Stereo L/R)
        VerdantCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Headphones, contentDescription = null, tint = SoftGreen)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Binaural Beat Generator", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Stereo L: ${binauralState.carrierHz.toInt()} Hz · R: ${(binauralState.carrierHz + binauralState.beatDiffHz).toInt()} Hz",
                            style = MaterialTheme.typography.labelMedium,
                            color = SoftGreen
                        )
                    }
                }
                Switch(
                    checked = binauralState.isPlaying,
                    onCheckedChange = onToggleBinaural
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Stereo headphones are required for the binaural beat difference (${binauralState.beatDiffHz.toInt()} Hz). This is an optional listening experience, not a medical treatment or guaranteed cognitive enhancer.",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BinauralBand.entries.forEach { band ->
                    val selected = kotlin.math.abs(binauralState.beatDiffHz - band.defaultBeatHz) < 1.5f
                    FilterChip(
                        selected = selected,
                        onClick = { onUpdateBinaural(band.defaultCarrierHz, band.defaultBeatHz, binauralState.volume) },
                        label = { Text(band.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldGreen,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text("Carrier tone: ${binauralState.carrierHz.toInt()} Hz", style = MaterialTheme.typography.labelMedium)
            Slider(
                value = binauralState.carrierHz,
                onValueChange = { onUpdateBinaural(it, binauralState.beatDiffHz, binauralState.volume) },
                valueRange = 100f..400f,
                colors = SliderDefaults.colors(thumbColor = EmeraldGreen, activeTrackColor = EmeraldGreen)
            )
            Text("Beat difference: ${binauralState.beatDiffHz.toInt()} Hz (4–8 Theta · 8–12 Alpha · 13–30 Beta)", style = MaterialTheme.typography.labelMedium)
            Slider(
                value = binauralState.beatDiffHz,
                onValueChange = { onUpdateBinaural(binauralState.carrierHz, it, binauralState.volume) },
                valueRange = 4f..30f,
                colors = SliderDefaults.colors(thumbColor = EmeraldGreen, activeTrackColor = EmeraldGreen)
            )
            Text("Tone volume: ${(binauralState.volume * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
            Slider(
                value = binauralState.volume,
                onValueChange = { onUpdateBinaural(binauralState.carrierHz, binauralState.beatDiffHz, it) },
                valueRange = 0f..0.7f,
                colors = SliderDefaults.colors(thumbColor = EmeraldGreen, activeTrackColor = EmeraldGreen)
            )
        }

        // Built-in categories
        listOf(
            SoundCategory.FLUTE,
            SoundCategory.AMBIENT,
            SoundCategory.NOISE,
            SoundCategory.FREQUENCY
        ).forEach { category ->
            val items = BuiltInSounds.all.filter { it.category == category }
            Text(
                text = category.displayName,
                style = MaterialTheme.typography.titleMedium,
                color = SoftGreen,
                modifier = Modifier.padding(top = 6.dp)
            )
            items.forEach { track ->
                val locked = totalFocusMinutes < track.unlockMinutesRequired
                val activeState = activeTracks[track.id]
                SoundTrackCard(
                    track = track,
                    isActive = activeState != null,
                    isLocked = locked,
                    volume = activeState?.volume ?: 0.6f,
                    onToggle = { if (!locked) onToggleTrack(track) },
                    onVolumeChange = { onSetTrackVolume(track.id, it) }
                )
            }
        }

        // Imported local audio section
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Your Local Audio",
                style = MaterialTheme.typography.titleMedium,
                color = SoftGreen
            )
            OutlinedButton(onClick = onImportAudioClick) {
                Icon(Icons.Rounded.Add, null, Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Import Audio")
            }
        }

        if (importedAudio.isEmpty()) {
            VerdantCard(elevation = 1.dp) {
                Text(
                    "Import your own flute recordings or calm tracks from phone storage (works offline).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            importedAudio.forEach { audio ->
                val track = SoundTrack(
                    id = audio.id,
                    title = audio.title,
                    subtitle = "Imported local file",
                    category = SoundCategory.IMPORTED,
                    customUri = audio.uriString
                )
                val activeState = activeTracks[track.id]
                SoundTrackCard(
                    track = track,
                    isActive = activeState != null,
                    isLocked = false,
                    volume = activeState?.volume ?: 0.6f,
                    onToggle = { onToggleTrack(track) },
                    onVolumeChange = { onSetTrackVolume(track.id, it) },
                    onDelete = { onDeleteImportedAudio(audio) }
                )
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun SoundTrackCard(
    track: SoundTrack,
    isActive: Boolean,
    isLocked: Boolean,
    volume: Float,
    onToggle: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isActive) EmeraldGreen.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (isActive) EmeraldGreen else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !isLocked) { onToggle() }
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = if (isLocked) Icons.Rounded.Lock else Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = if (isActive) SoftGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Medium,
                            color = if (isLocked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isLocked) "Unlocks at ${track.unlockMinutesRequired} total focus min" else track.subtitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.Delete, "Remove imported audio", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else if (!isLocked) {
                    Icon(
                        imageVector = if (isActive) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isActive) "Stop" else "Play",
                        tint = if (isActive) SoftGreen else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (isActive) {
                Spacer(Modifier.height(6.dp))
                Slider(
                    value = volume,
                    onValueChange = onVolumeChange,
                    colors = SliderDefaults.colors(thumbColor = SoftGreen, activeTrackColor = EmeraldGreen)
                )
            }
        }
    }
}
