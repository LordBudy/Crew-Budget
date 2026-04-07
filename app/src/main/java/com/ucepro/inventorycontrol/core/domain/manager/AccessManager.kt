package com.ucepro.inventorycontrol.core.domain.manager

import com.ucepro.inventorycontrol.core.data.preferences.SettingsPrefs
import kotlinx.coroutines.flow.StateFlow

class AccessManager(
    private val prefs: SettingsPrefs
) {
    val isRestrictedFlow: StateFlow<Boolean> = prefs.restrictedFlow

    fun isRestricted(): Boolean = prefs.isRestrictedMode()

    fun getPassword(): String = prefs.getPassword()

    fun enableFullAccess() { prefs.setRestrictedMode(false) }

    fun enableRestrictedMode() { prefs.setRestrictedMode(true) }

}