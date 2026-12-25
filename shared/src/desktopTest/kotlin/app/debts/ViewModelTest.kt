package app.debts

import app.debts.data.*
import app.debts.presentation.*
import java.nio.file.Files
import kotlin.test.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.datetime.LocalDate

class ViewModelTest {
    private val scope = CoroutineScope(Dispatchers.Unconfined)
    private val drive = FakeDrive()
    private var time = 1_000L
    private val repository = repository()
    private val vm = DebtsViewModel(repository, scope)

    private fun repository() =
        DebtsRepository(
            FileStore(Files.createTempDirectory("debts").toFile()),
            drive,
            scope,
            { time++ },
            { LocalDate(2026, 12, 24) },
        )

    private fun addPerson(name: String, amount: String = "", owesMe: Boolean = true) {
        vm.addPerson()
        vm.changeName(name)
        vm.changeAmount(amount)
        vm.changeDirection(owesMe)
        vm.confirmDialog()
    }

    private inline fun <reified T : DialogUiState> dialog() = assertIs<T>(vm.dialog)

    @AfterTest fun stop() = scope.cancel()

    @Test
    fun addingAPersonOpensThem() {
        vm.addPerson()
        vm.confirmDialog()
        assertFalse(dialog<DialogUiState.PersonForm>().canSave)
        vm.closeDialog()
        addPerson("Maya", "50", owesMe = false)
        assertNull(vm.dialog)
        assertEquals("Maya", vm.person!!.name)
        assertEquals(AmountUi("-50.00 MAD", Direction.IOwe), vm.person!!.balance)
        assertEquals("-50.00 MAD", vm.people.iOwe)
    }

    @Test
    fun recordFormShowsTheNewBalance() {
        addPerson("Maya", "50")
        vm.addRecord(gave = false)
        assertFalse(dialog<DialogUiState.RecordForm>().canSave)
        "12.505".forEach(vm::typeAmount)
        assertEquals("12.50", dialog<DialogUiState.RecordForm>().amount)
        vm.eraseAmount()
        assertEquals("+37.50 MAD", dialog<DialogUiState.RecordForm>().newBalance.text)
        vm.confirmDialog()
        assertEquals("+37.50 MAD", vm.person!!.balance.text)

        // Editing replaces the old amount instead of adding to it.
        vm.editRecord(vm.person!!.history.first().id)
        vm.changeAmount("20")
        assertEquals("+30.00 MAD", dialog<DialogUiState.RecordForm>().newBalance.text)
        vm.confirmDialog()
        assertEquals(
            listOf("+30.00 MAD", "+50.00 MAD"),
            vm.person!!.history.map { it.balanceAfter },
        )
    }

    @Test
    fun chargeFormChecksItsInput() {
        addPerson("Maya")
        vm.editCharge(null)
        vm.changeAmount("100")
        vm.changeDay("1")
        vm.changeStart(LocalDate(2026, 11, 1))
        assertEquals(
            "Saving adds 2 entries that are already due.",
            dialog<DialogUiState.ChargeForm>().alreadyDue,
        )
        vm.changeDay("45")
        assertFalse(dialog<DialogUiState.ChargeForm>().canSave)
        vm.changeDay("1")
        vm.changeEnd(LocalDate(2026, 10, 1))
        vm.confirmDialog()
        assertTrue(dialog<DialogUiState.ChargeForm>().endsTooEarly)
        vm.changeEnd(null)
        vm.confirmDialog()
        assertNull(vm.dialog)
        assertEquals("+200.00 MAD", vm.person!!.balance.text)
        assertEquals("1st of month · Next: 01 Jan 2027", vm.person!!.charges.single().schedule)

        vm.editCharge(vm.person!!.charges.single().id)
        vm.deleteEdited()
        assertTrue(vm.person!!.charges.isEmpty())
        assertEquals(2, vm.person!!.history.size)
    }

