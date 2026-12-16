package cl.aiep.finantzas.domain.rules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas FIN-05: diagrama Sankey alimentado con gastos reales de Room, sin datos ficticios. */
class SankeyFlowCalculatorTest {

    private val delta = 0.0001f

    @Test
    fun `sin gastos retorna lista vacia y layout vacio sin nodos ficticios`() {
        val flows = SankeyFlowCalculator.buildFlows(emptyList())
        val layout = SankeyFlowCalculator.computeLayout(flows)

        assertTrue(flows.isEmpty())
        assertTrue(layout.isEmpty)
        assertEquals(0L, layout.totalClp)
        assertTrue(layout.categoryFractions.isEmpty())
        assertEquals(0f, layout.antFraction, delta)
        assertEquals(0f, layout.essentialFraction, delta)
    }

    @Test
    fun `gastos con monto cero o negativo se tratan como estado vacio`() {
        val flows = SankeyFlowCalculator.buildFlows(
            listOf(
                SankeyExpenseInput("FOOD_AND_GROCERIES", 0L, false),
                SankeyExpenseInput("MICRO_PURCHASES_AND_SNACKS", -5_000L, true)
            )
        )
        assertTrue(flows.isEmpty())
        assertTrue(SankeyFlowCalculator.computeLayout(flows).isEmpty)
    }

    @Test
    fun `paso 5 cuatro movimientos 2 esenciales y 2 hormiga cuadran al 100 por ciento`() {
        val expenses = listOf(
            SankeyExpenseInput("HOUSING_AND_UTILITIES", 300_000L, false),
            SankeyExpenseInput("FOOD_AND_GROCERIES", 150_000L, false),
            SankeyExpenseInput("MICRO_PURCHASES_AND_SNACKS", 30_000L, true),
            SankeyExpenseInput("ENTERTAINMENT_SUBSCRIPTIONS", 20_000L, true)
        )

        val flows = SankeyFlowCalculator.buildFlows(expenses)
        val layout = SankeyFlowCalculator.computeLayout(flows)

        // Entradas (categorías) == salidas (esencial + hormiga)
        assertEquals(500_000L, layout.totalClp)
        assertEquals(450_000L, layout.essentialTotalClp)
        assertEquals(50_000L, layout.antExpenseTotalClp)
        assertEquals(layout.totalClp, layout.essentialTotalClp + layout.antExpenseTotalClp)
        assertEquals(flows.sumOf { it.totalClp }, layout.totalClp)

        // Proporciones exactas
        assertEquals(listOf(0.6f, 0.3f, 0.06f, 0.04f).size, layout.categoryFractions.size)
        listOf(0.6f, 0.3f, 0.06f, 0.04f).zip(layout.categoryFractions).forEach { (expected, actual) ->
            assertEquals(expected, actual, delta)
        }
        assertEquals(1f, layout.categoryFractions.sum(), delta)
        assertEquals(0.1f, layout.antFraction, delta)
        assertEquals(0.9f, layout.essentialFraction, delta)
        assertEquals(1f, layout.antFraction + layout.essentialFraction, delta)
    }

    @Test
    fun `agrupa por categoria y separa esencial de hormiga ordenando por total descendente`() {
        val flows = SankeyFlowCalculator.buildFlows(
            listOf(
                SankeyExpenseInput("FOOD_AND_GROCERIES", 100_000L, false),
                SankeyExpenseInput("FOOD_AND_GROCERIES", 25_000L, true),
                SankeyExpenseInput("TRANSPORT_AND_MOBILITY", 200_000L, false)
            )
        )

        assertEquals(2, flows.size)
        assertEquals(SankeyCategoryFlow("TRANSPORT_AND_MOBILITY", 200_000L, 200_000L, 0L), flows[0])
        assertEquals(SankeyCategoryFlow("FOOD_AND_GROCERIES", 125_000L, 100_000L, 25_000L), flows[1])
        flows.forEach { assertEquals(it.totalClp, it.essentialClp + it.antExpenseClp) }
    }

    @Test
    fun `una sola categoria ocupa el 100 por ciento sin division por cero`() {
        val layout = SankeyFlowCalculator.computeLayout(
            SankeyFlowCalculator.buildFlows(listOf(SankeyExpenseInput("FOOD_AND_GROCERIES", 1L, false)))
        )
        assertEquals(listOf(1f), layout.categoryFractions)
        assertEquals(0f, layout.antFraction, delta)
        assertEquals(1f, layout.essentialFraction, delta)
    }

    @Test
    fun `100 por ciento hormiga no recorta la proporcion al 85 por ciento`() {
        val layout = SankeyFlowCalculator.computeLayout(
            SankeyFlowCalculator.buildFlows(
                listOf(
                    SankeyExpenseInput("MICRO_PURCHASES_AND_SNACKS", 9_990L, true),
                    SankeyExpenseInput("ENTERTAINMENT_SUBSCRIPTIONS", 5_000L, true)
                )
            )
        )
        assertEquals(1f, layout.antFraction, delta)
        assertEquals(0f, layout.essentialFraction, delta)
        assertEquals(0L, layout.essentialTotalClp)
    }

    @Test
    fun `porcentaje entero redondeado y protegido contra total cero`() {
        assertEquals(0, SankeyFlowCalculator.percentage(10L, 0L))
        assertEquals(10, SankeyFlowCalculator.percentage(50_000L, 500_000L))
        assertEquals(33, SankeyFlowCalculator.percentage(1L, 3L))
        assertEquals(67, SankeyFlowCalculator.percentage(2L, 3L))
    }

    @Test
    fun `montos CLP grandes no desbordan`() {
        val big = 9_000_000_000_000L
        val layout = SankeyFlowCalculator.computeLayout(
            SankeyFlowCalculator.buildFlows(
                listOf(
                    SankeyExpenseInput("HOUSING_AND_UTILITIES", big, false),
                    SankeyExpenseInput("MICRO_PURCHASES_AND_SNACKS", big, true)
                )
            )
        )
        assertEquals(big * 2, layout.totalClp)
        assertEquals(0.5f, layout.antFraction, delta)
        assertEquals(50, SankeyFlowCalculator.percentage(big, big * 2))
    }
}
