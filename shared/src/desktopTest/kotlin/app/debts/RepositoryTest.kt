package app.debts

import app.debts.data.*
import java.io.File
import java.nio.file.Files
import kotlin.test.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate

class FakeDrive : Remote {
    val files = mutableMapOf<String, String>()
    var offline = false

    private fun check() {
        if (offline) throw OfflineException()
    }

    override suspend fun connect(): String {
        check()
        return "me@example.com"
    }

    override suspend fun readAll(): Map<String, String> {
        check()
        return files.toMap()
    }

    override suspend fun write(name: String, text: String) {
        check()
        files[name] = text
    }

    override suspend fun disconnect() = Unit
}

class RepositoryTest {
    private val scope = CoroutineScope(Dispatchers.Unconfined)
    private val drive = FakeDrive()
    private var date = LocalDate(2026, 12, 24)
    private var time = 1_000L

    private fun dir() = Files.createTempDirectory("debts").toFile()

    private fun device(dir: File = dir()) =
        DebtsRepository(FileStore(dir), drive, scope, { time++ }, { date })

    private val DebtsRepository.ledger
        get() = data.value.ledger

    private fun DebtsRepository.names() =
        ledger.people.values.filter { !it.deleted }.map { it.name }.toSet()

    @AfterTest fun stop() = scope.cancel()

    @Test
    fun dataSurvivesRestart() {
        val dir = dir()
        device(dir).savePerson(null, " Maya ", "", 5_000)
        val again = device(dir)
        assertEquals(setOf("Maya"), again.names())
        assertEquals(5_000, again.ledger.balances().values.single())
    }

    @Test
    fun unreadableFileIsKept() {
        val dir = dir()
        File(dir, "ledger.json").writeText("{broken")
        assertEquals(
            DataEvent.UnreadableFile("ledger.json"),
            runBlocking { device(dir).events.first() },
        )
        assertEquals("{broken", dir.listFiles()!!.single { "unreadable" in it.name }.readText())
    }

    @Test
    fun filesFromBeforeChargesHadNamesStillOpen() {
        val dir = dir()
        File(dir, "ledger.json")
            .writeText(
                """{"people":{"p":{"id":"p","name":"Maya","createdAt":1,"updatedAt":1}},"records":{},"charges":{"c":{"id":"c","personId":"p","amount":100,"day":1,"start":"2026-12-01","end":null,"paused":false,"activeFrom":"2026-12-01","updatedAt":1,"deleted":false}}}""",
            )
        val m = device(dir)
        assertEquals("", m.ledger.charges.values.single().name)
        assertEquals(1, m.ledger.recordsOf("p").size)
    }

    @Test
    fun phoneAndLinuxShareData() {
        val phone = device()
        val linux = device()
        phone.savePerson(null, "Maya", "")
        linux.savePerson(null, "Jonah", "")
        phone.connect()
        linux.connect()
        phone.sync()
        assertEquals(setOf("Maya", "Jonah"), phone.names())
        assertEquals(phone.ledger, linux.ledger)
        assertEquals(2, drive.files.size)
    }

    @Test
    fun offlineEditsArriveLater() {
        val phone = device()
        val linux = device()
        phone.connect()
        linux.connect()
        drive.offline = true
        phone.savePerson(null, "Maya", "")
        phone.sync()
        assertEquals(SyncState.Offline, phone.data.value.sync)
        drive.offline = false
        phone.sync()
        linux.sync()
        assertEquals(setOf("Maya"), linux.names())
    }

    @Test
    fun restoreBringsBackADevice() {
        val phone = device()
        phone.savePerson(null, "Maya", "")
        phone.connect()
        val fresh = device()
        fresh.connect()
        assertEquals(setOf("Maya"), fresh.names())
        fresh.restore()
        assertEquals(setOf("Maya"), fresh.names())
    }

    @Test
    fun pausedMonthsAreNotAddedLater() {
        val m = device()
        val id = m.savePerson(null, "Maya", "")
        fun save(paused: Boolean) =
            m.saveCharge(
                m.draftCharge(
                    id,
                    m.ledger.chargesOf(id).firstOrNull()?.id,
                    100,
                    1,
                    LocalDate(2026, 12, 1),
                    null,
                    paused,
                ),
            )
        save(false)
        assertEquals(1, m.ledger.recordsOf(id).size)
        save(true)
        date = LocalDate(2027, 3, 10)
        m.refresh()
        assertEquals(1, m.ledger.recordsOf(id).size)
        save(false)
        assertEquals(1, m.ledger.recordsOf(id).size)
        date = LocalDate(2027, 4, 1)
        m.refresh()
        assertEquals(2, m.ledger.recordsOf(id).size)
    }

    @Test
    fun archivedMonthsAreSkippedToo() {
        val m = device()
        val id = m.savePerson(null, "Maya", "")
        m.saveCharge(m.draftCharge(id, null, 100, 1, LocalDate(2026, 12, 1), null, false))
        m.setArchived(id, true)
        date = LocalDate(2027, 3, 10)
        m.refresh()
        m.setArchived(id, false)
        assertEquals(1, m.ledger.recordsOf(id).size)
    }

    @Test
    fun deletedRecordCanBeUndone() {
        val m = device()
        val id = m.savePerson(null, "Maya", "", 700)
        val record = m.ledger.recordsOf(id).single().id
        m.setRecordDeleted(record, true)
        assertTrue(m.ledger.recordsOf(id).isEmpty())
        m.setRecordDeleted(record, false)
        assertEquals(700, m.ledger.recordsOf(id).single().amount)
    }
}
