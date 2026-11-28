package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingFlat
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.FeedValidationReport
import com.example.domain.model.SignalDirection
import com.example.domain.model.SignalOutcome
import com.example.domain.model.TradingPair
import com.example.domain.strategy.ConfluenceFactor
import com.example.domain.strategy.FactorBias
import com.example.ui.theme.LocalSignalPalette
import com.example.ui.theme.MonoNumericStyle

@Composable
fun DemoFeedBanner(modifier: Modifier = Modifier) {
  val signalPalette = LocalSignalPalette.current
  Surface(
    modifier =
      modifier
        .fillMaxWidth()
        .border(1.dp, signalPalette.warning.copy(alpha = 0.45f), MaterialTheme.shapes.medium),
    shape = MaterialTheme.shapes.medium,
    color = signalPalette.warningContainer.copy(alpha = 0.45f),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.Top,
    ) {
      Icon(
        imageVector = Icons.Rounded.Science,
        contentDescription = "Simulated demo feed indicator",
        tint = signalPalette.warning,
        modifier = Modifier.size(18.dp).padding(top = 1.dp),
      )
      Spacer(modifier = Modifier.width(10.dp))
      Column {
        Text(
          text = stringResource(R.string.demo_feed_badge),
          style = MaterialTheme.typography.labelSmall,
          color = signalPalette.warning,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = stringResource(R.string.demo_feed_notice),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
    }
  }
}

@Composable
fun PairSelectorStrip(
  pairs: List<TradingPair>,
  selectedPair: TradingPair,
  onSelectPair: (TradingPair) -> Unit,
  modifier: Modifier = Modifier,
) {
  val signalPalette = LocalSignalPalette.current
  LazyRow(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    contentPadding = PaddingValues(horizontal = 2.dp),
  ) {
    items(pairs, key = { it.symbol }) { pair ->
      val selected = pair.symbol == selectedPair.symbol
      Surface(
        modifier =
          Modifier.minimumInteractiveComponentSize()
            .clip(MaterialTheme.shapes.medium)
            .clickable { onSelectPair(pair) }
            .border(
              width = 1.dp,
              color =
                if (selected) MaterialTheme.colorScheme.primary else signalPalette.borderSubtle,
              shape = MaterialTheme.shapes.medium,
            )
            .testTag("pair_chip_${pair.symbol.replace("/", "_")}"),
        shape = MaterialTheme.shapes.medium,
        color =
          if (selected) MaterialTheme.colorScheme.primaryContainer
          else MaterialTheme.colorScheme.surface,
      ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
          Text(
            text = pair.symbol,
            style = MaterialTheme.typography.labelLarge,
            color =
              if (selected) MaterialTheme.colorScheme.onPrimaryContainer
              else MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = pair.assetClass,
            style = MaterialTheme.typography.labelSmall,
            color =
              if (selected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
              else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
fun DirectionBadge(direction: SignalDirection, modifier: Modifier = Modifier) {
  val signalPalette = LocalSignalPalette.current
  val (fg, bg, icon) =
    when (direction) {
      SignalDirection.UP ->
        Triple(
          signalPalette.bullish,
          signalPalette.bullishContainer,
          Icons.AutoMirrored.Rounded.TrendingUp,
        )
      SignalDirection.DOWN ->
        Triple(
          signalPalette.bearish,
          signalPalette.bearishContainer,
          Icons.AutoMirrored.Rounded.TrendingDown,
        )
      SignalDirection.NEUTRAL ->
        Triple(
          signalPalette.neutral,
          MaterialTheme.colorScheme.surfaceVariant,
          Icons.AutoMirrored.Rounded.TrendingFlat,
        )
    }

  Surface(
    modifier = modifier.border(1.dp, fg.copy(alpha = 0.5f), RoundedCornerShape(999.dp)),
    shape = RoundedCornerShape(999.dp),
    color = bg,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = direction.label,
        tint = fg,
        modifier = Modifier.size(18.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = direction.label,
        style = MaterialTheme.typography.labelLarge,
        color = fg,
      )
    }
  }
}

@Composable
fun OutcomePill(outcome: SignalOutcome, modifier: Modifier = Modifier) {
  val signalPalette = LocalSignalPalette.current
  val (fg, bg) =
    when (outcome) {
      SignalOutcome.WIN -> signalPalette.bullish to signalPalette.bullishContainer
      SignalOutcome.LOSS -> signalPalette.bearish to signalPalette.bearishContainer
      SignalOutcome.TIE -> signalPalette.warning to signalPalette.warningContainer
      SignalOutcome.DEMO_UNVERIFIED ->
        signalPalette.warning to signalPalette.warningContainer.copy(alpha = 0.55f)
      SignalOutcome.PENDING ->
        MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.primaryContainer
    }
  Box(
    modifier =
      modifier
        .clip(RoundedCornerShape(8.dp))
        .background(bg)
        .border(1.dp, fg.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
        .padding(horizontal = 8.dp, vertical = 4.dp)
  ) {
    Text(text = outcome.label, style = MaterialTheme.typography.labelSmall, color = fg)
  }
}

@Composable
fun HeuristicConfidenceBar(
  score: Int,
  direction: SignalDirection,
  modifier: Modifier = Modifier,
) {
  val signalPalette = LocalSignalPalette.current
  val accent =
    when (direction) {
      SignalDirection.UP -> signalPalette.bullish
      SignalDirection.DOWN -> signalPalette.bearish
      SignalDirection.NEUTRAL -> signalPalette.neutral
    }
  val animatedFraction by
    animateFloatAsState(
      targetValue = (score / 100f).coerceIn(0f, 1f),
      animationSpec = tween(durationMillis = 380),
      label = "confidence_bar",
    )

  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Bottom,
    ) {
      Column {
        Text(
          text = "Confluence Score",
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = stringResource(R.string.heuristic_score_caption),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Text(
        text = "$score%",
        style =
          MonoNumericStyle.copy(
            fontSize = MaterialTheme.typography.titleLarge.fontSize,
            fontWeight = FontWeight.Bold,
          ),
        color = accent,
      )
    }
    Spacer(modifier = Modifier.height(8.dp))
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(10.dp)
          .clip(RoundedCornerShape(999.dp))
          .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
      Box(
        modifier =
          Modifier.fillMaxWidth(animatedFraction)
            .fillMaxHeight()
            .clip(RoundedCornerShape(999.dp))
            .background(
              Brush.horizontalGradient(listOf(accent.copy(alpha = 0.65f), accent))
            )
      )
    }
  }
}

@Composable
fun ConfluenceFactorRow(factor: ConfluenceFactor, modifier: Modifier = Modifier) {
  val signalPalette = LocalSignalPalette.current
  val biasColor =
    when (factor.bias) {
      FactorBias.BULLISH -> signalPalette.bullish
      FactorBias.BEARISH -> signalPalette.bearish
      FactorBias.NEUTRAL -> signalPalette.neutral
    }
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .clip(MaterialTheme.shapes.small)
        .background(signalPalette.surfaceElevated)
        .padding(horizontal = 12.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(biasColor))
    Spacer(modifier = Modifier.width(10.dp))
    Column(modifier = Modifier.weight(1f)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = factor.indicator,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = factor.reading,
          style = MaterialTheme.typography.labelMedium,
          color = biasColor,
        )
      }
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = factor.detail,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
fun FeedValidationPill(validation: FeedValidationReport, modifier: Modifier = Modifier) {
  val signalPalette = LocalSignalPalette.current
  val ok = validation.isValid
  val tint = if (ok) signalPalette.bullish else signalPalette.warning
  Surface(
    modifier = modifier.border(1.dp, tint.copy(alpha = 0.35f), RoundedCornerShape(999.dp)),
    shape = RoundedCornerShape(999.dp),
    color = MaterialTheme.colorScheme.surface,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = if (ok) Icons.Rounded.VerifiedUser else Icons.Rounded.WarningAmber,
        contentDescription = if (ok) "Feed validated" else "Feed warning",
        tint = tint,
        modifier = Modifier.size(14.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = "${validation.candleCount}×1M • ${if (ok) "Validated" else "Check Feed"}",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}
