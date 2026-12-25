package app.debts.presentation

import app.debts.data.*
import kotlinx.datetime.LocalDate

/** The open dialog with what has been typed into it so far. */
internal sealed interface Form {
    /** Closes the form if this person is deleted on another device. */
    val personId: String?

    data class OfRecord(
        override val personId: String,
        val id: String?,
        val gave: Boolean,
        val amount: String,
        val date: LocalDate,
        val note: String,
    ) : Form {
        val signedAmount
            get() = signed(amount, gave)
    }

    data class OfPerson(
        override val personId: String?,
        val name: String = "",
        val note: String = "",
        val amount: String = "",
        val owesMe: Boolean = true,
    ) : Form {
        val startingBalance
            get() = signed(amount, owesMe)

        val valid
            get() = name.isNotBlank()
    }

    data class OfCharge(
        override val personId: String,
        val id: String?,
        val name: String,
        val amount: String,
        val owesMe: Boolean,
        val day: String,
        val start: LocalDate,
        val end: LocalDate?,
        val paused: Boolean,
    ) : Form {
        val signedAmount
            get() = signed(amount, owesMe)

        val dayNumber
            get() = day.toIntOrNull()?.takeIf { it in 1..31 }

        val endsTooEarly
            get() = end != null && end < start
    }

    data class DeletePerson(override val personId: String) : Form

    data object Restore : Form {
        override val personId = null
    }
}

private fun signed(amount: String, positive: Boolean) =
    parseAmount(amount) * if (positive) 1 else -1

internal fun recordForm(personId: String, record: Record?, gave: Boolean, today: LocalDate) =
    Form.OfRecord(
        personId,
        record?.id,
        gave,
        record?.let { plainAmount(it.amount) }.orEmpty(),
        record?.date ?: today,
        record?.note.orEmpty(),
    )

internal fun chargeForm(personId: String, charge: Charge?, today: LocalDate) =
    Form.OfCharge(
        personId,
        charge?.id,
        charge?.name.orEmpty(),
        charge?.let { plainAmount(it.amount) }.orEmpty(),
        (charge?.amount ?: 1) > 0,
        "${charge?.day ?: today.day}",
        charge?.start ?: today,
        charge?.end,
        charge?.paused ?: false,
    )

internal fun DebtsData.toDialog(form: Form, entriesAdded: Int): DialogUiState =
    when (form) {
        is Form.OfRecord -> {
            val current = ledger.balances()[form.personId] ?: 0
            val replaced = form.id?.let { ledger.records[it]?.amount } ?: 0
            DialogUiState.RecordForm(
                title =
                    "${if (form.id == null) "Add" else "Edit"} record · ${nameOf(form.personId)}",
                currentBalance = formatAmount(current),
                gave = form.gave,
                amount = form.amount,
                amountDisplay = formatTyped(form.amount),
                newBalance = amountUi(current - replaced + form.signedAmount),
                date = form.date,
                dateText = dateText(form.date, today),
                latestDate = today,
                note = form.note,
                chargeName =
                    form.id?.let { ledger.charges[ledger.records[it]?.chargeId]?.name }.orEmpty(),
                canDelete = form.id != null,
                canSave = form.signedAmount != 0L,
            )
        }
        is Form.OfPerson ->
            DialogUiState.PersonForm(
                form.personId == null,
                form.name,
                form.note,
                form.amount,
                form.owesMe,
                form.valid,
            )
        is Form.OfCharge -> {
            val day = form.dayNumber
            DialogUiState.ChargeForm(
                personName = nameOf(form.personId),
                name = form.name,
                amount = form.amount,
                owesMe = form.owesMe,
                day = form.day,
                dayHint =
                    when {
                        day == null -> "Enter a day from 1 to 31"
                        day > 28 ->
                            "Added on the ${ordinal(day)}, or on the last day of shorter months"
                        else -> "Added automatically on the ${ordinal(day)} of each month"
                    },
                dayValid = day != null,
                start = form.start,
                startText = formatDate(form.start),
                end = form.end,
                endText = form.end?.let(::formatDate) ?: "Ongoing",
                endsTooEarly = form.endsTooEarly,
                alreadyDue =
                    when (entriesAdded) {
                        0 -> null
                        1 -> "Saving adds 1 entry that is already due."
                        else -> "Saving adds $entriesAdded entries that are already due."
                    },
                paused = form.paused,
                canDelete = form.id != null,
                canSave = form.signedAmount != 0L && day != null && !form.endsTooEarly,
            )
        }
        is Form.DeletePerson -> {
            val name = nameOf(form.personId)
            val count = ledger.recordsOf(form.personId).size
            DialogUiState.DeletePerson(
                title = "Delete $name?",
                text =
                    "This permanently removes $name and their ${if (count == 1) "1 record" else "$count records"} from your notebook" +
                        if (prefs.connected) ", on all your devices." else ".",
            )
        }
        Form.Restore -> DialogUiState.ConfirmRestore
    }

private fun DebtsData.nameOf(personId: String) = ledger.people[personId]?.name.orEmpty()
