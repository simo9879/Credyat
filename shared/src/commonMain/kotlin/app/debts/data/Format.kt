package app.debts.data

import kotlin.math.abs
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number

const val CURRENCY = "MAD"

private val months =
    listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

private fun group(digits: String) = digits.reversed().chunked(3).joinToString(",").reversed()

fun plainAmount(amount: Long): String {
    val v = abs(amount)
    return "${v / 100}.${(v % 100).toString().padStart(2, '0')}"
}

fun formatAmount(amount: Long, signed: Boolean = true): String {
    val (whole, cents) = plainAmount(amount).split('.')
    val sign = if (!signed || amount == 0L) "" else if (amount > 0) "+" else "-"
    return "$sign${group(whole)}.$cents $CURRENCY"
}

/** Groups what is being typed without adding digits the user has not entered. */
fun formatTyped(text: String): String {
    if (text.isEmpty()) return "0"
    val whole = text.substringBefore('.').ifEmpty { "0" }
    return group(whole) + if ('.' in text) "." + text.substringAfter('.') else ""
}

/** Cleans typed input, or returns null when the change should be ignored. */
fun cleanAmount(text: String): String? {
    val clean = text.replace(',', '.').filter { it != ' ' }
    if (!Regex("""\d{0,10}(\.\d{0,2})?""").matches(clean)) return null
    return clean.replace(Regex("^0+(?=\\d)"), "")
}

fun parseAmount(text: String): Long {
    val whole = text.substringBefore('.').ifEmpty { "0" }.toLongOrNull() ?: return 0
    val cents = text.substringAfter('.', "").padEnd(2, '0').take(2).toLongOrNull() ?: 0
    return whole * 100 + cents
}

fun formatDate(date: LocalDate): String =
    "${date.day.toString().padStart(2, '0')} ${months[date.month.number - 1]} ${date.year}"

fun ordinal(n: Int): String =
    "$n" +
        when {
            n % 100 in 11..13 -> "th"
            n % 10 == 1 -> "st"
            n % 10 == 2 -> "nd"
            n % 10 == 3 -> "rd"
            else -> "th"
        }
