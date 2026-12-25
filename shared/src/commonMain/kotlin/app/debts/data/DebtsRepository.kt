package app.debts.data

import kotlin.time.Clock
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlinx.serialization.json.Json

sealed interface SyncState {
    data object Idle : SyncState

    data object Syncing : SyncState

    data object Offline : SyncState

    /** [reason] is null when Google Drive gave no useful explanation. */
    data class Failed(val reason: String?) : SyncState
}

data class DebtsData(
    val ledger: Ledger,
    val prefs: Prefs,
    val today: LocalDate,
    val sync: SyncState = SyncState.Idle,
)

/** Things that happen in the background and are worth telling the user about. */
sealed interface DataEvent {
    data class UnreadableFile(val name: String) : DataEvent

    data object DisconnectedLocally : DataEvent

    data object Restored : DataEvent
}

private const val LEDGER = "ledger.json"
private const val PREFS = "prefs.json"
private const val REMOTE_PREFIX = "ledger-"

@OptIn(ExperimentalUuidApi::class) private fun newId() = Uuid.random().toHexString()

/** Stores the ledger and keeps it in sync with Drive. Must only be used from the main thread. */
class DebtsRepository(
    private val files: LocalFiles,
    private val remote: Remote,
    private val scope: CoroutineScope,
    private val clock: () -> Long = { Clock.System.now().toEpochMilliseconds() },
    private val currentDate: () -> LocalDate = {
        Clock.System.todayIn(TimeZone.currentSystemDefault())
    },
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    // Buffered, because a file can turn out to be unreadable before anyone is listening.
    private val eventChannel = Channel<DataEvent>(Channel.UNLIMITED)
    val events: Flow<DataEvent> = eventChannel.receiveAsFlow()

    private val state =
        MutableStateFlow(
            DebtsData(
                prefs = load<Prefs>(PREFS) ?: Prefs(deviceId = newId()),
                ledger = load<Ledger>(LEDGER) ?: Ledger(),
                today = currentDate(),
            ),
        )
    val data: StateFlow<DebtsData> = state.asStateFlow()

    private val ledger
        get() = state.value.ledger

    private val prefs
        get() = state.value.prefs

    private val today
        get() = state.value.today

    private var pendingSync: Job? = null
    private var running: Job? = null

    init {
        files.write(PREFS, json.encodeToString(prefs))
        refresh()
    }

    private inline fun <reified T> load(name: String): T? {
        val text = files.read(name) ?: return null
        return try {
            json.decodeFromString<T>(text)
        } catch (e: IllegalArgumentException) {
            files.setAside(name)
            eventChannel.trySend(DataEvent.UnreadableFile(name))
            null
        }
    }

    /**
     * Adds due charges and syncs. Called on start, when the app is reopened, and every few minutes.
     */
    fun refresh() {
        state.update { it.copy(today = currentDate()) }
        save(ledger.withDueCharges(today), syncAfter = false)
        sync()
    }

    private fun save(new: Ledger, syncAfter: Boolean = true) {
        if (new == ledger) return
        files.write(LEDGER, json.encodeToString(new))
        state.update { it.copy(ledger = new) }
        if (syncAfter) {
            pendingSync?.cancel()
            pendingSync = scope.launch {
                delay(2_000)
                sync()
            }
        }
    }

    private fun savePrefs(new: Prefs) {
        files.write(PREFS, json.encodeToString(new))
        state.update { it.copy(prefs = new) }
    }

    fun setTheme(theme: ThemeChoice) = savePrefs(prefs.copy(theme = theme))

    /** Adds a person, or updates the one with [id]. Returns the id. */
    fun savePerson(id: String?, name: String, note: String, startingBalance: Long = 0): String {
        val now = clock()
        val current = id?.let { ledger.people[it] }
        val person =
            current?.copy(name = name.trim(), note = note.trim(), updatedAt = after(current, now))
                ?: Person(newId(), name.trim(), note.trim(), createdAt = now, updatedAt = now)
        var next = ledger.with(person)
        if (startingBalance != 0L) {
            next =
                next.with(
                    Record(
                        newId(),
                        person.id,
                        startingBalance,
                        today,
                        "Starting balance",
                        createdAt = now,
                        updatedAt = now,
                    ),
                )
        }
        save(next)
        return person.id
    }

    fun setArchived(personId: String, archived: Boolean) {
        val person = ledger.people[personId] ?: return
        val now = clock()
        var next = ledger.with(person.copy(archived = archived, updatedAt = after(person, now)))
        // Months spent archived are skipped, the same as a pause.
        if (!archived)
            ledger.chargesOf(personId).forEach {
                next =
                    next.with(
                        it.copy(activeFrom = maxOf(today, it.start), updatedAt = after(it, now)),
                    )
            }
        save(next.withDueCharges(today))
    }

    fun deletePerson(personId: String) = save(ledger.withoutPerson(personId, clock()))

    /** Adds a record, or updates the one with [id]. */
    fun saveRecord(personId: String, id: String?, amount: Long, date: LocalDate, note: String) {
        val now = clock()
        val current = id?.let { ledger.records[it] }
        save(
            ledger.with(
                current?.copy(
                    amount = amount,
                    date = date,
                    note = note.trim(),
                    updatedAt = after(current, now),
                )
                    ?: Record(
                        newId(),
                        personId,
                        amount,
                        date,
                        note.trim(),
                        createdAt = now,
                        updatedAt = now,
                    ),
            ),
        )
    }

    /** Deletes a record or brings it back. Does nothing once its person has been deleted. */
    fun setRecordDeleted(id: String, deleted: Boolean) {
        val current = ledger.records[id] ?: return
        if (ledger.people[current.personId]?.deleted != false) return
        save(ledger.with(current.copy(deleted = deleted, updatedAt = after(current, clock()))))
    }

    /** The charge as it would be saved. Also used to preview how many entries saving adds. */
    fun draftCharge(
        personId: String,
        id: String?,
        amount: Long,
        day: Int,
        start: LocalDate,
        end: LocalDate?,
        paused: Boolean,
        name: String = "",
    ): Charge {
        val current =
            id?.let { ledger.charges[it] }
                ?: return Charge(
                    newId(),
                    personId,
                    amount,
                    day,
                    start,
                    end,
                    paused,
                    name = name.trim(),
                    updatedAt = clock(),
                )
        val activeFrom =
            when {
                current.start != start -> start
                current.paused && !paused -> maxOf(today, start)
                else -> current.activeFrom
            }
        return current.copy(
            amount = amount,
            day = day,
            start = start,
            end = end,
            paused = paused,
            activeFrom = activeFrom,
            name = name.trim(),
            updatedAt = after(current, clock()),
        )
    }

    fun entriesAddedBy(charge: Charge): Int =
        ledger.with(charge).withDueCharges(today).records.size - ledger.records.size

    fun saveCharge(charge: Charge) = save(ledger.with(charge).withDueCharges(today))

    fun deleteCharge(id: String) {
        val charge = ledger.charges[id] ?: return
        save(ledger.with(charge.copy(deleted = true, updatedAt = after(charge, clock()))))
    }

    fun connect() = runSync {
        val email = remote.connect()
        savePrefs(prefs.copy(connected = true, email = email))
        exchange()
    }

    fun sync() {
        if (prefs.connected) runSync { exchange() }
    }

    fun disconnect() {
        scope.launch {
            running?.cancel()
            pendingSync?.cancel()
            try {
                remote.disconnect()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                eventChannel.trySend(DataEvent.DisconnectedLocally)
            }
            savePrefs(prefs.copy(connected = false, email = "", lastSynced = 0))
            state.update { it.copy(sync = SyncState.Idle) }
        }
    }

    /** Replaces what is on this device with the copy in Drive. */
    fun restore() = runSync {
        val copies = readRemote()
        if (copies.isEmpty()) throw SignInException("There is no copy in Google Drive yet.")
        save(copies.values.reduce(Ledger::merge).withDueCharges(today), syncAfter = false)
        exchange()
        eventChannel.trySend(DataEvent.Restored)
    }

    private fun runSync(block: suspend () -> Unit) {
        if (running?.isActive == true) {
            // Try again once the current run is done, so a late edit is not left behind.
            pendingSync?.cancel()
            pendingSync = scope.launch {
                running?.join()
                runSync(block)
            }
            return
        }
        running = scope.launch {
            state.update { it.copy(sync = SyncState.Syncing) }
            val result =
                try {
                    block()
                    SyncState.Idle
                } catch (e: CancellationException) {
                    throw e
                } catch (e: OfflineException) {
                    SyncState.Offline
                } catch (e: SignInException) {
                    SyncState.Failed(e.message)
                } catch (e: Exception) {
                    SyncState.Failed(null)
                }
            state.update { it.copy(sync = result) }
        }
    }

    private suspend fun readRemote(): Map<String, Ledger> =
        remote
            .readAll()
            .filterKeys { it.startsWith(REMOTE_PREFIX) }
            .mapValues { json.decodeFromString<Ledger>(it.value) }

    /** Each device writes only its own file, so two devices can never overwrite each other. */
    private suspend fun exchange() {
        val mine = "$REMOTE_PREFIX${prefs.deviceId}.json"
        val copies = readRemote()
        save(copies.values.fold(ledger, Ledger::merge).withDueCharges(today), syncAfter = false)
        val outgoing = ledger
        if (copies[mine] != outgoing) remote.write(mine, json.encodeToString(outgoing))
        savePrefs(prefs.copy(lastSynced = clock()))
    }
}
