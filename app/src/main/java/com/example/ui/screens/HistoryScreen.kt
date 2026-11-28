package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.SignalRecordEntity
import com.example.domain.model.SignalDirection
import com.example.domain.model.TradingPair
import com.example.ui.HistoryFilter
import com.example.ui.SignalAppUiState
import com.example.ui.components.DirectionBadge
import com.example.ui.components.OutcomePill
import com.example.ui.components.TimeFormatters
import com.example.ui.theme.LocalSignalPalette
import com.example.ui.theme.MonoNumericStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
  uiState: SignalAppUiState,
  onSelectFilter: (HistoryFilter) -> Unit,
  onDeleteSignal: (Long) -> Unit,
  onClearHistory: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val signalPalette = LocalSignalPalette.current
  var selectedRecord by remember { mutableStateOf<SignalRecordEntity?>(null) }
  var showClearDialog by remember { mutableStateOf(false) }

  val totalCount = uiState.history.size
  val upCount = uiState.history.count { it.directionEnum() == SignalDirection.UP }
  val downCount = uiState.history.count { it.directionEnum() == SignalDirection.DOWN }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(
      modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp).fillMaxSize()
    ) {
      // Top Header + Clear button
      Row(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "Signal History",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = "Stored entry snapshots & +60s expiry tracking",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        if (uiState.history.isNotEmpty()) {
          IconButton(
            onClick = { showClearDialog = true },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("clear_history_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.DeleteSweep,
              contentDescription = "Clear all signal history",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      // KPI Strip
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        HistoryKpiBox(label = "TOTAL SCANS", value = "$totalCount", modifier = Modifier.weight(1f))
        HistoryKpiBox(
          label = "UP / DOWN",
          value = "$upCount / $downCount",
          modifier = Modifier.weight(1f),
        )
        HistoryKpiBox(
          label = "TIE POLICY",
          value = uiState.settings.tiePolicy.shortLabel,
          modifier = Modifier.weight(1.25f),
        )
      }

      // Filter Chips
      LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(HistoryFilter.entries) { filter ->
          FilterChip(
            selected = uiState.historyFilter == filter,
            onClick = { onSelectFilter(filter) },
            label = { Text(filter.label) },
            modifier = Modifier.testTag("history_filter_${filter.name.lowercase()}"),
          )
        }
      }

      Spacer(modifier = Modifier.height(6.dp))

      if (uiState.filteredHistory.isEmpty()) {
        Box(
          modifier = Modifier.fillMaxSize().padding(24.dp),
          contentAlignment = Alignment.Center,
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
              imageVector = Icons.Rounded.History,
              contentDescription = "No signal history",
              tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
              modifier = Modifier.size(48.dp),
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
              text =
                if (uiState.history.isEmpty()) "No signal snapshots recorded yet"
                else "No ${uiState.historyFilter.label} signals in history",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text =
                "Run Scan market on the Scanner tab to store entry timestamps, prices, and indicator readings here.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(uiState.filteredHistory, key = { it.id }) { record ->
            HistorySignalCard(
              record = record,
              onClick = { selectedRecord = record },
              onDelete = { onDeleteSignal(record.id) },
            )
          }
        }
      }
    }
  }

  if (showClearDialog) {
    AlertDialog(
      onDismissRequest = { showClearDialog = false },
      title = { Text("Clear signal history?") },
      text = {
        Text("This permanently removes all ${uiState.history.size} saved signal snapshots from local storage.")
      },
      confirmButton = {
        TextButton(
          onClick = {
            showClearDialog = false
            onClearHistory()
          }
        ) {
          Text("Clear all", color = signalPalette.bearish)
        }
      },
      dismissButton = {
        TextButton(onClick = { showClearDialog = false }) { Text("Cancel") }
      },
    )
  }

  selectedRecord?.let { record ->
    ModalBottomSheet(onDismissRequest = { selectedRecord = null }) {
      SignalDetailSheet(record = record)
    }
  }
}

