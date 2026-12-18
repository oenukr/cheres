// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.graph

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import kotlin.math.abs

private const val TextDyMarginMultiplier = 5
private val PositiveLineColor = Color(124, 198, 35, 255)
private val NegativeLineColor = Color(239, 156, 0, 255)

data class GraphColors(
    val name: Color,
    val positive: Color,
    val negative: Color,
    val zero: Color,
)

@Composable
fun GraphComposable(
    unit: GraphUnit,
    maxAmount: Long,
    maxAmountWidth: Long,
    density: Density,
    containerWidthPx: Int,
    colors: GraphColors,
    modifier: Modifier = Modifier,
    onItemClick: (id: Long) -> Unit = {},
) {
    val style = unit.style
    val lineHeight = with(density) { style.lineHeight.toDp() }
    val textSize = with(density) { style.amountPaint.textSize.toSp() }

    Column(
        modifier = modifier
            .padding(horizontal = style.indent.dp)
            .clickable { onItemClick(unit.id) },
    ) {
        Text(
            text = unit.name,
            color = colors.name,
        )
        unit.forEach { amount ->
            GraphAmountBar(
                amount = amount,
                maxAmount = maxAmount,
                maxAmountWidth = maxAmountWidth,
                containerWidthPx = containerWidthPx,
                style = style,
                density = density,
                lineHeight = lineHeight,
                textSize = textSize,
                colors = colors,
            )
        }
    }
}

@Composable
private fun GraphAmountBar(
    amount: Amount,
    maxAmount: Long,
    maxAmountWidth: Long,
    containerWidthPx: Int,
    style: GraphStyle,
    density: Density,
    lineHeight: Dp,
    textSize: TextUnit,
    colors: GraphColors,
) {
    val amountValue = amount.amount
    val barColor = when {
        amountValue > 0 -> PositiveLineColor
        amountValue < 0 -> NegativeLineColor
        else -> colors.zero
    }
    val textColor = when {
        amountValue > 0 -> colors.positive
        amountValue < 0 -> colors.negative
        else -> colors.zero
    }
    val lineWidthPx = if (maxAmount == 0L) {
        1f
    } else {
        val availableWidth = containerWidthPx - (style.textDy * TextDyMarginMultiplier) - maxAmountWidth
        (abs(amountValue.toFloat()) / maxAmount * availableWidth).coerceAtLeast(1f)
    }
    val textStartPadding = with(density) { (lineWidthPx + style.textDy).toDp() }

    Text(
        text = amount.getAmountText(),
        color = textColor,
        fontSize = textSize,
        modifier = Modifier
            .defaultMinSize(minHeight = lineHeight)
            .drawBehind {
                drawRect(
                    color = barColor,
                    size = Size(width = lineWidthPx, height = style.lineHeight.toFloat()),
                )
            }
            .padding(start = textStartPadding),
    )
}
