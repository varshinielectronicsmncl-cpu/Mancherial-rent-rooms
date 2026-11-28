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
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

object AuthManager {
    private const val TAG = "Auth"
    const val BOOTSTRAPPED_ADMIN_EMAIL = "varshinielectronics.mncl@gmail.com"

    fun isBootstrappedAdmin(user: FirebaseUser?): Boolean {
        if (user == null) return false
        return user.isEmailVerified &&
            user.email?.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) == true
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

    fun sendIndianPhoneOtp(
        context: Context,
        rawPhoneInput: String,
        resendToken: PhoneAuthProvider.ForceResendingToken? = null,
        onAutoVerified: () -> Unit,
        onCodeSent: (verificationId: String, token: PhoneAuthProvider.ForceResendingToken) -> Unit,
        onError: (String) -> Unit,
        scope: CoroutineScope
    ) {
        val e164Phone = normalizeIndianPhone(rawPhoneInput)
        if (e164Phone == null) {
            onError("Enter a valid 10-digit Indian mobile number starting with 6-9.")
            return
        }
        val activity = context.findActivity()
        if (activity == null) {
            onError("Unable to start OTP verification from this screen.")
            return
        }

        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                scope.launch {
                    try {
                        Firebase.auth.signInWithCredential(credential).await()
                        onAutoVerified()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.e(TAG, "Auto OTP sign-in failed", e)
                        onError(e.localizedMessage ?: "Automatic OTP verification failed.")
                    }
                }
            }

            override fun onVerificationFailed(e: FirebaseException) {
                Log.w(TAG, "Phone verification failed: ${e.message}", e)
                val raw = e.localizedMessage.orEmpty()
                val errorCode = (e as? FirebaseAuthException)?.errorCode.orEmpty()
                val detailSuffix = buildString {
                    if (errorCode.isNotBlank() || raw.isNotBlank()) {
                        append("\n\nDetails: ")
                        if (errorCode.isNotBlank()) append("[$errorCode] ")
                        append(raw)
                    }
                }
                val msg = when {
                    raw.contains("region", ignoreCase = true) ||
                        raw.contains("SMS unable", ignoreCase = true) ->
                        "India (+91) SMS OTP is blocked by Firebase SMS Region Policy or requires Blaze billing. Add a test phone number in Firebase Console -> Authentication -> Sign-in method -> Phone -> Phone numbers for testing, or use 'Sign in with Google' below.$detailSuffix"
                    raw.contains("billing", ignoreCase = true) ||
                        errorCode.equals("ERROR_BILLING_NOT_ENABLED", ignoreCase = true) ->
                        "Real SMS OTP requires a Firebase Blaze billing account. For free testing, add a test phone number in Firebase Console -> Authentication -> Sign-in method -> Phone, or use 'Sign in with Google' below.$detailSuffix"
                    raw.contains("not allowed", ignoreCase = true) ||
                        raw.contains("disabled", ignoreCase = true) ||
                        errorCode.equals("ERROR_OPERATION_NOT_ALLOWED", ignoreCase = true) ->
                        "Phone OTP was rejected by Firebase (on Spark/Identity Platform plans, real SMS to +91 or this app may be restricted without Blaze billing or an allowed SMS Region Policy / Test Phone Number). You can log in immediately using 'Sign in with Google' below.\n\nమొబైల్ ఓటీపీ ని Firebase అనుమతించలేదు (Spark ప్లాన్‌లో +91 SMS ఆగిపోయి ఉండవచ్చు). దయచేసి క్రింద ఉన్న 'Sign in with Google' ద్వారా వెంటనే లాగిన్ అవ్వండి.$detailSuffix"
                    e is FirebaseAuthInvalidCredentialsException ->
                        "Invalid mobile number or app SHA certificate mismatch in Firebase Console.$detailSuffix"
                    e is FirebaseTooManyRequestsException ->
                        "Too many OTP requests. Please wait a bit before trying again.$detailSuffix"
                    else ->
                        (raw.ifBlank { "Could not send OTP." }) +
                            if (errorCode.isNotBlank() && !raw.contains(errorCode)) "\n[$errorCode]" else ""
                }
                onError(msg)
            }

            override fun onCodeSent(
                verificationId: String,
                token: PhoneAuthProvider.ForceResendingToken
            ) {
                onCodeSent(verificationId, token)
            }
        }

        val builder = PhoneAuthOptions.newBuilder(Firebase.auth)
            .setPhoneNumber(e164Phone)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)
        if (resendToken != null) {
            builder.setForceResendingToken(resendToken)
        }
        PhoneAuthProvider.verifyPhoneNumber(builder.build())
    }

    fun verifyPhoneOtp(
        verificationId: String,
        otpCode: String,
        onAuthSuccess: () -> Unit,
        onError: (String) -> Unit,
        scope: CoroutineScope
    ) {
        val cleanOtp = otpCode.filter { it.isDigit() }
        if (cleanOtp.length != 6) {
            onError("Please enter the 6-digit OTP sent to your mobile.")
            return
        }
        val credential = PhoneAuthProvider.getCredential(verificationId, cleanOtp)
        scope.launch {
            try {
                Firebase.auth.signInWithCredential(credential).await()
                onAuthSuccess()
            } catch (e: CancellationException) {
                throw e
            } catch (e: FirebaseAuthInvalidCredentialsException) {
                onError("Incorrect OTP code. Please check and try again.")
            } catch (e: Exception) {
                Log.e(TAG, "OTP verification failed", e)
                onError(e.localizedMessage ?: "OTP verification failed.")
            }
        }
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
