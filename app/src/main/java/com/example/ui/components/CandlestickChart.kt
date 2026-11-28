package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.Candle
import com.example.domain.model.TradingPair
import com.example.ui.theme.LocalSignalPalette
import com.example.ui.theme.MonoNumericStyle
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun CandlestickChartCard(
  pair: TradingPair,
  candles: List<Candle>,
  ema9Series: List<Double>,
  ema21Series: List<Double>,
  macdHistogramSeries: List<Double>,
  entryPrice: Double?,
  inspectedIndex: Int?,
  onInspectCandle: (Int?) -> Unit,
  modifier: Modifier = Modifier,
) {
  val signalPalette = LocalSignalPalette.current
  val visibleCount = min(40, candles.size)
  val startIndex = (candles.size - visibleCount).coerceAtLeast(0)
  val visibleCandles = candles.subList(startIndex, candles.size)
  val visibleEma9 =
    if (ema9Series.size == candles.size) ema9Series.subList(startIndex, ema9Series.size)
    else emptyList()
  val visibleEma21 =
    if (ema21Series.size == candles.size) ema21Series.subList(startIndex, ema21Series.size)
    else emptyList()
  val visibleMacdHist =
    if (macdHistogramSeries.size == candles.size)
      macdHistogramSeries.subList(startIndex, macdHistogramSeries.size)
    else emptyList()

  val activeLocalIndex = inspectedIndex?.let { it - startIndex }?.takeIf { it in visibleCandles.indices }
  val activeCandle =
    activeLocalIndex?.let { visibleCandles[it] } ?: visibleCandles.lastOrNull()

  Surface(
    modifier =
      modifier
        .fillMaxWidth()
        .border(1.dp, signalPalette.borderSubtle, MaterialTheme.shapes.large)
        .testTag("candlestick_chart_card"),
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 1.dp,
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      // Top chart header: pair price + OHLC inspector readout
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = pair.symbol,
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
              modifier =
                Modifier.clip(RoundedCornerShape(6.dp))
                  .background(MaterialTheme.colorScheme.surfaceVariant)
                  .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
              Text(
                text = "1M OHLC",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          if (activeCandle != null) {
            val isBull = activeCandle.close >= activeCandle.open
            val priceColor = if (isBull) signalPalette.bullish else signalPalette.bearish
            Text(
              text = pair.formatPrice(activeCandle.close),
              style =
                MonoNumericStyle.copy(
                  fontSize = MaterialTheme.typography.headlineSmall.fontSize,
                  fontWeight = FontWeight.Bold,
                ),
              color = priceColor,
            )
          }
        }

        // Legend for EMA 9 & EMA 21
        Column(horizontalAlignment = Alignment.End) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            LegendDot(color = signalPalette.emaFast, label = "EMA 9")
            Spacer(modifier = Modifier.width(10.dp))
            LegendDot(color = signalPalette.emaSlow, label = "EMA 21")
          }
          Spacer(modifier = Modifier.height(4.dp))
          if (activeCandle != null) {
            Text(
              text =
                if (activeLocalIndex != null) "Inspect ${TimeFormatters.formatHm(activeCandle.timestampMillis)}"
                else "Last ${TimeFormatters.formatHm(activeCandle.timestampMillis)} • Tap chart",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      if (activeCandle != null) {
        Spacer(modifier = Modifier.height(8.dp))
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .clip(MaterialTheme.shapes.small)
              .background(signalPalette.surfaceElevated)
              .padding(horizontal = 10.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          OhlcChip("O", pair.formatPrice(activeCandle.open))
          OhlcChip("H", pair.formatPrice(activeCandle.high))
          OhlcChip("L", pair.formatPrice(activeCandle.low))
          OhlcChip("C", pair.formatPrice(activeCandle.close))
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Price Canvas + Price axis labels
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .height(210.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.55f))
      ) {
        if (visibleCandles.isNotEmpty()) {
          val rawMin =
            min(
              visibleCandles.minOf { it.low },
              min(
                visibleEma9.minOrNull() ?: Double.MAX_VALUE,
                visibleEma21.minOrNull() ?: Double.MAX_VALUE,
              ),
            )
          val rawMax =
            max(
              visibleCandles.maxOf { it.high },
              max(
                visibleEma9.maxOrNull() ?: Double.MIN_VALUE,
                visibleEma21.maxOrNull() ?: Double.MIN_VALUE,
              ),
            )
          val span = (rawMax - rawMin).coerceAtLeast(pair.pipSize * 4.0)
          val minPrice = rawMin - span * 0.08
          val maxPrice = rawMax + span * 0.08
          val priceRange = (maxPrice - minPrice).coerceAtLeast(pair.pipSize)

          val bullishColor = signalPalette.bullish
          val bearishColor = signalPalette.bearish
          val emaFastColor = signalPalette.emaFast
          val emaSlowColor = signalPalette.emaSlow
          val gridColor = signalPalette.gridLine
          val crosshairColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
          val entryLineColor = MaterialTheme.colorScheme.primary

          Canvas(
            modifier =
              Modifier.fillMaxSize()
                .padding(start = 6.dp, end = 64.dp, top = 8.dp, bottom = 8.dp)
                .pointerInput(visibleCandles.size, startIndex) {
                  detectTapGestures { offset ->
                    val step = size.width.toFloat() / visibleCandles.size.coerceAtLeast(1)
                    val localIdx = (offset.x / step).roundToInt().coerceIn(0, visibleCandles.lastIndex)
                    val globalIdx = startIndex + localIdx
                    onInspectCandle(if (inspectedIndex == globalIdx) null else globalIdx)
                  }
                }
                .pointerInput(visibleCandles.size, startIndex) {
                  detectDragGestures(
                    onDragEnd = { },
                    onDragCancel = { },
                  ) { change, _ ->
                    change.consume()
                    val step = size.width.toFloat() / visibleCandles.size.coerceAtLeast(1)
                    val localIdx =
                      (change.position.x / step).toInt().coerceIn(0, visibleCandles.lastIndex)
                    onInspectCandle(startIndex + localIdx)
                  }
                }
          ) {
            val chartW = size.width
            val chartH = size.height
            val step = chartW / visibleCandles.size.coerceAtLeast(1)
            val bodyWidth = (step * 0.62f).coerceIn(3f, 16f)

            fun priceToY(price: Double): Float {
              val norm = ((price - minPrice) / priceRange).toFloat()
              return chartH - (norm * chartH)
            }

            // Horizontal subtle grid lines (4 levels)
            for (g in 0..3) {
              val y = chartH * (g / 3f)
              drawLine(
                color = gridColor,
                start = Offset(0f, y),
                end = Offset(chartW, y),
                strokeWidth = 1.dp.toPx(),
              )
            }

            // Optional entry reference dashed line
            if (entryPrice != null && entryPrice in minPrice..maxPrice) {
              val entryY = priceToY(entryPrice)
              drawLine(
                color = entryLineColor.copy(alpha = 0.75f),
                start = Offset(0f, entryY),
                end = Offset(chartW, entryY),
                strokeWidth = 1.2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
              )
            }

            // Draw OHLC candles
            visibleCandles.forEachIndexed { idx, candle ->
              val centerX = step * idx + step * 0.5f
              val isBull = candle.close >= candle.open
              val candleColor = if (isBull) bullishColor else bearishColor

              val highY = priceToY(candle.high)
              val lowY = priceToY(candle.low)
              val openY = priceToY(candle.open)
              val closeY = priceToY(candle.close)

              // Wick
              drawLine(
                color = candleColor,
                start = Offset(centerX, highY),
                end = Offset(centerX, lowY),
                strokeWidth = 1.4.dp.toPx(),
                cap = StrokeCap.Round,
              )

              // Body
              val topY = min(openY, closeY)
              val rectHeight = max(abs(closeY - openY), 2.dp.toPx())
              drawRect(
                color = candleColor,
                topLeft = Offset(centerX - bodyWidth / 2f, topY),
                size = Size(bodyWidth, rectHeight),
              )
            }

            // EMA 21 Path
            if (visibleEma21.size == visibleCandles.size) {
              val path21 = Path()
              visibleEma21.forEachIndexed { idx, value ->
                val x = step * idx + step * 0.5f
                val y = priceToY(value)
                if (idx == 0) path21.moveTo(x, y) else path21.lineTo(x, y)
              }
              drawPath(
                path = path21,
                color = emaSlowColor,
                style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round),
              )
            }

            // EMA 9 Path
            if (visibleEma9.size == visibleCandles.size) {
              val path9 = Path()
              visibleEma9.forEachIndexed { idx, value ->
                val x = step * idx + step * 0.5f
                val y = priceToY(value)
                if (idx == 0) path9.moveTo(x, y) else path9.lineTo(x, y)
              }
              drawPath(
                path = path9,
                color = emaFastColor,
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
              )
            }

            // Crosshair if inspecting a candle
            if (activeLocalIndex != null) {
              val x = step * activeLocalIndex + step * 0.5f
              val y = priceToY(visibleCandles[activeLocalIndex].close)
              drawLine(
                color = crosshairColor,
                start = Offset(x, 0f),
                end = Offset(x, chartH),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f),
              )
              drawCircle(
                color = emaFastColor,
                radius = 4.dp.toPx(),
                center = Offset(x, y),
              )
            }
          }

          // Right-hand price scale column
          Column(
            modifier =
              Modifier.align(Alignment.CenterEnd)
                .width(62.dp)
                .height(210.dp)
                .padding(vertical = 6.dp, horizontal = 4.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.End,
          ) {
            val midHigh = maxPrice - priceRange * 0.33
            val midLow = maxPrice - priceRange * 0.66
            PriceAxisLabel(pair.formatPrice(maxPrice))
            PriceAxisLabel(pair.formatPrice(midHigh))
            PriceAxisLabel(pair.formatPrice(midLow))
            PriceAxisLabel(pair.formatPrice(minPrice))
          }
        }
      }

      // Mini MACD Histogram strip
      if (visibleMacdHist.isNotEmpty()) {
        Spacer(modifier = Modifier.height(8.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "MACD (12,26,9) HISTOGRAM",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = TimeFormatters.formatSigned(visibleMacdHist.last(), decimals = pair.decimals),
            style = MaterialTheme.typography.labelSmall,
            color =
              if (visibleMacdHist.last() >= 0) signalPalette.bullish else signalPalette.bearish,
          )
        }
        Spacer(modifier = Modifier.height(4.dp))
        val maxAbsHist = visibleMacdHist.maxOf { abs(it) }.coerceAtLeast(pair.pipSize * 0.05)
        val bullCol = signalPalette.bullish
        val bearCol = signalPalette.bearish
        val zeroLineCol = signalPalette.gridLine
        Canvas(
          modifier =
            Modifier.fillMaxWidth()
              .height(34.dp)
              .padding(end = 64.dp)
        ) {
          val midY = size.height / 2f
          drawLine(
            color = zeroLineCol,
            start = Offset(0f, midY),
            end = Offset(size.width, midY),
            strokeWidth = 1.dp.toPx(),
          )
          val step = size.width / visibleMacdHist.size.coerceAtLeast(1)
          val barW = (step * 0.58f).coerceIn(2f, 12f)
          visibleMacdHist.forEachIndexed { idx, hist ->
            val x = step * idx + step * 0.5f - barW / 2f
            val normalized = (abs(hist) / maxAbsHist).toFloat().coerceIn(0f, 1f)
            val barH = max(normalized * (size.height * 0.44f), 2f)
            val top = if (hist >= 0) midY - barH else midY
            drawRect(
              color = if (hist >= 0) bullCol.copy(alpha = 0.85f) else bearCol.copy(alpha = 0.85f),
              topLeft = Offset(x, top),
              size = Size(barW, barH),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun LegendDot(color: Color, label: String) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
    Spacer(modifier = Modifier.width(4.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun OhlcChip(label: String, value: String) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Text(
      text = "$label ",
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}

@Composable
private fun PriceAxisLabel(text: String) {
  Text(
    text = text,
    style = MaterialTheme.typography.labelSmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
  )
}
