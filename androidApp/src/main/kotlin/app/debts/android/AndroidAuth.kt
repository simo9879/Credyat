package app.debts.android

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import app.debts.data.DRIVE_SCOPE
import app.debts.data.GoogleAuth
import app.debts.data.OfflineException
import app.debts.data.SignInException
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.ClearTokenRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Task
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.suspendCancellableCoroutine

/** Google Play services keeps the sign-in, so the app never stores a token. */
class AndroidAuth(context: Context) : GoogleAuth {
    private val client = Identity.getAuthorizationClient(context)
    private var answer: CompletableDeferred<Intent?>? = null

    /** Set by the visible activity; opens Google's consent screen. */
    var showConsent: ((PendingIntent) -> Unit)? = null

    fun onConsentResult(data: Intent?) {
        answer?.complete(data)
    }

    override suspend fun accessToken(interactive: Boolean): String = translatingErrors {
        val request =
            AuthorizationRequest.builder().setRequestedScopes(listOf(Scope(DRIVE_SCOPE))).build()
        var result = client.authorize(request).await()
        if (result.hasResolution()) {
            val show = showConsent
            if (!interactive || show == null)
                throw SignInException("Google sign-in is needed again.")
            val waiting = CompletableDeferred<Intent?>().also { answer = it }
            show(result.pendingIntent!!)
            result =
                client.getAuthorizationResultFromIntent(
                    waiting.await() ?: throw SignInException("Google sign-in was cancelled."),
                )
        }
        result.accessToken ?: throw SignInException("Google did not grant access to Drive.")
    }

    override suspend fun forget(token: String) {
        translatingErrors {
            client.clearToken(ClearTokenRequest.builder().setToken(token).build()).await()
        }
    }

    override suspend fun signOut() = Unit

    private suspend fun <T> translatingErrors(block: suspend () -> T): T =
        try {
            block()
        } catch (e: ApiException) {
            throw when (e.statusCode) {
                CommonStatusCodes.NETWORK_ERROR,
                CommonStatusCodes.TIMEOUT -> OfflineException(e)
                CommonStatusCodes.CANCELED -> SignInException("Google sign-in was cancelled.")
                CommonStatusCodes.DEVELOPER_ERROR ->
                    SignInException(
                        "This build is not registered in your Google Cloud project. See the README.",
                    )
                else -> SignInException("Google sign-in failed (code ${e.statusCode}).")
            }
        }
}

private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { continuation ->
    addOnSuccessListener { continuation.resume(it) }
    addOnFailureListener { continuation.resumeWithException(it) }
    addOnCanceledListener { continuation.cancel() }
}
