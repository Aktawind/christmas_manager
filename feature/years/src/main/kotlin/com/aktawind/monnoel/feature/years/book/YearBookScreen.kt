package com.aktawind.monnoel.feature.years.book

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aktawind.monnoel.core.designsystem.component.GoldStar
import com.aktawind.monnoel.core.designsystem.component.StarDivider
import com.aktawind.monnoel.core.designsystem.theme.LocalMonNoelColors
import com.aktawind.monnoel.core.domain.gifts.formatEuro
import com.aktawind.monnoel.core.domain.journal.YearBook
import com.aktawind.monnoel.core.domain.journal.YearSummary
import com.aktawind.monnoel.core.model.JournalEntry
import com.aktawind.monnoel.core.ui.PhotoImage
import com.aktawind.monnoel.core.ui.emoji
import com.aktawind.monnoel.core.ui.label
import com.aktawind.monnoel.core.ui.longDateFormat
import com.aktawind.monnoel.core.ui.resolve
import com.aktawind.monnoel.feature.years.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YearBookRoute(onBack: () -> Unit, viewModel: YearBookViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // null : fermé ; "" : nouveau moment ; sinon son id.
    var editingCover by rememberSaveable { mutableStateOf(false) }
    var editing by rememberSaveable { mutableStateOf(if (viewModel.startWithNewMoment) "" else null) }
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it.resolve(context))
            viewModel.messageShown()
        }
    }
    val book = state.book
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(book?.let { stringResource(R.string.book_title, it.edition.year) } ?: stringResource(R.string.book_title_none))
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.book_back))
                    }
                },
                actions = {
                    if (book != null) {
                        val chooser = stringResource(R.string.book_pdf_share)
                        IconButton(onClick = {
                            viewModel.exportPdf { uri ->
                                val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                    type = "application/pdf"
                                    putExtra(android.content.Intent.EXTRA_STREAM, uri)
                                    addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                runCatching { context.startActivity(android.content.Intent.createChooser(send, chooser)) }
                            }
                        }) {
                            Icon(Icons.Filled.Share, contentDescription = stringResource(R.string.book_pdf_share))
                        }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            if (book != null) {
                ExtendedFloatingActionButton(
                    onClick = { editing = "" },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text(stringResource(R.string.book_moment_fab)) },
                )
            }
        },
    ) { padding ->
        if (book == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                if (state.loading) CircularProgressIndicator()
            }
        } else {
            BookContent(book, Modifier.padding(padding), onOpenMoment = { editing = it }, onEditCover = { editingCover = true })
        }
    }
    val current = book
    if (editingCover && current != null) {
        CoverDialog(
            photoPath = current.edition.coverPhotoPath,
            text = current.edition.coverText,
            onImportPhoto = viewModel::importPhoto,
            onSave = { photo, text ->
                viewModel.saveCover(photo, text)
                editingCover = false
            },
            onDismiss = {
                viewModel.discardPhotos()
                editingCover = false
            },
        )
    }
    editing?.let { id ->
        val entry = current?.journal?.firstOrNull { it.id == id }
        if (current != null && (id.isEmpty() || entry != null)) {
            JournalEntryDialog(
                entry = entry,
                year = current.edition.year,
                onImportPhoto = viewModel::importPhoto,
                onSave = {
                    viewModel.save(entry?.id, it)
                    editing = null
                },
                onDelete = entry?.let { e ->
                    {
                        viewModel.delete(e.id)
                        editing = null
                    }
                },
                onDismiss = {
                    viewModel.discardPhotos()
                    editing = null
                },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BookContent(book: YearBook, modifier: Modifier, onOpenMoment: (String) -> Unit, onEditCover: () -> Unit) {
    val secondary = LocalMonNoelColors.current.secondaryText
    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 96.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { CoverCard(book.edition.year, book.coverPhotoPath, book.edition.coverText, onEditCover) }
        item { SummaryCard(book.summary, book.previous) }

        item { Section(stringResource(R.string.book_journal)) }
        if (book.journal.isEmpty()) {
            item { Page { Text(stringResource(R.string.book_journal_empty), color = secondary) } }
        }
        items(book.journal, key = { it.id }) { entry -> Page { MomentCard(entry, onClick = { onOpenMoment(entry.id) }) } }

        if (book.traditions.isNotEmpty()) {
            item { Section(stringResource(R.string.book_traditions)) }
            item {
                Page {
                    PhotoGrid(
                        book.traditions.map { t ->
                            BookPhoto(t.year.memoryPhotoPath ?: t.tradition.photoPath, t.tradition.name, "❤️")
                        },
                    )
                }
            }
            // Les petits mots des souvenirs, sous les images.
            val notes = book.traditions.filter { it.year.memoryNote.isNotBlank() }
            if (notes.isNotEmpty()) {
                item {
                    Page {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            notes.forEach { t ->
                                Text(
                                    "✦ ${t.tradition.name} : « ${t.year.memoryNote} »",
                                    color = secondary,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }
                }
            }
        }
        if (book.inspirations.isNotEmpty()) {
            item { Section(stringResource(R.string.book_inspirations)) }
            item {
                Page {
                    // Groupées par type : le type une fois, puis ses titres.
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        book.inspirations.groupBy { it.kind }.toSortedMap().forEach { (kind, list) ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("${kind.emoji}  ${stringResource(kind.label)}", style = MaterialTheme.typography.titleSmall)
                                Text(list.joinToString(" · ") { it.title }, color = secondary)
                            }
                        }
                    }
                }
            }
        }
        if (book.crafts.isNotEmpty()) {
            item { Section(stringResource(R.string.book_crafts)) }
            item {
                Page {
                    PhotoGrid(book.crafts.map { c -> BookPhoto(c.year.resultPhotoPath ?: c.craft.photoPath, c.craft.title, "✂️") })
                }
            }
        }
        if (book.calendars.isNotEmpty()) {
            item { Section(stringResource(R.string.book_calendars)) }
            item {
                Page {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        // Juste le titre et pour qui.
                        book.calendars.forEach { c ->
                            val forWhom = c.forNames.takeIf { it.isNotEmpty() }
                                ?.let { stringResource(R.string.book_calendar_for, it.joinToString(", ")) }
                            Text(listOfNotNull("🗓️  ${c.calendar.name}", forWhom).joinToString(" · "))
                        }
                    }
                }
            }
        }
        if (book.productions.isNotEmpty()) {
            item { Section(stringResource(R.string.book_productions)) }
            item {
                Page {
                    PhotoGrid(
                        book.productions.map { p ->
                            BookPhoto(
                                p.photoPath ?: p.recipePhotoPath,
                                if (p.quantity > 1) "${p.recipeName} × ${p.quantity}" else p.recipeName,
                                "🧁",
                            )
                        },
                    )
                }
            }
        }
        if (book.meals.isNotEmpty()) {
            item { Section(stringResource(R.string.book_meals)) }
            items(book.meals, key = { it.meal.id }) { m ->
                Page {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        val title = listOfNotNull(m.meal.name, m.meal.date?.format(longDateFormat)).joinToString(" · ")
                        Text("${m.meal.type.emoji}  $title", style = MaterialTheme.typography.titleSmall)
                        if (m.dishes.isNotEmpty()) Text(m.dishes.joinToString(" · ") { it.name }, color = secondary)
                        if (m.meal.guests.isNotEmpty()) {
                            Text(stringResource(R.string.book_meal_guests, m.meal.guests.joinToString(", ")), color = secondary)
                        }
                    }
                }
            }
        }
        if (book.gifts.isNotEmpty()) {
            item { Section(stringResource(R.string.book_gifts)) }
            items(book.gifts, key = { "g-" + it.first }) { (name, gifts) ->
                Page {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(name.ifBlank { stringResource(R.string.book_someone) }, style = MaterialTheme.typography.titleSmall)
                        // Les cadeaux en images seulement : le titre reste lu par TalkBack.
                        PhotoGrid(gifts.map { BookPhoto(it.photoPath, it.title, "🎁") }, captions = false)
                    }
                }
            }
        }
        if (book.received.isNotEmpty()) {
            item { Section(stringResource(R.string.book_received)) }
            items(book.received, key = { "r-" + it.first }) { (name, gifts) ->
                Page {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(name, style = MaterialTheme.typography.titleSmall)
                        // En images, avec « de Mamie » en légende.
                        PhotoGrid(
                            gifts.map { BookPhoto(it.photoPath, stringResource(R.string.book_received_from, it.from), "🎀") },
                        )
                    }
                }
            }
        }
    }
}

