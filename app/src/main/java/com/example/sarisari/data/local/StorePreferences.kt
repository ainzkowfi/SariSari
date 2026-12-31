package com.example.sarisari.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.storeDataStore: DataStore<Preferences> by preferencesDataStore(name = "sarisari_prefs")

data class StoreSettings(
    val storeName: String = "My Sari-Sari Store",
    val beepEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val defaultZoom: Float = 1.2f,
    val lastBackupMillis: Long = 0L,
    val lowStockThreshold: Int = 5,
    val onboardingCompleted: Boolean = false
)

internal fun shouldShowInitialOnboarding(
    onboardingFlag: Boolean?,
    hasExistingProducts: Boolean,
    hasExistingSales: Boolean,
    hasCustomizedSettings: Boolean
): Boolean {
    if (onboardingFlag != null) return !onboardingFlag
    return !(hasExistingProducts || hasExistingSales || hasCustomizedSettings)
}

class StorePreferences(private val context: Context) {
    private object Keys {
        val STORE_NAME = stringPreferencesKey("store_name")
        val BEEP_ENABLED = booleanPreferencesKey("beep_enabled")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val DEFAULT_ZOOM = floatPreferencesKey("default_zoom")
        val LAST_BACKUP_MILLIS = longPreferencesKey("last_backup_millis")
        val LOW_STOCK_THRESHOLD = intPreferencesKey("low_stock_threshold")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val NO_SKU_AUTO_FAVORITE_MIGRATED = booleanPreferencesKey("no_sku_auto_favorite_migrated")
    }

    val settingsFlow: Flow<StoreSettings> = context.storeDataStore.data.map { prefs ->
        StoreSettings(
            storeName = prefs[Keys.STORE_NAME] ?: "My Sari-Sari Store",
            beepEnabled = prefs[Keys.BEEP_ENABLED] ?: true,
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            defaultZoom = prefs[Keys.DEFAULT_ZOOM] ?: 1.2f,
            lastBackupMillis = prefs[Keys.LAST_BACKUP_MILLIS] ?: 0L,
            lowStockThreshold = (prefs[Keys.LOW_STOCK_THRESHOLD] ?: 5).coerceAtLeast(0),
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false
        )
    }

    val onboardingCompletedFlow: Flow<Boolean?> = context.storeDataStore.data.map { prefs ->
        prefs[Keys.ONBOARDING_COMPLETED]
    }

    val hasAnySavedSettingFlow: Flow<Boolean> = context.storeDataStore.data.map { prefs ->
        prefs[Keys.STORE_NAME] != null ||
            prefs[Keys.BEEP_ENABLED] != null ||
            prefs[Keys.VIBRATION_ENABLED] != null ||
            prefs[Keys.LAST_BACKUP_MILLIS] != null ||
            prefs[Keys.LOW_STOCK_THRESHOLD] != null
    }

    suspend fun updateStoreName(name: String) {
        context.storeDataStore.edit { it[Keys.STORE_NAME] = name.trim().ifEmpty { "My Sari-Sari Store" } }
    }

    suspend fun setBeepEnabled(enabled: Boolean) {
        context.storeDataStore.edit { it[Keys.BEEP_ENABLED] = enabled }
    }

    suspend fun setVibrationEnabled(enabled: Boolean) {
        context.storeDataStore.edit { it[Keys.VIBRATION_ENABLED] = enabled }
    }

    suspend fun setLastBackupMillis(millis: Long) {
        context.storeDataStore.edit { it[Keys.LAST_BACKUP_MILLIS] = millis }
    }

    suspend fun setLowStockThreshold(threshold: Int) {
        context.storeDataStore.edit { it[Keys.LOW_STOCK_THRESHOLD] = threshold.coerceAtLeast(0) }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.storeDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun saveOnboardingSetup(
        storeName: String,
        lowStockThreshold: Int,
        beepEnabled: Boolean,
        vibrationEnabled: Boolean
    ) {
        context.storeDataStore.edit { prefs ->
            prefs[Keys.STORE_NAME] = storeName.trim().ifEmpty { "My Sari-Sari Store" }
            prefs[Keys.LOW_STOCK_THRESHOLD] = lowStockThreshold.coerceAtLeast(0)
            prefs[Keys.BEEP_ENABLED] = beepEnabled
            prefs[Keys.VIBRATION_ENABLED] = vibrationEnabled
            prefs[Keys.ONBOARDING_COMPLETED] = true
        }
    }

    suspend fun isNoSkuAutoFavoriteMigrated(): Boolean =
        context.storeDataStore.data.first()[Keys.NO_SKU_AUTO_FAVORITE_MIGRATED] ?: false

    suspend fun markNoSkuAutoFavoriteMigrated() {
        context.storeDataStore.edit { it[Keys.NO_SKU_AUTO_FAVORITE_MIGRATED] = true }
    }
}
