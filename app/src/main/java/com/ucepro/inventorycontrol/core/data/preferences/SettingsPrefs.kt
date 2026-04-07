package com.ucepro.inventorycontrol.core.data.preferences

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class SettingsPrefs(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
    private val _restrictedFlow = MutableStateFlow(
        prefs.getBoolean(KEY_RESTRICTED, true)
    )
    val restrictedFlow: StateFlow<Boolean> = _restrictedFlow

    companion object {
        private const val KEY_RESTRICTED = "restricted_mode"
        private const val KEY_PASSWORD = "access_password"
        const val DEFAULT_PASSWORD = "nissan219"
    }

    fun isRestrictedMode(): Boolean {
        return prefs.getBoolean(KEY_RESTRICTED, true) // по умолчанию ВКЛ
    }

    fun setRestrictedMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_RESTRICTED, enabled).apply()
        _restrictedFlow.value = enabled // 🔥 ТРИГГЕР ОБНОВЛЕНИЯ
    }

    fun getPassword(): String =
        prefs.getString(KEY_PASSWORD, DEFAULT_PASSWORD) ?: DEFAULT_PASSWORD

    fun setPassword(newPassword: String) {
        prefs.edit().putString(KEY_PASSWORD, newPassword).apply()
    }
}