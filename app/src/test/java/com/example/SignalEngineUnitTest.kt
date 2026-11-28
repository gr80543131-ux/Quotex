package com.example

import com.example.data.market.MarketDataValidator
import com.example.domain.model.Candle
import com.example.domain.model.SignalDirection
import com.example.domain.model.SignalOutcome
import com.example.domain.model.TiePolicy
import com.example.domain.strategy.ConfluenceStrategyEngine
import com.example.domain.strategy.ResultEvaluationEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SignalEngineUnitTest {

  private fun generateTrendingCandles(
    count: Int,
    startTime: Long,
    startPrice: Double,
    stepDelta: Double,
  ): List<Candle> {
    return (0 until count).map { idx ->
      val open = startPrice + idx * stepDelta
      val close = open + stepDelta
      val high = maxOf(open, close) + kotlin.math.abs(stepDelta) * 0.3
      val low = minOf(open, close) - kotlin.math.abs(stepDelta) * 0.3
      Candle(
        timestampMillis = startTime + idx * 60_000L,
        open = open,
        high = high,
        low = low,
        close = close,
      )
    }
  }

  @Test
  fun confluenceEngine_bullishTrend_producesUpSignal() {
    val now = 1_700_000_040_000L
    val candles = generateTrendingCandles(count = 45, startTime = now - 45 * 60_000L, startPrice = 1.0800, stepDelta = 0.0004)
    val analysis = ConfluenceStrategyEngine.analyze(candles)

    assertEquals(SignalDirection.UP, analysis.direction)
    assertTrue(analysis.ema9 > analysis.ema21)
    assertTrue(analysis.macdHistogram > 0.0)
    assertTrue(analysis.confidenceScore >= 50)
  }

  @Test
  fun confluenceEngine_bearishTrend_producesDownSignal() {
    val now = 1_700_000_040_000L
    val candles = generateTrendingCandles(count = 45, startTime = now - 45 * 60_000L, startPrice = 1.1200, stepDelta = -0.0004)
    val analysis = ConfluenceStrategyEngine.analyze(candles)

    assertEquals(SignalDirection.DOWN, analysis.direction)
    assertTrue(analysis.ema9 < analysis.ema21)
    assertTrue(analysis.macdHistogram < 0.0)
  }

  @Test
  fun resultEvaluation_neverInfersFromDemoFeed() {
    val candles = generateTrendingCandles(count = 5, startTime = 60_000L, startPrice = 1.10, stepDelta = 0.001)
    val eval =
      ResultEvaluationEngine.evaluateFromMarketCandles(
        direction = SignalDirection.UP,
        entryPrice = 1.10,
        entryTimestampMillis = 60_000L,
        isDemoFeed = true,
        completedCandles = candles,
        tiePolicy = TiePolicy.REFUND,
        payoutPercent = 85,
      )

    assertEquals(SignalOutcome.DEMO_UNVERIFIED, eval.outcome)
    assertNull(eval.exitPrice)
  }

  @Test
  fun resultEvaluation_liveFeedUsesFirstCandleAtOrAfter60s() {
    val entryTs = 600_000L
    val candles =
      listOf(
        Candle(entryTs, 1.1000, 1.1005, 1.0995, 1.1000),
        Candle(entryTs + 60_000L, 1.1000, 1.1020, 1.0998, 1.1015),
        Candle(entryTs + 120_000L, 1.1015, 1.1016, 1.0900, 1.0910),
      )

    val upWin =
      ResultEvaluationEngine.evaluateFromMarketCandles(
        direction = SignalDirection.UP,
        entryPrice = 1.1000,
        entryTimestampMillis = entryTs,
        isDemoFeed = false,
        completedCandles = candles,
        tiePolicy = TiePolicy.REFUND,
        payoutPercent = 85,
      )
    assertEquals(SignalOutcome.WIN, upWin.outcome)
    assertEquals(1.1015, upWin.exitPrice!!, 0.00001)
    assertEquals(0.85, upWin.netReturnMultiplier!!, 0.0001)

    val downLoss =
      ResultEvaluationEngine.evaluateFromMarketCandles(
        direction = SignalDirection.DOWN,
        entryPrice = 1.1000,
        entryTimestampMillis = entryTs,
        isDemoFeed = false,
        completedCandles = candles,
        tiePolicy = TiePolicy.REFUND,
        payoutPercent = 85,
      )
    assertEquals(SignalOutcome.LOSS, downLoss.outcome)
    assertEquals(-1.0, downLoss.netReturnMultiplier!!, 0.0001)
  }

  @Test
  fun resultEvaluation_tieAppliesConfiguredPolicy() {
    val refundEval =
      ResultEvaluationEngine.evaluatePrices(
        direction = SignalDirection.UP,
        entryPrice = 1.08420,
        exitPrice = 1.08420,
        tiePolicy = TiePolicy.REFUND,
        payoutPercent = 85,
      )
    assertEquals(SignalOutcome.TIE, refundEval.outcome)
    assertEquals(0.0, refundEval.netReturnMultiplier!!, 0.0001)

    val halfLossEval =
      ResultEvaluationEngine.evaluatePrices(
        direction = SignalDirection.DOWN,
        entryPrice = 1.08420,
        exitPrice = 1.08420,
        tiePolicy = TiePolicy.HALF_LOSS,
        payoutPercent = 85,
      )
    assertEquals(SignalOutcome.TIE, halfLossEval.outcome)
    assertEquals(-0.5, halfLossEval.netReturnMultiplier!!, 0.0001)

    val fullLossEval =
      ResultEvaluationEngine.evaluatePrices(
        direction = SignalDirection.UP,
        entryPrice = 1.08420,
        exitPrice = 1.08420,
        tiePolicy = TiePolicy.LOSS,
        payoutPercent = 85,
      )
    assertEquals(SignalOutcome.TIE, fullLossEval.outcome)
    assertEquals(-1.0, fullLossEval.netReturnMultiplier!!, 0.0001)
  }

  @Test
  fun marketDataValidator_detectsMissingCandlesAndGaps() {
    val now = 6_000_000L
    val validCandles = generateTrendingCandles(36, startTime = now - 36 * 60_000L, startPrice = 1.1, stepDelta = 0.0001)
    assertTrue(MarketDataValidator.validate(validCandles, now).isValid)

    val tooFew = validCandles.take(34)
    assertFalse(MarketDataValidator.validate(tooFew, now).isValid)

    val gapped = validCandles.toMutableList().apply { removeAt(15) }
    val gapReport = MarketDataValidator.validate(gapped, now)
    assertFalse(gapReport.isValid)
    assertTrue(gapReport.hasTimestampGaps)
  }
}
