package cl.finantzas.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.aiep.finantzas.domain.rules.ClpCurrencyFormatter
import cl.aiep.finantzas.domain.rules.SankeyCategoryFlow
import cl.aiep.finantzas.domain.rules.SankeyFlowCalculator
import cl.aiep.finantzas.domain.rules.SankeyLayout
import cl.finantzas.app.ui.theme.DarkPetrolBorder
import cl.finantzas.app.ui.theme.DarkPetrolCard
import cl.finantzas.app.ui.theme.LocalFinANTzasDarkTheme

private val MintIncomeColor = Color(0xFF34D399)
private val SkyCenterNodeColor = Color(0xFF7DD3FC)
private val CoralAntNodeColor = Color(0xFFF46036)
private val SlateBlueRibbonColor = Color(0xFF64748B)
private val EmeraldSavingsColor = Color(0xFF1B9E77)

/** Draws monthly spending flows with Compose Canvas inside the Dark Petrol "Flujo de Dinero" card; all amounts in CLP without decimals. */
@Composable
internal fun SankeyDiagramCanvas(
    categories: List<SankeyCategoryFlow>,
    modifier: Modifier = Modifier
) {
    val isDark = LocalFinANTzasDarkTheme.current
    val cardBg = if (isDark) DarkPetrolCard else MaterialTheme.colorScheme.surface
    val borderColor = if (isDark) DarkPetrolBorder else MaterialTheme.colorScheme.outline
    val textColor = MaterialTheme.colorScheme.onSurface

    val positiveCategories = categories.filter { it.totalClp > 0L }
    val layout = SankeyFlowCalculator.computeLayout(positiveCategories)
    val total = layout.totalClp
    val essentialTotal = layout.essentialTotalClp
    val antExpenseTotal = layout.antExpenseTotalClp

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Flujo de Dinero",
                    style = MaterialTheme.typography.titleMedium,
                    color = textColor,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${ClpCurrencyFormatter.formatClp(total)} CLP",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MintIncomeColor,
                    fontWeight = FontWeight.Bold
                )
            }

            if (layout.isEmpty) {
                SankeyEmptyState(textColor = textColor, borderColor = borderColor)
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Ingresos (${ClpCurrencyFormatter.formatClp(total)})",
                        color = textColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Flujo Central",
                        color = textColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Gastos / Ahorros",
                        color = textColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                ) {
                    drawThreeStageSankeyFlows(layout = layout)
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SankeyLegendRow(
                        color = CoralAntNodeColor,
                        label = "Gastos / Fuga Hormiga",
                        amount = antExpenseTotal,
                        total = total,
                        textColor = textColor
                    )
                    SankeyLegendRow(
                        color = EmeraldSavingsColor,
                        label = "Ahorros / Gasto Esencial",
                        amount = essentialTotal,
                        total = total,
                        textColor = textColor
                    )
                    positiveCategories.forEach { category ->
                        SankeyLegendRow(
                            color = MintIncomeColor,
                            label = category.category.toExpenseCategoryLabel(),
                            amount = category.totalClp,
                            total = total,
                            textColor = textColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SankeyLegendRow(
    color: Color,
    label: String,
    amount: Long,
    total: Long,
    textColor: Color
) {
    val percentage = SankeyFlowCalculator.percentage(amount, total)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f).padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                color = textColor,
                style = MaterialTheme.typography.bodySmall
            )
        }
        Text(
            text = "${ClpCurrencyFormatter.formatClp(amount)} CLP ($percentage%)",
            color = textColor,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold
        )
    }
}

/** Estado vacío: se muestra cuando no hay gastos reales en Room (sin nodos ficticios). */
@Composable
private fun SankeyEmptyState(textColor: Color, borderColor: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp)
            .clip(RoundedCornerShape(12.dp))
            .border(BorderStroke(1.dp, borderColor), RoundedCornerShape(12.dp))
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = SANKEY_EMPTY_MESSAGE,
            color = textColor.copy(alpha = 0.8f),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
        )
    }
}

internal const val SANKEY_EMPTY_MESSAGE = "Registra gastos para visualizar el flujo Sankey de tu dinero"

/**
 * Dibuja categorías -> flujo central -> {Gasto Hormiga, Gasto Esencial}.
 * Alturas y espesores de las curvas son proporcionales exactos al totalClp real;
 * un nodo de salida con 0 CLP no se dibuja (caso 100 % esencial o 100 % hormiga).
 */
