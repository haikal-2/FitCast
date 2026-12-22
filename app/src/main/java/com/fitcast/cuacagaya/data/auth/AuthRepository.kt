package com.fitcast.cuacagaya.data.auth

import android.content.Context
import android.util.Base64
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.fitcast.cuacagaya.BuildConfig
import com.fitcast.cuacagaya.R
import com.fitcast.cuacagaya.data.local.dao.UserAccountDao
import com.fitcast.cuacagaya.data.local.entity.UserAccountEntity
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID
import kotlin.coroutines.resume

data class AuthUserInfo(
    val uid: String,
    val displayName: String,
    val email: String,
    val provider: String = "google"
)

interface FitCastAuthGateway {
    val authState: Flow<AuthUserInfo?>
    fun currentUser(): AuthUserInfo?
    suspend fun restoreSession(savedUid: String?): AuthUserInfo?
    suspend fun signInWithGoogle(activityContext: Context): Result<AuthUserInfo>
    suspend fun signInWithEmail(email: String, password: String): Result<AuthUserInfo>
    suspend fun registerWithEmail(displayName: String, email: String, password: String): Result<AuthUserInfo>
    suspend fun signOut(context: Context): Result<Unit>
    suspend fun deleteAccount(activityContext: Context, activeUid: String): Result<String>
}

