package com.example

import android.app.Application
import com.example.data.MediaLibraryScanner
import com.example.data.SettingsDataStore
import com.example.data.ZobifyRepository
import com.example.data.db.ZobifyDatabase
import com.example.playback.PlaybackController
import com.example.playback.SoundLabManager

class ZobifyApplication : Application() {

    val database: ZobifyDatabase by lazy { ZobifyDatabase.getInstance(this) }
    val settingsDataStore: SettingsDataStore by lazy { SettingsDataStore(this) }
    val scanner: MediaLibraryScanner by lazy { MediaLibraryScanner(this) }
    val repository: ZobifyRepository by lazy { ZobifyRepository(database.zobifyDao(), scanner) }
    val soundLabManager: SoundLabManager by lazy { SoundLabManager(settingsDataStore) }
    val playbackController: PlaybackController by lazy {
        PlaybackController(
            context = this,
            repository = repository,
            settingsDataStore = settingsDataStore,
            soundLabManager = soundLabManager
        )
    }
}
