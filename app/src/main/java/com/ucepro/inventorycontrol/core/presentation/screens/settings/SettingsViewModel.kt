package com.ucepro.inventorycontrol.core.presentation.screens.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ucepro.inventorycontrol.core.backup.cloud.CloudBackupScheduler
import com.ucepro.inventorycontrol.core.backup.cloud.CloudRestoreManager
import com.ucepro.inventorycontrol.core.backup.cloud.YandexOAuthConfig
import com.ucepro.inventorycontrol.core.data.preferences.AnalyticsPrefs
import com.ucepro.inventorycontrol.core.data.preferences.CloudBackupPrefs
import com.ucepro.inventorycontrol.core.domain.manager.AccessManager
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val analyticsPrefs: AnalyticsPrefs,
    private val cloudPrefs:     CloudBackupPrefs,
    private val scheduler:      CloudBackupScheduler,
    private val restoreManager: CloudRestoreManager,
    private val accessManager:  AccessManager
) : ViewModel() {

    private val _state = MutableStateFlow(SettingsUiState())
    val state: StateFlow<SettingsUiState> = _state

    // Одноразовое событие — пересоздать Activity после успешного restore
    private val _recreateEvent = MutableSharedFlow<Unit>(replay = 0, extraBufferCapacity = 1)
    val recreateEvent: SharedFlow<Unit> = _recreateEvent.asSharedFlow()

    private data class CloudBase(
        val enabled: Boolean, val connected: Boolean,
        val dirty: Boolean, val lastBackupAt: Long, val lastError: String?
    )

    private data class CloudUi(
        val enabled: Boolean, val connected: Boolean,
        val dirty: Boolean, val lastBackupAt: Long, val lastError: String?,
        val pendingUpdate: Boolean, val remoteModifiedAt: Long
    )

    init {
        _state.value = _state.value.copy(isRestricted = accessManager.isRestricted())

        val analyticsFlow = combine(
            analyticsPrefs.startYearFlow,
            analyticsPrefs.startMonthFlow
        ) { y, m -> y to m }

        val cloudBaseFlow = combine(
            cloudPrefs.enabledFlow, cloudPrefs.connectedFlow,
            cloudPrefs.dirtyFlow, cloudPrefs.lastBackupAtFlow, cloudPrefs.lastErrorFlow
        ) { enabled, connected, dirty, last, lastErr ->
            CloudBase(enabled, connected, dirty, last, lastErr)
        }

        val cloudFlow = combine(
            cloudBaseFlow,
            cloudPrefs.pendingRemoteUpdateFlow,
            cloudPrefs.remoteModifiedAtFlow
        ) { base, pendingRemote, remoteModified ->
            CloudUi(base.enabled, base.connected, base.dirty, base.lastBackupAt,
                base.lastError, pendingRemote, remoteModified)
        }

        viewModelScope.launch {
            combine(analyticsFlow, cloudFlow) { (y, m), cloud ->
                _state.value.copy(
                    startYear           = y.toString(),
                    startMonth          = m.toString(),
                    cloudEnabled        = cloud.enabled,
                    cloudConnected      = cloud.connected,
                    cloudDirty          = cloud.dirty,
                    lastBackupAt        = cloud.lastBackupAt,
                    pendingRemoteUpdate = cloud.pendingUpdate,
                    remoteModifiedAt    = cloud.remoteModifiedAt,
                    isRestricted        = accessManager.isRestricted(),
                    error               = cloud.lastError ?: _state.value.error
                )
            }
                .distinctUntilChanged()
                .collect { _state.value = it }
        }
    }

    // ── Режим доступа ─────────────────────────────────────────────────────

    fun requestUnlock() {
        _state.value = _state.value.copy(showUnlockDialog = true, unlockError = null)
    }

    fun dismissUnlock() {
        _state.value = _state.value.copy(showUnlockDialog = false, unlockError = null)
    }

    fun unlockFullAccess(password: String) {
        if (password == accessManager.getPassword()) {
            accessManager.enableFullAccess()
            _state.value = _state.value.copy(
                isRestricted     = false,
                showUnlockDialog = false,
                unlockError      = null
            )
        } else {
            _state.value = _state.value.copy(unlockError = "Неверный пароль")
        }
    }

    fun lock() {
        accessManager.enableRestrictedMode()
        _state.value = _state.value.copy(isRestricted = true)
    }

    fun isRestricted(): Boolean = accessManager.isRestricted()
    fun unlockFullAccess() { accessManager.enableFullAccess() }

    // ── Аналитика ─────────────────────────────────────────────────────────

    fun markRemoteSeen(remoteMs: Long) {
        viewModelScope.launch {
            cloudPrefs.setLastSeenRemoteModifiedAt(remoteMs)
            cloudPrefs.setPendingRemoteUpdate(false, remoteMs)
        }
    }

    fun saveStartDate(year: String, month: String) {
        val yearInt  = year.trim().toIntOrNull()
        val monthInt = month.trim().toIntOrNull()
        if (yearInt == null || yearInt < 2025) {
            _state.value = _state.value.copy(error = "Год должен быть >= 2025"); return
        }
        if (monthInt == null || monthInt !in 1..12) {
            _state.value = _state.value.copy(error = "Месяц должен быть 1..12"); return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(saving = true, error = null)
            analyticsPrefs.setStartDate(yearInt, monthInt)
            _state.value = _state.value.copy(saving = false, savedToast = true)
            _state.value = _state.value.copy(savedToast = false)
        }
    }

    // ── Облако ────────────────────────────────────────────────────────────

    fun setCloudEnabled(enabled: Boolean) {
        viewModelScope.launch { cloudPrefs.setEnabled(enabled) }
    }

    fun buildYandexAuthUrl(): String = Uri.Builder()
        .scheme("https").authority("oauth.yandex.ru")
        .appendPath("authorize")
        .appendQueryParameter("response_type", "token")
        .appendQueryParameter("client_id", YandexOAuthConfig.CLIENT_ID)
        .appendQueryParameter("redirect_uri", YandexOAuthConfig.REDIRECT_URI)
        .appendQueryParameter("scope", YandexOAuthConfig.SCOPE)
        .appendQueryParameter("force_confirm", "yes")
        .build().toString()

    fun disconnectCloud() {
        viewModelScope.launch {
            cloudPrefs.setEnabled(false)
            cloudPrefs.clearToken()
        }
    }

    fun backupNow() { scheduler.enqueueNow() }

    fun clearError() {
        viewModelScope.launch {
            cloudPrefs.setLastError(null)
            _state.value = _state.value.copy(error = null)
        }
    }

    fun askRestore() {
        _state.value = _state.value.copy(showRestoreConfirm = true, error = null)
    }

    fun cancelRestore() {
        _state.value = _state.value.copy(showRestoreConfirm = false)
    }

    fun hideRestartHint() {
        _state.value = _state.value.copy(showRestartHint = false)
    }

    fun restoreNow() {
        viewModelScope.launch {
            _state.value = _state.value.copy(
                saving             = true,
                error              = null,
                showRestoreConfirm = false,
            )

            val res = restoreManager.restoreLatest()

            if (res.isSuccess) {
                // Сбрасываем saving ДО recreate — ViewModel переживает пересоздание Activity,
                // и если оставить saving=true, новая Activity покажет диалог снова
                _state.value = _state.value.copy(saving = false)
                _recreateEvent.emit(Unit)
            } else {
                _state.value = _state.value.copy(
                    saving = false,
                    error  = res.exceptionOrNull()?.message,
                )
            }
        }
    }
}
