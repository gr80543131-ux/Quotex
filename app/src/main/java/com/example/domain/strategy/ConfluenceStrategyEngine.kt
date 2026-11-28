package com.example.domain.strategy

import com.example.domain.model.Candle
import com.example.domain.model.SignalDirection
import kotlin.math.abs
import kotlin.math.roundToInt

enum class FactorBias {
  BULLISH,
  BEARISH,
  NEUTRAL,
}

data class ConfluenceFactor(
  val indicator: String,
  val reading: String,
  val detail: String,
  val bias: FactorBias,
)

data class SignalAnalysis(
  val direction: SignalDirection,
  val confidenceScore: Int,
  val entryPrice: Double,
  val entryTimestampMillis: Long,
  val ema9: Double,
  val ema21: Double,
  val rsi14: Double,
  val macdLine: Double,
  val macdSignal: Double,
  val macdHistogram: Double,
  val ema9Series: List<Double>,
  val ema21Series: List<Double>,
  val macdHistogramSeries: List<Double>,
  val factors: List<ConfluenceFactor>,
  val summaryNote: String,
)

/**
 * Educational confluence engine combining EMA 9/21, RSI 14, and MACD (12, 26, 9).
 *
 * The output confidence is a deterministic heuristic score reflecting indicator agreement,
 * NOT a statistically calibrated win probability.
 */
object ConfluenceStrategyEngine {
  const val MINIMUM_CANDLES = 35

