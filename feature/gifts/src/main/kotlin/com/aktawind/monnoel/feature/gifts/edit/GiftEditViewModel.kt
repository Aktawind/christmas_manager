package com.aktawind.monnoel.feature.gifts.edit

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.aktawind.monnoel.core.common.AppError
import com.aktawind.monnoel.core.common.AppResult
import com.aktawind.monnoel.core.common.ApplicationScope
import com.aktawind.monnoel.core.domain.edition.ObserveEditionsUseCase
import com.aktawind.monnoel.core.domain.gifts.DeleteGiftUseCase
import com.aktawind.monnoel.core.domain.gifts.DeleteIdeaUseCase
import com.aktawind.monnoel.core.domain.gifts.DeleteWhisperUseCase
import com.aktawind.monnoel.core.domain.gifts.DuplicateGiftUseCase
import com.aktawind.monnoel.core.domain.gifts.GiftDraft
import com.aktawind.monnoel.core.domain.gifts.IdeaDraft
import com.aktawind.monnoel.core.domain.gifts.SaveGiftUseCase
import com.aktawind.monnoel.core.domain.gifts.SaveIdeaUseCase
import com.aktawind.monnoel.core.domain.gifts.SaveWhisperUseCase
import com.aktawind.monnoel.core.domain.gifts.WhisperDraft
import com.aktawind.monnoel.core.domain.gifts.WhisperRepository
import com.aktawind.monnoel.core.domain.gifts.centsToInput
import com.aktawind.monnoel.core.domain.gifts.parseEuroToCents
import com.aktawind.monnoel.core.domain.repository.EditionRepository
import com.aktawind.monnoel.core.domain.repository.GiftCategoryRepository
import com.aktawind.monnoel.core.domain.repository.GiftIdeaRepository
import com.aktawind.monnoel.core.domain.repository.PersonRepository
import com.aktawind.monnoel.core.domain.repository.PhotoRepository
import com.aktawind.monnoel.core.domain.repository.PlannedGiftRepository
import com.aktawind.monnoel.core.model.ChristmasEdition
import com.aktawind.monnoel.core.model.GiftCategory
import com.aktawind.monnoel.core.model.GiftIdea
import com.aktawind.monnoel.core.model.GiftStatus
import com.aktawind.monnoel.core.model.Person
import com.aktawind.monnoel.core.model.WhisperedIdea
import com.aktawind.monnoel.core.ui.UiMessage
import com.aktawind.monnoel.core.ui.toUiMessage
import com.aktawind.monnoel.feature.gifts.R
import com.aktawind.monnoel.feature.gifts.navigation.GiftEditDestination
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Les trois sortes d'éléments de la hotte, modifiés dans le même écran. */
/** Les types de l'écran unique. Une idée soufflée et un cadeau reçu sont enregistrés pareil. */
enum class GiftItemKind {
    GIFT,
    IDEA,
    WHISPER,

    /** Un cadeau que la personne a reçu, de la part de quelqu'un (une idée soufflée reçue). */
    RECEIVED,
    ;

    val isWhisperLike: Boolean get() = this == WHISPER || this == RECEIVED
}

data class GiftForm(
    val kind: GiftItemKind = GiftItemKind.GIFT,
    /** Pour qui (cadeau, idée soufflée) ; pour une idée, la première de [personIds]. */
    val personId: String? = null,
    /** Pour qui, pour une idée (plusieurs personnes possibles). */
    val personIds: Set<String> = emptySet(),
    val title: String = "",
    val description: String = "",
    val photoPath: String? = null,
    val price: String = "",
    val purchaseDate: LocalDate? = null,
    val shop: String = "",
    val orderUrl: String = "",
    val trackingNumber: String = "",
    val notes: String = "",
    val categoryId: String? = null,
    val status: GiftStatus = GiftStatus.TO_BUY,
    val ideaId: String? = null,
    /** Idée soufflée : de la part de qui (une personne de l'app ou un nom libre). */
    val givenToPersonId: String? = null,
    val givenToName: String = "",
) {
    val canSave: Boolean
        get() = title.isNotBlank() &&
            when (kind) {
                GiftItemKind.WHISPER, GiftItemKind.RECEIVED -> personId != null && (givenToPersonId != null || givenToName.isNotBlank())
                else -> true
            }
}

