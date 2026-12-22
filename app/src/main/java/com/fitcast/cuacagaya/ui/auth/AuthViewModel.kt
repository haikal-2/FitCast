package com.fitcast.cuacagaya.ui.auth

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fitcast.cuacagaya.data.auth.AuthUserInfo
import com.fitcast.cuacagaya.data.auth.FitCastAuthGateway
import com.fitcast.cuacagaya.data.local.entity.OwnerIds
import com.fitcast.cuacagaya.data.preferences.UserPreferencesRepository
import com.fitcast.cuacagaya.data.repository.WardrobeRepository
import com.fitcast.cuacagaya.data.repository.WeatherRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val user: AuthUserInfo? = null,
    val activeOwnerId: String = OwnerIds.GUEST,
    val isSessionReady: Boolean = false,
    val isLoading: Boolean = false,
    val statusMessage: String? = null
) {
    val isSignedIn: Boolean get() = user != null
}

class AuthViewModel(
    private val authGateway: FitCastAuthGateway,
    private val wardrobeRepository: WardrobeRepository,
    private val weatherRepository: WeatherRepository,
    private val userPreferences: UserPreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState(user = authGateway.currentUser()))
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val savedUid = userPreferences.preferences.first().loggedInUid
            val restored = authGateway.restoreSession(savedUid)
            if (restored != null) {
                userPreferences.setActiveOwnerId(restored.uid)
                userPreferences.setLoggedInUid(restored.uid)
                _uiState.update {
                    it.copy(user = restored, activeOwnerId = restored.uid, isSessionReady = true)
                }
            } else {
                _uiState.update { it.copy(isSessionReady = true) }
            }
        }
    }

    fun signInWithGoogle(activityContext: Context, onComplete: () -> Unit = {}) {
        if (_uiState.value.isLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, statusMessage = null) }
            val result = authGateway.signInWithGoogle(activityContext)
            result.onSuccess { user ->
                finalizeSignIn(user, "Berhasil masuk sebagai ${user.displayName}")
                onComplete()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        statusMessage = err.message ?: "Gagal masuk dengan Google"
                    )
                }
            }
        }
    }

    fun signInWithEmail(email: String, password: String, onComplete: () -> Unit = {}) {
        if (_uiState.value.isLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, statusMessage = null) }
            val result = authGateway.signInWithEmail(email, password)
            result.onSuccess { user ->
                finalizeSignIn(user, "Selamat datang kembali, ${user.displayName}")
                onComplete()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        statusMessage = err.message ?: "Gagal masuk ke akun FitCast"
                    )
                }
            }
        }
    }

    fun registerWithEmail(
        displayName: String,
        email: String,
        password: String,
        confirmPassword: String,
        onComplete: () -> Unit = {}
    ) {
        if (_uiState.value.isLoading) return
        if (password != confirmPassword) {
            _uiState.update { it.copy(statusMessage = "Konfirmasi kata sandi tidak cocok.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, statusMessage = null) }
            val result = authGateway.registerWithEmail(displayName, email, password)
            result.onSuccess { user ->
                finalizeSignIn(user, "Akun FitCast berhasil dibuat. Selamat datang, ${user.displayName}!")
                onComplete()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        statusMessage = err.message ?: "Gagal mendaftarkan akun FitCast"
                    )
                }
            }
        }
    }

    private suspend fun finalizeSignIn(user: AuthUserInfo, message: String) {
        wardrobeRepository.migrateGuestDataToUser(user.uid)
        userPreferences.setActiveOwnerId(user.uid)
        userPreferences.setLoggedInUid(user.uid)
        userPreferences.setAuthPromptSeen(true)
        _uiState.update {
            it.copy(
                user = user,
                activeOwnerId = user.uid,
                isSessionReady = true,
                isLoading = false,
                statusMessage = message
            )
        }
    }

    fun signOut(context: Context) {
        if (_uiState.value.isLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            authGateway.signOut(context)
            userPreferences.setLoggedInUid(null)
            userPreferences.setActiveOwnerId(OwnerIds.GUEST)
            _uiState.update {
                it.copy(
                    user = null,
                    activeOwnerId = OwnerIds.GUEST,
                    isLoading = false,
                    statusMessage = "Kamu telah keluar dari akun."
                )
            }
        }
    }

    fun deleteAccount(activityContext: Context) {
        if (_uiState.value.isLoading) return
        val currentUid = _uiState.value.user?.uid ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val result = authGateway.deleteAccount(activityContext, currentUid)
            result.onSuccess { deletedUid ->
                wardrobeRepository.deleteAllDataForOwner(deletedUid)
                weatherRepository.clearCache()
                userPreferences.setLoggedInUid(null)
                userPreferences.setActiveOwnerId(OwnerIds.GUEST)
                userPreferences.setLastCityName(null)
                _uiState.update {
                    it.copy(
                        user = null,
                        activeOwnerId = OwnerIds.GUEST,
                        isLoading = false,
                        statusMessage = "Akun dan seluruh data lokal berhasil dihapus."
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        statusMessage = err.message ?: "Gagal menghapus akun."
                    )
                }
            }
        }
    }

    fun deleteAllLocalData() {
        if (_uiState.value.isLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val ownerId = _uiState.value.activeOwnerId
            wardrobeRepository.deleteAllDataForOwner(ownerId)
            weatherRepository.clearCache()
            userPreferences.setLastCityName(null)
            _uiState.update {
                it.copy(
                    isLoading = false,
                    statusMessage = "Seluruh data lokal pada akun ini telah dihapus."
                )
            }
        }
    }

    fun repeatGuides() {
        viewModelScope.launch {
            userPreferences.resetGuides()
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }
}
