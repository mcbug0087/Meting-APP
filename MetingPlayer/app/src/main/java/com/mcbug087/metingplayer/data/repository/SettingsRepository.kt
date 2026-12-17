package com.mcbug087.metingplayer.data.repository

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.mcbug087.metingplayer.data.local.PrefKeys
import com.mcbug087.metingplayer.data.local.PreferencesDataStore
import com.mcbug087.metingplayer.data.remote.ApiConfigProvider
import com.mcbug087.metingplayer.di.ApplicationScope
import com.mcbug087.metingplayer.domain.model.Platform
import com.mcbug087.metingplayer.domain.model.RepeatMode
import com.mcbug087.metingplayer.domain.model.UserSettings
import com.mcbug087.metingplayer.domain.util.PlaybackSpeed
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

data class PlaybackSnapshot(
    val queueJson: String,
    val index: Int,
    val positionMs: Long,
    val wasPlaying: Boolean,
    val repeatMode: RepeatMode,
    val shuffle: Boolean,
)

@Singleton
class SettingsRepository @Inject constructor(
    private val store: PreferencesDataStore,
    private val configProvider: ApiConfigProvider,
    @ApplicationScope private val scope: CoroutineScope,
) {
    val settings: StateFlow<UserSettings> = store.data
        .map { prefs -> prefs.toSettings() }
        .stateIn(scope, SharingStarted.Eagerly, UserSettings())

    val playbackSnapshot: StateFlow<PlaybackSnapshot> = store.data
        .map { prefs -> prefs.toPlaybackSnapshot() }
        .stateIn(
            scope,
            SharingStarted.Eagerly,
            PlaybackSnapshot("", 0, 0L, false, RepeatMode.OFF, false),
        )

    suspend fun readSettings(): UserSettings = store.data.first().toSettings()

    suspend fun readPlaybackSnapshot(): PlaybackSnapshot = store.data.first().toPlaybackSnapshot()

    init {
        scope.launch {
            settings.collect { configProvider.update(it) }
        }
    }

    suspend fun updateBaseUrl(url: String) = store.edit { it[Keys.baseUrl] = url }

    suspend fun updateSecret(secret: String) = store.edit { it[Keys.secret] = secret }

    suspend fun updatePlatform(platform: Platform) =
        store.edit { it[Keys.platform] = platform.name }

    suspend fun updateBr(br: Int) = store.edit { it[Keys.br] = br }

    suspend fun updateCover(cover: Int) = store.edit { it[Keys.cover] = cover }

    suspend fun updateDarkMode(enabled: Boolean) = store.edit { it[Keys.darkMode] = enabled }

    suspend fun updateShowTranslation(enabled: Boolean) =
        store.edit { it[Keys.showTranslation] = enabled }

    suspend fun updatePlaybackSpeed(speed: Float) =
        store.edit { it[Keys.playbackSpeed] = PlaybackSpeed.normalize(speed) }

    suspend fun saveQueue(queueJson: String, index: Int, positionMs: Long, wasPlaying: Boolean) =
        store.edit {
            it[Keys.queueJson] = queueJson
            it[Keys.queueIndex] = index
            it[Keys.positionMs] = positionMs
            it[Keys.wasPlaying] = wasPlaying
        }

    suspend fun saveProgress(positionMs: Long, wasPlaying: Boolean) = store.edit {
        it[Keys.positionMs] = positionMs
        it[Keys.wasPlaying] = wasPlaying
    }

    suspend fun savePlaybackMode(mode: RepeatMode, shuffle: Boolean) = store.edit {
        it[Keys.repeatMode] = mode.name
        it[Keys.shuffle] = shuffle
    }

    private fun androidx.datastore.preferences.core.Preferences.toPlaybackSnapshot(): PlaybackSnapshot =
        PlaybackSnapshot(
            queueJson = this[Keys.queueJson].orEmpty(),
            index = this[Keys.queueIndex] ?: 0,
            positionMs = this[Keys.positionMs] ?: 0L,
            wasPlaying = this[Keys.wasPlaying] ?: false,
            repeatMode = runCatching { RepeatMode.valueOf(this[Keys.repeatMode].orEmpty()) }
                .getOrDefault(RepeatMode.OFF),
            shuffle = this[Keys.shuffle] ?: false,
        )

    private fun androidx.datastore.preferences.core.Preferences.toSettings(): UserSettings {
        val platform = Platform.fromApiValue(this[Keys.platform]) ?: Platform.NETEASE
        return UserSettings(
            baseUrl = this[Keys.baseUrl].orEmpty(),
            platform = platform,
            br = this[Keys.br] ?: UserSettings.DEFAULT_BR,
            cover = this[Keys.cover] ?: UserSettings.DEFAULT_COVER,
            secret = this[Keys.secret].orEmpty(),
            darkMode = this[Keys.darkMode] ?: false,
            playbackSpeed = PlaybackSpeed.normalize(this[Keys.playbackSpeed] ?: 1f),
            showTranslation = this[Keys.showTranslation] ?: true,
        )
    }

    private object Keys {
        val baseUrl = stringPreferencesKey(PrefKeys.BASE_URL)
        val platform = stringPreferencesKey(PrefKeys.PLATFORM)
        val br = intPreferencesKey(PrefKeys.BR)
        val cover = intPreferencesKey(PrefKeys.COVER)
        val secret = stringPreferencesKey(PrefKeys.SECRET)
        val darkMode = booleanPreferencesKey(PrefKeys.DARK_MODE)
        val playbackSpeed = floatPreferencesKey(PrefKeys.PLAYBACK_SPEED)
        val showTranslation = booleanPreferencesKey(PrefKeys.SHOW_TRANSLATION)
        val queueJson = stringPreferencesKey(PrefKeys.QUEUE_JSON)
        val queueIndex = intPreferencesKey(PrefKeys.QUEUE_INDEX)
        val positionMs = longPreferencesKey(PrefKeys.POSITION_MS)
        val wasPlaying = booleanPreferencesKey(PrefKeys.WAS_PLAYING)
        val repeatMode = stringPreferencesKey(PrefKeys.REPEAT_MODE)
        val shuffle = booleanPreferencesKey(PrefKeys.SHUFFLE)
    }
}
