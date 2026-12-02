package com.aktawind.monnoel.feature.traditions.edit

import android.content.Intent
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aktawind.monnoel.core.designsystem.theme.LocalMonNoelColors
import com.aktawind.monnoel.core.model.CraftCategory
import com.aktawind.monnoel.core.ui.DropdownField
import com.aktawind.monnoel.core.ui.EditorScaffold
import com.aktawind.monnoel.core.ui.PhotoField
import com.aktawind.monnoel.core.ui.SectionTitle
import com.aktawind.monnoel.core.ui.TextInput
import com.aktawind.monnoel.core.ui.YearlyDateField
import com.aktawind.monnoel.feature.traditions.LinkChip
import com.aktawind.monnoel.feature.traditions.R
import com.aktawind.monnoel.feature.traditions.defaultDateFor
import com.aktawind.monnoel.feature.traditions.emoji
import com.aktawind.monnoel.feature.traditions.label

@Composable
fun CraftEditRoute(onDone: () -> Unit, onOpenCopy: (String) -> Unit, viewModel: CraftEditViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.done) { if (state.done) onDone() }
    LaunchedEffect(state.copyId) { state.copyId?.let(onOpenCopy) }
    val form = state.form
    val context = LocalContext.current
    val secondary = LocalMonNoelColors.current.secondaryText
    EditorScaffold(
        title = stringResource(if (state.isNew) R.string.craft_new_title else R.string.craft_edit_title),
        onBack = onDone,
        onSave = { viewModel.save() },
        saveEnabled = form.title.isNotBlank(),
        busy = state.busy,
        message = state.message,
        onMessageShown = viewModel::messageShown,
        deleteConfirmation = stringResource(R.string.craft_delete_confirm),
        onDelete = if (state.isNew) null else ({ viewModel.delete() }),
    ) {
        TextInput(
            form.title,
            { v -> viewModel.update { copy(title = v) } },
            stringResource(R.string.field_craft_title),
            Modifier.fillMaxWidth(),
        )
        PhotoField(path = form.photoPath, onPicked = viewModel::importPhoto, onRemove = {
            viewModel.update { copy(photoPath = null) }
        }, placeholder = form.category.emoji)
        DropdownField(
            label = stringResource(R.string.field_craft_category),
            selected = form.category,
            options = CraftCategory.entries,
            optionLabel = { "${it.emoji}  ${stringResource(it.label)}" },
            onSelect = { c -> viewModel.update { copy(category = c) } },
            modifier = Modifier.fillMaxWidth(),
        )
        TextInput(
            form.tutorialUrl,
            { v -> viewModel.update { copy(tutorialUrl = v) } },
            stringResource(R.string.field_craft_tutorial),
            Modifier.fillMaxWidth(),
            keyboardType = KeyboardType.Uri,
        )
        val url = form.tutorialUrl.trim()
        if (url.startsWith("http")) {
            LinkChip(stringResource(R.string.craft_open_tutorial)) {
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri())) }
            }
        }

        // Date et lieu : de simples informations, sans lien avec « au programme ».
        YearlyDateField(
            form.date,
            form.dateYearly,
            { d -> viewModel.update { copy(date = d) } },
            { y -> viewModel.update { copy(dateYearly = y) } },
            defaultDateFor(state.edition?.year ?: java.time.LocalDate.now().year),
        )
        TextInput(form.place, { v -> viewModel.update { copy(place = v) } }, stringResource(R.string.memory_place), Modifier.fillMaxWidth())
        val edition = state.edition
        if (edition != null) {
            SectionTitle(stringResource(R.string.craft_year_title, edition.year))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.tradition_in_program),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f),
                )
                Switch(checked = state.status != null, onCheckedChange = viewModel::setPlanned, enabled = state.canEditYear)
            }
        }

        // Plus de fournitures ni de prix (choix utilisatrice) : juste des notes.
        TextInput(
            form.notes,
            { v -> viewModel.update { copy(notes = v) } },
            stringResource(R.string.field_notes),
            Modifier.fillMaxWidth(),
            singleLine = false,
            minLines = 3,
        )
        if (!state.isNew) {
            val copyName = stringResource(com.aktawind.monnoel.core.ui.R.string.copy_title, form.title)
            OutlinedButton(onClick = { viewModel.duplicate(copyName) }) {
                Text(stringResource(com.aktawind.monnoel.core.ui.R.string.action_duplicate))
            }
        }
        if (state.history.isNotEmpty()) {
            SectionTitle(stringResource(R.string.craft_history))
            Text(stringResource(R.string.craft_done_years, state.history.sorted().joinToString(", ")), color = secondary)
        }
    }
}
