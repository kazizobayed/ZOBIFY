package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SurroundSound
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.EqBandUi
import com.example.model.SoundLabState
import com.example.playback.SoundLabPreset
import com.example.playback.SoundLabPresets
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.CrimsonDeep
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextDim
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale

@Composable
fun SoundLabScreen(
    soundLabState: SoundLabState,
    playbackSpeed: Float,
    onToggleEnabled: (Boolean) -> Unit,
    onApplyPreset: (SoundLabPreset) -> Unit,
    onBandLevelChange: (Int, Int) -> Unit,
    onBassBoostChange: (Int) -> Unit,
    onVirtualizerChange: (Int) -> Unit,
    onPlaybackSpeedChange: (Float) -> Unit,
    bottomContentPadding: Dp
) {
    val speedOptions = listOf(0.75f, 0.9f, 1.0f, 1.15f, 1.25f, 1.5f)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomContentPadding
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, ObsidianBorder)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(CrimsonDeep),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.GraphicEq,
                                    contentDescription = null,
                                    tint = CrimsonBright
                                )
                            }
                            Column {
                                Text(
                                    text = "Sound Lab",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = if (soundLabState.hardwareAttached && soundLabState.isEnabled) {
                                        "Hardware DSP Active • ${soundLabState.activePresetName}"
                                    } else if (soundLabState.isEnabled) {
                                        "DSP Armed • Play audio to engage session"
                                    } else {
                                        "Bypass Mode (DSP Off)"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (soundLabState.isEnabled) CrimsonBright else TextDim
                                )
                            }
                        }

                        Switch(
                            checked = soundLabState.isEnabled,
                            onCheckedChange = onToggleEnabled,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = TextPrimary,
                                checkedTrackColor = CrimsonPrimary,
                                uncheckedThumbColor = TextSecondary,
                                uncheckedTrackColor = ObsidianElevated
                            ),
                            modifier = Modifier.testTag("sound_lab_master_switch")
                        )
                    }

                    FrequencyResponseCanvas(
                        bands = soundLabState.bands,
                        isEnabled = soundLabState.isEnabled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(128.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(ObsidianSurface)
                    )
                }
            }
        }

        item {
            Text(
                text = "STUDIO PRESETS",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
        }

        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(SoundLabPresets.all, key = { it.name }) { preset ->
                    val selected = soundLabState.activePresetName == preset.name
                    FilterChip(
                        selected = selected,
                        onClick = { onApplyPreset(preset) },
                        label = { Text(preset.name) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CrimsonPrimary,
                            selectedLabelColor = TextPrimary,
                            containerColor = ObsidianCard,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = ObsidianBorder,
                            selectedBorderColor = CrimsonPrimary
                        )
                    )
                }
            }
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, ObsidianBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "5-BAND PARAMETRIC EQUALIZER",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )

                    soundLabState.bands.forEach { band ->
                        EqBandSliderRow(
                            band = band,
                            enabled = soundLabState.isEnabled,
                            onLevelChange = { level -> onBandLevelChange(band.index, level) }
                        )
                    }
                }
            }
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, ObsidianBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "ACOUSTIC ENHANCEMENT",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )

                    EffectStrengthRow(
                        icon = Icons.Filled.Waves,
                        title = "Sub-Bass Boost",
                        valuePercent = soundLabState.bassBoostStrength / 10,
                        value = soundLabState.bassBoostStrength.toFloat(),
                        enabled = soundLabState.isEnabled,
                        onValueChange = { onBassBoostChange(it.toInt()) }
                    )

                    EffectStrengthRow(
                        icon = Icons.Filled.SurroundSound,
                        title = "3D Stage Virtualizer",
                        valuePercent = soundLabState.virtualizerStrength / 10,
                        value = soundLabState.virtualizerStrength.toFloat(),
                        enabled = soundLabState.isEnabled,
                        onValueChange = { onVirtualizerChange(it.toInt()) }
                    )
                }
            }
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, ObsidianBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Speed, contentDescription = null, tint = CrimsonBright, modifier = Modifier.size(18.dp))
                        Text(
                            text = "TEMPO & PLAYBACK SPEED",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        speedOptions.forEach { speed ->
                            val selected = kotlin.math.abs(playbackSpeed - speed) < 0.02f
                            FilterChip(
                                selected = selected,
                                onClick = { onPlaybackSpeedChange(speed) },
                                label = {
                                    Text(
                                        text = "${speed}x",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CrimsonPrimary,
                                    selectedLabelColor = TextPrimary,
                                    containerColor = ObsidianElevated,
                                    labelColor = TextSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = ObsidianBorder,
                                    selectedBorderColor = CrimsonPrimary
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FrequencyResponseCanvas(
    bands: List<EqBandUi>,
    isEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.padding(horizontal = 14.dp, vertical = 16.dp)) {
        val midY = size.height / 2f
        val stepX = if (bands.size > 1) size.width / (bands.size - 1) else size.width

        // Grid reference lines
        drawLine(
            color = ObsidianBorder.copy(alpha = 0.65f),
            start = Offset(0f, midY),
            end = Offset(size.width, midY),
            strokeWidth = 1.5f
        )
        drawLine(
            color = ObsidianBorder.copy(alpha = 0.35f),
            start = Offset(0f, size.height * 0.25f),
            end = Offset(size.width, size.height * 0.25f),
            strokeWidth = 1f
        )
        drawLine(
            color = ObsidianBorder.copy(alpha = 0.35f),
            start = Offset(0f, size.height * 0.75f),
            end = Offset(size.width, size.height * 0.75f),
            strokeWidth = 1f
        )

        if (bands.isEmpty()) return@Canvas

        val points = bands.mapIndexed { idx, band ->
            val range = (band.maxLevelMb - band.minLevelMb).coerceAtLeast(1)
            val normalized = if (isEnabled) {
                (band.levelMb - band.minLevelMb).toFloat() / range.toFloat()
            } else {
                0.5f
            }
            val x = idx * stepX
            val y = size.height - (normalized * size.height)
            Offset(x, y)
        }

        val curvePath = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 0 until points.lastIndex) {
                val p0 = points[i]
                val p1 = points[i + 1]
                val controlX = (p0.x + p1.x) / 2f
                cubicTo(controlX, p0.y, controlX, p1.y, p1.x, p1.y)
            }
        }

        val fillPath = Path().apply {
            addPath(curvePath)
            lineTo(points.last().x, size.height)
            lineTo(points.first().x, size.height)
            close()
        }

        val accent = if (isEnabled) CrimsonBright else TextDim
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(accent.copy(alpha = 0.32f), Color.Transparent)
            )
        )

        drawPath(
            path = curvePath,
            color = accent,
            style = Stroke(width = 4f, cap = StrokeCap.Round)
        )

        points.forEach { pt ->
            drawCircle(
                color = ObsidianBgColor,
                radius = 7f,
                center = pt
            )
            drawCircle(
                color = accent,
                radius = 4.5f,
                center = pt
            )
        }
    }
}

