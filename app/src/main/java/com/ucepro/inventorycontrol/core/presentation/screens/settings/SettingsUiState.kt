package com.ucepro.inventorycontrol.core.presentation.screens.settings

data class SettingsUiState(
    // Аналитика
    val startYear: String = "2025",
    val startMonth: String = "1",

    // Облако
    val cloudEnabled: Boolean = false,
    val cloudConnected: Boolean = false,
    val cloudDirty: Boolean = false,
    val lastBackupAt: Long = 0L,

    // UI
    val saving: Boolean = false,
    val error: String? = null,
    val savedToast: Boolean = false,

    // Диалоги
    val showTokenDialog: Boolean = false,
    val tokenInput: String = "",

    val showRestoreConfirm: Boolean = false,
    val showRestartHint: Boolean = false,

    val pendingRemoteUpdate: Boolean = false,
    val remoteModifiedAt: Long = 0L,

    // Режим доступа
    val isRestricted: Boolean = true,
    val showUnlockDialog: Boolean = false,   // показать диалог ввода пароля
    val unlockError: String? = null,         // ошибка неверного пароля
)