private fun DrawScope.drawThreeStageSankeyFlows(layout: SankeyLayout) {
    if (layout.isEmpty || size.width <= 0f || size.height <= 0f) return

    val categoryCount = layout.categoryFractions.size
    val topPadding = 8.dp.toPx()
    val plotHeight = (size.height - topPadding * 2f).coerceAtLeast(1f)
    val barWidth = 8.dp.toPx()

    val leftX = 4.dp.toPx()
    val midX = size.width * 0.48f
    val rightX = size.width - barWidth - 4.dp.toPx()

    val leftGap = if (categoryCount > 1) 10.dp.toPx() else 0f
    val totalLeftGaps = leftGap * (categoryCount - 1).coerceAtLeast(0)
    val usableLeftHeight = (plotHeight - totalLeftGaps).coerceAtLeast(1f)

    val midHeight = plotHeight * 0.78f
    val midTop = topPadding + (plotHeight - midHeight) / 2f

    var leftCursor = topPadding
    var midInCursor = midTop

    layout.categoryFractions.forEachIndexed { index, fraction ->
        val nodeHeight = (usableLeftHeight * fraction).coerceAtLeast(1f)
        val targetMidHeight = midHeight * fraction

        val ribbonColor = if (index % 2 == 0) {
            SkyCenterNodeColor.copy(alpha = 0.38f)
        } else {
            EmeraldSavingsColor.copy(alpha = 0.45f)
        }

        drawSankeyRibbon(
            startX = leftX + barWidth,
            endX = midX,
            startTop = leftCursor,
            startBottom = leftCursor + nodeHeight,
            endTop = midInCursor,
            endBottom = midInCursor + targetMidHeight,
            color = ribbonColor
        )

        drawRoundRect(
            color = MintIncomeColor,
            topLeft = Offset(leftX, leftCursor),
            size = Size(barWidth, nodeHeight),
            cornerRadius = CornerRadius(3.dp.toPx()),
            style = Fill
        )

        leftCursor += nodeHeight + leftGap
        midInCursor += targetMidHeight
    }

    val hasAnt = layout.antFraction > 0f
    val hasEssential = layout.essentialFraction > 0f
    val rightGap = if (hasAnt && hasEssential) 16.dp.toPx() else 0f
    val usableRightHeight = (plotHeight - rightGap).coerceAtLeast(1f)

    val topOutHeight = usableRightHeight * layout.antFraction
    val bottomOutHeight = usableRightHeight * layout.essentialFraction

    val midAntHeight = midHeight * layout.antFraction
    val midEssentialHeight = midHeight - midAntHeight

    if (hasAnt) {
        drawSankeyRibbon(
            startX = midX + barWidth,
            endX = rightX,
            startTop = midTop,
            startBottom = midTop + midAntHeight,
            endTop = topPadding,
            endBottom = topPadding + topOutHeight,
            color = SlateBlueRibbonColor.copy(alpha = 0.45f)
        )
        drawRoundRect(
            color = CoralAntNodeColor,
            topLeft = Offset(rightX, topPadding),
            size = Size(barWidth, topOutHeight),
            cornerRadius = CornerRadius(3.dp.toPx()),
            style = Fill
        )
    }

    if (hasEssential) {
        val bottomOutTop = topPadding + topOutHeight + rightGap
        drawSankeyRibbon(
            startX = midX + barWidth,
            endX = rightX,
            startTop = midTop + midAntHeight,
            startBottom = midTop + midAntHeight + midEssentialHeight,
            endTop = bottomOutTop,
            endBottom = bottomOutTop + bottomOutHeight,
            color = EmeraldSavingsColor.copy(alpha = 0.55f)
        )
        drawRoundRect(
            color = EmeraldSavingsColor,
            topLeft = Offset(rightX, bottomOutTop),
            size = Size(barWidth, bottomOutHeight),
            cornerRadius = CornerRadius(3.dp.toPx()),
            style = Fill
        )
    }

    drawRoundRect(
        color = SkyCenterNodeColor,
        topLeft = Offset(midX, midTop),
        size = Size(barWidth, midHeight),
        cornerRadius = CornerRadius(3.dp.toPx()),
        style = Fill
    )
}

private fun DrawScope.drawSankeyRibbon(
    startX: Float,
    endX: Float,
    startTop: Float,
    startBottom: Float,
    endTop: Float,
    endBottom: Float,
    color: Color
) {
    val controlOffset = (endX - startX) * 0.48f
    val path = Path().apply {
        moveTo(startX, startTop)
        cubicTo(startX + controlOffset, startTop, endX - controlOffset, endTop, endX, endTop)
        lineTo(endX, endBottom)
        cubicTo(endX - controlOffset, endBottom, startX + controlOffset, startBottom, startX, startBottom)
        close()
    }
    drawPath(path, color)
}

internal fun String.toExpenseCategoryLabel(): String = when (uppercase()) {
    "HOUSING_AND_UTILITIES" -> "Vivienda y servicios"
    "FOOD_AND_GROCERIES" -> "Alimentación y supermercado"
    "TRANSPORT_AND_MOBILITY" -> "Transporte y movilidad"
    "MICRO_PURCHASES_AND_SNACKS" -> "Microcompras y snacks"
    "ENTERTAINMENT_SUBSCRIPTIONS" -> "Suscripciones de entretenimiento"
    else -> replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }
}
