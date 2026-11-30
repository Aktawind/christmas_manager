package com.aktawind.monnoel.feature.gifts

import androidx.annotation.StringRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aktawind.monnoel.core.designsystem.theme.LocalMonNoelColors
import com.aktawind.monnoel.core.domain.gifts.formatEuro
import com.aktawind.monnoel.core.model.GiftStatus
import com.aktawind.monnoel.core.model.Person
import com.aktawind.monnoel.core.model.PlannedGift
import com.aktawind.monnoel.core.ui.EmptyState
import com.aktawind.monnoel.core.ui.PersonAvatar
import com.aktawind.monnoel.core.ui.PhotoImage
import com.aktawind.monnoel.core.ui.resolve
import com.aktawind.monnoel.feature.gifts.components.DeleteCross
import com.aktawind.monnoel.feature.gifts.components.EnvelopeProgress
import com.aktawind.monnoel.feature.gifts.components.GiftRow
import com.aktawind.monnoel.feature.gifts.components.label

private enum class GiftsTab(@StringRes val label: Int) {
    GIFTS(
        R.string.tab_gifts,
    ),
    PERSONS(R.string.tab_persons),
    LISTS(R.string.tab_lists),
}

private enum class Grouping(@StringRes val label: Int) {
    PERSON(R.string.group_person),
    STATUS(R.string.group_status),
    CATEGORY(R.string.group_category),
}

private enum class QuickFilter(@StringRes val label: Int, val accept: (PlannedGift) -> Boolean) {
    ALL(R.string.filter_all, { true }),
    PAID(R.string.filter_paid, { it.status.isPaid }),
    TO_WRAP(R.string.filter_to_wrap, { it.status == GiftStatus.TO_WRAP }),
    NOT_RECEIVED(R.string.filter_not_received, { it.status.isAwaitingDelivery }),
}

@Composable
fun GiftsRoute(
    onOpenGift: (String) -> Unit,
    onNewGift: () -> Unit,
    onOpenPerson: (String) -> Unit,
    onNewPerson: () -> Unit,
    onOpenIdea: (String) -> Unit,
    requestedTab: String? = null,
    viewModel: GiftsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    GiftsScreen(
        state = state,
        onOpenGift = onOpenGift,
        onNewGift = onNewGift,
        onOpenPerson = onOpenPerson,
        onNewPerson = onNewPerson,
        onOpenIdea = onOpenIdea,
        onStatus = viewModel::setStatus,
        onDeleteGift = viewModel::deleteGift,
        onDeleteIdea = viewModel::deleteIdea,
        onRequestDone = viewModel::setRequestDone,
        onMessageShown = viewModel::messageShown,
        requestedTab = requestedTab,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GiftsScreen(
    state: GiftsUiState,
    onOpenGift: (String) -> Unit,
    onNewGift: () -> Unit,
    onOpenPerson: (String) -> Unit,
    onNewPerson: () -> Unit,
    onOpenIdea: (String) -> Unit,
    onStatus: (String, GiftStatus) -> Unit,
    onDeleteGift: (String) -> Unit,
    onDeleteIdea: (String) -> Unit,
    onRequestDone: (String, Boolean) -> Unit,
    onMessageShown: () -> Unit,
    requestedTab: String? = null,
) {
    var tab by rememberSaveable { mutableStateOf(GiftsTab.GIFTS) }
    // Arrivée depuis l'accueil : on ouvre l'onglet demandé.
    LaunchedEffect(requestedTab) { GiftsTab.entries.firstOrNull { it.name == requestedTab }?.let { tab = it } }
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it.resolve(context))
            onMessageShown()
        }
    }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            state.edition?.let { stringResource(R.string.gifts_title_year, it.year) }
                                ?: stringResource(R.string.gifts_title),
                        )
                    },
                )
                PrimaryTabRow(selectedTabIndex = tab.ordinal) {
                    GiftsTab.entries.forEach { t ->
                        Tab(selected = tab == t, onClick = { tab = t }, text = { Text(stringResource(t.label)) })
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            val (label, action) = when (tab) {
                GiftsTab.GIFTS -> R.string.fab_new_gift to onNewGift
                GiftsTab.PERSONS -> R.string.fab_new_person to onNewPerson
                GiftsTab.LISTS -> R.string.fab_new_person to onNewPerson
            }
            if (!(tab == GiftsTab.GIFTS && state.readOnly) && tab != GiftsTab.LISTS) {
                ExtendedFloatingActionButton(
                    onClick = action,
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text(stringResource(label)) },
                )
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (tab) {
                GiftsTab.GIFTS -> GiftsTabContent(state, onOpenGift, onStatus, onDeleteGift)
                GiftsTab.PERSONS -> PersonsTabContent(state, onOpenPerson, onOpenIdea, onDeleteIdea)
                GiftsTab.LISTS -> ListsTabContent(state, onOpenPerson, onRequestDone)
            }
        }
    }
}