    @Test
    fun chargeNameLabelsItsEntries() {
        addPerson("Maya")
        vm.editCharge(null)
        vm.changeAmount("100")
        vm.changeDay("1")
        vm.changeStart(LocalDate(2026, 11, 1))
        vm.confirmDialog()
        val id = vm.person!!.charges.single().id
        assertEquals(listOf("", ""), vm.person!!.history.map { it.note })

        // Naming it later also names the entries it already added.
        vm.editCharge(id)
        vm.changeName(" Rent ")
        vm.confirmDialog()
        assertEquals("Rent", vm.person!!.charges.single().name)
        assertEquals(listOf("Rent", "Rent"), vm.person!!.history.map { it.note })

        // A note on one entry replaces the name there only, and the name outlives the charge.
        vm.editRecord(vm.person!!.history.first().id)
        assertEquals(
            "Rent" to "",
            dialog<DialogUiState.RecordForm>().let { it.chargeName to it.note },
        )
        vm.changeNote("Paid late")
        vm.confirmDialog()
        vm.editCharge(id)
        assertEquals("Rent", dialog<DialogUiState.ChargeForm>().name)
        vm.deleteEdited()
        assertEquals(listOf("Paid late", "Rent"), vm.person!!.history.map { it.note })

        repository.deletePerson(vm.person!!.id)
        assertFalse("Rent" in repository.data.value.ledger.toString())
    }

    @Test
    fun aPersonCanHaveSeveralCharges() {
        addPerson("Maya")
        fun add(name: String, amount: String, owesMe: Boolean) {
            vm.editCharge(null)
            vm.changeName(name)
            vm.changeAmount(amount)
            vm.changeDirection(owesMe)
            vm.changeDay("1")
            vm.changeStart(LocalDate(2026, 12, 1))
            vm.confirmDialog()
        }
        add("Rent", "100", true)
        add("Internet", "30", false)
        assertEquals(setOf("Rent", "Internet"), vm.person!!.charges.map { it.name }.toSet())
        assertEquals("+70.00 MAD", vm.person!!.balance.text)

        vm.editCharge(vm.person!!.charges.single { it.name == "Rent" }.id)
        vm.deleteEdited()
        assertEquals("Internet", vm.person!!.charges.single().name)
        assertEquals(setOf("Rent", "Internet"), vm.person!!.history.map { it.note }.toSet())
    }

    @Test
    fun deletedRecordCanBeUndone() {
        addPerson("Maya", "7")
        vm.editRecord(vm.person!!.history.single().id)
        vm.deleteEdited()
        assertTrue(vm.person!!.history.isEmpty())
        assertTrue(vm.app.notice!!.canUndo)
        vm.undo()
        assertEquals("+7.00 MAD", vm.person!!.balance.text)
        assertNull(vm.app.notice)
    }

    @Test
    fun archivingCanBeUndone() {
        addPerson("Maya", "7")
        addPerson("Jonah")
        vm.openPerson(vm.people.people.single { it.name == "Maya" }.id)
        vm.setArchived(true)
        assertNull(vm.person)
        assertEquals("0.00 MAD", vm.people.owedToMe)
        assertEquals(1, vm.people.archivedCount)
        assertTrue(vm.people.archived.isEmpty())
        vm.toggleArchivedShown()
        assertEquals("Maya", vm.people.archived.single().name)
        vm.undo()
        assertEquals(listOf("Jonah", "Maya"), vm.people.people.map { it.name })
    }

