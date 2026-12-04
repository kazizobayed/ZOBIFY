package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.ZobifyRepeatMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.zobifyDataStore: DataStore<Preferences> by preferencesDataStore(name = "zobify_settings")

data class PersistedAudioSettings(
    val eqEnabled: Boolean = true,
    val presetName: String = "ZOBIFY Bass",
    val bandLevelsMb: List<Int> = listOf(350, 200, 0, 200, 300),
    val bassBoostStrength: Int = 320,
    val virtualizerStrength: Int = 180,
    val playbackSpeed: Float = 1.0f,
    val shuffleEnabled: Boolean = false,
    val repeatMode: ZobifyRepeatMode = ZobifyRepeatMode.OFF
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val PRESET_NAME = stringPreferencesKey("eq_preset_name")
        val BAND_LEVELS = stringPreferencesKey("eq_band_levels")
        val BASS_BOOST = intPreferencesKey("bass_boost_strength")
        val VIRTUALIZER = intPreferencesKey("virtualizer_strength")
        val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
        val SHUFFLE = booleanPreferencesKey("shuffle_enabled")
        val REPEAT_MODE = stringPreferencesKey("repeat_mode")
    }

    val settingsFlow: Flow<PersistedAudioSettings> = context.zobifyDataStore.data.map { prefs ->
        val rawBands = prefs[Keys.BAND_LEVELS]
        val parsedBands = rawBands
            ?.split(",")
            ?.mapNotNull { it.toIntOrNull() }
            ?.takeIf { it.isNotEmpty() }
            ?: listOf(350, 200, 0, 200, 300)

        val repeatName = prefs[Keys.REPEAT_MODE] ?: ZobifyRepeatMode.OFF.name
        val repeatMode = runCatching { ZobifyRepeatMode.valueOf(repeatName) }.getOrDefault(ZobifyRepeatMode.OFF)

        PersistedAudioSettings(
            eqEnabled = prefs[Keys.EQ_ENABLED] ?: true,
            presetName = prefs[Keys.PRESET_NAME] ?: "ZOBIFY Bass",
            bandLevelsMb = parsedBands,
            bassBoostStrength = prefs[Keys.BASS_BOOST] ?: 320,
            virtualizerStrength = prefs[Keys.VIRTUALIZER] ?: 180,
            playbackSpeed = prefs[Keys.PLAYBACK_SPEED] ?: 1.0f,
            shuffleEnabled = prefs[Keys.SHUFFLE] ?: false,
            repeatMode = repeatMode
        )
    }

    suspend fun saveSoundLab(
        eqEnabled: Boolean,
        presetName: String,
        bandLevelsMb: List<Int>,
        bassBoostStrength: Int,
        virtualizerStrength: Int,
        playbackSpeed: Float
    ) {
        context.zobifyDataStore.edit { prefs ->
            prefs[Keys.EQ_ENABLED] = eqEnabled
            prefs[Keys.PRESET_NAME] = presetName
            prefs[Keys.BAND_LEVELS] = bandLevelsMb.joinToString(",")
            prefs[Keys.BASS_BOOST] = bassBoostStrength
            prefs[Keys.VIRTUALIZER] = virtualizerStrength
            prefs[Keys.PLAYBACK_SPEED] = playbackSpeed
        }
    }

    suspend fun saveShuffle(enabled: Boolean) {
        context.zobifyDataStore.edit { prefs ->
            prefs[Keys.SHUFFLE] = enabled
        }
    }

    suspend fun saveRepeatMode(mode: ZobifyRepeatMode) {
        context.zobifyDataStore.edit { prefs ->
            prefs[Keys.REPEAT_MODE] = mode.name
        }
    }
}
