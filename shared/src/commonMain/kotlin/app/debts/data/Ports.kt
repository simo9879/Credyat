package app.debts.data

import kotlinx.serialization.Serializable

interface LocalFiles {
    fun read(name: String): String?

    fun write(name: String, text: String)

    /** Keeps an unreadable file under another name instead of overwriting it. */
    fun setAside(name: String)
}

/** The private app folder in the user's Google Drive. */
interface Remote {
    /** Signs in, asking the user if needed, and returns the account's email. */
    suspend fun connect(): String

    suspend fun readAll(): Map<String, String>

    suspend fun write(name: String, text: String)

    suspend fun disconnect()
}

class OfflineException(cause: Throwable? = null) : Exception("No connection", cause)

/** [message] is shown to the user as is. */
class SignInException(message: String) : Exception(message)

enum class ThemeChoice {
    System,
    Light,
    Dark,
}

/** Settings for this device only. */
@Serializable
data class Prefs(
    val deviceId: String,
    val theme: ThemeChoice = ThemeChoice.System,
    val connected: Boolean = false,
    val email: String = "",
    val lastSynced: Long = 0,
)