@Composable
private fun HistoryKpiBox(label: String, value: String, modifier: Modifier = Modifier) {
  val signalPalette = LocalSignalPalette.current
  Surface(
    modifier = modifier.border(1.dp, signalPalette.borderSubtle, MaterialTheme.shapes.medium),
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surface,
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
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun HistorySignalCard(
  record: SignalRecordEntity,
  onClick: () -> Unit,
  onDelete: () -> Unit,
) {
  val signalPalette = LocalSignalPalette.current
  val pair = TradingPair.bySymbol(record.pairSymbol)

  Surface(
    modifier =
      Modifier.fillMaxWidth()
        .clip(MaterialTheme.shapes.large)
        .clickable(onClick = onClick)
        .border(1.dp, signalPalette.borderSubtle, MaterialTheme.shapes.large)
        .testTag("history_item_card_${record.id}"),
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = record.pairSymbol,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.width(8.dp))
          DirectionBadge(direction = record.directionEnum())
        }
        IconButton(
          onClick = onDelete,
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Icon(
            imageVector = Icons.Rounded.DeleteOutline,
            contentDescription = "Delete signal record",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column {
          Text(
            text = "ENTRY @ ${TimeFormatters.formatHms(record.entryTimestampMillis)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = pair.formatPrice(record.entryPrice),
            style = MonoNumericStyle.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = "EXPIRY +60S (${TimeFormatters.formatHms(record.targetExitTimestampMillis)})",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text =
              record.exitPrice?.let { pair.formatPrice(it) } ?: "Awaiting live feed",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        OutcomePill(outcome = record.outcomeEnum())
        Text(
          text = "Score ${record.confidenceScore}% • RSI ${String.format(java.util.Locale.US, "%.1f", record.rsi14)}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun SignalDetailSheet(record: SignalRecordEntity) {
  val signalPalette = LocalSignalPalette.current
  val pair = TradingPair.bySymbol(record.pairSymbol)

  Column(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column {
        Text(
          text = record.pairSymbol,
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = TimeFormatters.formatDateTime(record.entryTimestampMillis),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      DirectionBadge(direction = record.directionEnum())
    }

    OutcomePill(outcome = record.outcomeEnum())

    Surface(
      modifier =
        Modifier.fillMaxWidth()
          .border(1.dp, signalPalette.borderSubtle, MaterialTheme.shapes.medium),
      shape = MaterialTheme.shapes.medium,
      color = signalPalette.surfaceElevated,
    ) {
      Column(
        modifier = Modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        DetailRow("Entry Price", pair.formatPrice(record.entryPrice))
        DetailRow("Entry Candle", TimeFormatters.formatHms(record.entryTimestampMillis))
        DetailRow("Target +60s Candle", TimeFormatters.formatHms(record.targetExitTimestampMillis))
        DetailRow("EMA 9 / EMA 21", "${pair.formatPrice(record.ema9)} / ${pair.formatPrice(record.ema21)}")
        DetailRow("RSI (14)", String.format(java.util.Locale.US, "%.2f", record.rsi14))
        DetailRow(
          "MACD Histogram",
          TimeFormatters.formatSigned(record.macdHistogram, pair.decimals),
        )
        DetailRow("Heuristic Score", "${record.confidenceScore}%")
        DetailRow("Tie / Payout Policy", "${record.tiePolicyEnum().shortLabel} • ${record.payoutPercent}%")
        DetailRow("Feed Source", record.feedSourceName)
      }
    }

    if (record.isDemoFeed) {
      Row(verticalAlignment = Alignment.Top) {
        Icon(
          imageVector = Icons.Rounded.Info,
          contentDescription = null,
          tint = signalPalette.warning,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = stringResource(R.string.demo_result_note),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    Spacer(modifier = Modifier.height(18.dp))
  }
}

@Composable
private fun DetailRow(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}