/** Le bilan : les chiffres de l'année, et ceux de l'année d'avant en petit (sans jugement). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SummaryCard(summary: YearSummary, previous: YearSummary?) {
    val colors = LocalMonNoelColors.current
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.widthIn(max = 840.dp).fillMaxWidth(),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GoldStar(size = 14.dp)
                Text(
                    stringResource(R.string.book_summary_title, summary.year),
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() },
                )
                GoldStar(size = 14.dp)
            }
            val tiles = listOf(
                Triple("🎁", R.string.book_stat_gifts, summary.gifts to previous?.gifts),
                Triple("🗓️", R.string.book_stat_calendars, summary.calendars to previous?.calendars),
                Triple("🍽️", R.string.book_stat_meals, summary.meals to previous?.meals),
                Triple("❤️", R.string.book_stat_traditions, summary.traditions to previous?.traditions),
                Triple("✂️", R.string.book_stat_crafts, summary.crafts to previous?.crafts),
                Triple("📖", R.string.book_stat_moments, summary.moments to previous?.moments),
            ).filter { (_, _, values) -> values.first > 0 || (values.second ?: 0) > 0 }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                tiles.forEach { (emoji, label, values) ->
                    StatTile(emoji, values.first.toString(), stringResource(label), values.second?.let { "${previous?.year} : $it" })
                }
                if (summary.spentCents > 0 || (previous?.spentCents ?: 0) > 0) {
                    StatTile(
                        "💰",
                        formatEuro(summary.spentCents),
                        stringResource(R.string.book_stat_spent),
                        previous?.let { "${it.year} : ${formatEuro(it.spentCents)}" },
                    )
                }
            }
            if (tiles.isEmpty() && summary.spentCents == 0L) {
                Text(stringResource(R.string.book_summary_empty), color = colors.secondaryText)
            }
        }
    }
}

@Composable
private fun StatTile(emoji: String, value: String, label: String, before: String?) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.width(150.dp),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text("$emoji  $value", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), maxLines = 1)
            Text(label, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
            Text(before ?: "", style = MaterialTheme.typography.labelSmall, color = LocalMonNoelColors.current.secondaryText, minLines = 1)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MomentCard(entry: JournalEntry, onClick: () -> Unit) {
    val secondary = LocalMonNoelColors.current.secondaryText
    Card(onClick = onClick, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val header = listOfNotNull(if (entry.starred) "⭐" else null, entry.date?.format(longDateFormat)).joinToString("  ")
            if (header.isNotBlank()) Text(header, style = MaterialTheme.typography.labelLarge, color = secondary)
            if (entry.text.isNotBlank()) Text(entry.text, style = MaterialTheme.typography.bodyLarge)
            if (entry.photoPaths.isNotEmpty()) {
                // Les photos du moment, en grand.
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    entry.photoPaths.forEach { PhotoImage(it, null, size = 240.dp, shape = RectangleShape, placeholder = "📸") }
                }
            }
        }
    }
}

@Composable
private fun Section(title: String) {
    Column(Modifier.widthIn(max = 840.dp).fillMaxWidth().padding(top = 8.dp)) {
        StarDivider(Modifier.padding(bottom = 10.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GoldStar(size = 10.dp)
            Text(
                title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.semantics { heading() },
            )
        }
    }
}

@Composable
private fun Page(content: @Composable () -> Unit) {
    Box(Modifier.widthIn(max = 840.dp).fillMaxWidth()) { content() }
}

/** Une image du livre ; [title] sert de légende (ou de description pour TalkBack). */
private data class BookPhoto(val path: String?, val title: String, val placeholder: String)

