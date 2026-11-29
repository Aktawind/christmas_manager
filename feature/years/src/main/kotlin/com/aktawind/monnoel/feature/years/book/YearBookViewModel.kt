package com.aktawind.monnoel.feature.years.book

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.aktawind.monnoel.core.common.AppResult
import com.aktawind.monnoel.core.common.ApplicationScope
import com.aktawind.monnoel.core.domain.journal.DeleteJournalEntryUseCase
import com.aktawind.monnoel.core.domain.journal.JournalDraft
import com.aktawind.monnoel.core.domain.journal.ObserveYearBookUseCase
import com.aktawind.monnoel.core.domain.journal.SaveJournalEntryUseCase
import com.aktawind.monnoel.core.domain.journal.YearBook
import com.aktawind.monnoel.core.domain.repository.PhotoRepository
import com.aktawind.monnoel.core.ui.UiMessage
import com.aktawind.monnoel.core.ui.toUiMessage
import com.aktawind.monnoel.feature.years.R
import com.aktawind.monnoel.feature.years.navigation.YearBookDestination
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class YearBookUiState(val loading: Boolean = true, val book: YearBook? = null, val message: UiMessage? = null)

@HiltViewModel
class YearBookViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeBook: ObserveYearBookUseCase,
    private val photos: PhotoRepository,
    private val saveEntry: SaveJournalEntryUseCase,
    private val deleteEntry: DeleteJournalEntryUseCase,
    @ApplicationScope private val appScope: CoroutineScope,
) : ViewModel() {
    private val route = savedStateHandle.toRoute<YearBookDestination>()

    /** Ouvrir directement « Raconter un moment » (depuis l'accueil). */
    val startWithNewMoment: Boolean = route.newMoment
    private val message = MutableStateFlow<UiMessage?>(null)

    /** Photos ajoutées pendant la saisie d'un moment, supprimées si on n'enregistre pas. */
    private val pendingPhotos = mutableSetOf<String>()

    val uiState: StateFlow<YearBookUiState> = combine(observeBook(route.editionId), message) { book, msg ->
        YearBookUiState(loading = false, book = book, message = msg)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), YearBookUiState())

    fun save(id: String?, draft: JournalDraft) = viewModelScope.launch {
        when (val result = saveEntry(id, route.editionId, draft)) {
            is AppResult.Success -> {
                pendingPhotos -= draft.photoPaths.toSet()
                discardPhotos()
                if (id == null) message.value = UiMessage(R.string.book_moment_saved)
            }
            is AppResult.Failure -> message.value = result.error.toUiMessage()
        }
    }

    fun delete(id: String) = viewModelScope.launch {
        (deleteEntry(id) as? AppResult.Failure)?.let { message.value = it.error.toUiMessage() }
    }

    fun importPhoto(uri: String, onImported: (String) -> Unit) = viewModelScope.launch {
        when (val result = photos.importPhoto(uri)) {
            is AppResult.Success -> {
                pendingPhotos += result.value
                onImported(result.value)
            }
            is AppResult.Failure -> message.value = UiMessage(com.aktawind.monnoel.core.ui.R.string.photo_error)
        }
    }

    fun discardPhotos() {
        val toDelete = pendingPhotos.toList()
        pendingPhotos.clear()
        if (toDelete.isNotEmpty()) appScope.launch { toDelete.forEach { photos.deletePhoto(it) } }
    }

    fun messageShown() {
        message.value = null
    }

    override fun onCleared() = discardPhotos()
}
