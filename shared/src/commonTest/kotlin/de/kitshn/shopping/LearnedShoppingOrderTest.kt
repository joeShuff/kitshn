package de.kitshn.shopping

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LearnedShoppingOrderTest {

    private class MemoryStore : LearnedShoppingOrder.Store {
        var data: String? = null
        override fun load() = data
        override fun save(data: String) {
            this.data = data
        }
    }

    private val minute = 60_000L
    private val hour = 60 * minute

    private fun LearnedShoppingOrder.shop(supermarketId: Int?, start: Long, vararg foods: Int) {
        foods.forEachIndexed { i, food ->
            recordChecked(supermarketId, listOf(food), start + i * minute)
        }
    }

    private fun Map<Int, Double>.order() = entries.sortedBy { it.value }.map { it.key }

    @Test
    fun learnsOrderOfATripOnceItEnds() {
        val order = LearnedShoppingOrder(MemoryStore())
        order.shop(1, 0L, 10, 20, 30)

        // trip still running: nothing learned yet
        assertTrue(order.scores(1, 10 * minute).isEmpty())

        assertEquals(listOf(10, 20, 30), order.scores(1, 2 * hour).order())
    }

    @Test
    fun keepsSupermarketsSeparate() {
        val order = LearnedShoppingOrder(MemoryStore())
        order.shop(1, 0L, 10, 20, 30)
        order.shop(2, 0L, 30, 20, 10)

        assertEquals(listOf(10, 20, 30), order.scores(1, 2 * hour).order())
        assertEquals(listOf(30, 20, 10), order.scores(2, 2 * hour).order())
        assertTrue(order.scores(null, 2 * hour).isEmpty())
    }

    @Test
    fun recentTripsWinOverTime() {
        val order = LearnedShoppingOrder(MemoryStore())
        order.shop(1, 0L, 10, 20)
        order.shop(1, 1 * 24 * hour, 20, 10)
        // one reversed trip is not enough to flip the order
        assertEquals(listOf(10, 20), order.scores(1, 3 * 24 * hour).order())

        order.shop(1, 3 * 24 * hour, 20, 10)
        order.shop(1, 4 * 24 * hour, 20, 10)
        assertEquals(listOf(20, 10), order.scores(1, 5 * 24 * hour).order())
    }

    @Test
    fun uncheckRemovesFoodFromTrip() {
        val order = LearnedShoppingOrder(MemoryStore())
        order.shop(1, 0L, 10, 20, 30)
        order.recordUnchecked(1, listOf(20))

        assertEquals(listOf(10, 30), order.scores(1, 2 * hour).order())
    }

    @Test
    fun singleItemTripsTeachNothing() {
        val order = LearnedShoppingOrder(MemoryStore())
        order.shop(1, 0L, 10)
        assertTrue(order.scores(1, 2 * hour).isEmpty())
    }

    @Test
    fun survivesReload() {
        val store = MemoryStore()
        LearnedShoppingOrder(store).shop(1, 0L, 10, 20, 30)

        val reloaded = LearnedShoppingOrder(store)
        assertEquals(listOf(10, 20, 30), reloaded.scores(1, 2 * hour).order())
    }

    @Test
    fun corruptDataStartsFresh() {
        val store = MemoryStore().apply { data = "not json" }
        assertTrue(LearnedShoppingOrder(store).scores(1, 0L).isEmpty())
    }

    @Test
    fun sortPutsUnknownFoodsLastInOriginalOrder() {
        val scores = mapOf(3 to 0.1, 1 to 0.9)
        val sorted = listOf(1, 2, 3, 4).sortedByLearnedOrder(scores) { it }
        assertEquals(listOf(3, 1, 2, 4), sorted)
    }
}
