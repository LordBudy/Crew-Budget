package com.ucepro.inventorycontrol.core.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class AnalyticsPrefs(
    private val dataStore: DataStore<Preferences>
) {
    private object Keys {
        val START_YEAR = intPreferencesKey("analytics_start_year")
        val START_MONTH = intPreferencesKey("analytics_start_month")
    }

    companion object {
        const val DEFAULT_YEAR = 2025
        const val DEFAULT_MONTH = 1
    }

    // ✅ Flow — чтобы Settings и Analytics могли подписаться и обновляться “сами”
    val startYearFlow: Flow<Int> =
        dataStore.data.map { it[Keys.START_YEAR] ?: DEFAULT_YEAR }

    val startMonthFlow: Flow<Int> =
        dataStore.data.map { it[Keys.START_MONTH] ?: DEFAULT_MONTH }

    suspend fun getStartYearOrDefault(defaultYear: Int = DEFAULT_YEAR): Int {
        return dataStore.data.map { it[Keys.START_YEAR] ?: defaultYear }.first()
    }

    suspend fun getStartMonthOrDefault(defaultMonth: Int = DEFAULT_MONTH): Int {
        return dataStore.data.map { it[Keys.START_MONTH] ?: defaultMonth }.first()
    }

    suspend fun setStartDate(year: Int, month: Int) {
        dataStore.edit { prefs ->
            prefs[Keys.START_YEAR] = year
            prefs[Keys.START_MONTH] = month
        }
    }
}
