package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.SignalDirection
import com.example.domain.model.ThemeMode
import com.example.domain.model.TiePolicy
import com.example.domain.strategy.ResultEvaluationEngine
import com.example.ui.ScannerFeedState
import com.example.ui.SignalAppUiState
import com.example.ui.components.OutcomePill
import com.example.ui.theme.LocalSignalPalette
import com.example.ui.theme.MonoNumericStyle
import kotlin.math.roundToInt

@Composable
fun StrategyScreen(
  uiState: SignalAppUiState,
  onSelectTiePolicy: (TiePolicy) -> Unit,
  onSetPayoutPercent: (Int) -> Unit,
  onSetThemeMode: (ThemeMode) -> Unit,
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
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Column {
        Text(
          text = "Strategy & Feed",
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
          text = "Tie/payout policy, 60s settlement rules & MarketDataSource checklist",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      // 1. Tie & Payout Policy Card
      SectionCard(
        icon = Icons.Rounded.Policy,
        title = "Result Tracking & Tie Policy",
        subtitle = "Applied when evaluating the first completed candle at/after createdAt + 60s.",
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          TiePolicy.entries.forEach { policy ->
            val selected = uiState.settings.tiePolicy == policy
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .minimumInteractiveComponentSize()
                  .clip(MaterialTheme.shapes.small)
                  .clickable { onSelectTiePolicy(policy) }
                  .border(
                    width = 1.dp,
                    color =
                      if (selected) MaterialTheme.colorScheme.primary
                      else signalPalette.borderSubtle,
                    shape = MaterialTheme.shapes.small,
                  )
                  .padding(horizontal = 10.dp, vertical = 8.dp)
                  .testTag("tie_policy_${policy.name.lowercase()}"),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              RadioButton(selected = selected, onClick = { onSelectTiePolicy(policy) })
              Spacer(modifier = Modifier.width(6.dp))
              Column(modifier = Modifier.weight(1f)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = policy.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text = policy.shortLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
                Text(
                  text = policy.description,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(4.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Target Payout Rate",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "${uiState.settings.payoutPercent}%",
              style = MonoNumericStyle.copy(fontWeight = FontWeight.Bold),
              color = signalPalette.bullish,
            )
          }
          Slider(
            value = uiState.settings.payoutPercent.toFloat(),
            onValueChange = { onSetPayoutPercent(it.roundToInt()) },
            valueRange = 65f..95f,
            steps = 5,
            modifier = Modifier.testTag("payout_slider"),
          )
        }
      }

      // 2. Interactive 60s Settlement Rule Sandbox (does NOT alter history)
      SettlementSandboxCard(
        tiePolicy = uiState.settings.tiePolicy,
        payoutPercent = uiState.settings.payoutPercent,
      )

      // 3. Feed Validation Diagnostics & Real Integration Checklist
      SectionCard(
        icon = Icons.Rounded.Code,
        title = "MarketDataSource Integration",
        subtitle = "Replace DemoMarketDataSource with a licensed 1-minute provider.",
      ) {
        val validation = (uiState.scannerState as? ScannerFeedState.Ready)?.validation
        if (validation != null) {
          Surface(
            modifier =
              Modifier.fillMaxWidth()
                .border(1.dp, signalPalette.borderSubtle, MaterialTheme.shapes.small),
            shape = MaterialTheme.shapes.small,
            color = signalPalette.surfaceElevated,
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Text(
                text = "ACTIVE FEED DIAGNOSTICS",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
              )
              Text(
                text =
                  "Candles: ${validation.candleCount} (min ${validation.minimumRequired}) • Gaps: ${if (validation.hasTimestampGaps) "Detected" else "None"} • Age: ${validation.ageSeconds}s",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
          Spacer(modifier = Modifier.height(6.dp))
        }

        val checklist =
          listOf(
            "Return at least 35 completed 1-minute OHLC candles for the selected pair.",
            "Validate ascending timestamps, missing candles, and stale data before signaling.",
            "Never label a feed as OTC unless the provider confirms the same OTC instrument.",
            "Keep API keys on a backend server; never hardcode secrets inside the APK.",
            "No Quotex login, account scraping, browser automation, or auto-order placement.",
          )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          checklist.forEach { item ->
            Row(verticalAlignment = Alignment.Top) {
              Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = signalPalette.bullish,
                modifier = Modifier.size(16.dp).padding(top = 2.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = item,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }
      }

      // 4. Educational Strategy Explanation
      SectionCard(
        icon = Icons.Rounded.School,
        title = "Confluence Strategy Notes",
        subtitle = "Educational filter — backtest and calibrate before risking capital.",
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text =
              "• EMA 9 / EMA 21: Tracks short-term trend alignment and fresh directional crossovers.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text =
              "• RSI (14): Wilder smoothed momentum (52–69.5 bullish, 30.5–48 bearish, <30 oversold, >70 overbought).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text =
              "• MACD (12, 26, 9): Confirms directional impulse via signal crossover and histogram expansion.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text =
              "• Confidence Score: Deterministic heuristic agreement score (0–100%), not a calibrated win probability.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // 5. Appearance Switcher
      SectionCard(
        icon = Icons.Rounded.Palette,
        title = "Terminal Appearance",
        subtitle = "Switch between Dark Terminal, Light Paper, or System theme.",
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          ThemeMode.entries.forEach { mode ->
            FilterChip(
              selected = uiState.settings.themeMode == mode,
              onClick = { onSetThemeMode(mode) },
              label = { Text(mode.label, maxLines = 1) },
              modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}"),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))
    }
  }
}

@Composable
private fun SettlementSandboxCard(tiePolicy: TiePolicy, payoutPercent: Int) {
  val signalPalette = LocalSignalPalette.current
  var testDirection by remember { mutableStateOf(SignalDirection.UP) }
  var deltaPips by remember { mutableDoubleStateOf(2.0) } // -5..+5 pips around 1.08420
  val entryPrice = 1.08420
  val exitPrice = entryPrice + deltaPips * 0.0001

  val eval =
    ResultEvaluationEngine.evaluatePrices(
      direction = testDirection,
      entryPrice = entryPrice,
      exitPrice = exitPrice,
      tiePolicy = tiePolicy,
      payoutPercent = payoutPercent,
    )

  SectionCard(
    icon = Icons.Rounded.Calculate,
    title = "60s Settlement Rule Tester",
    subtitle = "Preview how +60s candle close vs entry price settles under your active policy.",
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
          selected = testDirection == SignalDirection.UP,
          onClick = { testDirection = SignalDirection.UP },
          label = { Text("Test UP") },
        )
        FilterChip(
          selected = testDirection == SignalDirection.DOWN,
          onClick = { testDirection = SignalDirection.DOWN },
          label = { Text("Test DOWN") },
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "Entry: ${String.format(java.util.Locale.US, "%.5f", entryPrice)}",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text =
            "Exit (+60s): ${String.format(java.util.Locale.US, "%.5f", exitPrice)} (${if (deltaPips > 0) "+" else ""}${deltaPips.roundToInt()} pips)",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }

      Slider(
        value = deltaPips.toFloat(),
        onValueChange = { deltaPips = it.roundToInt().toDouble() },
        valueRange = -5f..5f,
        steps = 9,
      )

      Row(
        modifier =
          Modifier.fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .border(1.dp, signalPalette.borderSubtle, MaterialTheme.shapes.small)
            .padding(10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        OutcomePill(outcome = eval.outcome)
        Spacer(modifier = Modifier.width(10.dp))
        Text(
          text = eval.explanation,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}

@Composable
private fun SectionCard(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  subtitle: String,
  content: @Composable () -> Unit,
) {
  val signalPalette = LocalSignalPalette.current
  Surface(
    modifier =
      Modifier.fillMaxWidth()
        .border(1.dp, signalPalette.borderSubtle, MaterialTheme.shapes.large),
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
          Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      content()
    }
  }
}
