package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "doit_abie_prefs")

class PreferencesManager(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val FAMILY_NAME = stringPreferencesKey("family_name")
        val APPS_SCRIPT_URL = stringPreferencesKey("apps_script_url")
        val API_TOKEN = stringPreferencesKey("api_token")
        val AUTO_SYNC = booleanPreferencesKey("auto_sync")
        val AUTO_MONTHLY_REPORT = booleanPreferencesKey("auto_monthly_report")
        val HIDE_BALANCES = booleanPreferencesKey("hide_balances")
        val LAST_SYNC_MILLIS = longPreferencesKey("last_sync_millis")
        val SPREADSHEET_NAME = stringPreferencesKey("spreadsheet_name")
        val MONTHLY_BUDGET = longPreferencesKey("monthly_budget")
    }

    val preferences: Flow<AppPreferences> = context.dataStore.data.map { p ->
        val themeRaw = p[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        val theme = runCatching { ThemeMode.valueOf(themeRaw) }.getOrDefault(ThemeMode.SYSTEM)
        AppPreferences(
            themeMode = theme,
            familyName = p[Keys.FAMILY_NAME] ?: "Keluarga Abie",
            appsScriptUrl = p[Keys.APPS_SCRIPT_URL] ?: "",
            apiToken = p[Keys.API_TOKEN] ?: "",
            autoSync = p[Keys.AUTO_SYNC] ?: true,
            autoMonthlyReport = p[Keys.AUTO_MONTHLY_REPORT] ?: true,
            hideBalances = p[Keys.HIDE_BALANCES] ?: false,
            lastSyncMillis = p[Keys.LAST_SYNC_MILLIS] ?: 0L,
            spreadsheetName = p[Keys.SPREADSHEET_NAME] ?: "",
            monthlyBudget = p[Keys.MONTHLY_BUDGET] ?: 0L
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setFamilyName(name: String) {
        context.dataStore.edit { it[Keys.FAMILY_NAME] = name.trim().ifBlank { "Keluarga Abie" } }
    }

    suspend fun setSheetsConfig(url: String, token: String, autoSync: Boolean) {
        context.dataStore.edit {
            it[Keys.APPS_SCRIPT_URL] = url.trim()
            it[Keys.API_TOKEN] = token.trim()
            it[Keys.AUTO_SYNC] = autoSync
        }
    }

    suspend fun setAutoMonthlyReport(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_MONTHLY_REPORT] = enabled }
    }

    suspend fun setHideBalances(hide: Boolean) {
        context.dataStore.edit { it[Keys.HIDE_BALANCES] = hide }
    }

    suspend fun setMonthlyBudget(amount: Long) {
        context.dataStore.edit { it[Keys.MONTHLY_BUDGET] = amount.coerceAtLeast(0L) }
    }

    suspend fun recordSyncSuccess(spreadsheetName: String, timestamp: Long = System.currentTimeMillis()) {
        context.dataStore.edit {
            it[Keys.LAST_SYNC_MILLIS] = timestamp
            if (spreadsheetName.isNotBlank()) {
                it[Keys.SPREADSHEET_NAME] = spreadsheetName
            }
        }
    }
}
