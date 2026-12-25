package app.debts.desktop

import app.debts.data.DRIVE_SCOPE
import app.debts.data.GoogleAuth
import app.debts.data.HttpException
import app.debts.data.SignInException
import app.debts.data.http
import java.io.File
import java.net.InetAddress
import java.net.ServerSocket
import java.net.SocketTimeoutException
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermissions
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

private const val TOKEN_URL = "https://oauth2.googleapis.com/token"
private const val WAIT_MILLIS = 180_000

/**
 * Signs in through the browser. [dir] holds the client file from Google Cloud and the saved
 * sign-in.
 */
class DesktopAuth(private val dir: File) : GoogleAuth {
    private val clientFile = File(dir, "google-oauth.json")
    private val refreshFile = File(dir, "google-signin")
    private var token = ""
    private var expiresAt = 0L

    override suspend fun accessToken(interactive: Boolean): String {
        if (token.isNotEmpty() && System.currentTimeMillis() < expiresAt) return token
        val client = client()
        val refresh = withContext(Dispatchers.IO) { refreshFile.takeIf { it.exists() }?.readText() }
        if (refresh != null) {
            try {
                return use(
                    request(client, "grant_type" to "refresh_token", "refresh_token" to refresh),
                )
            } catch (e: HttpException) {
                if ("invalid_grant" !in e.body) throw e
                signOut()
            }
        }
        if (!interactive) throw SignInException("Google sign-in is needed again.")
        return signIn(client)
    }

    override suspend fun forget(token: String) {
        this.token = ""
    }

    override suspend fun signOut() {
        token = ""
        withContext(Dispatchers.IO) { refreshFile.delete() }
    }

    private suspend fun client(): JsonObject =
        withContext(Dispatchers.IO) {
            if (!clientFile.exists())
                throw SignInException(
                    "Google sign-in is not set up yet. Put the client file at $clientFile (see the README).",
                )
            try {
                Json.parseToJsonElement(clientFile.readText())
                    .jsonObject
                    .getValue("installed")
                    .jsonObject
            } catch (e: Exception) {
                throw SignInException("$clientFile is not a Google \"Desktop app\" client file.")
            }
        }

    private fun JsonObject.text(key: String) = getValue(key).jsonPrimitive.content

    private suspend fun request(
        client: JsonObject,
        vararg values: Pair<String, String>,
    ): JsonObject {
        val all =
            values.toList() +
                ("client_id" to client.text("client_id")) +
                ("client_secret" to client.text("client_secret"))
        return Json.parseToJsonElement(
                http("POST", TOKEN_URL, null, "application/x-www-form-urlencoded", encode(all)),
            )
            .jsonObject
    }

    private fun use(response: JsonObject): String {
        expiresAt = System.currentTimeMillis() + (response.text("expires_in").toLong() - 60) * 1000
        token = response.text("access_token")
        return token
    }

    private suspend fun signIn(client: JsonObject): String =
        withContext(Dispatchers.IO) {
            val verifier = random()
            val state = random()
            val challenge =
                base64(MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray()))
            ServerSocket(0, 5, InetAddress.getByName("127.0.0.1")).use { server ->
                val redirect = "http://127.0.0.1:${server.localPort}"
                openBrowser(
                    "https://accounts.google.com/o/oauth2/v2/auth?" +
                        encode(
                            listOf(
                                "client_id" to client.text("client_id"),
                                "redirect_uri" to redirect,
                                "response_type" to "code",
                                "scope" to DRIVE_SCOPE,
                                "code_challenge" to challenge,
                                "code_challenge_method" to "S256",
                                "state" to state,
                                "access_type" to "offline",
                                "prompt" to "consent",
                            ),
                        ),
                )
                val code = waitForCode(server, state)
                val response =
                    request(
                        client,
                        "grant_type" to "authorization_code",
                        "code" to code,
                        "code_verifier" to verifier,
                        "redirect_uri" to redirect,
                    )
                saveRefresh(response.text("refresh_token"))
                use(response)
            }
        }

    private fun waitForCode(server: ServerSocket, state: String): String {
        val deadline = System.currentTimeMillis() + WAIT_MILLIS
        try {
            while (true) {
                server.soTimeout = (deadline - System.currentTimeMillis()).toInt().coerceAtLeast(1)
                server.accept().use { socket ->
                    socket.soTimeout = 2_000
                    val line =
                        try {
                            socket.getInputStream().bufferedReader().readLine().orEmpty()
                        } catch (e: SocketTimeoutException) {
                            "" // Browsers sometimes open a connectioe <b> without using it.
                        }
                    val query =
                        line
                            .substringAfter('?', "")
                            .substringBefore(' ')
                            .split('&')
                            .filter { '=' in it }
                            .associate {
                                it.substringBefore('=') to
                                    URLDecoder.decode(it.substringAfter('='), "UTF-8")
                            }
                    val ours = query["state"] == state
                    val text =
                        if (ours && "code" in query)
                            "Signed in. You can close this tab and go back to Credyat."
                        else "Sign-in was not completed."
                    val body = text.toByteArray()
                    socket
                        .getOutputStream()
                        .write(
                            "HTTP/1.1 200 OK\r\nContent-Type: text/plain; charset=utf-8\r\nContent-Length: ${body.size}\r\nConnection: close\r\n\r\n"
                                .toByteArray() + body,
                        )
                    if (ours)
                        return query["code"]
                            ?: throw SignInException("Google sign-in was cancelled.")
                }
            }
        } catch (e: SocketTimeoutException) {
            throw SignInException("Google sign-in took too long. Try again.")
        }
    }

    // Created private from the start, because this file gives access to the synced data.
    private fun saveRefresh(value: String) {
        refreshFile.delete()
        Files.createFile(
            refreshFile.toPath(),
            PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")),
        )
        refreshFile.writeText(value)
    }

    private fun openBrowser(url: String) {
        try {
            ProcessBuilder("xdg-open", url)
                .redirectErrorStream(true)
                .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                .start()
        } catch (e: java.io.IOException) {
            throw SignInException("Could not open your browser for Google sign-in.")
        }
    }

    private fun random() = base64(ByteArray(32).also { SecureRandom().nextBytes(it) })

    private fun base64(bytes: ByteArray) =
        Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)

    private fun encode(values: List<Pair<String, String>>) =
        values.joinToString("&") { (k, v) -> "$k=${URLEncoder.encode(v, "UTF-8")}" }
}
