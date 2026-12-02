package com.aktawind.monnoel.feature.traditions

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.aktawind.monnoel.core.designsystem.component.MagicCheckbox
import com.aktawind.monnoel.core.designsystem.theme.LocalMonNoelColors
import com.aktawind.monnoel.core.domain.traditions.CraftIdea
import com.aktawind.monnoel.core.domain.traditions.InspirationDraft
import com.aktawind.monnoel.core.domain.traditions.ProgramMemory
import com.aktawind.monnoel.core.domain.traditions.TraditionIdea
import com.aktawind.monnoel.core.model.Inspiration
import com.aktawind.monnoel.core.model.InspirationKind
import com.aktawind.monnoel.core.ui.DropdownField
import com.aktawind.monnoel.core.ui.PhotoField
import com.aktawind.monnoel.core.ui.R as UiR
import com.aktawind.monnoel.core.ui.TextInput
import com.aktawind.monnoel.core.ui.YearlyDateField
import com.aktawind.monnoel.core.ui.emoji
import com.aktawind.monnoel.core.ui.label
import java.time.LocalDate

/**
 * Un élément au programme : sa date, fait ou non, une photo souvenir et un petit mot.
 * Le même pour les traditions, les inspirations et les bricolages.
 */
@Composable
internal fun ProgramMemoryDialog(
    title: String,
    memory: ProgramMemory?,
    initialDate: LocalDate?,
    initialPlace: String,
    initialYearly: Boolean,
    defaultDate: LocalDate,
    placeholder: String,
    onImportPhoto: (String, (String) -> Unit) -> Unit,
    onSave: (ProgramMemory, LocalDate?, String, Boolean) -> Unit,
    onRemove: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    var done by rememberSaveable { mutableStateOf(memory?.done ?: false) }
    var date by rememberSaveable { mutableStateOf(initialDate) }
    var yearly by rememberSaveable { mutableStateOf(initialYearly) }
    var photo by rememberSaveable { mutableStateOf(memory?.photoPath) }
    var note by rememberSaveable { mutableStateOf(memory?.note.orEmpty()) }
    var place by rememberSaveable { mutableStateOf(initialPlace) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.memory_date), style = MaterialTheme.typography.titleSmall)
                YearlyDateField(date, yearly, { date = it }, { yearly = it }, defaultDate)
                TextInput(place, { place = it }, stringResource(R.string.memory_place), Modifier.fillMaxWidth())
                Row(Modifier.fillMaxWidth().clickable { done = !done }, verticalAlignment = Alignment.CenterVertically) {
                    MagicCheckbox(checked = done, onCheckedChange = { done = it })
                    Text(stringResource(R.string.memory_done))
                }
                PhotoField(path = photo, onPicked = { uri ->
                    onImportPhoto(uri) { photo = it }
                }, onRemove = { photo = null }, placeholder = placeholder)
                TextInput(note, {
                    note = it
                }, stringResource(R.string.memory_note), Modifier.fillMaxWidth(), singleLine = false, minLines = 2)
                if (onRemove != null) {
                    OutlinedButton(onClick = onRemove) { Text(stringResource(R.string.program_remove)) }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(ProgramMemory(done, photo, note), date, place, yearly)
            }) { Text(stringResource(UiR.string.action_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(UiR.string.action_cancel)) } },
    )
}

/** Piocher dans une liste d'idées : on coche celles qui plaisent. */
@Composable
private fun <T> PickDialog(
    title: String,
    hint: String,
    ideas: List<T>,
    key: (T) -> String,
    line: @Composable (T) -> String,
    detail: @Composable (T) -> String,
    onAdd: (List<T>) -> Unit,
    onDismiss: () -> Unit,
) {
    var chosen by rememberSaveable { mutableStateOf(emptyList<String>()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState())) {
                Text(hint, style = MaterialTheme.typography.bodySmall, color = LocalMonNoelColors.current.secondaryText)
                ideas.forEach { idea ->
                    val k = key(idea)
                    val selected = k in chosen
                    Row(
                        Modifier.fillMaxWidth().clickable { chosen = if (selected) chosen - k else chosen + k },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MagicCheckbox(checked = selected, onCheckedChange = { chosen = if (selected) chosen - k else chosen + k })
                        Text(line(idea), modifier = Modifier.weight(1f))
                        Text(detail(idea), style = MaterialTheme.typography.bodySmall, color = LocalMonNoelColors.current.secondaryText)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onAdd(ideas.filter { key(it) in chosen }) }, enabled = chosen.isNotEmpty()) {
                Text(stringResource(R.string.ideas_add, chosen.size))
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { chosen = ideas.map(key) }) { Text(stringResource(R.string.ideas_all)) }
                TextButton(onClick = onDismiss) { Text(stringResource(UiR.string.action_cancel)) }
            }
        },
    )
}

