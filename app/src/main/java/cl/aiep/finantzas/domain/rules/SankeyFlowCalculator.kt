package cl.aiep.finantzas.domain.rules

/**
 * Flujo agregado de una categoría hacia los nodos de salida del diagrama Sankey (FIN-05).
 * Montos en CLP como enteros [Long]; `totalClp == essentialClp + antExpenseClp`.
 */
data class SankeyCategoryFlow(
    val category: String,
    val totalClp: Long,
    val essentialClp: Long,
    val antExpenseClp: Long
)

/** Movimiento mínimo necesario para construir el Sankey, independiente de Room. */
data class SankeyExpenseInput(
    val category: String,
    val monthlyImpactClp: Long,
    val isAntExpense: Boolean
)

/**
 * Proporciones normalizadas (0..1) que el Canvas usa para dibujar nodos y caudales.
 * `categoryFractions` suma 1 y `antFraction + essentialFraction == 1` cuando hay datos.
 */
data class SankeyLayout(
    val totalClp: Long,
    val essentialTotalClp: Long,
    val antExpenseTotalClp: Long,
    val categoryFractions: List<Float>,
    val antFraction: Float,
    val essentialFraction: Float
) {
    val isEmpty: Boolean get() = totalClp <= 0L
}

/**
 * Calculador puro del diagrama Sankey: agrupa gastos reales y calcula proporciones
 * sin divisiones por cero ni datos ficticios.
 */
object SankeyFlowCalculator {

    /** Agrupa los gastos por categoría; montos negativos se tratan como 0. Lista vacía si no hay gastos. */
    fun buildFlows(expenses: List<SankeyExpenseInput>): List<SankeyCategoryFlow> =
        expenses.groupBy { it.category }
            .map { (category, rows) ->
                val essential = rows.filterNot { it.isAntExpense }.sumOf { it.monthlyImpactClp.coerceAtLeast(0L) }
                val ant = rows.filter { it.isAntExpense }.sumOf { it.monthlyImpactClp.coerceAtLeast(0L) }
                SankeyCategoryFlow(category, essential + ant, essential, ant)
            }
            .filter { it.totalClp > 0L }
            .sortedByDescending { it.totalClp }

    /** Calcula las fracciones exactas de cada nodo; sin datos retorna un layout vacío. */
    fun computeLayout(flows: List<SankeyCategoryFlow>): SankeyLayout {
        val positive = flows.filter { it.totalClp > 0L }
        val total = positive.sumOf { it.totalClp }
        val essential = positive.sumOf { it.essentialClp.coerceAtLeast(0L) }
        val ant = positive.sumOf { it.antExpenseClp.coerceAtLeast(0L) }
        if (total <= 0L) {
            return SankeyLayout(0L, 0L, 0L, emptyList(), 0f, 0f)
        }
        val antFraction = safeFraction(ant, total)
        return SankeyLayout(
            totalClp = total,
            essentialTotalClp = essential,
            antExpenseTotalClp = ant,
            categoryFractions = positive.map { safeFraction(it.totalClp, total) },
            antFraction = antFraction,
            essentialFraction = 1f - antFraction
        )
    }

    /** Porcentaje entero redondeado de [amount] sobre [total]; 0 si total es 0. */
    fun percentage(amount: Long, total: Long): Int =
        if (total > 0L) Math.round(amount.coerceAtLeast(0L) * 100.0 / total).toInt() else 0

    private fun safeFraction(amount: Long, total: Long): Float =
        if (total > 0L) (amount.coerceAtLeast(0L).toDouble() / total.toDouble()).toFloat().coerceIn(0f, 1f) else 0f
}
