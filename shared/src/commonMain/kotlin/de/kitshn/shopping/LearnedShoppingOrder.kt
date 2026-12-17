package de.kitshn.shopping

import com.russhwolf.settings.Settings
import de.kitshn.json
import kotlinx.serialization.Serializable

/**
 * Learns the order foods are checked off in shopping mode, separately for each supermarket,
 * so the list can be shown in the order of the shop.
 *
 * Checks less than [tripGapMillis] apart belong to the same trip. When a trip ends, each
 * food's position in it (0 = first, 1 = last) is blended into the food's score for that
 * supermarket with weight [learningRate], so recent trips count more than old ones.
 */
class LearnedShoppingOrder(
    private val store: Store,
    private val tripGapMillis: Long = DEFAULT_TRIP_GAP_MILLIS,
    private val learningRate: Double = DEFAULT_LEARNING_RATE
) {

    interface Store {
        fun load(): String?
        fun save(data: String)
    }

    class SettingsStore(private val settings: Settings) : Store {
        override fun load(): String? = settings.getStringOrNull(KEY)
        override fun save(data: String) = settings.putString(KEY, data)
    }

    @Serializable
    data class SupermarketOrder(
        val scores: Map<Int, Double> = emptyMap(),
        val trip: List<Int> = emptyList(),
        val lastCheckAt: Long = 0L,
        val trips: Int = 0
    )

    @Serializable
    data class State(
        val supermarkets: Map<String, SupermarketOrder> = emptyMap()
    )

    private var state: State = load()

    private fun load(): State = try {
        store.load()?.let { json.decodeFromString<State>(it) } ?: State()
    } catch(_: Exception) {
        State()
    }

    private fun update(key: String, block: (SupermarketOrder) -> SupermarketOrder) {
        val current = state.supermarkets[key] ?: SupermarketOrder()
        state = state.copy(supermarkets = state.supermarkets + (key to block(current)))
        store.save(json.encodeToString(State.serializer(), state))
    }

    private fun finishTripIfOver(order: SupermarketOrder, now: Long): SupermarketOrder {
        if(order.trip.isEmpty() || now - order.lastCheckAt <= tripGapMillis) return order
        return finishTrip(order)
    }

    private fun finishTrip(order: SupermarketOrder): SupermarketOrder {
        val trip = order.trip
        if(trip.size < MIN_TRIP_SIZE) return order.copy(trip = emptyList())

        val scores = order.scores.toMutableMap()
        trip.forEachIndexed { index, foodId ->
            val position = index.toDouble() / (trip.size - 1)
            scores[foodId] = scores[foodId]
                ?.let { it * (1 - learningRate) + position * learningRate }
                ?: position
        }

        return order.copy(scores = scores, trip = emptyList(), trips = order.trips + 1)
    }

    /** Call when foods are checked off in shopping mode. */
    fun recordChecked(supermarketId: Int?, foodIds: Collection<Int>, now: Long) {
        if(foodIds.isEmpty()) return
        update(keyFor(supermarketId)) {
            val order = finishTripIfOver(it, now)
            order.copy(
                trip = order.trip.filterNot { id -> id in foodIds } + foodIds,
                lastCheckAt = now
            )
        }
    }

    /** Call when foods are unchecked again, so a mistaken tap doesn't count. */
    fun recordUnchecked(supermarketId: Int?, foodIds: Collection<Int>) {
        if(foodIds.isEmpty()) return
        val key = keyFor(supermarketId)
        if(state.supermarkets[key]?.trip?.any { it in foodIds } != true) return
        update(key) { it.copy(trip = it.trip.filterNot { id -> id in foodIds }) }
    }

    /**
     * Learned position (0 = early in the shop, 1 = late) of each food for this supermarket.
     * Foods never checked off there have no entry.
     */
    fun scores(supermarketId: Int?, now: Long): Map<Int, Double> {
        val key = keyFor(supermarketId)
        val order = state.supermarkets[key] ?: return emptyMap()
        val finished = finishTripIfOver(order, now)
        if(finished != order) update(key) { finished }
        return finished.scores
    }

    fun reset(supermarketId: Int?) {
        val key = keyFor(supermarketId)
        if(key !in state.supermarkets) return
        state = state.copy(supermarkets = state.supermarkets - key)
        store.save(json.encodeToString(State.serializer(), state))
    }

    companion object {
        const val KEY = "shopping_learned_order"
        const val DEFAULT_TRIP_GAP_MILLIS = 45L * 60L * 1000L
        const val DEFAULT_LEARNING_RATE = 0.35
        const val MIN_TRIP_SIZE = 2

        private fun keyFor(supermarketId: Int?) = supermarketId?.toString() ?: "none"
    }
}

/**
 * Sorts by learned position. Foods with no learned position keep their relative order
 * and go after the learned ones, so a new food is easy to spot.
 */
fun <T> List<T>.sortedByLearnedOrder(
    scores: Map<Int, Double>,
    foodId: (T) -> Int
): List<T> {
    if(scores.isEmpty()) return this
    val (known, unknown) = partition { scores.containsKey(foodId(it)) }
    return known.sortedBy { scores[foodId(it)] } + unknown
}
