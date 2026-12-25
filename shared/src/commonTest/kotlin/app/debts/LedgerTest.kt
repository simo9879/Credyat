package app.debts

import app.debts.data.*
import kotlin.test.*
import kotlinx.datetime.LocalDate

class LedgerTest {
    private val maya = Person("maya", "Maya", createdAt = 1, updatedAt = 1)

    private fun charge(day: Int, start: LocalDate, end: LocalDate? = null) =
        Charge("c", "maya", 12_000, day, start, end, updatedAt = 1)

    private fun dates(l: Ledger) = l.recordsOf("maya").map { it.date.toString() }

    @Test
    fun addsEveryMissedMonthOnce() {
        val l =
            Ledger()
                .with(maya)
                .with(charge(1, LocalDate(2026, 10, 15)))
                .withDueCharges(LocalDate(2027, 1, 1))
        assertEquals(listOf("2026-11-01", "2026-12-01", "2027-01-01"), dates(l))
        assertEquals(l, l.withDueCharges(LocalDate(2027, 1, 31)))
        assertEquals(36_000, l.balances()["maya"])
    }

    @Test
    fun shortMonthsUseTheirLastDay() {
        val l =
            Ledger()
                .with(maya)
                .with(charge(31, LocalDate(2028, 1, 31)))
                .withDueCharges(LocalDate(2028, 4, 30))
        assertEquals(listOf("2028-01-31", "2028-02-29", "2028-03-31", "2028-04-30"), dates(l))
    }

    @Test
    fun stopsAtEndDate() {
        val c = charge(5, LocalDate(2026, 1, 1), end = LocalDate(2026, 2, 5))
        assertEquals(
            2,
            dates(Ledger().with(maya).with(c).withDueCharges(LocalDate(2026, 12, 1))).size,
        )
        assertNull(c.nextDate(LocalDate(2026, 2, 5)))
    }

    @Test
    fun deletedMonthlyEntryStaysDeleted() {
        val today = LocalDate(2026, 11, 2)
        val l = Ledger().with(maya).with(charge(1, LocalDate(2026, 11, 1))).withDueCharges(today)
        val r = l.records.values.single()
        assertTrue(
            dates(l.with(r.copy(deleted = true, updatedAt = 9)).merge(l).withDueCharges(today))
                .isEmpty(),
        )
    }

    @Test
    fun twoDevicesMergeToTheSameResultWithoutDuplicates() {
        val base = Ledger().with(maya).with(charge(1, LocalDate(2026, 11, 1)))
        val today = LocalDate(2026, 11, 3)
        val phone =
            base
                .withDueCharges(today)
                .with(Record("a", "maya", 500, today, createdAt = 2, updatedAt = 2))
        val linux = base.withDueCharges(today).with(maya.copy(name = "Maya P", updatedAt = 3))
        assertEquals(phone.merge(linux), linux.merge(phone))
        val merged = phone.merge(linux)
        assertEquals(2, merged.recordsOf("maya").size)
        assertEquals("Maya P", merged.people["maya"]!!.name)
        assertEquals(12_500, merged.balances()["maya"])
    }

    @Test
    fun deletingAPersonErasesTheirContent() {
        val l =
            Ledger()
                .with(maya)
                .with(
                    Record(
                        "a",
                        "maya",
                        500,
                        LocalDate(2026, 1, 1),
                        "secret",
                        createdAt = 1,
                        updatedAt = 1,
                    ),
                )
        val gone = l.withoutPerson("maya", 5)
        assertTrue(gone.merge(l).people["maya"]!!.deleted)
        assertFalse("secret" in gone.toString() || "Maya" in gone.toString())
    }

    @Test
    fun amounts() {
        assertEquals("+1,248,500.00 MAD", formatAmount(124_850_000))
        assertEquals("-0.05 MAD", formatAmount(-5))
        assertEquals("0.00 MAD", formatAmount(0))
        assertEquals(1_250, parseAmount("12.5"))
        assertEquals(5, parseAmount(".05"))
        assertEquals("12.5", cleanAmount("12,5"))
        assertEquals("7", cleanAmount("07"))
        assertNull(cleanAmount("1.234"))
        assertNull(cleanAmount("abc"))
        assertEquals(
            listOf("1st", "2nd", "3rd", "11th", "22nd", "31st"),
            listOf(1, 2, 3, 11, 22, 31).map(::ordinal),
        )
    }
}