  fun analyze(candles: List<Candle>): SignalAnalysis {
    require(candles.size >= MINIMUM_CANDLES) {
      "At least $MINIMUM_CANDLES completed 1m candles are required (got ${candles.size})."
    }

    val closes = candles.map { it.close }
    val lastCandle = candles.last()
    val entryPrice = lastCandle.close

    val ema9Series = computeEmaSeries(closes, 9)
    val ema21Series = computeEmaSeries(closes, 21)
    val ema9 = ema9Series.last()
    val ema21 = ema21Series.last()
    val prevEma9 = ema9Series[ema9Series.lastIndex - 1]
    val prevEma21 = ema21Series[ema21Series.lastIndex - 1]

    val rsi14 = computeRsi14(closes)
    val macd = computeMacd(closes)

    var bullScore = 0
    var bearScore = 0
    val factors = mutableListOf<ConfluenceFactor>()

    // 1. EMA 9/21 trend & crossover confluence
    val emaDiff = ema9 - ema21
    val freshBullCross = prevEma9 <= prevEma21 && ema9 > ema21
    val freshBearCross = prevEma9 >= prevEma21 && ema9 < ema21
    when {
      emaDiff > 0 && entryPrice >= ema9 -> {
        bullScore += if (freshBullCross) 36 else 28
        factors +=
          ConfluenceFactor(
            indicator = "EMA 9 / 21",
            reading = if (freshBullCross) "Bullish Cross" else "Bullish Trend",
            detail = "Price holding above rising EMA 9 > EMA 21",
            bias = FactorBias.BULLISH,
          )
      }
      emaDiff > 0 -> {
        bullScore += 16
        factors +=
          ConfluenceFactor(
            indicator = "EMA 9 / 21",
            reading = "Mild Bullish",
            detail = "EMA 9 above EMA 21; price testing fast average",
            bias = FactorBias.BULLISH,
          )
      }
      emaDiff < 0 && entryPrice <= ema9 -> {
        bearScore += if (freshBearCross) 36 else 28
        factors +=
          ConfluenceFactor(
            indicator = "EMA 9 / 21",
            reading = if (freshBearCross) "Bearish Cross" else "Bearish Trend",
            detail = "Price below declining EMA 9 < EMA 21",
            bias = FactorBias.BEARISH,
          )
      }
      emaDiff < 0 -> {
        bearScore += 16
        factors +=
          ConfluenceFactor(
            indicator = "EMA 9 / 21",
            reading = "Mild Bearish",
            detail = "EMA 9 below EMA 21; price bouncing toward EMA 9",
            bias = FactorBias.BEARISH,
          )
      }
      else -> {
        factors +=
          ConfluenceFactor(
            indicator = "EMA 9 / 21",
            reading = "Flat Convergence",
            detail = "Moving averages converged with no directional separation",
            bias = FactorBias.NEUTRAL,
          )
      }
    }

    // 2. RSI 14 momentum & exhaustion filter
    when {
      rsi14 in 52.0..69.5 -> {
        bullScore += 28
        factors +=
          ConfluenceFactor(
            indicator = "RSI (14)",
            reading = String.format(java.util.Locale.US, "%.1f • Bullish", rsi14),
            detail = "Positive momentum without overbought exhaustion",
            bias = FactorBias.BULLISH,
          )
      }
      rsi14 < 30.0 -> {
        bullScore += 22
        factors +=
          ConfluenceFactor(
            indicator = "RSI (14)",
            reading = String.format(java.util.Locale.US, "%.1f • Oversold", rsi14),
            detail = "Oversold stretch; mean-reversion bounce setup",
            bias = FactorBias.BULLISH,
          )
      }
      rsi14 in 30.5..48.0 -> {
        bearScore += 28
        factors +=
          ConfluenceFactor(
            indicator = "RSI (14)",
            reading = String.format(java.util.Locale.US, "%.1f • Bearish", rsi14),
            detail = "Downward momentum with room below 30",
            bias = FactorBias.BEARISH,
          )
      }
      rsi14 > 70.0 -> {
        bearScore += 22
        factors +=
          ConfluenceFactor(
            indicator = "RSI (14)",
            reading = String.format(java.util.Locale.US, "%.1f • Overbought", rsi14),
            detail = "Overbought stretch; pullback risk elevated",
            bias = FactorBias.BEARISH,
          )
      }
      else -> {
        factors +=
          ConfluenceFactor(
            indicator = "RSI (14)",
            reading = String.format(java.util.Locale.US, "%.1f • Midline", rsi14),
            detail = "Neutral 48–52 equilibrium zone",
            bias = FactorBias.NEUTRAL,
          )
      }
    }

    // 3. MACD (12, 26, 9) trend & histogram slope
    val histRising = macd.histogram > macd.prevHistogram
    val histFalling = macd.histogram < macd.prevHistogram
    when {
      macd.macdLine > macd.signalLine && macd.histogram > 0 && histRising -> {
        bullScore += 32
        factors +=
          ConfluenceFactor(
            indicator = "MACD (12,26,9)",
            reading = "Expanding Bullish",
            detail = "MACD above signal with rising positive histogram",
            bias = FactorBias.BULLISH,
          )
      }
      macd.macdLine > macd.signalLine -> {
        bullScore += 18
        factors +=
          ConfluenceFactor(
            indicator = "MACD (12,26,9)",
            reading = "Bullish Bias",
            detail = "MACD remains above signal line",
            bias = FactorBias.BULLISH,
          )
      }
      macd.macdLine < macd.signalLine && macd.histogram < 0 && histFalling -> {
        bearScore += 32
        factors +=
          ConfluenceFactor(
            indicator = "MACD (12,26,9)",
            reading = "Expanding Bearish",
            detail = "MACD below signal with deepening negative histogram",
            bias = FactorBias.BEARISH,
          )
      }
      macd.macdLine < macd.signalLine -> {
        bearScore += 18
        factors +=
          ConfluenceFactor(
            indicator = "MACD (12,26,9)",
            reading = "Bearish Bias",
            detail = "MACD remains below signal line",
            bias = FactorBias.BEARISH,
          )
      }
      else -> {
        factors +=
          ConfluenceFactor(
            indicator = "MACD (12,26,9)",
            reading = "Flat Histogram",
            detail = "Zero-momentum equilibrium between MACD and signal",
            bias = FactorBias.NEUTRAL,
          )
      }
    }

    val netEdge = bullScore - bearScore
    val direction =
      when {
        netEdge >= 22 -> SignalDirection.UP
        netEdge <= -22 -> SignalDirection.DOWN
        else -> SignalDirection.NEUTRAL
      }

    val rawConfidence =
      when (direction) {
        SignalDirection.UP -> (46 + (bullScore - bearScore) * 0.48).roundToInt().coerceIn(50, 94)
        SignalDirection.DOWN -> (46 + (bearScore - bullScore) * 0.48).roundToInt().coerceIn(50, 94)
        SignalDirection.NEUTRAL -> (48 - abs(netEdge)).coerceIn(25, 49)
      }

    val summaryNote =
      when (direction) {
        SignalDirection.UP ->
          "Bullish 1M confluence (EMA 9/21, RSI ${String.format(java.util.Locale.US, "%.1f", rsi14)}, MACD)."
        SignalDirection.DOWN ->
          "Bearish 1M confluence (EMA 9/21, RSI ${String.format(java.util.Locale.US, "%.1f", rsi14)}, MACD)."
        SignalDirection.NEUTRAL ->
          "Mixed signals across EMA, RSI, and MACD — wait for clearer alignment."
      }

    return SignalAnalysis(
      direction = direction,
      confidenceScore = rawConfidence,
      entryPrice = entryPrice,
      entryTimestampMillis = lastCandle.timestampMillis,
      ema9 = ema9,
      ema21 = ema21,
      rsi14 = rsi14,
      macdLine = macd.macdLine,
      macdSignal = macd.signalLine,
      macdHistogram = macd.histogram,
      ema9Series = ema9Series,
      ema21Series = ema21Series,
      macdHistogramSeries = macd.histogramSeries,
      factors = factors,
      summaryNote = summaryNote,
    )
  }