@Composable
private fun GiftsTabContent(
    state: GiftsUiState,
    onOpenGift: (String) -> Unit,
    onStatus: (String, GiftStatus) -> Unit,
    onDelete: (String) -> Unit,
) {
    var grouping by rememberSaveable { mutableStateOf(Grouping.PERSON) }
    var filter by rememberSaveable { mutableStateOf(QuickFilter.ALL) }
    val categoryNames = state.categories.associate { it.id to it.name }
    val noCategory = stringResource(R.string.no_category)
    val noRecipient = stringResource(R.string.no_recipient)
    val visible = state.gifts.filter(filter.accept)
    val groups: List<Pair<String, List<PlannedGift>>> = when (grouping) {
        Grouping.PERSON -> visible.groupBy { it.personId }
            .map { (personId, list) ->
                (
                    state.persons.firstOrNull { it.id == personId }?.displayName
                        ?: list.first().recipientName.ifBlank { noRecipient }
                    ) to
                    list
            }
            .sortedBy { it.first.lowercase() }
        Grouping.STATUS -> GiftStatus.entries.mapNotNull { status ->
            visible.filter { it.status == status }.takeIf { it.isNotEmpty() }?.let { status to it }
        }.map { (status, list) -> "" + status.ordinal to list }
        Grouping.CATEGORY -> visible.groupBy { it.categoryId }
            .map { (id, list) -> (id?.let(categoryNames::get) ?: noCategory) to list }
            .sortedBy { it.first.lowercase() }
    }
    val statusLabels = GiftStatus.entries.map { stringResource(it.label) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 96.dp),
    ) {
        if (state.readOnly) item { ReadOnlyBanner() }
        item { BudgetCard(state) }
        item {
            ChipRow(Modifier.padding(top = 12.dp)) {
                GroupingSelector(grouping, onSelect = { grouping = it })
                QuickFilter.entries.forEach { f ->
                    FilterChip(selected = filter == f, onClick = {
                        filter = f
                    }, label = { Text(stringResource(f.label)) })
                }
            }
        }
        if (state.gifts.isEmpty() && !state.loading) {
            item {
                EmptyState(
                    emoji = "🎁",
                    title = stringResource(R.string.gifts_empty_title),
                    message = stringResource(R.string.gifts_empty_message),
                )
            }
        } else if (visible.isEmpty() && !state.loading) {
            item {
                Text(
                    stringResource(R.string.gifts_filter_empty),
                    color = LocalMonNoelColors.current.secondaryText,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            }
        }
        groups.forEachIndexed { index, (title, list) ->
            item(key = "header-$grouping-$title") {
                val header = if (grouping == Grouping.STATUS) statusLabels[title.toInt()] else title
                val personId = if (grouping == Grouping.PERSON) list.first().personId else null
                GroupHeader(
                    title = header,
                    count = list.size,
                    person = personId?.let { id -> state.persons.firstOrNull { it.id == id } },
                    budget = personId?.let { state.budget.byPerson[it] },
                    done = personId != null && personId in state.donePersons,
                    showAvatar = grouping == Grouping.PERSON,
                    first = index == 0,
                )
            }
            items(list, key = { it.id }) { gift ->
                GiftRow(
                    gift = gift,
                    showRecipient = grouping != Grouping.PERSON,
                    readOnly = state.readOnly,
                    onClick = { onOpenGift(gift.id) },
                    onStatus = { onStatus(gift.id, it) },
                    showDivider = gift.id != list.last().id,
                    onDelete = { onDelete(gift.id) },
                )
            }
        }
    }
}

@Composable
private fun ChipRow(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Row(
        modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) { content() }
}

@Composable
private fun ReadOnlyBanner() {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
        Text(stringResource(R.string.gifts_read_only), modifier = Modifier.padding(16.dp))
    }
}

@Composable
private fun BudgetCard(state: GiftsUiState) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(20.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            // « Prévu » = les enveloppes ; « Total des cadeaux » = la somme de leurs prix.
            if (state.budget.envelopesCents > 0) BudgetFigure(R.string.budget_planned, formatEuro(state.budget.envelopesCents))
            BudgetFigure(R.string.budget_spent, formatEuro(state.budget.spentCents))
            BudgetFigure(R.string.budget_total, formatEuro(state.budget.plannedCents))
            BudgetFigure(R.string.budget_count, state.gifts.size.toString())
        }
    }
}

