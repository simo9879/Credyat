package app.debts.presentation

import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.lifecycle.ViewModel
import app.debts.data.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

private const val REFRESH_EVERY = 5 * 60_000L

private class Notice(val text: String, val undo: (() -> Unit)? = null)

/**
 * Turns the stored data into what the screens show, and what the user does into changes to the
 * data.
 */
class DebtsViewModel(
    private val repository: DebtsRepository,
    private val scope: CoroutineScope =
        CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
) : ViewModel(scope), AppActions {
    private var data by mutableStateOf(repository.data.value)
    private var selected by mutableStateOf<String?>(null)
    private var settingsOpen by mutableStateOf(false)
    private var form by mutableStateOf<Form?>(null)
    private var notice by mutableStateOf<Notice?>(null)
    private var query by mutableStateOf("")
    private var archivedShown by mutableStateOf(false)
    private var period by mutableStateOf<ClosedRange<LocalDate>?>(null)
    private var focusSearch by mutableStateOf(false)
    private var searching = false
    private var noticeTimer: Job? = null

    val app by derive {
        AppUiState(
            theme = data.prefs.theme,
            settingsOpen = settingsOpen,
            personOpen = selected != null,
            canGoBack = form != null || settingsOpen || selected != null,
            notice = notice?.let { NoticeUi(it.text, it.undo != null) },
        )
    }
    val people by derive { data.toPeople(period, query, focusSearch, archivedShown, selected) }
    val person by derive { data.toPerson(selected) }
    val settings by derive { data.toSettings() }
    val dialog by derive { form?.let { data.toDialog(it, entriesAddedBy(it)) } }

    init {
        scope.launch {
            repository.data.collect {
                data = it
                leaveDeletedPerson()
            }
        }
        scope.launch { repository.events.collect(::onEvent) }
        scope.launch {
            while (true) {
                delay(REFRESH_EVERY)
                refresh()
            }
        }
    }

    private fun <T> derive(calculation: () -> T) =
        derivedStateOf(structuralEqualityPolicy(), calculation)

    fun refresh() = repository.refresh()

    /** The person on screen may have just been deleted here, on another device, or by a restore. */
    private fun leaveDeletedPerson() {
        fun gone(id: String?) = id != null && data.ledger.people[id]?.deleted != false
        if (gone(selected)) selected = null
        if (gone(form?.personId)) form = null
    }

    private fun onEvent(event: DataEvent) =
        show(
            when (event) {
                is DataEvent.UnreadableFile -> "${event.name} could not be read. A copy was kept."
                DataEvent.DisconnectedLocally ->
                    "Disconnected here, but Google could not be reached."
                DataEvent.Restored -> "Restored from Google Drive"
            },
        )

    // Notices

    private fun show(text: String, undo: (() -> Unit)? = null) {
        notice = Notice(text, undo)
        noticeTimer?.cancel()
        noticeTimer = scope.launch {
            delay(if (undo != null) 8_000 else 5_000)
            notice = null
        }
    }

    override fun undo() {
        val action = notice?.undo
        noticeTimer?.cancel()
        notice = null
        action?.invoke()
    }

    // Navigation

    override fun back() {
        when {
            form != null -> form = null
            settingsOpen -> settingsOpen = false
            else -> selected = null
        }
    }

    override fun openPerson(id: String) {
        selected = id
    }

    override fun openSettings() {
        settingsOpen = true
    }

    /** Desktop shortcuts. Returns true if the key was used. */
    fun shortcut(key: Char): Boolean {
        if (form != null || settingsOpen || searching) return false
        when (key) {
            'n' -> addPerson()
            '/' -> if (people.hasPeople) focusSearch = true
            'g',
            'r' -> if (selected == null) return false else addRecord(gave = key == 'g')
            else -> return false
        }
        return true
    }

    // People

    override fun search(query: String) {
        this.query = query
    }

    override fun searchFocusChanged(focused: Boolean) {
        searching = focused
        if (focused) focusSearch = false
    }

    override fun toggleArchivedShown() {
        archivedShown = !archivedShown
    }

    override fun showPeriod(from: LocalDate, to: LocalDate) {
        period = from..to
    }

    override fun showAllTime() {
        period = null
    }

    override fun peopleClosed() {
        // The period stays, so you can look at one person after another within it.
        searching = false
        query = ""
        archivedShown = false
    }

    override fun addPerson() {
        form = Form.OfPerson(null)
    }

    // Person

    override fun editPerson() {
        val person = data.ledger.people[selected] ?: return
        form = Form.OfPerson(person.id, person.name, person.note)
    }

    override fun setArchived(archived: Boolean) {
        val person = data.ledger.people[selected] ?: return
        repository.setArchived(person.id, archived)
        if (archived) {
            selected = null
            show("${person.name} archived") {
                repository.setArchived(person.id, false)
                show("${person.name} restored to the list")
            }
        } else {
            show("${person.name} restored to the list")
        }
    }

    override fun askToDeletePerson() {
        form = Form.DeletePerson(selected ?: return)
    }

    override fun addRecord(gave: Boolean) {
        form = recordForm(selected ?: return, null, gave, data.today)
    }

    override fun editRecord(id: String) {
        val record = data.ledger.records[id] ?: return
        form = recordForm(record.personId, record, record.amount > 0, data.today)
    }

    override fun editCharge(id: String?) {
        form = chargeForm(selected ?: return, id?.let { data.ledger.charges[it] }, data.today)
    }

    // Settings

    override fun setTheme(theme: ThemeChoice) = repository.setTheme(theme)

    override fun connectDrive() = repository.connect()

    override fun disconnectDrive() = repository.disconnect()

    override fun askToRestore() {
        form = Form.Restore
    }

    /** After a failure this signs in again, which also covers an expired sign-in. */
    override fun syncNow() =
        if (data.sync is SyncState.Failed) repository.connect() else repository.sync()

    // Dialogs

    override fun changeName(name: String) {
        form =
            when (val f = form) {
                is Form.OfPerson -> f.copy(name = name)
                is Form.OfCharge -> f.copy(name = name)
                else -> f
            }
    }

    override fun changeNote(note: String) {
        form =
            when (val f = form) {
                is Form.OfPerson -> f.copy(note = note)
                is Form.OfRecord -> f.copy(note = note)
                else -> f
            }
    }

    override fun changeAmount(text: String) = editAmount { text }

    override fun typeAmount(key: Char) = editAmount { it + key }

    override fun eraseAmount() = editAmount { it.dropLast(1) }

    private fun editAmount(change: (String) -> String) {
        fun next(old: String) = cleanAmount(change(old)) ?: old
        form =
            when (val f = form) {
                is Form.OfPerson -> f.copy(amount = next(f.amount))
                is Form.OfRecord -> f.copy(amount = next(f.amount))
                is Form.OfCharge -> f.copy(amount = next(f.amount))
                else -> f
            }
    }

    override fun changeDirection(positive: Boolean) {
        form =
            when (val f = form) {
                is Form.OfPerson -> f.copy(owesMe = positive)
                is Form.OfRecord -> f.copy(gave = positive)
                is Form.OfCharge -> f.copy(owesMe = positive)
                else -> f
            }
    }

    override fun changeDate(date: LocalDate) {
        form =
            when (val f = form) {
                is Form.OfRecord -> f.copy(date = date)
                else -> f
            }
    }

    override fun changeDay(text: String) {
        if (text.length <= 2 && text.all { it in '0'..'9' }) editCharge { it.copy(day = text) }
    }

    override fun changeStart(date: LocalDate) = editCharge { it.copy(start = date) }

    override fun changeEnd(date: LocalDate?) = editCharge { it.copy(end = date) }

    override fun changePaused(paused: Boolean) = editCharge { it.copy(paused = paused) }

    private fun editCharge(change: (Form.OfCharge) -> Form.OfCharge) {
        form =
            when (val f = form) {
                is Form.OfCharge -> change(f)
                else -> f
            }
    }

    /** Null while the form cannot be saved. */
    private fun chargeFrom(form: Form.OfCharge): Charge? {
        val day = form.dayNumber
        if (day == null || form.signedAmount == 0L || form.endsTooEarly) return null
        return repository.draftCharge(
            form.personId,
            form.id,
            form.signedAmount,
            day,
            form.start,
            form.end,
            form.paused,
            form.name,
        )
    }

    private fun entriesAddedBy(form: Form): Int =
        (form as? Form.OfCharge)?.let(::chargeFrom)?.let(repository::entriesAddedBy) ?: 0

    override fun confirmDialog() {
        when (val f = form) {
            null -> return
            is Form.OfRecord -> {
                if (f.signedAmount == 0L) return
                repository.saveRecord(f.personId, f.id, f.signedAmount, f.date, f.note)
            }
            is Form.OfPerson -> {
                if (!f.valid) return
                val id = repository.savePerson(f.personId, f.name, f.note, f.startingBalance)
                if (f.personId == null) selected = id
            }
            is Form.OfCharge -> repository.saveCharge(chargeFrom(f) ?: return)
            is Form.DeletePerson -> {
                val name = data.ledger.people[f.personId]?.name.orEmpty()
                repository.deletePerson(f.personId)
                show("$name deleted")
            }
            Form.Restore -> repository.restore()
        }
        form = null
    }

    override fun deleteEdited() {
        when (val f = form) {
            is Form.OfRecord -> {
                val id = f.id ?: return
                repository.setRecordDeleted(id, true)
                show("Record deleted") { repository.setRecordDeleted(id, false) }
            }
            is Form.OfCharge -> {
                repository.deleteCharge(f.id ?: return)
                show("Monthly charge deleted. Past entries were kept.")
            }
            else -> return
        }
        form = null
    }

    override fun closeDialog() {
        form = null
    }
}
