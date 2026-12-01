package com.aktawind.monnoel.feature.traditions

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.aktawind.monnoel.core.common.AppResult
import com.aktawind.monnoel.core.common.ApplicationScope
import com.aktawind.monnoel.core.domain.edition.ObserveEditionsUseCase
import com.aktawind.monnoel.core.domain.repository.PhotoRepository
import com.aktawind.monnoel.core.domain.traditions.AddCraftIdeasUseCase
import com.aktawind.monnoel.core.domain.traditions.AddTraditionIdeasUseCase
import com.aktawind.monnoel.core.domain.traditions.CraftIdea
import com.aktawind.monnoel.core.domain.traditions.CraftRepository
import com.aktawind.monnoel.core.domain.traditions.DeleteInspirationUseCase
import com.aktawind.monnoel.core.domain.traditions.DuplicateInspirationUseCase
import com.aktawind.monnoel.core.domain.traditions.InspirationDraft
import com.aktawind.monnoel.core.domain.traditions.ProgramKind
import com.aktawind.monnoel.core.domain.traditions.ProgramMemory
import com.aktawind.monnoel.core.domain.traditions.SaveInspirationUseCase
import com.aktawind.monnoel.core.domain.traditions.SaveProgramMemoryUseCase
import com.aktawind.monnoel.core.domain.traditions.SetProgramPlannedUseCase
import com.aktawind.monnoel.core.domain.traditions.TraditionIdea
import com.aktawind.monnoel.core.domain.traditions.TraditionRepository
import com.aktawind.monnoel.core.domain.traditions.availableCraftIdeas
import com.aktawind.monnoel.core.domain.traditions.availableTraditionIdeas
import com.aktawind.monnoel.core.model.ChristmasEdition
import com.aktawind.monnoel.core.model.Craft
import com.aktawind.monnoel.core.model.CraftSupply
import com.aktawind.monnoel.core.model.Inspiration
import com.aktawind.monnoel.core.model.Tradition
import com.aktawind.monnoel.core.ui.UiMessage
import com.aktawind.monnoel.core.ui.toUiMessage
import com.aktawind.monnoel.feature.traditions.navigation.TraditionsDestination
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Un élément au programme d'un Noël, quelle que soit sa liste. */
data class ProgramEntry(val kind: ProgramKind, val itemId: String, val memory: ProgramMemory)

data class TraditionsUiState(
    val loading: Boolean = true,
    val edition: ChristmasEdition? = null,
    val traditions: List<Tradition> = emptyList(),
    val inspirations: List<Inspiration> = emptyList(),
    val crafts: List<Craft> = emptyList(),
    val craftSupplies: Map<String, List<CraftSupply>> = emptyMap(),
    /** Fournitures achetées pour le Noël affiché. */
    val craftBought: Set<String> = emptySet(),
    /** Programme du Noël affiché : (liste, élément) -> ce qu'on en retient. */
    val program: Map<Pair<ProgramKind, String>, ProgramMemory> = emptyMap(),
    /** Années où chaque élément a été fait (« fait en 2025, 2026 »). */
    val doneYears: Map<Pair<ProgramKind, String>, List<Int>> = emptyMap(),
    val ideas: List<TraditionIdea> = emptyList(),
    val craftIdeas: List<CraftIdea> = emptyList(),
    val message: UiMessage? = null,
) {
    val readOnly: Boolean get() = edition?.isReadOnly == true
    val canPlan: Boolean get() = edition != null && !readOnly

    fun memory(kind: ProgramKind, id: String): ProgramMemory? = program[kind to id]
}

private data class Lists(val traditions: List<Tradition>, val inspirations: List<Inspiration>, val crafts: List<Craft>)

private data class Years(
    val program: Map<Pair<ProgramKind, String>, ProgramMemory>,
    val doneYears: Map<Pair<ProgramKind, String>, List<Int>>,
)

