package com.aktawind.monnoel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aktawind.monnoel.core.common.AppResult
import com.aktawind.monnoel.core.common.ApplicationScope
import com.aktawind.monnoel.core.domain.cooking.SaveRecipeUseCase
import com.aktawind.monnoel.core.domain.edition.ObserveEditionsUseCase
import com.aktawind.monnoel.core.domain.gifts.IdeaDraft
import com.aktawind.monnoel.core.domain.gifts.PrepareSharedIdeaUseCase
import com.aktawind.monnoel.core.domain.gifts.SaveIdeaUseCase
import com.aktawind.monnoel.core.domain.gifts.SharedIdea
import com.aktawind.monnoel.core.domain.gifts.parseSharedText
import com.aktawind.monnoel.core.domain.repository.PersonRepository
import com.aktawind.monnoel.core.domain.repository.PhotoRepository
import com.aktawind.monnoel.core.domain.repository.UserPreferencesRepository
import com.aktawind.monnoel.core.domain.traditions.InspirationDraft
import com.aktawind.monnoel.core.domain.traditions.SaveInspirationUseCase
import com.aktawind.monnoel.core.model.Ambiance
import com.aktawind.monnoel.core.model.InspirationKind
import com.aktawind.monnoel.core.model.MusicTrack
import com.aktawind.monnoel.core.model.Person
import com.aktawind.monnoel.core.model.ThemePreference
import com.aktawind.monnoel.core.ui.QuickIdeaInput
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class SharedSaved { IDEA, RECIPE, INSPIRATION }

sealed interface MainUiState {
    data object Loading : MainUiState

    data class Ready(
        val theme: ThemePreference,
        val hasEditions: Boolean,
        val fairyAnimations: Boolean = true,
        val ambiance: Ambiance = Ambiance.CLASSIC,
    ) : MainUiState
}

/** Les réglages de la petite musique. */
data class MusicSettings(val enabled: Boolean, val track: MusicTrack, val volume: Float)

@HiltViewModel
class MainViewModel @Inject constructor(
    preferences: UserPreferencesRepository,
    observeEditions: ObserveEditionsUseCase,
    private val saveIdea: SaveIdeaUseCase,
    personRepository: PersonRepository,
    private val prepareSharedIdea: PrepareSharedIdeaUseCase,
    private val photos: PhotoRepository,
    private val saveRecipe: SaveRecipeUseCase,
    private val saveInspiration: SaveInspirationUseCase,
    @ApplicationScope private val appScope: CoroutineScope,
) : ViewModel() {
    val persons: StateFlow<List<Person>> =
        personRepository.observePersons().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** La petite musique : souhaitée ou non, l'air choisi et son volume (réglages). */
    val music: StateFlow<MusicSettings> = combine(preferences.music, preferences.musicTrack, preferences.musicVolume) { on, track, volume ->
        MusicSettings(on, track, volume)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, MusicSettings(false, MusicTrack.WALTZ, 0.3f))

    val uiState: StateFlow<MainUiState> = combine(preferences.theme, observeEditions(), preferences.fairyAnimations, preferences.ambiance) {
            theme,
            editions,
            fairy,
            ambiance,
        ->
        MainUiState.Ready(theme = theme, hasEditions = editions.editions.isNotEmpty(), fairyAnimations = fairy, ambiance = ambiance)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, MainUiState.Loading)

    /** Idée reçue par le partage Android, en attente de confirmation. */
    private val _sharedIdea = MutableStateFlow<SharedIdea?>(null)
    val sharedIdea: StateFlow<SharedIdea?> = _sharedIdea.asStateFlow()

    /** Lecture de la page partagée en cours (titre, photo, prix). */
    private val _sharedLoading = MutableStateFlow(false)
    val sharedLoading: StateFlow<Boolean> = _sharedLoading.asStateFlow()
    private var preparing: Job? = null

    /** Ce qui vient d'être rangé depuis un partage, pour le confirmer (idée ou recette). */
    private val _sharedSaved = MutableStateFlow<SharedSaved?>(null)
    val sharedSaved: StateFlow<SharedSaved?> = _sharedSaved.asStateFlow()

    fun onShared(text: String?, subject: String?) {
        val shared = parseSharedText(text, subject) ?: return
        discardSharedPhoto()
        preparing?.cancel()
        _sharedIdea.value = null
        _sharedLoading.value = true
        preparing = viewModelScope.launch {
            val prepared = prepareSharedIdea(shared)
            _sharedLoading.value = false
            _sharedIdea.value = prepared
        }
        pendingRaw = shared
    }

    private var pendingRaw: SharedIdea? = null

    /** « Passer » : on n'attend pas la page, on garde le texte partagé. */
    fun skipSharedLoading() {
        preparing?.cancel()
        _sharedLoading.value = false
        _sharedIdea.value = pendingRaw
    }

    fun saveSharedIdea(input: QuickIdeaInput) {
        val shared = _sharedIdea.value ?: return
        _sharedIdea.value = null
        viewModelScope.launch {
            val draft = IdeaDraft(
                title = input.title,
                url = input.url,
                estimatedPriceCents = input.priceCents,
                shop = shared.shop,
                photoPath = shared.photoPath,
                personIds = input.personIds,
            )
            if (saveIdea(null, draft) is AppResult.Success) _sharedSaved.value = SharedSaved.IDEA
        }
    }

    /** Le partage devient une recette de la bibliothèque : nom, photo de la page et lien. */
    fun saveSharedRecipe(title: String, url: String) {
        val shared = _sharedIdea.value ?: return
        _sharedIdea.value = null
        viewModelScope.launch {
            if (saveRecipe(null, title, shared.photoPath, null, url) is AppResult.Success) _sharedSaved.value = SharedSaved.RECIPE
        }
    }

    fun dismissSharedIdea() {
        discardSharedPhoto()
        _sharedIdea.value = null
    }

    private fun discardSharedPhoto() {
        val photo = _sharedIdea.value?.photoPath ?: return
        appScope.launch { photos.deletePhoto(photo) }
    }

    /** Le partage devient une inspiration (film, livre, sortie…) avec la photo de la page. */
    fun saveSharedInspiration(title: String, url: String, kind: InspirationKind) {
        val shared = _sharedIdea.value ?: return
        _sharedIdea.value = null
        viewModelScope.launch {
            val draft = InspirationDraft(title, kind, shared.photoPath, url)
            if (saveInspiration(null, draft) is AppResult.Success) _sharedSaved.value = SharedSaved.INSPIRATION
        }
    }

    fun sharedSavedShown() {
        _sharedSaved.value = null
    }
}
