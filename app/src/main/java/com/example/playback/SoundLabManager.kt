package com.example.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import com.example.data.SettingsDataStore
import com.example.model.EqBandUi
import com.example.model.SoundLabState
import com.example.model.defaultEqBands
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class SoundLabPreset(
    val name: String,
    val bandLevelsMb: List<Int>,
    val bassBoost: Int,
    val virtualizer: Int
)

object SoundLabPresets {
    val all = listOf(
        SoundLabPreset("Flat", listOf(0, 0, 0, 0, 0), 0, 0),
        SoundLabPreset("ZOBIFY Bass", listOf(550, 320, 0, 220, 380), 480, 220),
        SoundLabPreset("Studio Vocal", listOf(-150, 120, 420, 340, 150), 100, 180),
        SoundLabPreset("Rock Arena", listOf(420, 200, -120, 320, 460), 340, 260),
        SoundLabPreset("Electronic", listOf(500, 260, 80, 300, 520), 420, 350),
        SoundLabPreset("Late Night", listOf(280, 150, 100, -80, -140), 220, 120)
    )
}

class SoundLabManager(
    private val settingsDataStore: SettingsDataStore
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(SoundLabState())
    val state: StateFlow<SoundLabState> = _state.asStateFlow()

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var attachedAudioSessionId: Int = 0

    init {
        scope.launch {
            val saved = settingsDataStore.settingsFlow.first()
            val bands = defaultEqBands().mapIndexed { index, band ->
                val savedLevel = saved.bandLevelsMb.getOrNull(index) ?: band.levelMb
                band.copy(levelMb = savedLevel.coerceIn(band.minLevelMb, band.maxLevelMb))
            }
            _state.value = SoundLabState(
                isEnabled = saved.eqEnabled,
                hardwareAttached = false,
                activePresetName = saved.presetName,
                bands = bands,
                bassBoostStrength = saved.bassBoostStrength.coerceIn(0, 1000),
                virtualizerStrength = saved.virtualizerStrength.coerceIn(0, 1000),
                playbackSpeed = saved.playbackSpeed.coerceIn(0.75f, 1.5f)
            )
            applyToNativeEffects()
        }
    }

    fun attachToAudioSession(audioSessionId: Int) {
        if (audioSessionId <= 0 || audioSessionId == attachedAudioSessionId) return
        releaseEffects()
        attachedAudioSessionId = audioSessionId

        var attachedAny = false
        var resolvedBands = _state.value.bands

        runCatching {
            val eq = Equalizer(0, audioSessionId)
            val numBands = eq.numberOfBands.toInt().coerceAtMost(5)
            val range = eq.bandLevelRange
            val minMb = range.getOrNull(0)?.toInt() ?: -1500
            val maxMb = range.getOrNull(1)?.toInt() ?: 1500

            if (numBands > 0) {
                val currentBands = _state.value.bands
                resolvedBands = (0 until numBands).map { i ->
                    val centerHz = (eq.getCenterFreq(i.toShort()) / 1000).coerceAtLeast(20)
                    val label = if (centerHz >= 1000) {
                        val khz = centerHz / 1000f
                        if (khz % 1f == 0f) "${khz.toInt()}kHz" else String.format("%.1fkHz", khz)
                    } else {
                        "${centerHz}Hz"
                    }
                    val existingLevel = currentBands.getOrNull(i)?.levelMb ?: 0
                    EqBandUi(
                        index = i,
                        centerFreqHz = centerHz,
                        label = label,
                        levelMb = existingLevel.coerceIn(minMb, maxMb),
                        minLevelMb = minMb,
                        maxLevelMb = maxMb
                    )
                }
                equalizer = eq
                attachedAny = true
            } else {
                eq.release()
            }
        }

        runCatching {
            val bb = BassBoost(0, audioSessionId)
            if (bb.strengthSupported) {
                bassBoost = bb
                attachedAny = true
            } else {
                bb.release()
            }
        }

        runCatching {
            val virt = Virtualizer(0, audioSessionId)
            if (virt.strengthSupported) {
                virtualizer = virt
                attachedAny = true
            } else {
                virt.release()
            }
        }

        _state.value = _state.value.copy(
            hardwareAttached = attachedAny,
            bands = resolvedBands
        )
        applyToNativeEffects()
    }

    fun setEnabled(enabled: Boolean) {
        _state.value = _state.value.copy(isEnabled = enabled)
        applyToNativeEffects()
        persistCurrentState()
    }

    fun applyPreset(preset: SoundLabPreset) {
        val updatedBands = _state.value.bands.mapIndexed { idx, band ->
            val target = preset.bandLevelsMb.getOrNull(idx) ?: 0
            band.copy(levelMb = target.coerceIn(band.minLevelMb, band.maxLevelMb))
        }
        _state.value = _state.value.copy(
            isEnabled = true,
            activePresetName = preset.name,
            bands = updatedBands,
            bassBoostStrength = preset.bassBoost.coerceIn(0, 1000),
            virtualizerStrength = preset.virtualizer.coerceIn(0, 1000)
        )
        applyToNativeEffects()
        persistCurrentState()
    }

    fun updateBandLevel(bandIndex: Int, levelMb: Int) {
        val updatedBands = _state.value.bands.map { band ->
            if (band.index == bandIndex) {
                band.copy(levelMb = levelMb.coerceIn(band.minLevelMb, band.maxLevelMb))
            } else {
                band
            }
        }
        _state.value = _state.value.copy(
            activePresetName = "Custom",
            bands = updatedBands
        )
        applyToNativeEffects()
        persistCurrentState()
    }

    fun updateBassBoost(strength: Int) {
        _state.value = _state.value.copy(
            activePresetName = "Custom",
            bassBoostStrength = strength.coerceIn(0, 1000)
        )
        applyToNativeEffects()
        persistCurrentState()
    }

    fun updateVirtualizer(strength: Int) {
        _state.value = _state.value.copy(
            activePresetName = "Custom",
            virtualizerStrength = strength.coerceIn(0, 1000)
        )
        applyToNativeEffects()
        persistCurrentState()
    }

    fun updatePlaybackSpeed(speed: Float) {
        _state.value = _state.value.copy(playbackSpeed = speed.coerceIn(0.75f, 1.5f))
        persistCurrentState()
    }

    private fun applyToNativeEffects() {
        val current = _state.value
        runCatching {
            equalizer?.let { eq ->
                eq.enabled = current.isEnabled
                if (current.isEnabled) {
                    current.bands.forEach { band ->
                        if (band.index < eq.numberOfBands) {
                            eq.setBandLevel(band.index.toShort(), band.levelMb.toShort())
                        }
                    }
                }
            }
        }
        runCatching {
            bassBoost?.let { bb ->
                bb.enabled = current.isEnabled && current.bassBoostStrength > 0
                if (bb.enabled) {
                    bb.setStrength(current.bassBoostStrength.toShort())
                }
            }
        }
        runCatching {
            virtualizer?.let { virt ->
                virt.enabled = current.isEnabled && current.virtualizerStrength > 0
                if (virt.enabled) {
                    virt.setStrength(current.virtualizerStrength.toShort())
                }
            }
        }
    }

    private fun persistCurrentState() {
        val current = _state.value
        scope.launch {
            settingsDataStore.saveSoundLab(
                eqEnabled = current.isEnabled,
                presetName = current.activePresetName,
                bandLevelsMb = current.bands.map { it.levelMb },
                bassBoostStrength = current.bassBoostStrength,
                virtualizerStrength = current.virtualizerStrength,
                playbackSpeed = current.playbackSpeed
            )
        }
    }

    fun releaseEffects() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
        attachedAudioSessionId = 0
    }
}
