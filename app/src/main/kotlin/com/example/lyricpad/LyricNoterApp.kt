package com.example.lyricpad

import android.app.Application
import com.example.lyricpad.audio.AudioEditorEngine
import com.example.lyricpad.audio.AudioFileStore
import com.example.lyricpad.audio.BackingTrackPlayer
import com.example.lyricpad.audio.ChordSynthEngine
import com.example.lyricpad.audio.MetronomeEngine
import com.example.lyricpad.audio.SoundEffectsEngine
import com.example.lyricpad.audio.VoiceMemoPlayer
import com.example.lyricpad.audio.VoiceMemoRecorder
import com.example.lyricpad.data.CloudVaultManager
import com.example.lyricpad.data.DraftRepository
import com.example.lyricpad.data.PreferencesStore
import com.example.lyricpad.data.local.LyricNoterDatabaseHelper
import com.example.lyricpad.data.local.SqliteDraftStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(application: Application) {
    private val dbHelper = LyricNoterDatabaseHelper(application)
    private val draftStore = SqliteDraftStore(dbHelper)

    val preferencesStore = PreferencesStore(application)
    val soundEffects = SoundEffectsEngine(preferencesStore)
    val audioFileStore = AudioFileStore(application)
    val draftRepository = DraftRepository(
        store = draftStore,
        audioFileStore = audioFileStore
    )
    val cloudVaultManager = CloudVaultManager(
        context = application,
        draftStore = draftStore,
        audioFileStore = audioFileStore,
        preferencesStore = preferencesStore
    )
    val voiceMemoRecorder = VoiceMemoRecorder(application, audioFileStore)
    val voiceMemoPlayer = VoiceMemoPlayer(application, audioFileStore)
    val backingTrackPlayer = BackingTrackPlayer(audioFileStore)
    val audioEditorEngine = AudioEditorEngine(audioFileStore)
    val metronomeEngine = MetronomeEngine()
    val chordSynthEngine = ChordSynthEngine()
}

class LyricNoterApp : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        appScope.launch {
            container.draftRepository.cleanupOrphanedAudioFiles()
        }
    }
}
