package com.example.data.market

import com.example.domain.model.Candle
import com.example.domain.model.FeedValidationReport
import com.example.domain.model.MarketSnapshot
import com.example.domain.model.TradingPair
import com.example.domain.strategy.ConfluenceStrategyEngine
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random
import kotlinx.coroutines.delay

/**
 * Abstraction for 1-minute completed OHLC candle feeds.
 *
 * Replace [DemoMarketDataSource] with a licensed provider implementation:
 * - Return at least 35 completed 1-minute OHLC candles for the selected pair.
 * - Validate timestamps, missing candles, and stale data via [MarketDataValidator].
 * - Do not label a feed as OTC unless the provider confirms it is the same OTC instrument.
 * - Keep API keys on a backend; do not hardcode secrets in the Android APK.
 */
interface MarketDataSource {
  val sourceName: String
  val isDemoFeed: Boolean

  suspend fun fetchCompleted1mCandles(pair: TradingPair, count: Int = 60): MarketSnapshot
}

object MarketDataValidator {
  private const val ONE_MINUTE_MS = 60_000L
  private const val STALE_THRESHOLD_SECONDS = 120L

  fun validate(
    candles: List<Candle>,
    nowMillis: Long = System.currentTimeMillis(),
  ): FeedValidationReport {
    val issues = mutableListOf<String>()
    if (candles.size < ConfluenceStrategyEngine.MINIMUM_CANDLES) {
      issues +=
        "Insufficient history: ${candles.size} candles (minimum ${ConfluenceStrategyEngine.MINIMUM_CANDLES} required)."
    }

    var hasGaps = false
    for (i in 1 until candles.size) {
      val delta = candles[i].timestampMillis - candles[i - 1].timestampMillis
      if (delta <= 0L) {
        hasGaps = true
        issues += "Non-ascending candle timestamp at index $i."
        break
      } else if (delta != ONE_MINUTE_MS) {
        hasGaps = true
        issues += "Missing or irregular candle interval (${delta / 1000}s) at index $i."
        break
      }
    }

    val lastTimestamp = candles.lastOrNull()?.timestampMillis ?: 0L
    val ageSeconds = if (lastTimestamp > 0L) max(0L, (nowMillis - lastTimestamp) / 1000L) else 0L
    val isStale = candles.isEmpty() || ageSeconds > STALE_THRESHOLD_SECONDS
    if (candles.isNotEmpty() && isStale) {
      issues += "Feed is stale: latest completed candle is ${ageSeconds}s old."
    }

    return FeedValidationReport(
      isValid = issues.isEmpty(),
      candleCount = candles.size,
      minimumRequired = ConfluenceStrategyEngine.MINIMUM_CANDLES,
      hasTimestampGaps = hasGaps,
      isStale = isStale,
      ageSeconds = ageSeconds,
      issues = issues,
    )
  }
}

/**
 * Simulated 1-minute market feed for UI demonstration and educational testing.
 *
 * Not connected to Quotex and NOT suitable for live trading decisions.
 */
class DemoMarketDataSource : MarketDataSource {
  override val sourceName: String = "DemoMarketDataSource (Simulated)"
  override val isDemoFeed: Boolean = true

  private var scanCounter = 0

  override suspend fun fetchCompleted1mCandles(pair: TradingPair, count: Int): MarketSnapshot {
    // Brief realistic async delay to simulate network/feed fetch
    delay(280L)

    val safeCount = max(count, 45)
    val nowMillis = System.currentTimeMillis()
    // Align to the latest completed 1-minute candle boundary
    val latestCompletedMinute = (nowMillis / 60_000L) * 60_000L - 60_000L
    val startMinute = latestCompletedMinute - (safeCount - 1) * 60_000L

    scanCounter += 1
    val rng = Random(nowMillis xor (pair.symbol.hashCode().toLong() shl 16) xor scanCounter.toLong())

    // Pick a regime so scans showcase realistic bullish, bearish, and mixed market structure
    val regime =
      when (scanCounter % 5) {
        1, 3 -> 1.0 // Bullish drift
        2, 4 -> -1.0 // Bearish drift
        else -> 0.0 // Range / mixed
      }

    val candles = ArrayList<Candle>(safeCount)
    var prevClose = pair.basePrice * (1.0 + (rng.nextDouble() - 0.5) * 0.004)
    val baseVolatility = pair.pipSize * 4.2

    for (i in 0 until safeCount) {
      val ts = startMinute + i * 60_000L
      val progress = i.toDouble() / safeCount.toDouble()

      // Smooth wave + late-session momentum impulse so EMA9/21 and MACD react organically
      val wave = kotlin.math.sin(i * 0.24) * baseVolatility * 0.65
      val lateBias =
        if (progress > 0.55) {
          regime * baseVolatility * (0.45 + rng.nextDouble() * 0.75)
        } else {
          (rng.nextDouble() - 0.5) * baseVolatility * 0.8
        }

      val noise = (rng.nextDouble() - 0.5) * baseVolatility * 1.35
      val open = prevClose
      val delta = wave * 0.25 + lateBias + noise
      val close = (open + delta).coerceAtLeast(pair.pipSize * 10)
      val bodyHigh = max(open, close)
      val bodyLow = min(open, close)
      val upperWick = abs(rng.nextDouble()) * baseVolatility * 0.85
      val lowerWick = abs(rng.nextDouble()) * baseVolatility * 0.85
      val high = bodyHigh + upperWick
      val low = (bodyLow - lowerWick).coerceAtLeast(pair.pipSize)

      candles +=
        Candle(
          timestampMillis = ts,
          open = open,
          high = high,
          low = low,
          close = close,
        )
      prevClose = close
    }

    val validation = MarketDataValidator.validate(candles, nowMillis)
    return MarketSnapshot(
      pair = pair,
      candles = candles,
      validation = validation,
      sourceName = sourceName,
      isDemoFeed = isDemoFeed,
      fetchedAtMillis = nowMillis,
    )
  }
}
