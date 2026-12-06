package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AiProviderConfig
import com.example.data.model.AiProviderMode
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.aileFinansDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ailefinans_local_prefs"
)

data class MacroOverrides(
    val annualInflationPct: Double = 38.1,
    val monthlyInflationPct: Double = 2.7,
    val policyRatePct: Double = 42.5,
    val depositNetAnnualPct: Double = 41.0
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val AI_PROVIDER_MODE = stringPreferencesKey("ai_provider_mode")
        val CUSTOM_API_KEY = stringPreferencesKey("custom_api_key")
        val CUSTOM_BASE_URL = stringPreferencesKey("custom_base_url")
        val CUSTOM_MODEL_NAME = stringPreferencesKey("custom_model_name")
        val ANNUAL_INFLATION = doublePreferencesKey("macro_annual_inflation")
        val MONTHLY_INFLATION = doublePreferencesKey("macro_monthly_inflation")
        val POLICY_RATE = doublePreferencesKey("macro_policy_rate")
        val DEPOSIT_NET_RATE = doublePreferencesKey("macro_deposit_net_rate")
    }

    val themeModeFlow: Flow<ThemeMode> = context.aileFinansDataStore.data.map { prefs ->
        val raw = prefs[Keys.THEME_MODE]
        ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.SYSTEM
    }

    val aiProviderConfigFlow: Flow<AiProviderConfig> = context.aileFinansDataStore.data.map { prefs ->
        val mode = AiProviderMode.entries.firstOrNull { it.name == prefs[Keys.AI_PROVIDER_MODE] }
            ?: AiProviderMode.BUILTIN_FIREBASE
        AiProviderConfig(
            mode = mode,
            customApiKey = prefs[Keys.CUSTOM_API_KEY] ?: "",
            customBaseUrl = prefs[Keys.CUSTOM_BASE_URL] ?: "https://api.openai.com/v1",
            customModelName = prefs[Keys.CUSTOM_MODEL_NAME] ?: when (mode) {
                AiProviderMode.CUSTOM_GEMINI -> "gemini-2.5-flash"
                AiProviderMode.CUSTOM_OPENAI_COMPATIBLE -> "gpt-4o-mini"
                AiProviderMode.BUILTIN_FIREBASE -> "gemini-4-hydrogen"
            }
        )
    }

    val macroOverridesFlow: Flow<MacroOverrides> = context.aileFinansDataStore.data.map { prefs ->
        MacroOverrides(
            annualInflationPct = prefs[Keys.ANNUAL_INFLATION] ?: 38.1,
            monthlyInflationPct = prefs[Keys.MONTHLY_INFLATION] ?: 2.7,
            policyRatePct = prefs[Keys.POLICY_RATE] ?: 42.5,
            depositNetAnnualPct = prefs[Keys.DEPOSIT_NET_RATE] ?: 41.0
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.aileFinansDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun saveAiProviderConfig(config: AiProviderConfig) {
        context.aileFinansDataStore.edit { prefs ->
            prefs[Keys.AI_PROVIDER_MODE] = config.mode.name
            prefs[Keys.CUSTOM_API_KEY] = config.customApiKey.trim()
            prefs[Keys.CUSTOM_BASE_URL] = config.customBaseUrl.trim()
            prefs[Keys.CUSTOM_MODEL_NAME] = config.customModelName.trim()
        }
    }

    suspend fun resetAiProviderToBuiltin() {
        context.aileFinansDataStore.edit { prefs ->
            prefs[Keys.AI_PROVIDER_MODE] = AiProviderMode.BUILTIN_FIREBASE.name
            prefs[Keys.CUSTOM_API_KEY] = ""
        }
    }

    suspend fun saveMacroOverrides(overrides: MacroOverrides) {
        context.aileFinansDataStore.edit { prefs ->
            prefs[Keys.ANNUAL_INFLATION] = overrides.annualInflationPct.coerceIn(1.0, 200.0)
            prefs[Keys.MONTHLY_INFLATION] = overrides.monthlyInflationPct.coerceIn(0.1, 40.0)
            prefs[Keys.POLICY_RATE] = overrides.policyRatePct.coerceIn(0.0, 150.0)
            prefs[Keys.DEPOSIT_NET_RATE] = overrides.depositNetAnnualPct.coerceIn(0.0, 150.0)
        }
    }
}
