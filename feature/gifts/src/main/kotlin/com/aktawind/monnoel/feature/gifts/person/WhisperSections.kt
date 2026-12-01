package com.aktawind.monnoel.feature.gifts.person

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.aktawind.monnoel.core.designsystem.theme.LocalMonNoelColors
import com.aktawind.monnoel.core.domain.gifts.formatEuro
import com.aktawind.monnoel.core.domain.gifts.whisperDuplicates
import com.aktawind.monnoel.core.ui.PhotoImage
import com.aktawind.monnoel.core.ui.SectionTitle
import com.aktawind.monnoel.feature.gifts.R
import com.aktawind.monnoel.feature.gifts.components.DeleteCross

/** Fiche d'une personne : les idées soufflées pour elle, et de la part de qui, pour le Noël affiché. */
@Composable
internal fun WhisperSections(
    state: PersonUiState,
    onOpen: (String) -> Unit,
    onNew: () -> Unit,
    onNewReceived: () -> Unit,
    onDelete: (String) -> Unit,
) {
    state.person ?: return
    val edition = state.edition ?: return
    val secondary = LocalMonNoelColors.current.secondaryText
    val names = state.persons.associate { it.id to it.displayName }

    // Les idées soufflées pas encore reçues ; les cadeaux reçus ont leur propre section.
    val pending = state.whispersFor.filterNot { it.received }
    SectionTitle(stringResource(R.string.whispers_for_title, edition.year))
    if (pending.isEmpty()) Text(stringResource(R.string.whispers_none), color = secondary)
    pending.forEach { w ->
        val duplicates =
            whisperDuplicates(state.editionWhispers, w.editionId, w.recipientId, w.title, w.givenToPersonId, w.givenToName, w.id)
        WhisperRow(
            title = w.title,
            detail = listOfNotNull(
                stringResource(R.string.whisper_given_to, w.givenToPersonId?.let(names::get) ?: w.givenToName),
                w.priceCents?.let { formatEuro(it) },
            ).joinToString(" · "),
            warning = duplicates.takeIf { it.isNotEmpty() }?.let { d ->
                stringResource(R.string.whisper_also_given, d.joinToString(", ") { it.givenToPersonId?.let(names::get) ?: it.givenToName })
            },
            photoPath = w.photoPath,
            onClick = { onOpen(w.id) },
            onDelete = if (state.readOnly) null else ({ onDelete(w.id) }),
        )
    }
    if (!state.readOnly) {
        OutlinedButton(onClick = onNew) { Text(stringResource(R.string.whisper_add)) }
    }

    val received = state.whispersFor.filter { it.received }
    SectionTitle(stringResource(R.string.received_title, edition.year))
    if (received.isEmpty()) Text(stringResource(R.string.received_none), color = secondary)
    received.forEach { w ->
        WhisperRow(
            title = w.title,
            detail = stringResource(R.string.whisper_given_to, w.givenToPersonId?.let(names::get) ?: w.givenToName),
            warning = null,
            photoPath = w.photoPath,
            placeholder = "🎀",
            onClick = { onOpen(w.id) },
            onDelete = if (state.readOnly) null else ({ onDelete(w.id) }),
        )
    }
    if (!state.readOnly) {
        OutlinedButton(onClick = onNewReceived) { Text(stringResource(R.string.received_add)) }
    }
}

@Composable
private fun WhisperRow(
    title: String,
    detail: String,
    warning: String?,
    photoPath: String?,
    onClick: () -> Unit,
    onDelete: (() -> Unit)?,
    placeholder: String = "🤫",
) {
    val colors = LocalMonNoelColors.current
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PhotoImage(photoPath, null, size = 44.dp, shape = MaterialTheme.shapes.small, placeholder = placeholder)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                if (detail.isNotBlank()) Text(detail, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                if (warning != null) Text(warning, style = MaterialTheme.typography.bodySmall, color = colors.burgundy)
            }
            if (onDelete != null) DeleteCross(title, onDelete)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    }
}