@Composable
private fun BudgetFigure(@StringRes label: Int, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
        Text(
            stringResource(label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}

/** En-tête de groupe sobre : pas d'encadré, juste un titre aéré (et la personne). */
@Composable
private fun GroupHeader(
    title: String,
    count: Int,
    person: Person?,
    budget: com.aktawind.monnoel.core.domain.gifts.PersonGiftBudget?,
    done: Boolean,
    showAvatar: Boolean,
    first: Boolean,
) {
    Column(
        Modifier.padding(top = if (first) 20.dp else 24.dp, bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Séparation légère entre deux groupes (fil doré estompé).
        if (!first) {
            HorizontalDivider(
                Modifier.padding(bottom = 18.dp),
                color = LocalMonNoelColors.current.gold.copy(alpha = 0.35f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (showAvatar) PersonAvatar(person?.photoPath, person?.initials ?: "", size = 40.dp, done = done)
            Text(
                title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            Text(
                pluralStringResource(R.plurals.group_count, count, count),
                style = MaterialTheme.typography.bodyMedium,
                color = LocalMonNoelColors.current.secondaryText,
            )
        }
        if (showAvatar && budget != null) EnvelopeProgress(budget, Modifier.fillMaxWidth())
    }
}

/** Choix du regroupement, en liste déroulante compacte. */
@Composable
private fun GroupingSelector(selected: Grouping, onSelect: (Grouping) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        FilterChip(
            selected = true,
            onClick = { open = true },
            label = { Text(stringResource(R.string.group_label, stringResource(selected.label))) },
            trailingIcon = { Icon(Icons.Filled.ArrowDropDown, contentDescription = null) },
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            Grouping.entries.forEach { g ->
                DropdownMenuItem(
                    text = { Text(stringResource(g.label)) },
                    onClick = {
                        onSelect(g)
                        open = false
                    },
                )
            }
        }
    }
}

@Composable
private fun PersonsTabContent(
    state: GiftsUiState,
    onOpenPerson: (String) -> Unit,
    onOpenIdea: (String) -> Unit,
    onDeleteIdea: (String) -> Unit,
) {
    if (state.persons.isEmpty() && !state.loading) {
        EmptyState(
            emoji = "🧑‍🎄",
            title = stringResource(R.string.persons_empty_title),
            message = stringResource(R.string.persons_empty_message),
        )
        return
    }
    // Les idées notées sans personne (ajout rapide, partage) restent visibles ici.
    val orphanIdeas = state.ideas.filter { idea -> idea.personIds.none { id -> state.persons.any { it.id == id } } }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(300.dp),
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 96.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(state.persons, key = { it.id }) { person ->
            PersonCard(
                person,
                state.budget.byPerson[person.id],
                done = person.id in state.donePersons,
                onClick = { onOpenPerson(person.id) },
            )
        }
        if (orphanIdeas.isNotEmpty()) {
            fullWidth {
                Text(
                    stringResource(R.string.ideas_without_person),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(top = 16.dp).semantics { heading() },
                )
            }
            items(orphanIdeas, key = { "idea-" + it.id }) { idea ->
                Card(
                    onClick = { onOpenIdea(idea.id) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                ) {
                    Row(
                        Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PhotoImage(idea.photoPath, null, size = 48.dp, shape = MaterialTheme.shapes.small, placeholder = "💡")
                        Column(Modifier.weight(1f)) {
                            Text(idea.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            idea.estimatedPriceCents?.let {
                                Text(
                                    formatEuro(it),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = LocalMonNoelColors.current.secondaryText,
                                )
                            }
                        }
                        DeleteCross(idea.title) { onDeleteIdea(idea.id) }
                    }
                }
            }
        }
    }
}

@Composable
private fun PersonCard(
    person: Person,
    budget: com.aktawind.monnoel.core.domain.gifts.PersonGiftBudget?,
    done: Boolean,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(
            Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PersonAvatar(person.photoPath, person.initials, size = 84.dp, done = done)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    person.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    stringResource(R.string.person_gift_count, budget?.giftCount ?: 0),
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalMonNoelColors.current.secondaryText,
                )
                EnvelopeProgress(budget)
            }
        }
    }
}

private fun LazyGridScope.fullWidth(content: @Composable () -> Unit) {
    item(span = { GridItemSpan(maxLineSpan) }) { content() }
}

/** Carte d'idée compacte : beaucoup d'idées tiennent à l'écran, la photo reste bien visible. */
