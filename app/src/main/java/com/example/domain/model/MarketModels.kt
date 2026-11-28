package com.example.domain.model

import java.util.Locale

data class Candle(
  val timestampMillis: Long,
  val open: Double,
  val high: Double,
  val low: Double,
  val close: Double,
)

data class TradingPair(
  val symbol: String,
  val displayName: String,
  val decimals: Int,
  val pipSize: Double,
  val basePrice: Double,
  val assetClass: String,
) {
  fun formatPrice(price: Double): String = String.format(Locale.US, "%.${decimals}f", price)

  companion object {
    val DEFAULT_PAIRS =
      listOf(
        TradingPair("EUR/USD", "Euro / US Dollar", 5, 0.0001, 1.08420, "FX Major"),
        TradingPair("GBP/USD", "British Pound / USD", 5, 0.0001, 1.26850, "FX Major"),
        TradingPair("USD/JPY", "US Dollar / Yen", 3, 0.01, 152.340, "FX Major"),
        TradingPair("XAU/USD", "Gold Spot / USD", 2, 0.10, 2642.50, "Commodity"),
        TradingPair("BTC/USD", "Bitcoin / USD", 2, 1.00, 91450.00, "Crypto"),
        TradingPair("ETH/USD", "Ethereum / USD", 2, 0.10, 3210.40, "Crypto"),
      )

    fun bySymbol(symbol: String): TradingPair =
      DEFAULT_PAIRS.firstOrNull { it.symbol == symbol } ?: DEFAULT_PAIRS.first()
  }
}

enum class SignalDirection(val label: String) {
  UP("UP (CALL)"),
  DOWN("DOWN (PUT)"),
  NEUTRAL("NEUTRAL"),
}

enum class SignalOutcome(val label: String) {
  DEMO_UNVERIFIED("DEMO • UNVERIFIED"),
  PENDING("PENDING (+60s)"),
  WIN("WIN"),
  LOSS("LOSS"),
  TIE("TIE"),
}

enum class TiePolicy(
  val title: String,
  val shortLabel: String,
  val description: String,
  val returnMultiplier: Double,
) {
  REFUND(
    title = "Refund / Push",
    shortLabel = "Refund (0%)",
    description = "Stake is returned in full when exit close equals entry price.",
    returnMultiplier = 0.0,
  ),
  LOSS(
    title = "Count as Loss",
    shortLabel = "Loss (-100%)",
    description = "Exact price ties settle as a full loss (strict broker rule).",
    returnMultiplier = -1.0,
  ),
  HALF_LOSS(
    title = "Half Loss",
    shortLabel = "Half Loss (-50%)",
    description = "50% of stake is returned when exit close equals entry price.",
    returnMultiplier = -0.5,
  ),
}

enum class ThemeMode(val label: String) {
  DARK("Dark Terminal"),
  LIGHT("Light Paper"),
  SYSTEM("System Default"),
}

data class FeedValidationReport(
  val isValid: Boolean,
  val candleCount: Int,
  val minimumRequired: Int = 35,
  val hasTimestampGaps: Boolean,
  val isStale: Boolean,
  val ageSeconds: Long,
  val issues: List<String>,
)

data class MarketSnapshot(
  val pair: TradingPair,
  val candles: List<Candle>,
  val validation: FeedValidationReport,
  val sourceName: String,
  val isDemoFeed: Boolean,
  val fetchedAtMillis: Long,
)
