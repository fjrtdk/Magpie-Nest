package com.example.auth

import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val AUTH_TAG = "Auth"

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        trySend(firebaseAuth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

sealed interface GoogleSignInOutcome {
    data class Success(val user: FirebaseUser) : GoogleSignInOutcome
    data object Cancelled : GoogleSignInOutcome
    data class Error(val message: String) : GoogleSignInOutcome
}

object GoogleAuthHelper {

    /**
     * Silent auto sign-in on startup using a single GetGoogleIdOption.
     * Fails silently if no authorized Google account is currently available.
     */
    suspend fun attemptAutoSignIn(context: Context): FirebaseUser? {
        val webClientId = context.getString(R.string.default_web_client_id).trim()
        if (webClientId.isEmpty()) return null

        return try {
            val credentialManager = CredentialManager.create(context)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(true)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val result = credentialManager.getCredential(context, request)
            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCred = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
                Firebase.auth.signInWithCredential(firebaseCred).await().user
            } else {
                null
            }
        } catch (e: NoCredentialException) {
            Log.d(AUTH_TAG, "No authorized Google account available for silent sign-in")
            null
        } catch (e: GetCredentialCancellationException) {
            Log.w(AUTH_TAG, "Silent Google sign-in cancelled", e)
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(AUTH_TAG, "Silent Google sign-in skipped", e)
            null
        }
    }

    /**
     * Interactive Google Sign-In button handler using a single GetSignInWithGoogleOption.
     */
    suspend fun signInWithGoogle(context: Context): GoogleSignInOutcome {
        val webClientId = context.getString(R.string.default_web_client_id).trim()
        if (webClientId.isEmpty()) {
            return GoogleSignInOutcome.Error("Missing Google OAuth Web Client ID configuration.")
        }

        return try {
            val credentialManager = CredentialManager.create(context)
            val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(webClientId)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(signInWithGoogleOption)
                .build()

            val result = credentialManager.getCredential(context, request)
            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCred = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
                val user = Firebase.auth.signInWithCredential(firebaseCred).await().user
                if (user != null) {
                    GoogleSignInOutcome.Success(user)
                } else {
                    GoogleSignInOutcome.Error("Firebase did not return a signed-in user.")
                }
            } else {
                GoogleSignInOutcome.Error("Unexpected credential type received from Google.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(AUTH_TAG, "User cancelled Google Sign-In", e)
            GoogleSignInOutcome.Cancelled
        } catch (e: NoCredentialException) {
            Log.w(AUTH_TAG, "No Google credentials found on device", e)
            GoogleSignInOutcome.Error("No Google account found on this device. Add a Google account in system settings and try again.")
        } catch (e: GetCredentialException) {
            Log.w(AUTH_TAG, "Credential Manager error during Google Sign-In", e)
            GoogleSignInOutcome.Error(e.errorMessage?.toString() ?: "Google Sign-In failed. Please try again.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AUTH_TAG, "Firebase Google Sign-In failed", e)
            GoogleSignInOutcome.Error(e.localizedMessage ?: "Sign-in failed. Check your connection and try again.")
        }
    }

    /**
     * Signs out safely inside NonCancellable: clears Credential Manager state before Firebase signOut.
     */
    suspend fun signOutFromGoogle(context: Context) {
        withContext(NonCancellable) {
            try {
                CredentialManager.create(context)
                    .clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(AUTH_TAG, "Could not clear Credential Manager state on sign-out", e)
            }
            Firebase.auth.signOut()
        }
    }
}
