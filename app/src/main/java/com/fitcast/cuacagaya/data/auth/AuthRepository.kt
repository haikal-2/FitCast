package com.fitcast.cuacagaya.data.auth

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.fitcast.cuacagaya.BuildConfig
import com.fitcast.cuacagaya.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

data class AuthUserInfo(
    val uid: String,
    val displayName: String,
    val email: String
)

interface FitCastAuthGateway {
    val authState: Flow<AuthUserInfo?>
    fun currentUser(): AuthUserInfo?
    suspend fun signInWithGoogle(activityContext: Context): Result<AuthUserInfo>
    suspend fun signOut(context: Context): Result<Unit>
    suspend fun deleteAccount(activityContext: Context): Result<String>
}

class FirebaseAuthRepository(private val appContext: Context) : FitCastAuthGateway {

    private fun firebaseAuthOrNull(): FirebaseAuth? = runCatching {
        if (FirebaseApp.getApps(appContext).isNotEmpty()) FirebaseAuth.getInstance() else null
    }.getOrNull()

    override val authState: Flow<AuthUserInfo?> = callbackFlow {
        val auth = firebaseAuthOrNull()
        if (auth == null) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser?.toAuthUserInfo())
        }
        auth.addAuthStateListener(listener)
        trySend(auth.currentUser?.toAuthUserInfo())
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    override fun currentUser(): AuthUserInfo? = firebaseAuthOrNull()?.currentUser?.toAuthUserInfo()

    override suspend fun signInWithGoogle(activityContext: Context): Result<AuthUserInfo> {
        val auth = firebaseAuthOrNull()
            ?: return Result.failure(IllegalStateException("Layanan Firebase Auth belum siap."))

        val idTokenResult = requestGoogleIdToken(activityContext)
        val idToken = idTokenResult.getOrElse { return Result.failure(it) }

        val credential = GoogleAuthProvider.getCredential(idToken, null)
        return suspendCancellableCoroutine { cont ->
            auth.signInWithCredential(credential)
                .addOnSuccessListener { result ->
                    val user = result.user?.toAuthUserInfo()
                    if (cont.isActive) {
                        if (user != null) cont.resume(Result.success(user))
                        else cont.resume(Result.failure(IllegalStateException("Gagal membaca profil akun Google.")))
                    }
                }
                .addOnFailureListener { error ->
                    if (cont.isActive) {
                        cont.resume(Result.failure(Exception(mapAuthError(error))))
                    }
                }
        }
    }

    override suspend fun signOut(context: Context): Result<Unit> {
        return runCatching {
            firebaseAuthOrNull()?.signOut()
            runCatching {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            }
        }
    }

    override suspend fun deleteAccount(activityContext: Context): Result<String> {
        val auth = firebaseAuthOrNull()
            ?: return Result.failure(IllegalStateException("Layanan Firebase Auth belum siap."))
        val user = auth.currentUser
            ?: return Result.failure(IllegalStateException("Tidak ada akun yang sedang masuk."))
        val uid = user.uid

        val firstAttempt = deleteFirebaseUser(user)
        if (firstAttempt.isSuccess) {
            runCatching {
                CredentialManager.create(activityContext)
                    .clearCredentialState(ClearCredentialStateRequest())
            }
            return Result.success(uid)
        }

        val err = firstAttempt.exceptionOrNull()
        if (err is FirebaseAuthRecentLoginRequiredException) {
            // Re-authenticate via Credential Manager and retry account deletion cleanly.
            val tokenResult = requestGoogleIdToken(activityContext)
            val idToken = tokenResult.getOrElse {
                return Result.failure(Exception("Verifikasi ulang diperlukan untuk menghapus akun."))
            }
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            val reauthResult = reauthenticateFirebaseUser(user, credential)
            if (reauthResult.isFailure) {
                return Result.failure(Exception("Verifikasi ulang akun gagal. Coba lagi."))
            }
            val secondAttempt = deleteFirebaseUser(user)
            return if (secondAttempt.isSuccess) {
                runCatching {
                    CredentialManager.create(activityContext)
                        .clearCredentialState(ClearCredentialStateRequest())
                }
                Result.success(uid)
            } else {
                Result.failure(Exception(mapAuthError(secondAttempt.exceptionOrNull())))
            }
        }

        return Result.failure(Exception(mapAuthError(err)))
    }

    private suspend fun requestGoogleIdToken(activityContext: Context): Result<String> {
        val webClientId = resolveWebClientId(activityContext)
        if (webClientId.isBlank()) {
            return Result.failure(IllegalStateException("Konfigurasi Google Sign-In (Web Client ID) belum tersedia."))
        }

        return try {
            val credentialManager = CredentialManager.create(activityContext)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(false)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val response = credentialManager.getCredential(
                request = request,
                context = activityContext
            )
            val cred = response.credential
            if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                Result.success(googleCred.idToken)
            } else {
                Result.failure(IllegalStateException("Tipe kredensial Google tidak dikenali."))
            }
        } catch (_: GetCredentialCancellationException) {
            Result.failure(IllegalStateException("Masuk dengan Google dibatalkan."))
        } catch (_: NoCredentialException) {
            Result.failure(IllegalStateException("Tidak ditemukan akun Google di perangkat ini."))
        } catch (e: Exception) {
            Result.failure(Exception(mapAuthError(e)))
        }
    }

    private fun resolveWebClientId(context: Context): String {
        if (BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()) {
            return BuildConfig.GOOGLE_WEB_CLIENT_ID
        }
        return runCatching { context.getString(R.string.default_web_client_id) }.getOrDefault("")
    }

    private suspend fun deleteFirebaseUser(user: FirebaseUser): Result<Unit> =
        suspendCancellableCoroutine { cont ->
            user.delete()
                .addOnSuccessListener { if (cont.isActive) cont.resume(Result.success(Unit)) }
                .addOnFailureListener { e -> if (cont.isActive) cont.resume(Result.failure(e)) }
        }

    private suspend fun reauthenticateFirebaseUser(
        user: FirebaseUser,
        credential: com.google.firebase.auth.AuthCredential
    ): Result<Unit> = suspendCancellableCoroutine { cont ->
        user.reauthenticate(credential)
            .addOnSuccessListener { if (cont.isActive) cont.resume(Result.success(Unit)) }
            .addOnFailureListener { e -> if (cont.isActive) cont.resume(Result.failure(e)) }
    }

    private fun FirebaseUser.toAuthUserInfo(): AuthUserInfo = AuthUserInfo(
        uid = uid,
        displayName = displayName?.takeIf { it.isNotBlank() } ?: "Pengguna FitCast",
        email = email.orEmpty()
    )

    private fun mapAuthError(error: Throwable?): String {
        val msg = error?.message.orEmpty()
        return when {
            msg.contains("network", ignoreCase = true) -> "Gagal terhubung ke jaringan. Periksa koneksi internetmu."
            msg.contains("cancel", ignoreCase = true) -> "Proses masuk dibatalkan."
            else -> "Gagal memproses autentikasi akun. Coba beberapa saat lagi."
        }
    }
}