@HiltViewModel
class TraditionsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeEditions: ObserveEditionsUseCase,
    traditions: TraditionRepository,
    crafts: CraftRepository,
    private val photos: PhotoRepository,
    private val setPlanned: SetProgramPlannedUseCase,
    private val saveMemory: SaveProgramMemoryUseCase,
    private val setInfo: com.aktawind.monnoel.core.domain.traditions.SetItemInfoUseCase,
    private val addIdeas: AddTraditionIdeasUseCase,
    private val addCraftIdeas: AddCraftIdeasUseCase,
    private val saveInspiration: SaveInspirationUseCase,
    private val deleteInspiration: DeleteInspirationUseCase,
    private val duplicateInspiration: DuplicateInspirationUseCase,
    @ApplicationScope appScope: CoroutineScope,
) : ViewModel() {
    private val route = savedStateHandle.toRoute<TraditionsDestination>()

    /** Inspiration à ouvrir à l'arrivée (recherche). */
    val initialInspirationId: String? = route.inspirationId
    val initialTab: Int = if (route.inspirationId != null) TAB_INSPIRATIONS else route.tab ?: TAB_PROGRAM
    private val message = MutableStateFlow<UiMessage?>(null)
    private val drafts = PhotoDrafts(photos, appScope)
    private val editions = observeEditions()

    private val lists = combine(traditions.observeTraditions(), traditions.observeInspirations(), crafts.observeCrafts()) { t, i, c ->
        // Les éléments archivés (retirés mais gardés pour l'historique) n'apparaissent plus dans les listes.
        Lists(t.filterNot { it.archived }, i.filterNot { it.archived }, c.filterNot { it.archived })
    }

    private val years = combine(
        traditions.observeAllYears(),
        traditions.observeAllInspirationYears(),
        crafts.observeYears(),
        editions,
    ) { ty, iy, cy, state ->
        val current = state.current?.id
        val yearOf = state.editions.associate { it.id to it.year }
        val all =
            ty.map {
                Triple(
                    it.editionId,
                    ProgramKind.TRADITION to it.traditionId,
                    ProgramMemory(it.done, it.memoryPhotoPath, it.memoryNote),
                )
            } +
                iy.map {
                    Triple(
                        it.editionId,
                        ProgramKind.INSPIRATION to it.inspirationId,
                        ProgramMemory(it.done, it.memoryPhotoPath, it.memoryNote),
                    )
                } +
                cy.map {
                    Triple(
                        it.editionId,
                        ProgramKind.CRAFT to it.craftId,
                        ProgramMemory(it.done, it.resultPhotoPath, it.memoryNote),
                    )
                }
        Years(
            program = all.filter { it.first == current }.associate { it.second to it.third },
            doneYears = all.filter { it.third.done }.groupBy({ it.second }, { yearOf[it.first] })
                .mapValues { (_, l) -> l.filterNotNull().sorted() },
        )
    }

    private val workshop = combine(crafts.observeSupplies(), crafts.observeBought(), editions) { supplies, bought, state ->
        supplies.groupBy { it.craftId }.mapValues { (_, l) -> l.sortedBy { it.sortOrder } } to
            bought.filter { it.first == state.current?.id }.map { it.second }.toSet()
    }

    val uiState: StateFlow<TraditionsUiState> = combine(lists, years, workshop, editions, message) { l, y, (supplies, bought), state, msg ->
        TraditionsUiState(
            loading = false,
            edition = state.current,
            traditions = l.traditions.sortedBy { it.name.lowercase() },
            inspirations = l.inspirations.sortedBy { it.title.lowercase() },
            crafts = l.crafts.sortedBy { it.title.lowercase() },
            craftSupplies = supplies,
            craftBought = bought,
            program = y.program,
            doneYears = y.doneYears,
            ideas = availableTraditionIdeas(l.traditions),
            craftIdeas = availableCraftIdeas(l.crafts),
            message = msg,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TraditionsUiState())

    private fun report(result: AppResult<*>) {
        (result as? AppResult.Failure)?.let { message.value = it.error.toUiMessage() }
    }

    fun setPlanned(kind: ProgramKind, id: String, planned: Boolean) = viewModelScope.launch {
        val edition = uiState.value.edition ?: return@launch
        report(setPlanned.invoke(kind, edition.id, id, planned))
    }

    /** La case « fait » : on garde le souvenir, la date et le petit mot. */
    fun setDone(kind: ProgramKind, id: String, done: Boolean) = viewModelScope.launch {
        val state = uiState.value
        val edition = state.edition ?: return@launch
        val current = state.memory(kind, id) ?: ProgramMemory(false, null, "")
        report(saveMemory.invoke(kind, edition.id, id, current.copy(done = done)))
    }

    fun saveMemory(kind: ProgramKind, id: String, memory: ProgramMemory, date: LocalDate?, place: String, yearly: Boolean) =
        viewModelScope.launch {
            val edition = uiState.value.edition ?: return@launch
            setInfo(kind, id, date, place, yearly)
            val result = saveMemory.invoke(kind, edition.id, id, memory)
            if (result is AppResult.Success) drafts.committed(memory.photoPath)
            report(result)
        }

    fun addIdeas(ideas: List<TraditionIdea>) = viewModelScope.launch {
        val count = addIdeas.invoke(ideas)
        if (count > 0) message.value = UiMessage(R.string.ideas_added, listOf(count))
    }

    fun addCraftIdeas(ideas: List<CraftIdea>) = viewModelScope.launch {
        val count = addCraftIdeas.invoke(ideas)
        if (count > 0) message.value = UiMessage(R.string.craft_ideas_added, listOf(count))
    }

    fun saveInspiration(id: String?, draft: InspirationDraft) = viewModelScope.launch {
        val result = saveInspiration.invoke(id, draft)
        if (result is AppResult.Success) drafts.committed(draft.photoPath)
        report(result)
    }

    fun deleteInspiration(id: String) = viewModelScope.launch { report(deleteInspiration.invoke(id)) }

    /** Copie de l'inspiration ; [onCopied] reçoit l'identifiant de la copie, à ouvrir. */
    fun duplicateInspiration(id: String, title: String, onCopied: (String) -> Unit) = viewModelScope.launch {
        when (val result = duplicateInspiration.invoke(id, title)) {
            is AppResult.Success -> onCopied(result.value.id)
            is AppResult.Failure -> report(result)
        }
    }

    fun importPhoto(uri: String, onImported: (String) -> Unit) = viewModelScope.launch {
        when (val result = photos.importPhoto(uri)) {
            is AppResult.Success -> {
                drafts.added(result.value)
                onImported(result.value)
            }
            is AppResult.Failure -> message.value = UiMessage(com.aktawind.monnoel.core.ui.R.string.photo_error)
        }
    }

    fun discardPhotos() = drafts.discard()

    fun messageShown() {
        message.value = null
    }

    override fun onCleared() {
        drafts.discard()
    }
}

internal const val TAB_PROGRAM = 0
internal const val TAB_TRADITIONS = 1
internal const val TAB_INSPIRATIONS = 2
internal const val TAB_CRAFTS = 3
