package com.aktawind.monnoel.feature.gifts.edit

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aktawind.monnoel.core.designsystem.theme.LocalMonNoelColors
import com.aktawind.monnoel.core.domain.gifts.formatEuro
import com.aktawind.monnoel.core.domain.gifts.whisperDuplicates
import com.aktawind.monnoel.core.model.GiftIdea
import com.aktawind.monnoel.core.model.GiftStatus
import com.aktawind.monnoel.core.model.Person
import com.aktawind.monnoel.core.ui.DropdownField
import com.aktawind.monnoel.core.ui.EditorScaffold
import com.aktawind.monnoel.core.ui.MoneyInput
import com.aktawind.monnoel.core.ui.PhotoField
import com.aktawind.monnoel.core.ui.PhotoImage
import com.aktawind.monnoel.core.ui.TextInput
import com.aktawind.monnoel.feature.gifts.R
import com.aktawind.monnoel.feature.gifts.components.emoji
import com.aktawind.monnoel.feature.gifts.components.label
import com.aktawind.monnoel.feature.gifts.navigation.GiftEditDestination
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateFormat = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.FRENCH)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GiftEditRoute(onDone: () -> Unit, onOpenCopy: (GiftEditDestination) -> Unit, viewModel: GiftEditViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.done) { if (state.done) onDone() }
    LaunchedEffect(state.copy) { state.copy?.let(onOpenCopy) }
    var pickIdea by rememberSaveable { mutableStateOf(false) }
    var pickDate by rememberSaveable { mutableStateOf(false) }
    var duplicating by rememberSaveable { mutableStateOf(false) }
    val form = state.form
    val enabled = !state.readOnly && !state.loading
    val uriHandler = LocalUriHandler.current
    val copyTitle = stringResource(com.aktawind.monnoel.core.ui.R.string.copy_title, form.title)
    val isGift = form.kind == GiftItemKind.GIFT
    val isIdea = form.kind == GiftItemKind.IDEA
    // Une idée soufflée et un cadeau reçu ont les mêmes champs (pour qui, de la part de qui).
    val isWhisper = form.kind.isWhisperLike

    EditorScaffold(
        title = stringResource(form.kind.title(state.isNew)),
        onBack = onDone,
        onSave = if (state.readOnly) {
            null
        } else {
            { viewModel.save() }
        },
        saveEnabled = form.canSave,
        busy = state.busy,
        message = state.message,
        onMessageShown = viewModel::messageShown,
        deleteConfirmation = stringResource(R.string.gift_delete_confirm),
        onDelete = if (state.isNew || state.readOnly) {
            null
        } else {
            { viewModel.delete() }
        },
    ) {
        if (state.readOnly) Text(stringResource(R.string.gifts_read_only), color = MaterialTheme.colorScheme.tertiary)
        // Le même écran pour un cadeau, une idée ou une idée soufflée : changer le type transforme l'élément.
        DropdownField(
            label = stringResource(R.string.field_item_kind),
            selected = form.kind,
            options = GiftItemKind.entries,
            optionLabel = { stringResource(it.label) },
            onSelect = viewModel::setKind,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
        )
        if (!isIdea) {
            state.year?.let { Text(stringResource(R.string.gift_for_year, it), style = MaterialTheme.typography.labelLarge) }
        }
        if (!state.isNew && !state.readOnly && form.kind == state.sourceKind) {
            val canCopyGift = isGift && state.persons.any { it.id != form.personId }
            if (canCopyGift || !isGift) {
                OutlinedButton(onClick = { if (isGift) duplicating = true else viewModel.duplicateCopy(copyTitle) }) {
                    Text(stringResource(if (isGift) R.string.gift_duplicate else com.aktawind.monnoel.core.ui.R.string.action_duplicate))
                }
            }
        }
        if (isGift && state.isNew && state.ideas.isNotEmpty()) {
            OutlinedButton(onClick = { pickIdea = true }) { Text(stringResource(R.string.gift_from_idea)) }
        }
        if (isIdea) {
            Text(stringResource(R.string.field_idea_for), style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                state.persons.forEach { p ->
                    FilterChip(selected = p.id in form.personIds, onClick = {
                        viewModel.togglePerson(p.id)
                    }, label = { Text(p.displayName) })
                }
            }
        } else {
            DropdownField(
                label = stringResource(R.string.field_recipient),
                selected = state.persons.firstOrNull { it.id == form.personId },
                options = if (isWhisper) state.persons else listOf(null) + state.persons,
                optionLabel = { it?.displayName ?: stringResource(R.string.no_recipient) },
                onSelect = { p -> viewModel.update { copy(personId = p?.id, personIds = setOfNotNull(p?.id)) } },
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (isWhisper) {
            val givers = state.persons.filter { it.id != form.personId }
            DropdownField(
                label = stringResource(R.string.field_whisper_given_to),
                selected = givers.firstOrNull { it.id == form.givenToPersonId },
                options = listOf(null) + givers,
                optionLabel = { it?.displayName ?: stringResource(R.string.whisper_someone_else) },
                onSelect = { p -> viewModel.update { copy(givenToPersonId = p?.id) } },
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
            )
            if (form.givenToPersonId == null) {
                TextInput(form.givenToName, { v ->
                    viewModel.update { copy(givenToName = v) }
                }, stringResource(R.string.field_whisper_given_name), Modifier.fillMaxWidth(), enabled = enabled)
            }
        }
        TextInput(form.title, { v ->
            viewModel.update { copy(title = v) }
        }, stringResource(R.string.field_gift), Modifier.fillMaxWidth(), enabled = enabled)
        if (isWhisper) {
            val names = state.persons.associate { it.id to it.displayName }
            val editionId = state.editionWhispers.firstOrNull()?.editionId
            val duplicates = if (editionId == null || form.personId == null) {
                emptyList()
            } else {
                whisperDuplicates(
                    state.editionWhispers,
                    editionId,
                    form.personId,
                    form.title,
                    form.givenToPersonId,
                    form.givenToName,
                    state.whisperId,
                )
            }
            if (duplicates.isNotEmpty()) {
                Text(
                    stringResource(
                        R.string.whisper_duplicate,
                        duplicates.joinToString(", ") {
                            it.givenToPersonId?.let(names::get)
                                ?: it.givenToName
                        },
                    ),
                    color = LocalMonNoelColors.current.burgundy,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        if (isGift) {
            DropdownField(
                label = stringResource(R.string.field_status),
                selected = form.status,
                options = GiftStatus.entries,
                optionLabel = { "${it.emoji}  ${stringResource(it.label)}" },
                onSelect = { s -> viewModel.update { copy(status = s) } },
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            MoneyInput(form.price, { v ->
                viewModel.update { copy(price = v) }
            }, stringResource(R.string.field_price), Modifier.weight(1f), enabled)
            if (isGift) {
                OutlinedButton(onClick = { pickDate = true }, enabled = enabled, modifier = Modifier.weight(1f)) {
                    Text(
                        form.purchaseDate?.let { stringResource(R.string.field_purchase_date_value, dateFormat.format(it)) }
                            ?: stringResource(R.string.field_purchase_date),
                    )
                }
            }
        }
        PhotoField(
            path = form.photoPath,
            onPicked = viewModel::importPhoto,
            onRemove = { viewModel.update { copy(photoPath = null) } },
            enabled = enabled,
            placeholder = form.kind.emoji,
        )
        if (!isWhisper) {
            DropdownField(
                label = stringResource(R.string.field_category),
                selected = state.categories.firstOrNull { it.id == form.categoryId },
                options = listOf(null) + state.categories,
                optionLabel = { it?.name ?: stringResource(R.string.no_category) },
                onSelect = { c -> viewModel.update { copy(categoryId = c?.id) } },
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
            )
            TextInput(form.shop, { v ->
                viewModel.update { copy(shop = v) }
            }, stringResource(R.string.field_shop), Modifier.fillMaxWidth(), enabled = enabled)
        }
        TextInput(
            form.orderUrl,
            { v -> viewModel.update { copy(orderUrl = v) } },
            stringResource(if (isGift) R.string.field_order_url else R.string.field_whisper_url),
            Modifier.fillMaxWidth(),
            enabled = enabled,
            keyboardType = KeyboardType.Uri,
        )
        if (form.orderUrl.isNotBlank()) {
            TextButton(onClick = { runCatching { uriHandler.openUri(form.orderUrl.withScheme()) } }) {
                Text(stringResource(R.string.open_link))
            }
        }
        if (isGift) {
            TextInput(
                form.trackingNumber,
                { v -> viewModel.update { copy(trackingNumber = v) } },
                stringResource(R.string.field_tracking),
                Modifier.fillMaxWidth(),
                enabled = enabled,
            )
        }
        if (!isWhisper) {
            TextInput(
                form.description,
                { v -> viewModel.update { copy(description = v) } },
                stringResource(R.string.field_description),
                Modifier.fillMaxWidth(),
                singleLine = false,
                enabled = enabled,
            )
        }
        TextInput(
            form.notes,
            { v -> viewModel.update { copy(notes = v) } },
            stringResource(R.string.field_notes),
            Modifier.fillMaxWidth(),
            singleLine = false,
            minLines = 3,
            enabled = enabled,
        )
    }

    if (pickIdea) {
        IdeaPickerDialog(
            ideas = state.ideas,
            onPick = {
                viewModel.useIdea(it)
                pickIdea = false
            },
            onDismiss = { pickIdea = false },
        )
    }
    if (duplicating) {
        DuplicateDialog(
            title = form.title,
            persons = state.persons.filter { it.id != form.personId },
            onConfirm = { ids ->
                duplicating = false
                viewModel.duplicateGiftFor(ids)
            },
            onDismiss = { duplicating = false },
        )
    }
    if (pickDate) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = (form.purchaseDate ?: LocalDate.now()).atStartOfDay().toInstant(
                ZoneOffset.UTC,
            ).toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { pickDate = false },
            confirmButton = {
                TextButton(onClick = {
                    val date = pickerState.selectedDateMillis?.let {
                        Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    viewModel.update { copy(purchaseDate = date) }
                    pickDate = false
                }) { Text(stringResource(R.string.action_ok)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    viewModel.update { copy(purchaseDate = null) }
                    pickDate = false
                }) { Text(stringResource(R.string.action_clear)) }
            },
        ) { DatePicker(pickerState) }
    }
}

internal fun String.withScheme(): String = if (startsWith("http://") ||
    startsWith("https://")
) {
    this
} else {
    "https://$this"
}

@Composable
private fun IdeaPickerDialog(ideas: List<GiftIdea>, onPick: (GiftIdea) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.gift_from_idea)) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ideas, key = { it.id }) { idea ->
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        ),
                        modifier = Modifier.fillMaxWidth().clickable { onPick(idea) },
                    ) {
                        Row(
                            Modifier.padding(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PhotoImage(idea.photoPath, null, size = 40.dp, placeholder = "💡")
                            Text(idea.title, Modifier.weight(1f))
                            idea.estimatedPriceCents?.let { Text(formatEuro(it)) }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(com.aktawind.monnoel.core.ui.R.string.action_cancel))
            }
        },
    )
}

