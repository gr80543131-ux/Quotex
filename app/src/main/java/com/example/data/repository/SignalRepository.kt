package com.example.data.repository

import com.example.data.local.SignalDao
import com.example.data.local.SignalRecordEntity
import com.example.data.market.MarketDataSource
import com.example.domain.model.MarketSnapshot
import com.example.domain.model.TiePolicy
import com.example.domain.model.TradingPair
import com.example.domain.strategy.ConfluenceStrategyEngine
import com.example.domain.strategy.ResultEvaluationEngine
import com.example.domain.strategy.SignalAnalysis
import kotlinx.coroutines.flow.Flow

data class ScanOutcome(
  val snapshot: MarketSnapshot,
  val analysis: SignalAnalysis,
  val savedRecord: SignalRecordEntity,
)

data class ChartPreviewData(
  val snapshot: MarketSnapshot,
  val analysis: SignalAnalysis,
)

class SignalRepository(
  private val signalDao: SignalDao,
  private val marketDataSource: MarketDataSource,
) {
  val signalHistory: Flow<List<SignalRecordEntity>> = signalDao.observeAllSignals()

  suspend fun loadChartPreview(pair: TradingPair): ChartPreviewData {
    val snapshot = marketDataSource.fetchCompleted1mCandles(pair = pair, count = 60)
    require(snapshot.validation.isValid) {
      snapshot.validation.issues.firstOrNull() ?: "Market feed validation failed."
    }
    val analysis = ConfluenceStrategyEngine.analyze(snapshot.candles)
    return ChartPreviewData(snapshot = snapshot, analysis = analysis)
  }

  suspend fun scanMarket(
    pair: TradingPair,
    tiePolicy: TiePolicy,
    payoutPercent: Int,
  ): ScanOutcome {
    val snapshot = marketDataSource.fetchCompleted1mCandles(pair = pair, count = 60)
    require(snapshot.validation.isValid) {
      snapshot.validation.issues.firstOrNull() ?: "Market feed validation failed."
    }
    val analysis = ConfluenceStrategyEngine.analyze(snapshot.candles)

    val evaluation =
      ResultEvaluationEngine.evaluateFromMarketCandles(
        direction = analysis.direction,
        entryPrice = analysis.entryPrice,
        entryTimestampMillis = analysis.entryTimestampMillis,
        isDemoFeed = snapshot.isDemoFeed,
        completedCandles = snapshot.candles,
        tiePolicy = tiePolicy,
        payoutPercent = payoutPercent,
      )

    val entity =
      SignalRecordEntity(
        pairSymbol = pair.symbol,
        direction = analysis.direction.name,
        confidenceScore = analysis.confidenceScore,
        entryPrice = analysis.entryPrice,
        entryTimestampMillis = analysis.entryTimestampMillis,
        targetExitTimestampMillis =
          analysis.entryTimestampMillis + ResultEvaluationEngine.EXPIRY_WINDOW_MILLIS,
        exitPrice = evaluation.exitPrice,
        exitCandleTimestampMillis = evaluation.exitCandleTimestampMillis,
        outcome = evaluation.outcome.name,
        tiePolicyApplied = tiePolicy.name,
        payoutPercent = payoutPercent,
        feedSourceName = snapshot.sourceName,
        isDemoFeed = snapshot.isDemoFeed,
        ema9 = analysis.ema9,
        ema21 = analysis.ema21,
        rsi14 = analysis.rsi14,
        macdLine = analysis.macdLine,
        macdSignal = analysis.macdSignal,
        macdHistogram = analysis.macdHistogram,
        summaryNote = analysis.summaryNote,
      )

    val insertedId = signalDao.insertSignal(entity)
    return ScanOutcome(
      snapshot = snapshot,
      analysis = analysis,
      savedRecord = entity.copy(id = insertedId),
    )
  }

  suspend fun deleteSignal(id: Long) {
    signalDao.deleteSignalById(id)
  }

  suspend fun clearHistory() {
    signalDao.clearAllSignals()
  }
}
