package com.example.domain.strategy

import com.example.domain.model.Candle
import com.example.domain.model.SignalDirection
import com.example.domain.model.SignalOutcome
import com.example.domain.model.TiePolicy

data class SettlementEvaluation(
  val outcome: SignalOutcome,
  val exitPrice: Double?,
  val exitCandleTimestampMillis: Long?,
  val netReturnMultiplier: Double?,
  val explanation: String,
)

/**
 * Evaluates a 1-minute signal outcome using the first completed candle at/after
 * `createdAt + 60_000 ms`.
 *
 * Strictly refuses to infer results from a random/demo feed.
 */
object ResultEvaluationEngine {
  const val EXPIRY_WINDOW_MILLIS = 60_000L

  fun evaluateFromMarketCandles(
    direction: SignalDirection,
    entryPrice: Double,
    entryTimestampMillis: Long,
    isDemoFeed: Boolean,
    completedCandles: List<Candle>,
    tiePolicy: TiePolicy,
    payoutPercent: Int,
  ): SettlementEvaluation {
    if (isDemoFeed) {
      return SettlementEvaluation(
        outcome = SignalOutcome.DEMO_UNVERIFIED,
        exitPrice = null,
        exitCandleTimestampMillis = null,
        netReturnMultiplier = null,
        explanation =
          "Demo feed active — results are never inferred from simulated random candles.",
      )
    }

    if (direction == SignalDirection.NEUTRAL) {
      return SettlementEvaluation(
        outcome = SignalOutcome.PENDING,
        exitPrice = null,
        exitCandleTimestampMillis = null,
        netReturnMultiplier = null,
        explanation = "Neutral setup — no directional trade was issued.",
      )
    }

    val targetExpiryMillis = entryTimestampMillis + EXPIRY_WINDOW_MILLIS
    val exitCandle =
      completedCandles
        .sortedBy { it.timestampMillis }
        .firstOrNull { it.timestampMillis >= targetExpiryMillis }
        ?: return SettlementEvaluation(
          outcome = SignalOutcome.PENDING,
          exitPrice = null,
          exitCandleTimestampMillis = null,
          netReturnMultiplier = null,
          explanation = "Awaiting first completed candle at or after +60s expiry.",
        )

    return evaluatePrices(
      direction = direction,
      entryPrice = entryPrice,
      exitPrice = exitCandle.close,
      exitCandleTimestampMillis = exitCandle.timestampMillis,
      tiePolicy = tiePolicy,
      payoutPercent = payoutPercent,
    )
  }

  fun evaluatePrices(
    direction: SignalDirection,
    entryPrice: Double,
    exitPrice: Double,
    exitCandleTimestampMillis: Long? = null,
    tiePolicy: TiePolicy,
    payoutPercent: Int,
  ): SettlementEvaluation {
    if (direction == SignalDirection.NEUTRAL) {
      return SettlementEvaluation(
        outcome = SignalOutcome.PENDING,
        exitPrice = exitPrice,
        exitCandleTimestampMillis = exitCandleTimestampMillis,
        netReturnMultiplier = 0.0,
        explanation = "Neutral signal has no directional settlement rule.",
      )
    }

    val outcome =
      when {
        exitPrice == entryPrice -> SignalOutcome.TIE
        direction == SignalDirection.UP && exitPrice > entryPrice -> SignalOutcome.WIN
        direction == SignalDirection.DOWN && exitPrice < entryPrice -> SignalOutcome.WIN
        else -> SignalOutcome.LOSS
      }

    val multiplier =
      when (outcome) {
        SignalOutcome.WIN -> payoutPercent / 100.0
        SignalOutcome.LOSS -> -1.0
        SignalOutcome.TIE -> tiePolicy.returnMultiplier
        SignalOutcome.DEMO_UNVERIFIED,
        SignalOutcome.PENDING -> null
      }

    val explanation =
      when (outcome) {
        SignalOutcome.WIN ->
          "${direction.label} won (+${payoutPercent}%): exit close beat entry price."
        SignalOutcome.LOSS ->
          "${direction.label} lost (-100%): exit close moved against direction."
        SignalOutcome.TIE ->
          "Exit close equaled entry price — settled via ${tiePolicy.title} (${tiePolicy.shortLabel})."
        SignalOutcome.DEMO_UNVERIFIED,
        SignalOutcome.PENDING -> "Unsettled."
      }

    return SettlementEvaluation(
      outcome = outcome,
      exitPrice = exitPrice,
      exitCandleTimestampMillis = exitCandleTimestampMillis,
      netReturnMultiplier = multiplier,
      explanation = explanation,
    )
  }
}
