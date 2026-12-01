package com.aktawind.monnoel.feature.traditions

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.CheckCircle as OutlinedCheckCircle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aktawind.monnoel.core.designsystem.component.SparkleBurst
import com.aktawind.monnoel.core.designsystem.theme.LocalMonNoelColors
import com.aktawind.monnoel.core.domain.traditions.ProgramKind
import com.aktawind.monnoel.core.domain.traditions.ProgramMemory
import com.aktawind.monnoel.core.model.InspirationKind
import com.aktawind.monnoel.core.ui.EmptyState
import com.aktawind.monnoel.core.ui.PhotoImage
import com.aktawind.monnoel.core.ui.R as UiR
import com.aktawind.monnoel.core.ui.effectiveDate
import com.aktawind.monnoel.core.ui.emoji
import com.aktawind.monnoel.core.ui.label
import com.aktawind.monnoel.core.ui.resolve
import com.aktawind.monnoel.core.ui.shortDateFormat
import java.time.LocalDate

/** Ce qu'une carte affiche, pour les trois listes d'envies. */
internal data class WishCardData(
    val kind: ProgramKind,
    val id: String,
    val title: String,
    val photoPath: String?,
    val placeholder: String,
    val subtitle: String,
    /** Date et lieu : de simples informations, affichées s'il y en a. */
    val date: LocalDate? = null,
    val place: String = "",
    val dateYearly: Boolean = false,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TraditionsRoute(
    onOpenTradition: (String) -> Unit,
    onNewTradition: () -> Unit,
    onOpenCraft: (String) -> Unit,
    onNewCraft: () -> Unit,
    viewModel: TraditionsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // 0 : au programme ; 1 : traditions ; 2 : inspirations ; 3 : bricolages.
    var tab by rememberSaveable { mutableIntStateOf(viewModel.initialTab) }
    // Élément dont on ouvre le souvenir : "KIND:id".
    var memoryFor by rememberSaveable { mutableStateOf<String?>(null) }
    var picking by rememberSaveable { mutableStateOf(false) }
    var pickingCrafts by rememberSaveable { mutableStateOf(false) }
    // null : fermé ; "" : nouvelle inspiration ; sinon son id.
    var inspirationOpen by rememberSaveable { mutableStateOf(viewModel.initialInspirationId) }
    // Le filtre remonté ici : « + Inspiration » reprend l'étiquette choisie.
    var kindFilter by rememberSaveable { mutableStateOf<InspirationKind?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it.resolve(context))
            viewModel.messageShown()
        }
    }
    val cards = rememberCards(state)
    val defaultDate = state.edition?.year?.let { defaultDateFor(it) } ?: LocalDate.now()
    val copyTitle = stringResource(UiR.string.copy_title, "%s")
    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            state.edition?.let { stringResource(R.string.traditions_title_year, it.year) }
                                ?: stringResource(R.string.traditions_title),
                        )
                    },
                )
                PrimaryScrollableTabRow(selectedTabIndex = tab, edgePadding = 16.dp) {
                    listOf(R.string.tab_program, R.string.tab_traditions, R.string.tab_inspirations, R.string.tab_crafts)
                        .forEachIndexed { index, title ->
                            Tab(selected = tab == index, onClick = { tab = index }, text = { Text(stringResource(title)) })
                        }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            if (tab != TAB_PROGRAM) {
                ExtendedFloatingActionButton(
                    onClick = {
                        when (tab) {
                            TAB_TRADITIONS -> onNewTradition()
                            TAB_INSPIRATIONS -> inspirationOpen = ""
                            else -> onNewCraft()
                        }
                    },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = {
                        val label = when (tab) {
                            TAB_TRADITIONS -> R.string.fab_tradition
                            TAB_INSPIRATIONS -> R.string.fab_inspiration
                            else -> R.string.fab_craft
                        }
                        Text(stringResource(label))
                    },
                )
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            val onPlanned = { card: WishCardData, planned: Boolean ->
                viewModel.setPlanned(card.kind, card.id, planned)
                Unit
            }
            when (tab) {
                TAB_PROGRAM -> ProgramTab(
                    state,
                    cards,
                    onDone = { card, done -> viewModel.setDone(card.kind, card.id, done) },
                    onOpen = { memoryFor = "${it.kind.name}:${it.id}" },
                    onGoToLists = { tab = TAB_TRADITIONS },
                )
                TAB_TRADITIONS -> WishList(
                    state,
                    cards.getValue(ProgramKind.TRADITION),
                    header = stringResource(R.string.catalog_title),
                    ideasCount = state.ideas.size,
                    onPick = { picking = true },
                    empty = {
                        EmptyState("❤️", stringResource(R.string.traditions_empty_title), stringResource(R.string.traditions_empty_message))
                    },
                    onOpen = { onOpenTradition(it.id) },
                    onPlanned = onPlanned,
                )
                TAB_INSPIRATIONS -> WishList(
                    state,
                    cards.getValue(ProgramKind.INSPIRATION).filter { c ->
                        kindFilter == null || state.inspirations.firstOrNull { it.id == c.id }?.kind == kindFilter
                    },
                    header = null,
                    ideasCount = 0,
                    onPick = {},
                    filters = {
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = kindFilter == null,
                                onClick = { kindFilter = null },
                                label = { Text(stringResource(R.string.filter_everything)) },
                            )
                            InspirationKind.entries.forEach { k ->
                                FilterChip(
                                    selected = kindFilter == k,
                                    onClick = { kindFilter = k },
                                    label = { Text("${k.emoji} ${stringResource(k.label)}") },
                                )
                            }
                        }
                    },
                    empty = {
                        EmptyState(
                            "🎬",
                            stringResource(R.string.inspirations_empty_title),
                            stringResource(R.string.inspirations_empty_message),
                        )
                    },
                    onOpen = { inspirationOpen = it.id },
                    onPlanned = onPlanned,
                )
                else -> WishList(
                    state,
                    cards.getValue(ProgramKind.CRAFT),
                    header = stringResource(R.string.crafts_title),
                    ideasCount = state.craftIdeas.size,
                    onPick = { pickingCrafts = true },
                    empty = {
                        EmptyState("✂️", stringResource(R.string.crafts_empty_title), stringResource(R.string.crafts_empty_message))
                    },
                    onOpen = { onOpenCraft(it.id) },
                    onPlanned = onPlanned,
                )
            }
        }
    }

    memoryFor?.let { key ->
        val kind = ProgramKind.valueOf(key.substringBefore(':'))
        val id = key.substringAfter(':')
        val card = cards[kind]?.firstOrNull { it.id == id }
        if (card != null) {
            ProgramMemoryDialog(
                title = card.title,
                memory = state.memory(kind, id),
                initialDate = card.date,
                initialPlace = card.place,
                initialYearly = card.dateYearly,
                defaultDate = defaultDate,
                placeholder = card.placeholder,
                onImportPhoto = viewModel::importPhoto,
                onSave = { memory, date, place, yearly ->
                    viewModel.saveMemory(kind, id, memory, date, place, yearly)
                    memoryFor = null
                },
                onRemove = if (state.canPlan) {
                    {
                        viewModel.setPlanned(kind, id, false)
                        memoryFor = null
                    }
                } else {
                    null
                },
                onDismiss = {
                    viewModel.discardPhotos()
                    memoryFor = null
                },
            )
        }
    }
    if (picking) {
        IdeasDialog(state.ideas, onAdd = {
            viewModel.addIdeas(it)
            picking = false
        }, onDismiss = { picking = false })
    }
    if (pickingCrafts) {
        CraftIdeasDialog(state.craftIdeas, onAdd = {
            viewModel.addCraftIdeas(it)
            pickingCrafts = false
        }, onDismiss = { pickingCrafts = false })
    }
    inspirationOpen?.let { id ->
        val inspiration = state.inspirations.firstOrNull { it.id == id }
        if (id.isEmpty() || inspiration != null) {
            InspirationDialog(
                inspiration = inspiration,
                initialKind = kindFilter ?: InspirationKind.FILM,
                defaultDate = defaultDate,
                onDuplicate = inspiration?.let { i ->
                    { viewModel.duplicateInspiration(i.id, copyTitle.format(i.title)) { inspirationOpen = it } }
                },
                onImportPhoto = viewModel::importPhoto,
                onSave = { draft ->
                    viewModel.saveInspiration(inspiration?.id, draft)
                    inspirationOpen = null
                },
                onDelete = inspiration?.let { i ->
                    {
                        viewModel.deleteInspiration(i.id)
                        inspirationOpen = null
                    }
                },
                onDismiss = {
                    viewModel.discardPhotos()
                    inspirationOpen = null
                },
            )
        }
    }
}

