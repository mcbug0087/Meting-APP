package com.mcbug087.metingplayer.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

private val Context.appDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

@Singleton
class PreferencesDataStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    val data: Flow<Preferences> = context.appDataStore.data

    suspend fun edit(block: suspend (MutablePreferences) -> Unit) {
        context.appDataStore.edit { block(it) }
    }
}

object PrefKeys {
    const val BASE_URL = "base_url"
    const val PLATFORM = "platform"
    const val BR = "br"
    const val COVER = "cover"
    const val SECRET = "secret"
    const val DARK_MODE = "dark_mode"
    const val PLAYBACK_SPEED = "playback_speed"
    const val SHOW_TRANSLATION = "show_translation"

    const val QUEUE_JSON = "queue_json"
    const val QUEUE_INDEX = "queue_index"
    const val POSITION_MS = "position_ms"
    const val WAS_PLAYING = "was_playing"
    const val REPEAT_MODE = "repeat_mode"
    const val SHUFFLE = "shuffle"
}