/** Grille d'images carrées : le livre privilégie les photos. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PhotoGrid(photos: List<BookPhoto>, captions: Boolean = true) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        photos.forEach { photo ->
            Column(Modifier.width(112.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                PhotoImage(photo.path, photo.title, size = 112.dp, placeholder = photo.placeholder)
                if (captions) {
                    Text(
                        photo.title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        color = LocalMonNoelColors.current.secondaryText,
                    )
                }
            }
        }
    }
}

/** La couverture du livre : une grande photo, la petite phrase et quelques étoiles. Toucher pour la changer. */
@Composable
private fun CoverCard(year: Int, photoPath: String?, text: String, onEdit: () -> Unit) {
    val gold = LocalMonNoelColors.current.gold
    Card(
        onClick = onEdit,
        shape = MaterialTheme.shapes.extraLarge,
        modifier = Modifier.widthIn(max = 840.dp).fillMaxWidth(),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f)) {
            if (photoPath != null) {
                PhotoImage(photoPath, null, modifier = Modifier.fillMaxSize(), size = 840.dp, shape = RectangleShape, placeholder = "🎄")
            } else {
                Box(
                    Modifier.fillMaxSize().background(
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            listOf(LocalMonNoelColors.current.heroStart, LocalMonNoelColors.current.heroEnd),
                        ),
                    ),
                )
            }
            // Un voile en bas pour que le texte reste lisible sur la photo.
            Box(
                Modifier.fillMaxSize().background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        0.45f to androidx.compose.ui.graphics.Color.Transparent,
                        1f to androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.6f),
                    ),
                ),
            )
            GoldStar(Modifier.align(Alignment.TopStart).padding(18.dp), size = 16.dp, color = gold)
            GoldStar(Modifier.align(Alignment.TopEnd).padding(top = 30.dp, end = 44.dp), size = 10.dp, color = gold)
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    stringResource(R.string.book_cover_title, year),
                    style = MaterialTheme.typography.headlineMedium,
                    color = LocalMonNoelColors.current.onHero,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text.ifBlank { stringResource(R.string.book_cover_hint) },
                    style = MaterialTheme.typography.bodyLarge,
                    color = LocalMonNoelColors.current.onHero.copy(alpha = if (text.isBlank()) 0.75f else 1f),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** Choisir la photo et la phrase de couverture. Sans photo choisie, celle d'un moment ⭐ du journal. */
@Composable
private fun CoverDialog(
    photoPath: String?,
    text: String,
    onImportPhoto: (String, (String) -> Unit) -> Unit,
    onSave: (String?, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var photo by rememberSaveable { mutableStateOf(photoPath) }
    var phrase by rememberSaveable { mutableStateOf(text) }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.book_cover_edit)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                com.aktawind.monnoel.core.ui.PhotoField(
                    path = photo,
                    onPicked = { uri -> onImportPhoto(uri) { photo = it } },
                    onRemove = { photo = null },
                    placeholder = "🎄",
                )
                Text(
                    stringResource(R.string.book_cover_default),
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalMonNoelColors.current.secondaryText,
                )
                com.aktawind.monnoel.core.ui.TextInput(
                    phrase,
                    { phrase = it },
                    stringResource(R.string.book_cover_text),
                    Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = { onSave(photo, phrase) }) {
                Text(stringResource(com.aktawind.monnoel.core.ui.R.string.action_save))
            }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) {
                Text(stringResource(com.aktawind.monnoel.core.ui.R.string.action_cancel))
            }
        },
    )
}
