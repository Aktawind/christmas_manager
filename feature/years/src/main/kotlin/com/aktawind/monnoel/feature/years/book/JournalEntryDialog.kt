package com.aktawind.monnoel.feature.years.book

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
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
import androidx.compose.ui.unit.dp
import com.aktawind.monnoel.core.domain.journal.JournalDraft
import com.aktawind.monnoel.core.model.JournalEntry
import com.aktawind.monnoel.core.ui.DateField
import com.aktawind.monnoel.core.ui.PhotoField
import com.aktawind.monnoel.core.ui.PhotoImage
import com.aktawind.monnoel.core.ui.R as UiR
import com.aktawind.monnoel.core.ui.TextInput
import com.aktawind.monnoel.feature.years.R
import java.time.LocalDate

/** Raconter un moment : un texte, des photos, une date facultative, ⭐ s'il est marquant. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun JournalEntryDialog(
    entry: JournalEntry?,
    year: Int,
    onImportPhoto: (String, (String) -> Unit) -> Unit,
    onSave: (JournalDraft) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    var text by rememberSaveable { mutableStateOf(entry?.text.orEmpty()) }
    var date by rememberSaveable { mutableStateOf(entry?.date) }
    var starred by rememberSaveable { mutableStateOf(entry?.starred ?: false) }
    var photos by rememberSaveable { mutableStateOf(entry?.photoPaths.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (entry == null) R.string.book_moment_new else R.string.book_moment_edit)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TextInput(text, {
                    text = it
                }, stringResource(R.string.book_moment_text), Modifier.fillMaxWidth(), singleLine = false, minLines = 4)
                DateField(date, { date = it }, defaultDate(year))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.book_moment_starred), modifier = Modifier.weight(1f))
                    Switch(checked = starred, onCheckedChange = { starred = it })
                }
                if (photos.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        photos.forEach { path ->
                            Box {
                                PhotoImage(path, null, size = 88.dp)
                                IconButton(onClick = { photos = photos - path }, modifier = Modifier.align(Alignment.TopEnd)) {
                                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.book_moment_photo_remove))
                                }
                            }
                        }
                    }
                }
                Text(stringResource(R.string.book_moment_add_photo), style = MaterialTheme.typography.titleSmall)
                PhotoField(path = null, onPicked = { uri ->
                    onImportPhoto(uri) { photos = photos + it }
                }, onRemove = {}, placeholder = "📸")
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(JournalDraft(text, date, starred, photos)) },
                enabled = text.isNotBlank() || photos.isNotEmpty(),
            ) { Text(stringResource(UiR.string.action_save)) }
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

/** Date proposée : aujourd'hui pendant ce Noël, sinon le 24 décembre. */
internal fun defaultDate(year: Int): LocalDate {
    val today = LocalDate.now()
    return if (today.year == year && today.monthValue == 12) today else LocalDate.of(year, 12, 24)
}
