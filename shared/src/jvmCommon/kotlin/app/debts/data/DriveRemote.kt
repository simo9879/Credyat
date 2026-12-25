package app.debts.data

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

/** Gives access only to this app's own hidden Drive folder, not to the user's files. */
const val DRIVE_SCOPE = "https://www.googleapis.com/auth/drive.appdata"

interface GoogleAuth {
    /**
     * Shows Google's sign-in only when [interactive]; otherwise throws [SignInException] if it is
     * needed.
     */
    suspend fun accessToken(interactive: Boolean): String

    /** Called when Google refuses [token], so the next call gets a new one. */
    suspend fun forget(token: String)

    /** Signs out on this device only, so the other one keeps syncing. */
    suspend fun signOut()
}

class DriveRemote(private val auth: GoogleAuth) : Remote {
    private val api = "https://www.googleapis.com/drive/v3"
    private val upload = "https://www.googleapis.com/upload/drive/v3/files"

    /**
     * A token can expire early on Google's side, so a refused one is replaced once before giving
     * up.
     */
    private suspend fun <T> withToken(
        interactive: Boolean = false,
        block: suspend (String) -> T,
    ): T {
        val token = auth.accessToken(interactive)
        return try {
            block(token)
        } catch (e: HttpException) {
            if (e.code != 401) throw e
            auth.forget(token)
            block(auth.accessToken(interactive))
        }
    }

    override suspend fun connect(): String =
        withToken(interactive = true) { token ->
            parse(http("GET", "$api/about?fields=user(emailAddress)", token))
                .getValue("user")
                .jsonObject
                .text("emailAddress")
        }

    override suspend fun readAll(): Map<String, String> = withToken { token ->
        list(token).mapValues { (_, id) -> http("GET", "$api/files/$id?alt=media", token) }
    }

    override suspend fun write(name: String, text: String) = withToken { token ->
        val id = list(token)[name]
        if (id != null) {
            http(
                "PATCH",
                "$upload/$id?uploadType=media",
                token,
                "application/json; charset=UTF-8",
                text,
            )
        } else {
            val metadata = buildJsonObject {
                put("name", name)
                put("parents", JsonArray(listOf(JsonPrimitive("appDataFolder"))))
            }
            val boundary = "debts-boundary-7d1f0c"
            val type = "Content-Type: application/json; charset=UTF-8\r\n\r\n"
            val body =
                "--$boundary\r\n$type$metadata\r\n--$boundary\r\n$type$text\r\n--$boundary--\r\n"
            http(
                "POST",
                "$upload?uploadType=multipart",
                token,
                "multipart/related; boundary=$boundary",
                body,
            )
        }
        Unit
    }

    override suspend fun disconnect() = auth.signOut()

    private suspend fun list(token: String): Map<String, String> =
        parse(
                http(
                    "GET",
                    "$api/files?spaces=appDataFolder&pageSize=100&fields=files(id,name)",
                    token,
                ),
            )["files"]!!
            .jsonArray
            .associate { it.jsonObject.text("name") to it.jsonObject.text("id") }

    private fun parse(text: String) = Json.parseToJsonElement(text).jsonObject

    private fun JsonObject.text(key: String) = getValue(key).jsonPrimitive.content
}

class HttpException(val code: Int, val body: String) : Exception("HTTP $code")

suspend fun http(
    method: String,
    url: String,
    token: String? = null,
    contentType: String? = null,
    body: String? = null,
): String =
    withContext(Dispatchers.IO) {
        try {
            val connection = URI(url).toURL().openConnection() as HttpURLConnection
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            // HttpURLConnection has no PATCH; Google's APIs accept this header instead.
            connection.requestMethod = if (method == "PATCH") "POST" else method
            if (method == "PATCH") connection.setRequestProperty("X-HTTP-Method-Override", "PATCH")
            if (token != null) connection.setRequestProperty("Authorization", "Bearer $token")
            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", contentType)
                connection.outputStream.use { it.write(body.toByteArray()) }
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.use { it.readBytes().decodeToString() }.orEmpty()
            if (code !in 200..299) throw HttpException(code, text)
            text
        } catch (e: IOException) {
            throw OfflineException(e)
        }
    }
