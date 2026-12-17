package com.example.watchdog

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.CurrencyCode
import com.example.data.WatchdogSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.watchdogDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "magpie_watchdog_prefs"
)

class WatchdogPreferencesStore(private val context: Context) {

    companion object {
        private val KEY_OUTAGE_ALERTS = booleanPreferencesKey("outage_alerts_enabled")
        private val KEY_QUOTA_ALERTS = booleanPreferencesKey("quota_renewal_alerts_enabled")
        private val KEY_INTERVAL_MINUTES = longPreferencesKey("watchdog_interval_minutes")
        private val KEY_UNUSED_THRESHOLD = intPreferencesKey("renewal_unused_threshold_pct")
        private val KEY_CURRENCY_CODE = stringPreferencesKey("analytics_currency_code")
    }

    val settingsFlow: Flow<WatchdogSettings> = context.applicationContext.watchdogDataStore.data.map { prefs ->
        WatchdogSettings(
            outageAlertsEnabled = prefs[KEY_OUTAGE_ALERTS] ?: false,
            quotaRenewalAlertsEnabled = prefs[KEY_QUOTA_ALERTS] ?: false,
            intervalMinutes = (prefs[KEY_INTERVAL_MINUTES] ?: 30L).coerceIn(15L, 240L),
            renewalUnusedThresholdPct = (prefs[KEY_UNUSED_THRESHOLD] ?: 35).coerceIn(10, 90),
            currencyCode = CurrencyCode.fromName(prefs[KEY_CURRENCY_CODE])
        )
    }

    suspend fun getSettingsOnce(): WatchdogSettings = settingsFlow.first()

    suspend fun updateSettings(transform: (WatchdogSettings) -> WatchdogSettings): WatchdogSettings {
        var updated = getSettingsOnce()
        context.applicationContext.watchdogDataStore.edit { prefs ->
            updated = transform(
                WatchdogSettings(
                    outageAlertsEnabled = prefs[KEY_OUTAGE_ALERTS] ?: false,
                    quotaRenewalAlertsEnabled = prefs[KEY_QUOTA_ALERTS] ?: false,
                    intervalMinutes = (prefs[KEY_INTERVAL_MINUTES] ?: 30L).coerceIn(15L, 240L),
                    renewalUnusedThresholdPct = (prefs[KEY_UNUSED_THRESHOLD] ?: 35).coerceIn(10, 90),
                    currencyCode = CurrencyCode.fromName(prefs[KEY_CURRENCY_CODE])
                )
            )
            prefs[KEY_OUTAGE_ALERTS] = updated.outageAlertsEnabled
            prefs[KEY_QUOTA_ALERTS] = updated.quotaRenewalAlertsEnabled
            prefs[KEY_INTERVAL_MINUTES] = updated.intervalMinutes.coerceIn(15L, 240L)
            prefs[KEY_UNUSED_THRESHOLD] = updated.renewalUnusedThresholdPct.coerceIn(10, 90)
            prefs[KEY_CURRENCY_CODE] = updated.currencyCode.name
        }
        return updated
    }
}
