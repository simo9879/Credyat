package app.debts.presentation

import app.debts.data.*
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

internal fun amountUi(amount: Long) =
    AmountUi(
        formatAmount(amount),
        if (amount > 0) Direction.OwesMe else if (amount < 0) Direction.IOwe else Direction.Settled,
    )

internal fun dateText(date: LocalDate, today: LocalDate) =
    if (date == today) "Today" else formatDate(date)

private fun periodText(period: ClosedRange<LocalDate>): String {
    val from = formatDate(period.start)
    return if (period.start == period.endInclusive) from
    else "$from - ${formatDate(period.endInclusive)}"
}

private fun DebtsData.syncStatus() =
    when (sync) {
        SyncState.Syncing -> SyncStatus.Syncing
        SyncState.Offline -> SyncStatus.Offline
        is SyncState.Failed -> SyncStatus.Failed
        SyncState.Idle -> if (prefs.connected) SyncStatus.Synced else SyncStatus.NotConnected
    }

internal fun DebtsData.toPeople(
    period: ClosedRange<LocalDate>?,
    query: String,
    focusSearch: Boolean,
    archivedShown: Boolean,
    selected: String?,
): PeopleUiState {
    val balances = ledger.balances(period)
    val withCharge =
        ledger.charges.values.filter { !it.deleted && !it.paused }.map { it.personId }.toSet()
    val everyone = ledger.people.values.filter { !it.deleted }.sortedBy { it.name.lowercase() }
    val (archived, active) =
        everyone.filter { period == null || it.id in balances }.partition { it.archived }
    val totals = active.map { balances[it.id] ?: 0 }
    val wanted = query.trim()
    fun rows(people: List<Person>) =
        people
            .filter { it.name.contains(wanted, ignoreCase = true) }
            .map {
                PersonRowUi(
                    it.id,
                    it.name,
                    amountUi(balances[it.id] ?: 0),
                    !it.archived && it.id in withCharge,
                    it.id == selected,
                )
            }
    return PeopleUiState(
        period = period?.let { PeriodUi(it.start, it.endInclusive, periodText(it)) },
        latestDate = today,
        owedToMe = formatAmount(totals.filter { it > 0 }.sum()),
        iOwe = formatAmount(totals.filter { it < 0 }.sum()),
        sync = if (prefs.connected) syncStatus() else null,
        hasPeople = everyone.isNotEmpty(),
        query = query,
        focusSearch = focusSearch,
        people = rows(active),
        noPeopleText =
            when {
                wanted.isNotEmpty() -> "No one matches \"$wanted\"."
                period != null -> "No records in this period."
                else -> "Everyone is archived."
            },
        archivedCount = archived.size,
        archivedShown = archivedShown,
        archived = if (archivedShown) rows(archived) else emptyList(),
    )
}

internal fun DebtsData.toPerson(id: String?): PersonUiState? {
    val person = ledger.people[id]?.takeIf { !it.deleted } ?: return null
    var balance = 0L
    val history =
        ledger
            .recordsOf(person.id)
            .map {
                balance += it.amount
                RecordUi(
                    it.id,
                    dateText(it.date, today),
                    ledger.noteOf(it),
                    it.chargeId != null,
                    amountUi(it.amount),
                    formatAmount(balance),
                )
            }
            .reversed()
    return PersonUiState(
        person.id,
        person.name,
        person.note,
        person.archived,
        amountUi(balance),
        ledger.chargesOf(person.id).map { it.toUi(person.archived, today) },
        history,
    )
}

private fun Charge.toUi(archived: Boolean, today: LocalDate): ChargeUi {
    val next = nextDate(today)
    val stopped = paused || archived
    val status = if (stopped) "Paused" else if (next == null) "Ended" else "Active"
    val amount = amountUi(amount)
    return ChargeUi(
        id = id,
        name = name,
        amount = "${amount.text} · ${amount.direction.label}",
        schedule =
            "${ordinal(day)} of month · " +
                if (!stopped && next != null) "Next: ${formatDate(next)}" else status,
        status = status,
        running = !stopped && next != null,
    )
}

internal fun DebtsData.toSettings(): SettingsUiState {
    val status = syncStatus()
    val connected = prefs.connected
    return SettingsUiState(
        theme = prefs.theme,
        connected = connected,
        status = status,
        title =
            when (status) {
                SyncStatus.Failed -> if (connected) "Sync failed" else "Could not connect"
                SyncStatus.Syncing ->
                    if (connected) "Syncing with Google Drive..."
                    else "Waiting for Google sign-in..."
                SyncStatus.Offline -> "Offline"
                SyncStatus.Synced -> "Google Drive connected"
                SyncStatus.NotConnected -> "Google Drive not connected"
            },
        detail =
            when {
                sync is SyncState.Failed ->
                    sync.reason ?: "Google Drive returned an error. Your local data is safe."
                status == SyncStatus.Offline ->
                    "Your changes are saved here and will sync when you are back online."
                connected -> prefs.email
                else -> "Connect Google Drive to sync and restore between phone and desktop."
            },
        lastSynced = prefs.lastSynced.takeIf { it > 0 }?.let { "Last synced: ${timeText(it)}" },
    )
}

private fun DebtsData.timeText(millis: Long): String {
    val t = Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.currentSystemDefault())
    return "${dateText(t.date, today)}, ${t.hour.toString().padStart(2, '0')}:${t.minute.toString().padStart(2, '0')}"
}