@Composable
internal fun IdeasDialog(ideas: List<TraditionIdea>, onAdd: (List<TraditionIdea>) -> Unit, onDismiss: () -> Unit) = PickDialog(
    title = stringResource(R.string.ideas_title),
    hint = stringResource(R.string.ideas_hint),
    ideas = ideas,
    key = { it.name },
    line = { "${it.category.emoji}  ${it.name}" },
    detail = { stringResource(it.period.label) },
    onAdd = onAdd,
    onDismiss = onDismiss,
)

@Composable
internal fun CraftIdeasDialog(ideas: List<CraftIdea>, onAdd: (List<CraftIdea>) -> Unit, onDismiss: () -> Unit) = PickDialog(
    title = stringResource(R.string.craft_ideas_title),
    hint = stringResource(R.string.craft_ideas_hint),
    ideas = ideas,
    key = { it.title },
    line = { "${it.category.emoji}  ${it.title}" },
    detail = { stringResource(it.category.label) },
    onAdd = onAdd,
    onDismiss = onDismiss,
)

@Composable
internal fun InspirationDialog(
    inspiration: Inspiration?,
    initialKind: InspirationKind,
    defaultDate: LocalDate,
    onDuplicate: (() -> Unit)?,
    onImportPhoto: (String, (String) -> Unit) -> Unit,
    onSave: (InspirationDraft) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    var title by rememberSaveable { mutableStateOf(inspiration?.title.orEmpty()) }
    var kind by rememberSaveable { mutableStateOf(inspiration?.kind ?: initialKind) }
    var photo by rememberSaveable { mutableStateOf(inspiration?.photoPath) }
    var url by rememberSaveable { mutableStateOf(inspiration?.url.orEmpty()) }
    var notes by rememberSaveable { mutableStateOf(inspiration?.notes.orEmpty()) }
    var date by rememberSaveable { mutableStateOf(inspiration?.date) }
    var yearly by rememberSaveable { mutableStateOf(inspiration?.dateYearly ?: false) }
    var place by rememberSaveable { mutableStateOf(inspiration?.place.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (inspiration == null) R.string.inspiration_new else R.string.inspiration_edit)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DropdownField(
                    label = stringResource(R.string.field_inspiration_kind),
                    selected = kind,
                    options = InspirationKind.entries,
                    optionLabel = { "${it.emoji}  ${stringResource(it.label)}" },
                    onSelect = { kind = it },
                    modifier = Modifier.fillMaxWidth(),
                )
                TextInput(title, { title = it }, stringResource(R.string.field_inspiration_title), Modifier.fillMaxWidth())
                TextInput(url, {
                    url = it
                }, stringResource(R.string.field_inspiration_url), Modifier.fillMaxWidth(), keyboardType = KeyboardType.Uri)
                PhotoField(path = photo, onPicked = { uri ->
                    onImportPhoto(uri) { photo = it }
                }, onRemove = { photo = null }, placeholder = kind.emoji)
                YearlyDateField(date, yearly, { date = it }, { yearly = it }, defaultDate)
                TextInput(place, { place = it }, stringResource(R.string.memory_place), Modifier.fillMaxWidth())
                TextInput(notes, { notes = it }, stringResource(R.string.field_notes), Modifier.fillMaxWidth(), singleLine = false)
                if (onDuplicate != null) {
                    OutlinedButton(onClick = onDuplicate) { Text(stringResource(UiR.string.action_duplicate)) }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(InspirationDraft(title, kind, photo, url, notes, date, place, yearly))
            }, enabled = title.isNotBlank()) {
                Text(stringResource(UiR.string.action_save))
            }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text(stringResource(UiR.string.action_delete), color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) { Text(stringResource(UiR.string.action_cancel)) }
            }
        },
    )
}

/** Petite puce d'aide : ouvre un lien. */
@Composable
internal fun LinkChip(label: String, onClick: () -> Unit) {
    androidx.compose.material3.AssistChip(onClick = onClick, label = { Text(label) })
}