data class GiftEditUiState(
    val isNew: Boolean = true,
    /** Ce qu'était l'élément à l'ouverture (pour le transformer si on change de type). */
    val sourceKind: GiftItemKind = GiftItemKind.GIFT,
    /** L'idée soufflée ouverte (pour ne pas la compter comme son propre doublon). */
    val whisperId: String? = null,
    val loading: Boolean = true,
    val readOnly: Boolean = false,
    val year: Int? = null,
    val form: GiftForm = GiftForm(),
    val persons: List<Person> = emptyList(),
    val categories: List<GiftCategory> = emptyList(),
    val ideas: List<GiftIdea> = emptyList(),
    /** Idées soufflées du Noël (repérage des doublons). */
    val editionWhispers: List<WhisperedIdea> = emptyList(),
    val busy: Boolean = false,
    val message: UiMessage? = null,
    val done: Boolean = false,
    /** Copie créée : l'écran l'ouvre à la place de celui-ci. */
    val copy: GiftEditDestination? = null,
)

@HiltViewModel
class GiftEditViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val gifts: PlannedGiftRepository,
    private val ideasRepo: GiftIdeaRepository,
    private val whispers: WhisperRepository,
    private val editions: EditionRepository,
    private val observeEditions: ObserveEditionsUseCase,
    persons: PersonRepository,
    categories: GiftCategoryRepository,
    private val photos: PhotoRepository,
    private val saveGift: SaveGiftUseCase,
    private val deleteGift: DeleteGiftUseCase,
    private val duplicateGift: DuplicateGiftUseCase,
    private val saveIdea: SaveIdeaUseCase,
    private val deleteIdea: DeleteIdeaUseCase,
    private val saveWhisper: SaveWhisperUseCase,
    private val deleteWhisper: DeleteWhisperUseCase,
    @ApplicationScope appScope: CoroutineScope,
) : ViewModel() {
    private val drafts = PhotoDrafts(photos, appScope)
    private val route = savedStateHandle.toRoute<GiftEditDestination>()
    private var source: GiftItemKind = when {
        route.ideaId != null -> GiftItemKind.IDEA
        route.whisperId != null -> GiftItemKind.WHISPER
        route.giftId != null -> GiftItemKind.GIFT
        else -> route.kind?.let { runCatching { GiftItemKind.valueOf(it) }.getOrNull() } ?: GiftItemKind.GIFT
    }
    private val sourceId: String? = route.giftId ?: route.ideaId ?: route.whisperId
    private val state =
        MutableStateFlow(
            GiftEditUiState(isNew = sourceId == null, sourceKind = source, whisperId = route.whisperId, form = GiftForm(kind = source)),
        )
    private val edition = MutableStateFlow<ChristmasEdition?>(null)
    private var originalPhoto: String? = null

    private val editionWhispers = edition.flatMapLatest { e -> e?.let { whispers.observeWhispers(it.id) } ?: flowOf(emptyList()) }

    val uiState: StateFlow<GiftEditUiState> = combine(
        state,
        persons.observePersons(),
        categories.observeCategories(),
        ideasRepo.observeIdeas(),
        editionWhispers,
    ) { s, p, c, i, w -> s.copy(persons = p, categories = c, ideas = i, editionWhispers = w) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), state.value)

    init {
        viewModelScope.launch {
            val current = observeEditions().first().current
            val form: GiftForm
            val itemEdition: ChristmasEdition?
            when (source) {
                GiftItemKind.GIFT -> {
                    val g = route.giftId?.let { gifts.getGift(it) }
                    itemEdition = g?.let { editions.getById(it.editionId) } ?: current
                    form = g?.let {
                        GiftForm(
                            GiftItemKind.GIFT, it.personId, setOfNotNull(it.personId), it.title, it.description, it.photoPath,
                            centsToInput(it.priceCents), it.purchaseDate, it.shop, it.orderUrl, it.trackingNumber, it.notes, it.categoryId,
                            it.status, it.ideaId,
                        )
                    } ?: GiftForm(GiftItemKind.GIFT, personId = route.personId, personIds = setOfNotNull(route.personId))
                }
                GiftItemKind.IDEA -> {
                    val i = route.ideaId?.let { ideasRepo.getIdea(it) }
                    itemEdition = current
                    form = i?.let {
                        GiftForm(
                            GiftItemKind.IDEA, it.personIds.firstOrNull(), it.personIds, it.title, it.description, it.photoPath,
                            centsToInput(it.estimatedPriceCents), null, it.shop, it.url, "", it.notes, it.categoryId,
                        )
                    } ?: GiftForm(GiftItemKind.IDEA, personId = route.personId, personIds = setOfNotNull(route.personId))
                }
                GiftItemKind.WHISPER, GiftItemKind.RECEIVED -> {
                    val w = route.whisperId?.let { whispers.getWhisper(it) }
                    itemEdition = w?.let { editions.getById(it.editionId) } ?: current
                    if (w != null) source = if (w.received) GiftItemKind.RECEIVED else GiftItemKind.WHISPER
                    val kind = source
                    form = w?.let {
                        GiftForm(
                            kind, it.recipientId, setOf(it.recipientId), it.title, "", it.photoPath,
                            centsToInput(it.priceCents), null, "", it.url, "", it.notes, null,
                            givenToPersonId = it.givenToPersonId,
                            givenToName = if (it.givenToPersonId == null) it.givenToName else "",
                        )
                    } ?: GiftForm(kind, personId = route.personId, personIds = setOfNotNull(route.personId))
                }
            }
            originalPhoto = form.photoPath
            edition.value = itemEdition
            state.update {
                it.copy(
                    loading = false,
                    sourceKind = source,
                    readOnly = source != GiftItemKind.IDEA && itemEdition?.isReadOnly == true,
                    year = itemEdition?.year,
                    form = form,
                )
            }
        }
    }

    fun update(transform: GiftForm.() -> GiftForm) = state.update { it.copy(form = it.form.transform()) }

    /** Changer de type : cadeau, idée ou idée soufflée (les champs communs sont gardés). */
    fun setKind(kind: GiftItemKind) = update {
        copy(
            kind = kind,
            personIds = if (personIds.isEmpty()) setOfNotNull(personId) else personIds,
            personId =
            personId ?: personIds.firstOrNull(),
        )
    }

    fun togglePerson(id: String) = update {
        val next = if (id in personIds) personIds - id else personIds + id
        copy(personIds = next, personId = next.firstOrNull())
    }

    /** Pré-remplit le cadeau à partir d'une idée du carnet. */
    fun useIdea(idea: GiftIdea) = viewModelScope.launch {
        val photo = idea.photoPath?.let { photos.copyPhoto(it) }
        photo?.let(drafts::added)
        update {
            copy(
                title = idea.title,
                description = idea.description,
                photoPath = photo ?: photoPath,
                price = centsToInput(idea.estimatedPriceCents),
                shop = idea.shop,
                orderUrl = idea.url,
                notes = idea.notes,
                categoryId = idea.categoryId,
                ideaId = idea.id,
                personId = personId ?: idea.personIds.singleOrNull(),
            )
        }
    }

    fun importPhoto(uri: String) = viewModelScope.launch {
        when (val result = photos.importPhoto(uri)) {
            is AppResult.Success -> {
                drafts.added(result.value)
                update { copy(photoPath = result.value) }
            }
            is AppResult.Failure -> state.update { it.copy(message = UiMessage(com.aktawind.monnoel.core.ui.R.string.photo_error)) }
        }
    }

    /** Enregistre l'élément ; si le type a changé, il est transformé (l'ancien disparaît). */
    fun save() = viewModelScope.launch {
        val form = state.value.form
        if (form.price.isNotBlank() && parseEuroToCents(form.price) == null) return@launch
        state.update { it.copy(busy = true) }
        // Idée soufflée ↔ cadeau reçu : le même enregistrement, on ne fait que le marquer reçu.
        val converting = sourceId != null && form.kind != source && !(form.kind.isWhisperLike && source.isWhisperLike)
        // L'ancien élément supprimera sa photo : le nouveau en garde une copie.
        val photo = if (converting && form.photoPath != null && form.photoPath == originalPhoto) {
            photos.copyPhoto(form.photoPath)?.also { drafts.added(it) }
        } else {
            form.photoPath
        }
        val keepId = sourceId.takeIf { !converting }
        val result: AppResult<*> = when (form.kind) {
            GiftItemKind.GIFT -> {
                val editionId = edition.value?.id
                if (editionId == null) {
                    AppResult.Failure(AppError.NotFound)
                } else {
                    saveGift(
                        id = keepId,
                        editionId = editionId,
                        draft = GiftDraft(
                            personId = form.personId,
                            title = form.title,
                            description = form.description,
                            photoPath = photo,
                            priceCents = parseEuroToCents(form.price),
                            purchaseDate = form.purchaseDate,
                            shop = form.shop,
                            orderUrl = form.orderUrl,
                            trackingNumber = form.trackingNumber,
                            notes = form.notes,
                            categoryId = form.categoryId,
                            status = form.status,
                            ideaId = form.ideaId,
                        ),
                    )
                }
            }
            GiftItemKind.IDEA -> saveIdea(
                keepId,
                IdeaDraft(
                    title = form.title,
                    description = form.description,
                    photoPath = photo,
                    estimatedPriceCents = parseEuroToCents(form.price),
                    url = form.orderUrl,
                    shop = form.shop,
                    notes = form.notes,
                    categoryId = form.categoryId,
                    personIds = form.personIds.ifEmpty { setOfNotNull(form.personId) },
                ),
            )
            GiftItemKind.WHISPER, GiftItemKind.RECEIVED -> {
                val editionId = edition.value?.id
                val recipient = form.personId
                if (editionId == null || recipient == null) {
                    AppResult.Failure(AppError.InvalidInput)
                } else {
                    saveWhisper(
                        keepId,
                        editionId,
                        WhisperDraft(
                            recipientId = recipient,
                            title = form.title,
                            givenToPersonId = form.givenToPersonId,
                            givenToName = form.givenToName,
                            priceCents = parseEuroToCents(form.price),
                            url = form.orderUrl,
                            received = form.kind == GiftItemKind.RECEIVED,
                            notes = listOf(form.description, form.notes).filter { it.isNotBlank() }.joinToString("\n"),
                            photoPath = photo,
                        ),
                    )
                }
            }
        }
        if (result is AppResult.Success && converting) deleteSource()
        state.update {
            when (result) {
                is AppResult.Success -> {
                    drafts.committed(photo)
                    it.copy(busy = false, done = true)
                }
                is AppResult.Failure -> it.copy(busy = false, message = result.error.toUiMessage())
            }
        }
    }

    private suspend fun deleteSource(): AppResult<Unit> {
        val id = sourceId ?: return AppResult.Success(Unit)
        return when (source) {
            GiftItemKind.GIFT -> deleteGift(id)
            GiftItemKind.IDEA -> deleteIdea(id)
            GiftItemKind.WHISPER, GiftItemKind.RECEIVED -> deleteWhisper(id)
        }
    }

    /** Un cadeau se copie pour d'autres personnes (tel qu'enregistré). */
    fun duplicateGiftFor(personIds: Set<String>) = viewModelScope.launch {
        val id = route.giftId ?: return@launch
        val result = duplicateGift(id, personIds)
        state.update {
            when (result) {
                is AppResult.Success -> {
                    val names = result.value.joinToString(", ") { g -> g.recipientName }
                    it.copy(message = UiMessage(R.string.gift_duplicated, listOf(names)))
                }
                is AppResult.Failure -> it.copy(message = result.error.toUiMessage())
            }
        }
    }

    /** Une idée ou une idée soufflée se copie telle quelle (« … (copie) »), puis la copie s'ouvre. */
    fun duplicateCopy(copyTitle: String) = viewModelScope.launch {
        val form = state.value.form
        val photo = form.photoPath?.let { photos.copyPhoto(it) }
        val result: AppResult<*> = when (source) {
            GiftItemKind.IDEA -> saveIdea(
                null,
                IdeaDraft(
                    copyTitle, form.description, photo, parseEuroToCents(form.price), form.orderUrl, form.shop, form.notes,
                    form.categoryId, form.personIds,
                ),
            )
            GiftItemKind.WHISPER, GiftItemKind.RECEIVED -> {
                val recipient = form.personId
                val editionId = edition.value?.id
                if (recipient == null || editionId == null) {
                    AppResult.Failure(AppError.InvalidInput)
                } else {
                    saveWhisper(
                        null,
                        editionId,
                        WhisperDraft(
                            recipient,
                            copyTitle,
                            form.givenToPersonId,
                            form.givenToName,
                            parseEuroToCents(form.price),
                            form.orderUrl,
                            received = source == GiftItemKind.RECEIVED,
                            notes = form.notes,
                            photoPath = photo,
                        ),
                    )
                }
            }
            GiftItemKind.GIFT -> AppResult.Failure(AppError.InvalidInput)
        }
        state.update {
            when (result) {
                is AppResult.Success -> {
                    val copy = when (val value = result.value) {
                        is GiftIdea -> GiftEditDestination(ideaId = value.id)
                        is WhisperedIdea -> GiftEditDestination(whisperId = value.id)
                        else -> null
                    }
                    it.copy(copy = copy)
                }
                is AppResult.Failure -> it.copy(message = result.error.toUiMessage())
            }
        }
    }

    fun delete() = viewModelScope.launch {
        when (val result = deleteSource()) {
            is AppResult.Success -> state.update { it.copy(done = true) }
            is AppResult.Failure -> state.update { it.copy(message = result.error.toUiMessage()) }
        }
    }

    fun messageShown() = state.update { it.copy(message = null) }

    override fun onCleared() {
        drafts.discard()
    }
}