    @Test
    fun periodLimitsAmountsAndPeople() {
        fun record(amount: Long, date: LocalDate, id: String) =
            repository.saveRecord(id, null, amount, date, "")
        val maya = repository.savePerson(null, "Maya", "")
        val jonah = repository.savePerson(null, "Jonah", "")
        val omar = repository.savePerson(null, "Omar", "")
        record(1_000, LocalDate(2026, 10, 31), maya)
        record(2_000, LocalDate(2026, 11, 1), maya)
        record(-500, LocalDate(2026, 11, 30), maya)
        record(-700, LocalDate(2026, 11, 15), jonah)
        record(9_000, LocalDate(2026, 12, 1), omar)
        vm.showPeriod(LocalDate(2026, 11, 1), LocalDate(2026, 11, 30))
        assertEquals(
            listOf("Jonah" to "-7.00 MAD", "Maya" to "+15.00 MAD"),
            vm.people.people.map { it.name to it.balance.text },
        )
        assertEquals("+15.00 MAD" to "-7.00 MAD", vm.people.owedToMe to vm.people.iOwe)
        assertEquals("01 Nov 2026 - 30 Nov 2026", vm.people.period!!.text)

        // Opening a person keeps the period, and still shows their full balance.
        vm.openPerson(maya)
        vm.peopleClosed()
        assertEquals("+25.00 MAD", vm.person!!.balance.text)
        assertNotNull(vm.people.period)

        vm.showPeriod(LocalDate(2025, 1, 1), LocalDate(2025, 1, 1))
        assertEquals("01 Jan 2025", vm.people.period!!.text)
        assertEquals("No records in this period.", vm.people.noPeopleText)
        assertTrue(vm.people.hasPeople)
        vm.showAllTime()
        assertEquals("+115.00 MAD" to "-7.00 MAD", vm.people.owedToMe to vm.people.iOwe)
    }

    @Test
    fun searchFiltersByName() {
        addPerson("Maya")
        addPerson("Jonah")
        vm.search(" MAY ")
        assertEquals(listOf("Maya"), vm.people.people.map { it.name })
        vm.search("x")
        assertEquals("No one matches \"x\".", vm.people.noPeopleText)
        vm.peopleClosed()
        assertEquals(2, vm.people.people.size)
    }

    @Test
    fun backClosesOneThingAtATime() {
        addPerson("Maya")
        vm.openSettings()
        vm.askToRestore()
        vm.back()
        assertNull(vm.dialog)
        assertTrue(vm.app.settingsOpen)
        vm.back()
        assertFalse(vm.app.settingsOpen)
        assertTrue(vm.app.personOpen)
        vm.back()
        assertFalse(vm.app.canGoBack)
    }

    @Test
    fun shortcutsAreOffWhileTyping() {
        assertFalse(vm.shortcut('g'))
        assertTrue(vm.shortcut('n'))
        assertFalse(vm.shortcut('n'))
        vm.closeDialog()
        addPerson("Maya")
        assertTrue(vm.shortcut('/'))
        assertTrue(vm.people.focusSearch)
        vm.searchFocusChanged(true)
        assertFalse(vm.people.focusSearch)
        assertFalse(vm.shortcut('g'))
        vm.searchFocusChanged(false)
        assertTrue(vm.shortcut('r'))
        assertFalse(dialog<DialogUiState.RecordForm>().gave)
    }

    @Test
    fun personDeletedOnAnotherDeviceIsClosed() {
        addPerson("Maya")
        vm.connectDrive()
        val other = repository()
        other.connect()
        vm.addRecord(gave = true)
        other.deletePerson(vm.people.people.single().id)
        other.sync()
        vm.syncNow()
        assertNull(vm.person)
        assertNull(vm.dialog)
        assertFalse(vm.app.personOpen)
    }

    @Test
    fun settingsFollowTheSync() {
        assertEquals(SyncStatus.NotConnected, vm.settings.status)
        assertNull(vm.people.sync)
        vm.connectDrive()
        assertEquals(
            "Google Drive connected" to "me@example.com",
            vm.settings.title to vm.settings.detail,
        )
        drive.offline = true
        vm.syncNow()
        assertEquals(SyncStatus.Offline, vm.people.sync)
        drive.offline = false
        vm.syncNow()
        assertEquals(SyncStatus.Synced, vm.settings.status)
        vm.disconnectDrive()
        assertFalse(vm.settings.connected)
        assertNull(vm.settings.lastSynced)
    }
}
