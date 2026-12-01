package com.aktawind.monnoel.feature.years

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.aktawind.monnoel.core.designsystem.component.MagicCheckbox
import com.aktawind.monnoel.core.designsystem.theme.LocalMonNoelColors
import com.aktawind.monnoel.core.domain.edition.CarryOver
import com.aktawind.monnoel.core.domain.edition.MAX_YEAR
import com.aktawind.monnoel.core.domain.edition.MIN_YEAR

/** Ce que le dernier Noël peut transmettre au nouveau. */
data class CarryOverOffer(val fromEditionId: String, val fromYear: Int, val counts: Map<CarryOver, Int>)

@StringRes
private fun CarryOver.label(): Int = when (this) {
    CarryOver.TRADITIONS -> R.string.carry_traditions
    CarryOver.INSPIRATIONS -> R.string.carry_inspirations
    CarryOver.ENVELOPES -> R.string.carry_envelopes
    CarryOver.CALENDARS -> R.string.carry_calendars
    CarryOver.MEALS -> R.string.carry_meals
    CarryOver.CRAFTS -> R.string.carry_crafts
}

/** Nouveau Noël : l'année, puis (s'il y a un Noël avant) ce qu'on reprend de lui, à cocher. */
@Composable
internal fun CreateYearDialog(
    suggestedYear: Int,
    offer: CarryOverOffer?,
    onCreate: (Int, Set<CarryOver>) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by rememberSaveable { mutableStateOf(suggestedYear.toString()) }
    var chosen by rememberSaveable { mutableStateOf(offer?.counts?.keys?.map { it.name }.orEmpty()) }
    val year = text.toIntOrNull()
    val valid = year != null && year in MIN_YEAR..MAX_YEAR
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.years_new_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { value -> text = value.filter(Char::isDigit).take(4) },
                    label = { Text(stringResource(R.string.years_new_label)) },
                    singleLine = true,
                    isError = !valid,
                    supportingText = if (!valid) {
                        { Text(stringResource(R.string.years_new_invalid, MIN_YEAR, MAX_YEAR)) }
                    } else {
                        null
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                )
                if (offer != null && offer.counts.isNotEmpty()) {
                    Text(stringResource(R.string.carry_title, offer.fromYear), style = MaterialTheme.typography.titleSmall)
                    Text(
                        stringResource(R.string.carry_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalMonNoelColors.current.secondaryText,
                    )
                    CarryOver.entries.filter { it in offer.counts }.forEach { option ->
                        val selected = option.name in chosen
                        fun toggle() {
                            chosen = if (selected) chosen - option.name else chosen + option.name
                        }
                        Row(Modifier.fillMaxWidth().clickable { toggle() }, verticalAlignment = Alignment.CenterVertically) {
                            MagicCheckbox(checked = selected, onCheckedChange = { toggle() })
                            Text(stringResource(option.label(), offer.counts.getValue(option)))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                year?.let { y -> onCreate(y, chosen.map { CarryOver.valueOf(it) }.toSet()) }
            }, enabled = valid) { Text(stringResource(R.string.years_new_confirm)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.years_cancel)) } },
    )
}
