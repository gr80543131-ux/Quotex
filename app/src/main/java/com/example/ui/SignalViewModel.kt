package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.SignalRecordEntity
import com.example.data.market.DemoMarketDataSource
import com.example.data.repository.SettingsRepository
import com.example.data.repository.SignalRepository
import com.example.data.repository.UserSettings
import com.example.domain.model.Candle
import com.example.domain.model.FeedValidationReport
import com.example.domain.model.SignalDirection
import com.example.domain.model.ThemeMode
import com.example.domain.model.TiePolicy
import com.example.domain.model.TradingPair
import com.example.domain.strategy.SignalAnalysis
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class HistoryFilter(val label: String) {
  ALL("All"),
  UP("UP"),
  DOWN("DOWN"),
  NEUTRAL("Neutral"),
}

sealed interface ScannerFeedState {
  data object Loading : ScannerFeedState

  data class Ready(
    val pair: TradingPair,
    val candles: List<Candle>,
    val analysis: SignalAnalysis,
    val validation: FeedValidationReport,
    val sourceName: String,
    val isDemoFeed: Boolean,
    val hasActiveScanSignal: Boolean,
    val lastScannedAtMillis: Long?,
  ) : ScannerFeedState

  data class Error(val message: String) : ScannerFeedState
}

data class SignalAppUiState(
  val settings: UserSettings = UserSettings(),
  val selectedPair: TradingPair = TradingPair.DEFAULT_PAIRS.first(),
  val scannerState: ScannerFeedState = ScannerFeedState.Loading,
  val isScanning: Boolean = false,
  val inspectedCandleIndex: Int? = null,
  val history: List<SignalRecordEntity> = emptyList(),
  val historyFilter: HistoryFilter = HistoryFilter.ALL,
  val statusMessage: String? = null,
) {
  val filteredHistory: List<SignalRecordEntity>
    get() =
      when (historyFilter) {
        HistoryFilter.ALL -> history
        HistoryFilter.UP -> history.filter { it.directionEnum() == SignalDirection.UP }
        HistoryFilter.DOWN -> history.filter { it.directionEnum() == SignalDirection.DOWN }
        HistoryFilter.NEUTRAL -> history.filter { it.directionEnum() == SignalDirection.NEUTRAL }
      }
}

class SignalViewModel(application: Application) : AndroidViewModel(application) {
  private val database = AppDatabase.getInstance(application)
  private val marketDataSource = DemoMarketDataSource()
  private val signalRepository = SignalRepository(database.signalDao(), marketDataSource)
  private val settingsRepository = SettingsRepository(application)

  private val scannerStateFlow = MutableStateFlow<ScannerFeedState>(ScannerFeedState.Loading)
  private val isScanningFlow = MutableStateFlow(false)
  private val inspectedCandleIndexFlow = MutableStateFlow<Int?>(null)
  private val historyFilterFlow = MutableStateFlow(HistoryFilter.ALL)
  private val statusMessageFlow = MutableStateFlow<String?>(null)

  val uiState: StateFlow<SignalAppUiState> =
    combine(
        settingsRepository.settingsFlow,
        scannerStateFlow,
        isScanningFlow,
        inspectedCandleIndexFlow,
        signalRepository.signalHistory,
        historyFilterFlow,
        statusMessageFlow,
      ) { values ->
        val settings = values[0] as UserSettings
        val scannerState = values[1] as ScannerFeedState
        val isScanning = values[2] as Boolean
        val inspectedIndex = values[3] as Int?
        @Suppress("UNCHECKED_CAST")
        val history = values[4] as List<SignalRecordEntity>
        val historyFilter = values[5] as HistoryFilter
        val statusMsg = values[6] as String?

        SignalAppUiState(
          settings = settings,
          selectedPair = TradingPair.bySymbol(settings.selectedPairSymbol),
          scannerState = scannerState,
          isScanning = isScanning,
          inspectedCandleIndex = inspectedIndex,
          history = history,
          historyFilter = historyFilter,
          statusMessage = statusMsg,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = SignalAppUiState(),
      )

  init {
    viewModelScope.launch {
      val initialSettings = settingsRepository.settingsFlow.first()
      loadChartPreview(TradingPair.bySymbol(initialSettings.selectedPairSymbol))
    }
  }

  fun selectPair(pair: TradingPair) {
    viewModelScope.launch {
      settingsRepository.setSelectedPair(pair.symbol)
      inspectedCandleIndexFlow.value = null
      loadChartPreview(pair)
    }
  }

  private suspend fun loadChartPreview(pair: TradingPair) {
    scannerStateFlow.value = ScannerFeedState.Loading
    runCatching { signalRepository.loadChartPreview(pair) }
      .onSuccess { preview ->
        scannerStateFlow.value =
          ScannerFeedState.Ready(
            pair = pair,
            candles = preview.snapshot.candles,
            analysis = preview.analysis,
            validation = preview.snapshot.validation,
            sourceName = preview.snapshot.sourceName,
            isDemoFeed = preview.snapshot.isDemoFeed,
            hasActiveScanSignal = false,
            lastScannedAtMillis = null,
          )
      }
      .onFailure { err ->
        scannerStateFlow.value =
          ScannerFeedState.Error(err.message ?: "Unable to load 1-minute candles.")
      }
  }

  fun scanMarket() {
    if (isScanningFlow.value) return
    viewModelScope.launch {
      isScanningFlow.value = true
      inspectedCandleIndexFlow.value = null
      val currentSettings = uiState.value.settings
      val pair = TradingPair.bySymbol(currentSettings.selectedPairSymbol)

      runCatching {
          signalRepository.scanMarket(
            pair = pair,
            tiePolicy = currentSettings.tiePolicy,
            payoutPercent = currentSettings.payoutPercent,
          )
        }
        .onSuccess { outcome ->
          scannerStateFlow.value =
            ScannerFeedState.Ready(
              pair = pair,
              candles = outcome.snapshot.candles,
              analysis = outcome.analysis,
              validation = outcome.snapshot.validation,
              sourceName = outcome.snapshot.sourceName,
              isDemoFeed = outcome.snapshot.isDemoFeed,
              hasActiveScanSignal = true,
              lastScannedAtMillis = outcome.snapshot.fetchedAtMillis,
            )
          statusMessageFlow.value =
            "Saved ${pair.symbol} ${outcome.analysis.direction.label} snapshot to history"
        }
        .onFailure { err ->
          scannerStateFlow.value =
            ScannerFeedState.Error(err.message ?: "Market scan failed validation.")
        }
      isScanningFlow.value = false
    }
  }

  fun setInspectedCandle(index: Int?) {
    inspectedCandleIndexFlow.value = index
  }

  fun setHistoryFilter(filter: HistoryFilter) {
    historyFilterFlow.value = filter
  }

  fun deleteSignal(id: Long) {
    viewModelScope.launch { signalRepository.deleteSignal(id) }
  }

  fun clearHistory() {
    viewModelScope.launch {
      signalRepository.clearHistory()
      statusMessageFlow.value = "Signal history cleared"
    }
  }

  fun setTiePolicy(policy: TiePolicy) {
    viewModelScope.launch { settingsRepository.setTiePolicy(policy) }
  }

  fun setPayoutPercent(percent: Int) {
    viewModelScope.launch { settingsRepository.setPayoutPercent(percent) }
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch { settingsRepository.setThemeMode(mode) }
  }

  fun clearStatusMessage() {
    statusMessageFlow.value = null
  }
}
