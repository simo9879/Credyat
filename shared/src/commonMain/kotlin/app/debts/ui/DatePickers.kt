package app.debts.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.debts.data.formatDate
import kotlinx.datetime.LocalDate

private const val DAY = 86_400_000L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePick(
    initial: LocalDate,
    latest: LocalDate? = null,
    onClear: (() -> Unit)? = null,
    onClose: () -> Unit,
    onPick: (LocalDate) -> Unit,
) {
    val state =
        rememberDatePickerState(
            initialSelectedDateMillis = initial.toEpochDays() * DAY,
            selectableDates =
                object : SelectableDates {
                    override fun isSelectableDate(utcTimeMillis: Long) =
                        latest == null || utcTimeMillis <= latest.toEpochDays() * DAY
                },
        )
    DatePickerDialog(
        onClose,
        confirmButton = {
            TextButton(
                {
                    state.selectedDateMillis?.let { onPick(LocalDate.fromEpochDays(it / DAY)) }
                    onClose()
                },
            ) {
                Text("Choose date")
            }
        },
        dismissButton = {
            if (onClear != null)
                TextButton(
                    {
                        onClear()
                        onClose()
                    },
                ) {
                    Text("No end date")
                }
            TextButton(onClose) { Text("Cancel") }
        },
    ) {
        DatePicker(state)
    }
}

/** Picks a first and last day. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeriodPick(
    from: LocalDate?,
    to: LocalDate?,
    latest: LocalDate,
    onClose: () -> Unit,
    onPick: (LocalDate, LocalDate) -> Unit,
) {
    val state =
        rememberDateRangePickerState(
            initialSelectedStartDateMillis = from?.let { it.toEpochDays() * DAY },
            initialSelectedEndDateMillis = to?.let { it.toEpochDays() * DAY },
            initialDisplayedMonthMillis = (from ?: latest).toEpochDays() * DAY,
            yearRange = 2000..latest.year,
            selectableDates =
                object : SelectableDates {
                    override fun isSelectableDate(utcTimeMillis: Long) =
                        utcTimeMillis <= latest.toEpochDays() * DAY
                },
        )
    val first = state.selectedStartDateMillis
    val last = state.selectedEndDateMillis
    DatePickerDialog(
        onClose,
        confirmButton = {
            TextButton(
                {
                    if (first != null && last != null)
                        onPick(
                            LocalDate.fromEpochDays(first / DAY),
                            LocalDate.fromEpochDays(last / DAY),
                        )
                    onClose()
                },
                enabled = first != null && last != null,
            ) {
                Text("Show period")
            }
        },
        dismissButton = { TextButton(onClose) { Text("Cancel") } },
    ) {
        DateRangePicker(
            state,
            Modifier.weight(1f),
            title = {
                Text(
                    "Choose the first and last day",
                    Modifier.padding(start = 24.dp, top = 16.dp),
                    style = MaterialTheme.typography.labelMedium,
                )
            },
            headline = {
                fun text(millis: Long?, empty: String) =
                    millis?.let { formatDate(LocalDate.fromEpochDays(it / DAY)) } ?: empty
                Text(
                    "${text(first, "First day")} - ${text(last, "Last day")}",
                    Modifier.padding(start = 24.dp, bottom = 12.dp),
                    style = MaterialTheme.typography.titleMedium,
                )
            },
        )
    }
}
