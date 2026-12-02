package com.aktawind.monnoel.core.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/** « samedi 6 décembre ». */
val longDateFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRENCH)

/** « sam. 6 déc. », pour les cartes. */
val shortDateFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE d MMM", Locale.FRENCH)

/**
 * Choix d'une date facultative : un bouton qui ouvre le calendrier, et « Retirer la date ».
 * [defaultDate] est proposée à l'ouverture quand aucune date n'est choisie.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(
    date: LocalDate?,
    onDateChange: (LocalDate?) -> Unit,
    defaultDate: LocalDate,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    /** Une date qui revient chaque année : on n'affiche que le jour et le mois. */
    yearly: Boolean = false,
) {
    var picking by rememberSaveable { mutableStateOf(false) }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(onClick = { picking = true }, enabled = enabled) {
            Text(
                date?.let {
                    if (yearly) stringResource(R.string.date_yearly_label, it.format(dayMonthFormat)) else "📅 " + it.format(longDateFormat)
                } ?: stringResource(R.string.date_choose),
            )
        }
        if (date != null && enabled) {
            TextButton(onClick = { onDateChange(null) }) { Text(stringResource(R.string.date_clear)) }
        }
    }
    if (picking) {
        val start = date ?: defaultDate
        val state = rememberDatePickerState(initialSelectedDateMillis = start.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli())
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onDateChange(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                    picking = false
                }) { Text(stringResource(R.string.date_ok)) }
            },
            dismissButton = { TextButton(onClick = { picking = false }) { Text(stringResource(R.string.action_cancel)) } },
        ) { DatePicker(state) }
    }
}

/** « 6 décembre », pour une date qui revient chaque année. */
val dayMonthFormat: java.time.format.DateTimeFormatter = java.time.format.DateTimeFormatter.ofPattern("d MMMM", java.util.Locale.FRENCH)

/** La date à afficher pour un Noël donné : une date annuelle prend l'année de ce Noël. */
fun effectiveDate(date: LocalDate?, yearly: Boolean, year: Int?): LocalDate? =
    if (date != null && yearly && year != null) date.withYear(year) else date

/**
 * Une date facultative, qui peut revenir chaque année (« 🔁 Chaque année ») : seuls le jour et
 * le mois comptent alors, et elle se met d'elle-même au bon Noël.
 */
@Composable
fun YearlyDateField(
    date: LocalDate?,
    yearly: Boolean,
    onDateChange: (LocalDate?) -> Unit,
    onYearlyChange: (Boolean) -> Unit,
    defaultDate: LocalDate,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    androidx.compose.foundation.layout.Column(modifier) {
        DateField(date, onDateChange, defaultDate, enabled = enabled, yearly = yearly && date != null)
        if (date != null) {
            Row(
                Modifier.clickable(enabled = enabled) { onYearlyChange(!yearly) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                com.aktawind.monnoel.core.designsystem.component.MagicCheckbox(
                    checked = yearly,
                    onCheckedChange = if (enabled) onYearlyChange else null,
                )
                Text(stringResource(R.string.date_yearly))
            }
        }
    }
}