/** Les cartes des trois listes, avec leur sous-titre. */
@Composable
private fun rememberCards(state: TraditionsUiState): Map<ProgramKind, List<WishCardData>> = mapOf(
    ProgramKind.TRADITION to state.traditions.map {
        WishCardData(
            ProgramKind.TRADITION,
            it.id,
            it.name,
            it.photoPath,
            it.category.emoji,
            "${stringResource(it.category.label)} · ${stringResource(it.period.label)}",
            effectiveDate(it.date, it.dateYearly, state.edition?.year),
            it.place,
            it.dateYearly,
        )
    },
    ProgramKind.INSPIRATION to state.inspirations.map {
        WishCardData(
            ProgramKind.INSPIRATION,
            it.id,
            it.title,
            it.photoPath,
            it.kind.emoji,
            stringResource(it.kind.label),
            effectiveDate(it.date, it.dateYearly, state.edition?.year),
            it.place,
            it.dateYearly,
        )
    },
    ProgramKind.CRAFT to state.crafts.map { craft ->
        WishCardData(
            ProgramKind.CRAFT,
            craft.id,
            craft.title,
            craft.photoPath,
            craft.category.emoji,
            stringResource(craft.category.label),
            effectiveDate(craft.date, craft.dateYearly, state.edition?.year),
            craft.place,
            craft.dateYearly,
        )
    },
)

