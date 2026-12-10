package com.example.data

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.example.model.AdminSecurityConfig
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.security.SecureRandom

object AuthManager {
    private const val TAG = "Auth"
    const val BOOTSTRAPPED_ADMIN_EMAIL = "varshinielectronics.mncl@gmail.com"
    private const val PREF_ADMIN_SEC = "mancherial_admin_security_prefs"
    private const val KEY_LAST_SESSION_WAS_ADMIN = "last_session_was_admin"

    fun isBootstrappedAdmin(user: FirebaseUser?): Boolean {
        if (user == null) return false
        val matchesEmail = user.isEmailVerified &&
            user.email?.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) == true
        if (!matchesEmail) return false
        val providers = user.providerData
        return providers.isEmpty() || providers.any {
            it.providerId == GoogleAuthProvider.PROVIDER_ID ||
                (it.providerId == "firebase" && it.email?.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) == true)
        }
    }

    fun markAdminAccountSession(context: Context, isAdmin: Boolean) {
        val prefs = context.applicationContext.getSharedPreferences(PREF_ADMIN_SEC, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_LAST_SESSION_WAS_ADMIN, isAdmin).apply()
    }

    fun isAdminAutoSignInBlocked(context: Context): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREF_ADMIN_SEC, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_LAST_SESSION_WAS_ADMIN, false)
    }

    fun generatePinSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashAdminPin(pin: String, salt: String): String {
        val clean = pin.trim()
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("mncl_admin:$salt:$clean".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun verifyAdminPin(pin: String, config: AdminSecurityConfig): Boolean {
        if (!config.pinEnabled || config.pinHash.isBlank() || config.pinSalt.isBlank()) return false
        val candidate = hashAdminPin(pin, config.pinSalt)
        return MessageDigest.isEqual(
            candidate.toByteArray(Charsets.UTF_8),
            config.pinHash.toByteArray(Charsets.UTF_8)
        )
    }

    fun reauthenticateAdminWithGoogle(
        context: Context,
        credentialManager: CredentialManager,
        expectedEmail: String?,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
        scope: CoroutineScope,
        onCancelled: () -> Unit = {}
    ) {
        val currentUser = Firebase.auth.currentUser
        if (currentUser == null) {
            onError("No signed-in session found. Please sign in again.")
            return
        }
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            onError("Google Sign-In configuration missing: default_web_client_id not found")
            return
        }
        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        scope.launch {
            try {
                val activityContext = context.findActivity() ?: context
                val cred = credentialManager.getCredential(activityContext, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                    val verifiedEmail = googleCred.id
                    if (!expectedEmail.isNullOrBlank() &&
                        !verifiedEmail.equals(expectedEmail, ignoreCase = true)
                    ) {
                        onError("Please verify with the authorized Admin Google account ($expectedEmail).")
                        return@launch
                    }
                    currentUser.reauthenticate(
                        GoogleAuthProvider.getCredential(googleCred.idToken, null)
                    ).await()
                    onSuccess()
                } else {
                    onError("Unexpected credential returned during Admin Google verification.")
                }
            } catch (e: GetCredentialCancellationException) {
                Log.w(TAG, "Admin Google verification cancelled: ${e.message}", e)
                onCancelled()
            } catch (e: Exception) {
                Log.e(TAG, "Admin Google verification failed", e)
                onError(e.localizedMessage ?: "Admin Google verification failed.")
            }
        }
    }

    fun authStateFlow(auth: FirebaseAuth = Firebase.auth): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    fun attemptAutoSignIn(
        context: Context,
        credentialManager: CredentialManager,
        onAuthSuccess: () -> Unit,
        onUnauthenticated: () -> Unit,
        scope: CoroutineScope
    ) {
        if (Firebase.auth.currentUser != null) {
            onAuthSuccess()
            return
        }
        if (isAdminAutoSignInBlocked(context)) {
            onUnauthenticated()
            return
        }
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            onUnauthenticated()
            return
        }
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        scope.launch {
            try {
                val cred = credentialManager.getCredential(context, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    Firebase.auth.signInWithCredential(
                        GoogleAuthProvider.getCredential(token, null)
                    ).await()
                    onAuthSuccess()
                } else {
                    onUnauthenticated()
                }
            } catch (_: Exception) {
                onUnauthenticated()
            }
        }
    }

    fun onGoogleSignInClicked(
        context: Context,
        credentialManager: CredentialManager,
        onAuthSuccess: () -> Unit,
        onAuthError: (String) -> Unit,
        scope: CoroutineScope,
        onAuthCancelled: () -> Unit = {}
    ) {
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            onAuthError("Google Sign-In configuration missing: default_web_client_id not found")
            return
        }
        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        scope.launch {
            try {
                val activityContext = context.findActivity() ?: context
                val cred = credentialManager.getCredential(activityContext, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    Firebase.auth.signInWithCredential(
                        GoogleAuthProvider.getCredential(token, null)
                    ).await()
                    onAuthSuccess()
                } else {
                    onAuthError("Unexpected credential type returned by Google Sign-In.")
                }
            } catch (e: GetCredentialCancellationException) {
                Log.w(TAG, "Google Sign-In cancelled or dismissed: ${e.message}", e)
                onAuthCancelled()
            } catch (e: Exception) {
                Log.e(TAG, "Google Sign-In failed", e)
                onAuthError(e.localizedMessage ?: "Sign in failed. Please try again.")
            }
        }
    }

    fun normalizeIndianPhone(rawInput: String): String? {
        val digits = rawInput.filter { it.isDigit() }
        val tenDigits = when {
            digits.length == 10 -> digits
            digits.length == 12 && digits.startsWith("91") -> digits.substring(2)
            digits.length == 11 && digits.startsWith("0") -> digits.substring(1)
            else -> return null
        }
        return if (tenDigits.matches(Regex("^[6-9]\\d{9}$"))) "+91$tenDigits" else null
    }

    fun signOut(
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onSignOutComplete: () -> Unit = {}
    ) {
        scope.launch {
            withContext(NonCancellable) {
                try {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to clear credential state: ${e.message}")
                } finally {
                    Firebase.auth.signOut()
                    onSignOutComplete()
                }
            }
        }
    }
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
