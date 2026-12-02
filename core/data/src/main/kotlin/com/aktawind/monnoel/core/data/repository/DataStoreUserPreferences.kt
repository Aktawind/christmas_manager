package com.aktawind.monnoel.core.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.aktawind.monnoel.core.domain.repository.UserPreferencesRepository
import com.aktawind.monnoel.core.model.Ambiance
import com.aktawind.monnoel.core.model.MusicTrack
import com.aktawind.monnoel.core.model.SuggestionKind
import com.aktawind.monnoel.core.model.ThemePreference
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class DataStoreUserPreferences @Inject constructor(private val store: DataStore<Preferences>) : UserPreferencesRepository {
    override val theme: Flow<ThemePreference> = store.data.map { prefs ->
        prefs[THEME]?.let { runCatching { ThemePreference.valueOf(it) }.getOrNull() } ?: ThemePreference.SYSTEM
    }

    override val selectedEditionId: Flow<String?> = store.data.map { it[SELECTED_EDITION] }

    override val disabledSuggestions: Flow<Set<SuggestionKind>> = store.data.map { prefs ->
        prefs[DISABLED_SUGGESTIONS].orEmpty().mapNotNull { runCatching { SuggestionKind.valueOf(it) }.getOrNull() }.toSet()
    }

    override suspend fun setSuggestionEnabled(kind: SuggestionKind, enabled: Boolean) {
        store.edit { prefs ->
            val current = prefs[DISABLED_SUGGESTIONS].orEmpty()
            prefs[DISABLED_SUGGESTIONS] = if (enabled) current - kind.name else current + kind.name
        }
    }

    override val fairyAnimations: Flow<Boolean> = store.data.map { it[FAIRY] ?: true }

    override suspend fun setFairyAnimations(enabled: Boolean) {
        store.edit { it[FAIRY] = enabled }
    }

    override val music: Flow<Boolean> = store.data.map { it[MUSIC] ?: true }

    override suspend fun setMusic(enabled: Boolean) {
        store.edit { it[MUSIC] = enabled }
    }

    override val musicTrack: Flow<MusicTrack> = store.data.map { prefs ->
        prefs[MUSIC_TRACK]?.let { runCatching { MusicTrack.valueOf(it) }.getOrNull() } ?: MusicTrack.WALTZ
    }

    override suspend fun setMusicTrack(track: MusicTrack) {
        store.edit { it[MUSIC_TRACK] = track.name }
    }

    override val musicVolume: Flow<Float> = store.data.map { it[MUSIC_VOLUME] ?: DEFAULT_VOLUME }

    override suspend fun setMusicVolume(volume: Float) {
        store.edit { it[MUSIC_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    override val ambiance: Flow<Ambiance> = store.data.map { prefs ->
        prefs[AMBIANCE]?.let { runCatching { Ambiance.valueOf(it) }.getOrNull() } ?: Ambiance.CLASSIC
    }

    override suspend fun setAmbiance(ambiance: Ambiance) {
        store.edit { it[AMBIANCE] = ambiance.name }
    }

    override suspend fun setTheme(theme: ThemePreference) {
        store.edit { it[THEME] = theme.name }
    }

    override suspend fun setSelectedEditionId(id: String?) {
        store.edit { prefs ->
            if (id == null) prefs.remove(SELECTED_EDITION) else prefs[SELECTED_EDITION] = id
        }
    }

    private companion object {
        val THEME = stringPreferencesKey("theme")
        val FAIRY = booleanPreferencesKey("fairy_animations")
        val MUSIC = booleanPreferencesKey("music")
        val MUSIC_TRACK = stringPreferencesKey("music_track")
        val MUSIC_VOLUME = floatPreferencesKey("music_volume")
        val AMBIANCE = stringPreferencesKey("ambiance")

        /** Toute douce : un fond, jamais au premier plan. */
        const val DEFAULT_VOLUME = 0.3f
        val SELECTED_EDITION = stringPreferencesKey("selected_edition_id")
        val DISABLED_SUGGESTIONS = stringSetPreferencesKey("disabled_suggestions")
    }
}