/** Une liste d'envies : des cartes, plusieurs par ligne, avec « Au programme » à toucher. */
@Composable
private fun WishList(
    state: TraditionsUiState,
    cards: List<WishCardData>,
    header: String?,
    ideasCount: Int,
    onPick: () -> Unit,
    empty: @Composable () -> Unit,
    onOpen: (WishCardData) -> Unit,
    onPlanned: (WishCardData, Boolean) -> Unit,
    filters: (@Composable () -> Unit)? = null,
) {
    LazyVerticalGrid(
        // Cartes moyennes : une de plus par ligne, tablette en portrait comprise.
        columns = GridCells.Adaptive(150.dp),
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 96.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        if (header != null) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        header,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.weight(1f).semantics { heading() },
                    )
                    if (ideasCount > 0) OutlinedButton(onClick = onPick) { Text(stringResource(R.string.ideas_pick, ideasCount)) }
                }
            }
        }
        if (filters != null) item(span = { GridItemSpan(maxLineSpan) }) { filters() }
        if (cards.isEmpty() && !state.loading) item(span = { GridItemSpan(maxLineSpan) }) { empty() }
        items(cards, key = { it.id }) { card ->
            val memory = state.memory(card.kind, card.id)
            WishCard(
                card,
                planned = memory != null,
                canPlan = state.canPlan,
                onClick = { onOpen(card) },
                onPlanned = { onPlanned(card, it) },
            )
        }
    }
}

@Composable
private fun WishCard(
    card: WishCardData,
    planned: Boolean,
    canPlan: Boolean,
    onClick: () -> Unit,
    onPlanned: (Boolean) -> Unit,
) {
    val secondary = LocalMonNoelColors.current.secondaryText
    Card(onClick = onClick, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        PhotoImage(
            card.photoPath,
            null,
            // Photos carrées.
            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
            size = 150.dp,
            shape = RectangleShape,
            placeholder = card.placeholder,
        )
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            // Titre sur une seule ligne : pas de grand blanc sous les titres courts.
            Text(card.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                card.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            // La date et le lieu (simples informations) ; lignes toujours présentes : toutes les cartes gardent la même hauteur.
            Text(
                listOfNotNull(
                    card.date?.let { "📅 " + it.format(shortDateFormat) + if (card.dateYearly) " 🔁" else "" },
                    card.place.ifBlank { null }?.let { "📍 $it" },
                ).joinToString("\n"),
                // Un peu d'air entre la date et le lieu.
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 20.sp),
                color = secondary,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (canPlan) {
                FilterChip(
                    selected = planned,
                    onClick = { onPlanned(!planned) },
                    label = {
                        val label = when {
                            planned -> stringResource(R.string.tradition_planned)
                            else -> stringResource(R.string.tradition_plan)
                        }
                        Text(label, maxLines = 1, style = MaterialTheme.typography.labelMedium)
                    },
                )
            }
        }
    }
}

/**
 * Au programme cette année : traditions, inspirations et bricolages, chacun dans son groupe.
 * Ce qui a été fait reste dans son groupe, à la fin, coché.
 */
@Composable
private fun ProgramTab(
    state: TraditionsUiState,
    cards: Map<ProgramKind, List<WishCardData>>,
    onDone: (WishCardData, Boolean) -> Unit,
    onOpen: (WishCardData) -> Unit,
    onGoToLists: () -> Unit,
) {
    val edition = state.edition
    val groups = ProgramKind.entries.map { kind ->
        kind to cards.getValue(kind).filter { state.memory(kind, it.id) != null }
            .sortedWith(
                compareBy({ state.memory(it.kind, it.id)?.done == true }, { it.date ?: LocalDate.MAX }),
            )
    }.filter { it.second.isNotEmpty() }
    LazyVerticalGrid(
        // Des cartes plus petites : beaucoup de traditions tiennent à l'écran.
        columns = GridCells.Adaptive(118.dp),
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        if (edition == null || (groups.isEmpty() && !state.loading)) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                EmptyState("🗓️", stringResource(R.string.program_empty_title), stringResource(R.string.program_empty_message)) {
                    OutlinedButton(onClick = onGoToLists) { Text(stringResource(R.string.program_go_catalog)) }
                }
            }
            return@LazyVerticalGrid
        }
        groups.forEach { (kind, list) -> programGroup(kind, list, state, onDone, onOpen) }
    }
}