  fun computeEmaSeries(values: List<Double>, period: Int): List<Double> {
    if (values.isEmpty()) return emptyList()
    val k = 2.0 / (period + 1.0)
    val result = MutableList(values.size) { values.first() }
    if (values.size < period) {
      var ema = values.first()
      for (i in values.indices) {
        ema = if (i == 0) values[0] else values[i] * k + ema * (1.0 - k)
        result[i] = ema
      }
      return result
    }

    // Seed with SMA over the first `period` points
    val initialSma = values.subList(0, period).average()
    var runningAvg = 0.0
    for (i in 0 until period) {
      runningAvg += values[i]
      result[i] = runningAvg / (i + 1)
    }
    result[period - 1] = initialSma
    var ema = initialSma
    for (i in period until values.size) {
      ema = values[i] * k + ema * (1.0 - k)
      result[i] = ema
    }
    return result
  }

  fun computeRsi14(closes: List<Double>, period: Int = 14): Double {
    if (closes.size <= period) return 50.0
    var gainSum = 0.0
    var lossSum = 0.0
    for (i in 1..period) {
      val diff = closes[i] - closes[i - 1]
      if (diff >= 0) gainSum += diff else lossSum += -diff
    }
    var avgGain = gainSum / period
    var avgLoss = lossSum / period

    for (i in (period + 1) until closes.size) {
      val diff = closes[i] - closes[i - 1]
      val gain = if (diff > 0) diff else 0.0
      val loss = if (diff < 0) -diff else 0.0
      avgGain = (avgGain * (period - 1) + gain) / period
      avgLoss = (avgLoss * (period - 1) + loss) / period
    }

    if (avgLoss == 0.0 && avgGain == 0.0) return 50.0
    if (avgLoss == 0.0) return 100.0
    val rs = avgGain / avgLoss
    return 100.0 - (100.0 / (1.0 + rs))
  }

  data class MacdCalculation(
    val macdLine: Double,
    val signalLine: Double,
    val histogram: Double,
    val prevHistogram: Double,
    val histogramSeries: List<Double>,
  )

  fun computeMacd(closes: List<Double>): MacdCalculation {
    val ema12 = computeEmaSeries(closes, 12)
    val ema26 = computeEmaSeries(closes, 26)
    val macdLineSeries = closes.indices.map { idx -> ema12[idx] - ema26[idx] }
    val signalSeries = computeEmaSeries(macdLineSeries, 9)
    val histogramSeries =
      macdLineSeries.indices.map { idx -> macdLineSeries[idx] - signalSeries[idx] }
    val lastIdx = histogramSeries.lastIndex
    val prevIdx = (lastIdx - 1).coerceAtLeast(0)
    return MacdCalculation(
      macdLine = macdLineSeries[lastIdx],
      signalLine = signalSeries[lastIdx],
      histogram = histogramSeries[lastIdx],
      prevHistogram = histogramSeries[prevIdx],
      histogramSeries = histogramSeries,
    )
  }
}
