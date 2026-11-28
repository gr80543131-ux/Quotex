package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CandlestickChart
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.TradingPair
import com.example.domain.strategy.ResultEvaluationEngine
import com.example.ui.ScannerFeedState
import com.example.ui.SignalAppUiState
import com.example.ui.components.CandlestickChartCard
import com.example.ui.components.ConfluenceFactorRow
import com.example.ui.components.DemoFeedBanner
import com.example.ui.components.DirectionBadge
import com.example.ui.components.FeedValidationPill
import com.example.ui.components.HeuristicConfidenceBar
import com.example.ui.components.PairSelectorStrip
import com.example.ui.components.TimeFormatters
import com.example.ui.theme.LocalSignalPalette
import com.example.ui.theme.MonoNumericStyle

@Composable
fun ScannerScreen(
  uiState: SignalAppUiState,
  onSelectPair: (TradingPair) -> Unit,
  onScanMarket: () -> Unit,
  onInspectCandle: (Int?) -> Unit,
  modifier: Modifier = Modifier,
) {
  val signalPalette = LocalSignalPalette.current
  val scrollState = rememberScrollState()

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .widthIn(max = 680.dp)
          .verticalScroll(scrollState)
          .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Header Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "Signal Pulse",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = "1M Confluence Scanner • EMA 9/21 + RSI 14 + MACD",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        if (uiState.scannerState is ScannerFeedState.Ready) {
          FeedValidationPill(validation = uiState.scannerState.validation)
        }
      }

      DemoFeedBanner()

      PairSelectorStrip(
        pairs = TradingPair.DEFAULT_PAIRS,
        selectedPair = uiState.selectedPair,
        onSelectPair = onSelectPair,
      )

      when (val feed = uiState.scannerState) {
        is ScannerFeedState.Loading -> {
          Surface(
            modifier =
              Modifier.fillMaxWidth()
                .height(290.dp)
                .border(1.dp, signalPalette.borderSubtle, MaterialTheme.shapes.large),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
          ) {
            Box(contentAlignment = Alignment.Center) {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(modifier = Modifier.size(32.dp), strokeWidth = 3.dp)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                  text = "Loading 1M completed candles…",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }

        is ScannerFeedState.Error -> {
          Surface(
            modifier =
              Modifier.fillMaxWidth()
                .border(
                  1.dp,
                  signalPalette.bearish.copy(alpha = 0.5f),
                  MaterialTheme.shapes.large,
                ),
            shape = MaterialTheme.shapes.large,
            color = signalPalette.bearishContainer.copy(alpha = 0.35f),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text(
                text = "Feed Validation Error",
                style = MaterialTheme.typography.titleMedium,
                color = signalPalette.bearish,
              )
              Text(
                text = feed.message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              OutlinedButton(
                onClick = onScanMarket,
                modifier = Modifier.testTag("retry_scan_button"),
              ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Retry Scan")
              }
            }
          }
        }

        is ScannerFeedState.Ready -> {
          CandlestickChartCard(
            pair = feed.pair,
            candles = feed.candles,
            ema9Series = feed.analysis.ema9Series,
            ema21Series = feed.analysis.ema21Series,
            macdHistogramSeries = feed.analysis.macdHistogramSeries,
            entryPrice = if (feed.hasActiveScanSignal) feed.analysis.entryPrice else null,
            inspectedIndex = uiState.inspectedCandleIndex,
            onInspectCandle = onInspectCandle,
          )

          // Primary Scan Market CTA
          Button(
            onClick = onScanMarket,
            enabled = !uiState.isScanning,
            modifier =
              Modifier.fillMaxWidth()
                .height(54.dp)
                .testTag("scan_market_button"),
            shape = MaterialTheme.shapes.medium,
            contentPadding = PaddingValues(horizontal = 20.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
              ),
          ) {
            if (uiState.isScanning) {
              CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.4.dp,
                color = MaterialTheme.colorScheme.onPrimary,
              )
              Spacer(modifier = Modifier.width(10.dp))
              Text(
                text = "Scanning 1M Confluence…",
                style = MaterialTheme.typography.labelLarge,
              )
            } else {
              Icon(
                imageVector = Icons.Rounded.Radar,
                contentDescription = "Scan market",
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text =
                  if (feed.hasActiveScanSignal) stringResource(R.string.action_rescan)
                  else stringResource(R.string.action_scan_market),
                style = MaterialTheme.typography.labelLarge,
              )
            }
          }

          // Active Signal Output or Pre-Scan Prompt
          AnimatedVisibility(
            visible = feed.hasActiveScanSignal,
            enter = fadeIn() + slideInVertically { it / 6 },
          ) {
            SignalResultCard(feed = feed)
          }

          if (!feed.hasActiveScanSignal) {
            Surface(
              modifier =
                Modifier.fillMaxWidth()
                  .border(1.dp, signalPalette.borderSubtle, MaterialTheme.shapes.large),
              shape = MaterialTheme.shapes.large,
              color = MaterialTheme.colorScheme.surface,
            ) {
              Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Rounded.CandlestickChart,
                  contentDescription = "Ready to scan",
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(32.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                  Text(
                    text = "Tap Scan market to generate a 1M sample signal",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Spacer(modifier = Modifier.height(2.dp))
                  Text(
                    text =
                      "Evaluates the latest ${feed.validation.candleCount} completed 1-minute candles using EMA 9/21, RSI 14, and MACD and logs the entry snapshot to History.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))
    }
  }
}

@Composable
private fun SignalResultCard(feed: ScannerFeedState.Ready) {
  val signalPalette = LocalSignalPalette.current
  val analysis = feed.analysis
  val targetExitMillis =
    analysis.entryTimestampMillis + ResultEvaluationEngine.EXPIRY_WINDOW_MILLIS

  Surface(
    modifier =
      Modifier.fillMaxWidth()
        .border(1.dp, signalPalette.borderSubtle, MaterialTheme.shapes.large)
        .testTag("latest_signal_card"),
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 2.dp,
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Rounded.Bolt,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "${feed.pair.symbol} • 1M SIGNAL",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = "Sample Confluence Snapshot",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
        DirectionBadge(direction = analysis.direction)
      }

      HeuristicConfidenceBar(
        score = analysis.confidenceScore,
        direction = analysis.direction,
      )

      // Entry price + Entry timestamp + +60s target exit window
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        MetricTile(
          label = "ENTRY PRICE",
          value = feed.pair.formatPrice(analysis.entryPrice),
          modifier = Modifier.weight(1f),
        )
        MetricTile(
          label = "ENTRY CANDLE",
          value = TimeFormatters.formatHms(analysis.entryTimestampMillis),
          modifier = Modifier.weight(1f),
        )
        MetricTile(
          label = "TARGET +60S",
          value = TimeFormatters.formatHms(targetExitMillis),
          modifier = Modifier.weight(1f),
        )
      }

      // Numeric Indicator Snapshot Strip
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        MetricTile(
          label = "EMA 9",
          value = feed.pair.formatPrice(analysis.ema9),
          modifier = Modifier.weight(1f),
        )
        MetricTile(
          label = "EMA 21",
          value = feed.pair.formatPrice(analysis.ema21),
          modifier = Modifier.weight(1f),
        )
        MetricTile(
          label = "RSI 14",
          value = String.format(java.util.Locale.US, "%.1f", analysis.rsi14),
          modifier = Modifier.weight(1f),
        )
      }

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Indicator Confluence",
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        analysis.factors.forEach { factor ->
          ConfluenceFactorRow(factor = factor)
        }
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Icon(
          imageVector = Icons.Rounded.Schedule,
          contentDescription = null,
          tint = signalPalette.warning,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "Saved as DEMO • UNVERIFIED. Never infer WIN/LOSS from simulated candles.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun MetricTile(label: String, value: String, modifier: Modifier = Modifier) {
  val signalPalette = LocalSignalPalette.current
  Surface(
    modifier = modifier.border(1.dp, signalPalette.borderSubtle, MaterialTheme.shapes.small),
    shape = MaterialTheme.shapes.small,
    color = signalPalette.surfaceElevated,
  ) {
    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = value,
        style = MonoNumericStyle.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}
