package com.aktawind.monnoel.core.domain.repository

import com.aktawind.monnoel.core.model.SuggestionKind
import com.aktawind.monnoel.core.model.ThemePreference
import kotlinx.coroutines.flow.Flow

interface UserPreferencesRepository {
    val theme: Flow<ThemePreference>

    /** Identifiant de l'année affichée dans l'application. */
    val selectedEditionId: Flow<String?>

    /** Types de suggestions de « Ma liste » désactivés dans les réglages. */
    val disabledSuggestions: Flow<Set<SuggestionKind>>

    suspend fun setSuggestionEnabled(kind: SuggestionKind, enabled: Boolean)

    /** Neige et étincelles (désactivables ; coupées aussi quand Android supprime les animations). */
    val fairyAnimations: Flow<Boolean>

    suspend fun setFairyAnimations(enabled: Boolean)

    /** La petite musique de fond. */
    val music: Flow<Boolean>

    suspend fun setMusic(enabled: Boolean)

    suspend fun setTheme(theme: ThemePreference)

    suspend fun setSelectedEditionId(id: String?)
}