private fun LazyGridScope.programGroup(
    kind: ProgramKind,
    list: List<WishCardData>,
    state: TraditionsUiState,
    onDone: (WishCardData, Boolean) -> Unit,
    onOpen: (WishCardData) -> Unit,
) {
    item(span = { GridItemSpan(maxLineSpan) }, key = "title-$kind") {
        val done = list.count { state.memory(kind, it.id)?.done == true }
        Column(Modifier.padding(top = 8.dp)) {
            Text(
                stringResource(kind.groupTitle),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.semantics { heading() },
            )
            Text(
                stringResource(R.string.program_group_progress, done, list.size),
                style = MaterialTheme.typography.bodySmall,
                color = LocalMonNoelColors.current.secondaryText,
            )
        }
    }
    items(list, key = { "${kind.name}-${it.id}" }) { card ->
        val memory = state.memory(kind, card.id) ?: ProgramMemory(false, null, "")
        ProgramCard(card, memory, state.readOnly, onDone = { onDone(card, it) }, onClick = { onOpen(card) })
    }
}

/** Une grande carte du programme : la photo (ou le souvenir), la date, le petit mot, et le rond « fait ». */
@Composable
private fun ProgramCard(card: WishCardData, memory: ProgramMemory, readOnly: Boolean, onDone: (Boolean) -> Unit, onClick: () -> Unit) {
    val colors = LocalMonNoelColors.current
    // Fait : contour vert, rond vert plein avec une coche blanche et voile vert sur la photo, bien visibles.
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = if (memory.done) colors.success.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = if (memory.done) androidx.compose.foundation.BorderStroke(3.dp, colors.success) else null,
    ) {
        Box {
            PhotoImage(
                memory.photoPath ?: card.photoPath,
                null,
                modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                size = 118.dp,
                shape = RectangleShape,
                placeholder = card.placeholder,
            )
            if (memory.done) {
                Box(Modifier.matchParentSize().background(colors.success.copy(alpha = 0.22f)))
            }
            val label = stringResource(if (memory.done) R.string.program_done_label else R.string.program_todo_label, card.title)
            SparkleBurst(memory.done, Modifier.align(Alignment.TopEnd).size(52.dp))
            IconButton(
                onClick = { onDone(!memory.done) },
                enabled = !readOnly,
                modifier = Modifier.align(Alignment.TopEnd).padding(2.dp)
                    .background(
                        if (memory.done) colors.success else MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        CircleShape,
                    ),
            ) {
                Icon(
                    if (memory.done) Icons.Filled.Check else Icons.Outlined.OutlinedCheckCircle,
                    contentDescription = label,
                    tint = if (memory.done) androidx.compose.ui.graphics.Color.White else colors.secondaryText,
                    modifier = Modifier.size(if (memory.done) 28.dp else 24.dp),
                )
            }
        }
        Column(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                card.title,
                style = MaterialTheme.typography.titleSmall.copy(
                    textDecoration = if (memory.done) TextDecoration.LineThrough else TextDecoration.None,
                ),
                color = if (memory.done) colors.secondaryText else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            // La date, puis le lieu en dessous : toujours deux lignes, toutes les cartes gardent la même hauteur.
            val detail = listOfNotNull(
                card.date?.let { "📅 " + it.format(shortDateFormat) + if (card.dateYearly) " 🔁" else "" },
                card.place.ifBlank { null }?.let { "📍 $it" },
            ).joinToString("\n").ifBlank { memory.note }
            Text(
                detail.ifBlank { card.subtitle },
                // Un peu d'air entre la date et le lieu.
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 20.sp),
                color = colors.secondaryText,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private val ProgramKind.groupTitle: Int
    get() = when (this) {
        ProgramKind.TRADITION -> R.string.program_group_traditions
        ProgramKind.INSPIRATION -> R.string.program_group_inspirations
        ProgramKind.CRAFT -> R.string.program_group_crafts
    }

/** Date proposée à l'ouverture du calendrier : aujourd'hui pendant la saison, sinon le 1er décembre. */
internal fun defaultDateFor(year: Int): LocalDate {
    val today = LocalDate.now()
    val start = LocalDate.of(year, 12, 1)
    return if (today.year == year && today.isAfter(start)) today else start
}
