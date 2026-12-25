package app.debts.presentation

import app.debts.data.ThemeChoice
import kotlinx.datetime.LocalDate

// Everything the screens draw. Amounts and dates are already formatted.

enum class Direction(val label: String) {
    OwesMe("Owes me"),
    IOwe("I owe"),
    Settled("Settled"),
}

data class AmountUi(val text: String, val direction: Direction)

data class AppUiState(
    val theme: ThemeChoice,
    val settingsOpen: Boolean,
    val personOpen: Boolean,
    val canGoBack: Boolean,
    val notice: NoticeUi?,
)

data class NoticeUi(val text: String, val canUndo: Boolean)

enum class SyncStatus {
    NotConnected,
    Synced,
    Syncing,
    Offline,
    Failed,
}

data class PeriodUi(val from: LocalDate, val to: LocalDate, val text: String)

data class PeopleUiState(
    /**
     * When set, all amounts count only records in this period, and people without any are hidden.
     */
    val period: PeriodUi?,
    val latestDate: LocalDate,
    val owedToMe: String,
    val iOwe: String,
    /** Null until Google Drive is connected. */
    val sync: SyncStatus?,
    val hasPeople: Boolean,
    val query: String,
    val focusSearch: Boolean,
    val people: List<PersonRowUi>,
    val noPeopleText: String,
    val archivedCount: Int,
    val archivedShown: Boolean,
    val archived: List<PersonRowUi>,
)

data class PersonRowUi(
    val id: String,
    val name: String,
    val balance: AmountUi,
    val hasCharge: Boolean,
    val selected: Boolean,
)

data class PersonUiState(
    val id: String,
    val name: String,
    val note: String,
    val archived: Boolean,
    val balance: AmountUi,
    val charges: List<ChargeUi>,
    val history: List<RecordUi>,
)

data class ChargeUi(
    val id: String,
    val name: String,
    val amount: String,
    val schedule: String,
    val status: String,
    val running: Boolean,
)

data class RecordUi(
    val id: String,
    val date: String,
    val note: String,
    val auto: Boolean,
    val amount: AmountUi,
    val balanceAfter: String,
)

data class SettingsUiState(
    val theme: ThemeChoice,
    val connected: Boolean,
    val status: SyncStatus,
    val title: String,
    val detail: String,
    val lastSynced: String?,
)

sealed interface DialogUiState {
    data class RecordForm(
        val title: String,
        val currentBalance: String,
        val gave: Boolean,
        val amount: String,
        /** [amount] with thousands separators, for the phone's large display. */
        val amountDisplay: String,
        val newBalance: AmountUi,
        val date: LocalDate,
        val dateText: String,
        val latestDate: LocalDate,
        val note: String,
        /** Shown in place of an empty note on entries added by a named monthly charge. */
        val chargeName: String,
        val canDelete: Boolean,
        val canSave: Boolean,
    ) : DialogUiState

    data class PersonForm(
        val isNew: Boolean,
        val name: String,
        val note: String,
        val amount: String,
        val owesMe: Boolean,
        val canSave: Boolean,
    ) : DialogUiState

    data class ChargeForm(
        val personName: String,
        val name: String,
        val amount: String,
        val owesMe: Boolean,
        val day: String,
        val dayHint: String,
        val dayValid: Boolean,
        val start: LocalDate,
        val startText: String,
        val end: LocalDate?,
        val endText: String,
        val endsTooEarly: Boolean,
        val alreadyDue: String?,
        val paused: Boolean,
        val canDelete: Boolean,
        val canSave: Boolean,
    ) : DialogUiState

    data class DeletePerson(val title: String, val text: String) : DialogUiState

    data object ConfirmRestore : DialogUiState
}
