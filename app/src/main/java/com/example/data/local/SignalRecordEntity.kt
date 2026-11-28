package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.model.SignalDirection
import com.example.domain.model.SignalOutcome
import com.example.domain.model.TiePolicy

@Entity(tableName = "signal_records")
data class SignalRecordEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val pairSymbol: String,
  val direction: String,
  val confidenceScore: Int,
  val entryPrice: Double,
  val entryTimestampMillis: Long,
  val targetExitTimestampMillis: Long,
  val exitPrice: Double? = null,
  val exitCandleTimestampMillis: Long? = null,
  val outcome: String,
  val tiePolicyApplied: String,
  val payoutPercent: Int,
  val feedSourceName: String,
  val isDemoFeed: Boolean,
  val ema9: Double,
  val ema21: Double,
  val rsi14: Double,
  val macdLine: Double,
  val macdSignal: Double,
  val macdHistogram: Double,
  val summaryNote: String,
) {
  fun directionEnum(): SignalDirection =
    runCatching { SignalDirection.valueOf(direction) }.getOrDefault(SignalDirection.NEUTRAL)

  fun outcomeEnum(): SignalOutcome =
    runCatching { SignalOutcome.valueOf(outcome) }.getOrDefault(SignalOutcome.DEMO_UNVERIFIED)

  fun tiePolicyEnum(): TiePolicy =
    runCatching { TiePolicy.valueOf(tiePolicyApplied) }.getOrDefault(TiePolicy.REFUND)
}