class FirebaseAuthRepository(
    private val appContext: Context,
    private val userAccountDao: UserAccountDao
) : FitCastAuthGateway {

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

    override suspend fun restoreSession(savedUid: String?): AuthUserInfo? {
        val firebaseUser = currentUser()
        if (firebaseUser != null) return firebaseUser
        if (savedUid.isNullOrBlank()) return null
        val local = userAccountDao.getByUid(savedUid) ?: return null
        return AuthUserInfo(
            uid = local.uid,
            displayName = local.displayName,
            email = local.email,
            provider = local.provider
        )
    }

    override suspend fun signInWithGoogle(activityContext: Context): Result<AuthUserInfo> {
        val auth = firebaseAuthOrNull()
            ?: return Result.failure(IllegalStateException("Layanan Firebase Auth belum siap."))

        val idTokenResult = requestGoogleIdToken(activityContext)
        val idToken = idTokenResult.getOrElse { return Result.failure(it) }

        val credential = GoogleAuthProvider.getCredential(idToken, null)
        val firebaseResult = suspendCancellableCoroutine<Result<AuthUserInfo>> { cont ->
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

        firebaseResult.onSuccess { user ->
            userAccountDao.upsert(
                UserAccountEntity(
                    uid = user.uid,
                    displayName = user.displayName,
                    email = user.email.lowercase(),
                    provider = "google"
                )
            )
        }
        return firebaseResult
    }

    override suspend fun registerWithEmail(
        displayName: String,
        email: String,
        password: String
    ): Result<AuthUserInfo> {
        val cleanName = displayName.trim()
        val cleanEmail = email.trim().lowercase()
        if (cleanName.length < 2) {
            return Result.failure(IllegalArgumentException("Nama minimal 2 karakter."))
        }
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            return Result.failure(IllegalArgumentException("Format email tidak valid."))
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("Kata sandi minimal 6 karakter."))
        }

        val existing = userAccountDao.getByEmail(cleanEmail)
        if (existing != null) {
            return Result.failure(IllegalStateException("Email ini sudah terdaftar. Silakan masuk di tab Masuk."))
        }

        val salt = generateSalt()
        val hash = hashPassword(password, salt)

        // Try Firebase Auth Email/Password if enabled; gracefully fall back to FitCast Room database.
        val firebaseUid = tryFirebaseEmailRegister(cleanName, cleanEmail, password)
        val uid = firebaseUid ?: "fitcast_${UUID.randomUUID()}"

        val entity = UserAccountEntity(
            uid = uid,
            displayName = cleanName,
            email = cleanEmail,
            passwordSalt = salt,
            passwordHash = hash,
            provider = "fitcast"
        )
        userAccountDao.upsert(entity)

        return Result.success(
            AuthUserInfo(
                uid = entity.uid,
                displayName = entity.displayName,
                email = entity.email,
                provider = entity.provider
            )
        )
    }

    override suspend fun signInWithEmail(email: String, password: String): Result<AuthUserInfo> {
        val cleanEmail = email.trim().lowercase()
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            return Result.failure(IllegalArgumentException("Masukkan alamat email yang valid."))
        }
        if (password.isBlank()) {
            return Result.failure(IllegalArgumentException("Masukkan kata sandimu."))
        }

        val localAccount = userAccountDao.getByEmail(cleanEmail)
        if (localAccount != null) {
            if (localAccount.provider == "google" && localAccount.passwordHash.isBlank()) {
                return Result.failure(IllegalStateException("Email ini terdaftar lewat Google. Gunakan tombol Masuk dengan Google."))
            }
            val expectedHash = hashPassword(password, localAccount.passwordSalt)
            if (expectedHash != localAccount.passwordHash) {
                return Result.failure(IllegalArgumentException("Email atau kata sandi tidak sesuai."))
            }
            // Keep Firebase session aligned if Email/Password is enabled
            tryFirebaseEmailSignIn(cleanEmail, password)
            return Result.success(
                AuthUserInfo(
                    uid = localAccount.uid,
                    displayName = localAccount.displayName,
                    email = localAccount.email,
                    provider = localAccount.provider
                )
            )
        }

        // Fallback: check Firebase Auth in case user registered on another device
        val firebaseUser = tryFirebaseEmailSignIn(cleanEmail, password)
            ?: return Result.failure(IllegalArgumentException("Akun belum terdaftar. Silakan daftar terlebih dahulu."))

        val salt = generateSalt()
        val hash = hashPassword(password, salt)
        userAccountDao.upsert(
            UserAccountEntity(
                uid = firebaseUser.uid,
                displayName = firebaseUser.displayName,
                email = cleanEmail,
                passwordSalt = salt,
                passwordHash = hash,
                provider = "fitcast"
            )
        )
        return Result.success(firebaseUser)
    }

    override suspend fun signOut(context: Context): Result<Unit> {
        return runCatching {
            firebaseAuthOrNull()?.signOut()
            runCatching {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            }
        }
    }

    override suspend fun deleteAccount(activityContext: Context, activeUid: String): Result<String> {
        val auth = firebaseAuthOrNull()
        val firebaseUser = auth?.currentUser

        // Local-only FitCast account (no active Firebase user matching activeUid)
        if (firebaseUser == null || firebaseUser.uid != activeUid) {
            userAccountDao.deleteByUid(activeUid)
            return Result.success(activeUid)
        }

        val uid = firebaseUser.uid
        val firstAttempt = deleteFirebaseUser(firebaseUser)
        if (firstAttempt.isSuccess) {
            userAccountDao.deleteByUid(uid)
            runCatching {
                CredentialManager.create(activityContext)
                    .clearCredentialState(ClearCredentialStateRequest())
            }
            return Result.success(uid)
        }

        val err = firstAttempt.exceptionOrNull()
        if (err is FirebaseAuthRecentLoginRequiredException) {
            val tokenResult = requestGoogleIdToken(activityContext)
            val idToken = tokenResult.getOrElse {
                return Result.failure(Exception("Verifikasi ulang diperlukan untuk menghapus akun."))
            }
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            val reauthResult = reauthenticateFirebaseUser(firebaseUser, credential)
            if (reauthResult.isFailure) {
                return Result.failure(Exception("Verifikasi ulang akun gagal. Coba lagi."))
            }
            val secondAttempt = deleteFirebaseUser(firebaseUser)
            return if (secondAttempt.isSuccess) {
                userAccountDao.deleteByUid(uid)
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

    private suspend fun tryFirebaseEmailRegister(
        displayName: String,
        email: String,
        password: String
    ): String? {
        val auth = firebaseAuthOrNull() ?: return null
        return suspendCancellableCoroutine { cont ->
            auth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener { result ->
                    val user = result.user
                    if (user != null) {
                        val profile = UserProfileChangeRequest.Builder()
                            .setDisplayName(displayName)
                            .build()
                        user.updateProfile(profile)
                            .addOnCompleteListener {
                                if (cont.isActive) cont.resume(user.uid)
                            }
                    } else if (cont.isActive) {
                        cont.resume(null)
                    }
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume(null)
                }
        }
    }

    private suspend fun tryFirebaseEmailSignIn(email: String, password: String): AuthUserInfo? {
        val auth = firebaseAuthOrNull() ?: return null
        return suspendCancellableCoroutine { cont ->
            auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener { result ->
                    if (cont.isActive) cont.resume(result.user?.toAuthUserInfo(provider = "fitcast"))
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume(null)
                }
        }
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
            Result.failure(IllegalStateException("Tidak ditemukan akun Google di perangkat ini. Pastikan SHA-1 sudah terdaftar di Firebase."))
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
        credential: AuthCredential
    ): Result<Unit> = suspendCancellableCoroutine { cont ->
        user.reauthenticate(credential)
            .addOnSuccessListener { if (cont.isActive) cont.resume(Result.success(Unit)) }
            .addOnFailureListener { e -> if (cont.isActive) cont.resume(Result.failure(e)) }
    }

    private fun FirebaseUser.toAuthUserInfo(provider: String = "google"): AuthUserInfo = AuthUserInfo(
        uid = uid,
        displayName = displayName?.takeIf { it.isNotBlank() } ?: "Pengguna FitCast",
        email = email.orEmpty(),
        provider = provider
    )

    private fun generateSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    private fun hashPassword(password: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hashed = digest.digest("$salt:$password".toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(hashed, Base64.NO_WRAP)
    }

    private fun mapAuthError(error: Throwable?): String {
        val msg = error?.message.orEmpty()
        return when {
            msg.contains("network", ignoreCase = true) -> "Gagal terhubung ke jaringan. Periksa koneksi internetmu."
            msg.contains("cancel", ignoreCase = true) -> "Proses masuk dibatalkan."
            else -> "Gagal memproses autentikasi akun. Coba beberapa saat lagi."
        }
    }
}