/** Choisir les personnes pour qui dupliquer le cadeau. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DuplicateDialog(title: String, persons: List<Person>, onConfirm: (Set<String>) -> Unit, onDismiss: () -> Unit) {
    var chosen by rememberSaveable { mutableStateOf(emptyList<String>()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.gift_duplicate_title, title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.gift_duplicate_hint), style = MaterialTheme.typography.bodySmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    persons.forEach { person ->
                        FilterChip(
                            selected = person.id in chosen,
                            onClick = { chosen = if (person.id in chosen) chosen - person.id else chosen + person.id },
                            label = { Text(person.displayName) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(chosen.toSet()) }, enabled = chosen.isNotEmpty()) {
                Text(stringResource(R.string.gift_duplicate_confirm))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(com.aktawind.monnoel.core.ui.R.string.action_cancel)) } },
    )
}

internal val GiftItemKind.label: Int
    get() = when (this) {
        GiftItemKind.GIFT -> R.string.item_kind_gift
        GiftItemKind.IDEA -> R.string.item_kind_idea
        GiftItemKind.WHISPER -> R.string.item_kind_whisper
        GiftItemKind.RECEIVED -> R.string.item_kind_received
    }

internal val GiftItemKind.emoji: String
    get() = when (this) {
        GiftItemKind.GIFT -> "🎁"
        GiftItemKind.IDEA -> "💡"
        GiftItemKind.WHISPER -> "🤫"
        GiftItemKind.RECEIVED -> "🎀"
    }

private fun GiftItemKind.title(isNew: Boolean): Int = when (this) {
    GiftItemKind.GIFT -> if (isNew) R.string.gift_new_title else R.string.gift_edit_title
    GiftItemKind.IDEA -> if (isNew) R.string.idea_new_title else R.string.idea_edit_title
    GiftItemKind.WHISPER -> R.string.whisper_dialog_title
    GiftItemKind.RECEIVED -> R.string.received_dialog_title
}