private val ObsidianBgColor = Color(0xFF0B0B0E)

@Composable
private fun EqBandSliderRow(
    band: EqBandUi,
    enabled: Boolean,
    onLevelChange: (Int) -> Unit
) {
    val dbValue = band.levelMb / 100f
    val dbFormatted = String.format(Locale.US, "%+.1f dB", dbValue)

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = band.label,
                style = MaterialTheme.typography.labelMedium,
                color = if (enabled) TextPrimary else TextDim
            )
            Text(
                text = dbFormatted,
                style = MaterialTheme.typography.labelMedium,
                color = if (enabled) CrimsonBright else TextDim,
                fontWeight = FontWeight.Bold
            )
        }

        Slider(
            value = band.levelMb.toFloat(),
            onValueChange = { onLevelChange(it.toInt()) },
            valueRange = band.minLevelMb.toFloat()..band.maxLevelMb.toFloat(),
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = CrimsonBright,
                activeTrackColor = CrimsonPrimary,
                inactiveTrackColor = ObsidianElevated,
                disabledThumbColor = TextDim,
                disabledActiveTrackColor = ObsidianBorder
            )
        )
    }
}

@Composable
private fun EffectStrengthRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    valuePercent: Int,
    value: Float,
    enabled: Boolean,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(icon, contentDescription = null, tint = if (enabled) CrimsonBright else TextDim, modifier = Modifier.size(18.dp))
                Text(text = title, style = MaterialTheme.typography.titleMedium, color = if (enabled) TextPrimary else TextDim)
            }
            Text(
                text = "$valuePercent%",
                style = MaterialTheme.typography.labelMedium,
                color = if (enabled) CrimsonBright else TextDim
            )
        }

        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 0f..1000f,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = CrimsonBright,
                activeTrackColor = CrimsonPrimary,
                inactiveTrackColor = ObsidianElevated
            )
        )
    }
}
