package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.ThemeMode
import com.example.domain.model.TiePolicy
import com.example.domain.model.TradingPair
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "signal_pulse_settings")

data class UserSettings(
  val selectedPairSymbol: String = TradingPair.DEFAULT_PAIRS.first().symbol,
  val tiePolicy: TiePolicy = TiePolicy.REFUND,
  val payoutPercent: Int = 85,
  val themeMode: ThemeMode = ThemeMode.DARK,
)

class SettingsRepository(private val context: Context) {
  private object Keys {
    val SELECTED_PAIR = stringPreferencesKey("selected_pair_symbol")
    val TIE_POLICY = stringPreferencesKey("tie_policy")
    val PAYOUT_PERCENT = intPreferencesKey("payout_percent")
    val THEME_MODE = stringPreferencesKey("theme_mode")
  }

  val settingsFlow: Flow<UserSettings> =
    context.settingsDataStore.data.map { prefs ->
      UserSettings(
        selectedPairSymbol =
          prefs[Keys.SELECTED_PAIR] ?: TradingPair.DEFAULT_PAIRS.first().symbol,
        tiePolicy =
          runCatching { TiePolicy.valueOf(prefs[Keys.TIE_POLICY] ?: TiePolicy.REFUND.name) }
            .getOrDefault(TiePolicy.REFUND),
        payoutPercent = (prefs[Keys.PAYOUT_PERCENT] ?: 85).coerceIn(60, 98),
        themeMode =
          runCatching { ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name) }
            .getOrDefault(ThemeMode.DARK),
      )
    }

  suspend fun setSelectedPair(symbol: String) {
    context.settingsDataStore.edit { it[Keys.SELECTED_PAIR] = symbol }
  }

  suspend fun setTiePolicy(policy: TiePolicy) {
    context.settingsDataStore.edit { it[Keys.TIE_POLICY] = policy.name }
  }

  suspend fun setPayoutPercent(percent: Int) {
    context.settingsDataStore.edit { it[Keys.PAYOUT_PERCENT] = percent.coerceIn(60, 98) }
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
  }
}
