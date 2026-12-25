package app.debts.data

import kotlinx.datetime.LocalDate
import kotlinx.datetime.number
import kotlinx.serialization.Serializable

/**
 * Anything that syncs: the copy with the newest [updatedAt] wins, and deletions are kept as
 * markers.
 */
interface Entry {
    val id: String
    val updatedAt: Long
    val deleted: Boolean
}

@Serializable
data class Person(
    override val id: String,
    val name: String,
    val note: String = "",
    val archived: Boolean = false,
    val createdAt: Long,
    override val updatedAt: Long,
    override val deleted: Boolean = false,
) : Entry

/** [amount] is in centimes: positive means they owe me more, negative means I owe them more. */
@Serializable
data class Record(
    override val id: String,
    val personId: String,
    val amount: Long,
    val date: LocalDate,
    val note: String = "",
    val chargeId: String? = null,
    val createdAt: Long,
    override val updatedAt: Long,
    override val deleted: Boolean = false,
) : Entry

/** [activeFrom] moves forward when a pause ends, so the skipped months are never added later. */
@Serializable
data class Charge(
    override val id: String,
    val personId: String,
    val amount: Long,
    val day: Int,
    val start: LocalDate,
    val end: LocalDate? = null,
    val paused: Boolean = false,
    val activeFrom: LocalDate = start,
    val name: String = "",
    override val updatedAt: Long,
    override val deleted: Boolean = false,
) : Entry

@Serializable
data class Ledger(
    val people: Map<String, Person> = emptyMap(),
    val records: Map<String, Record> = emptyMap(),
    val charges: Map<String, Charge> = emptyMap(),
) {
    fun with(person: Person) = copy(people = people + (person.id to person))

    fun with(record: Record) = copy(records = records + (record.id to record))

    fun with(charge: Charge) = copy(charges = charges + (charge.id to charge))

    fun recordsOf(personId: String): List<Record> =
        records.values
            .filter { it.personId == personId && !it.deleted }
            .sortedWith(compareBy({ it.date }, { it.createdAt }, { it.id }))

    /** The record's own note, or else the name of the monthly charge that added it. */
    fun noteOf(record: Record): String =
        record.note.ifEmpty { charges[record.chargeId]?.name.orEmpty() }

    fun chargesOf(personId: String): List<Charge> =
        charges.values.filter { it.personId == personId && !it.deleted }.sortedBy { it.id }

    /**
     * Totals per person, counting only the records dated in [period] if there is one. People
     * without any are left out.
     */
    fun balances(period: ClosedRange<LocalDate>? = null): Map<String, Long> =
        records.values
            .filter { !it.deleted && (period == null || it.date in period) }
            .groupBy { it.personId }
            .mapValues { (_, list) -> list.sumOf { it.amount } }

    /** Blanks the content too, so deleted names and notes do not linger in Drive. */
    fun withoutPerson(id: String, now: Long): Ledger {
        val person = people[id] ?: return this
        return Ledger(
            people =
                people +
                    (id to
                        person.copy(
                            name = "",
                            note = "",
                            deleted = true,
                            updatedAt = after(person, now),
                        )),
            records =
                records.mapValues { (_, r) ->
                    if (r.personId == id)
                        r.copy(amount = 0, note = "", deleted = true, updatedAt = after(r, now))
                    else r
                },
            charges =
                charges.mapValues { (_, c) ->
                    if (c.personId == id)
                        c.copy(amount = 0, name = "", deleted = true, updatedAt = after(c, now))
                    else c
                },
        )
    }

    fun merge(other: Ledger) =
        Ledger(
            people = mergeEntries(people, other.people),
            records = mergeEntries(records, other.records),
            charges = mergeEntries(charges, other.charges),
        )

    /**
     * Adds every monthly entry that is due and missing. Ids are derived from the charge and month,
     * so two devices create the same entry, and one the user deleted is not added again. updatedAt
     * = 0 lets any user edit win over a regenerated copy.
     */
    fun withDueCharges(today: LocalDate): Ledger {
        val due =
            charges.values
                .filter { c ->
                    !c.deleted &&
                        !c.paused &&
                        people[c.personId].let { it != null && !it.deleted && !it.archived }
                }
                .flatMap { c ->
                    c.dates(until = today).map { date ->
                        Record(
                            id = "${c.id}-${date.year}-${date.month.number}",
                            personId = c.personId,
                            amount = c.amount,
                            date = date,
                            chargeId = c.id,
                            createdAt = 0,
                            updatedAt = 0,
                        )
                    }
                }
                .filter { it.id !in records }
        return if (due.isEmpty()) this else copy(records = records + due.associateBy { it.id })
    }
}

/** Never goes backwards, even if this device's clock is behind the one that made the last edit. */
fun after(entry: Entry?, now: Long): Long = maxOf(now, (entry?.updatedAt ?: 0) + 1)

private fun <T : Entry> mergeEntries(a: Map<String, T>, b: Map<String, T>): Map<String, T> {
    val result = a.toMutableMap()
    for ((id, theirs) in b) {
        val mine = result[id]
        if (mine == null || newer(theirs, mine)) result[id] = theirs
    }
    return result
}

// The text comparison only settles exact ties, so every device picks the same copy.
private fun newer(a: Entry, b: Entry) =
    if (a.updatedAt != b.updatedAt) a.updatedAt > b.updatedAt else a.toString() > b.toString()

private fun daysIn(year: Int, month: Int) =
    when (month) {
        2 -> if (year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)) 29 else 28
        4,
        6,
        9,
        11 -> 30
        else -> 31
    }

/** Every date the charge falls on. Day 31 becomes the last day in shorter months. */
private fun Charge.allDates(): Sequence<LocalDate> {
    val from = maxOf(start, activeFrom)
    return generateSequence(from.year * 12 + from.month.number - 1) { it + 1 }
        .map { m ->
            val year = m / 12
            val month = m % 12 + 1
            LocalDate(year, month, day.coerceIn(1, daysIn(year, month)))
        }
        .filter { it >= from }
        .takeWhile { end == null || it <= end }
}

fun Charge.dates(until: LocalDate): List<LocalDate> = allDates().takeWhile { it <= until }.toList()

fun Charge.nextDate(today: LocalDate): LocalDate? = allDates().firstOrNull { it > today }
