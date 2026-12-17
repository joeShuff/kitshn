package de.kitshn.api.tandoor.model.shopping

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import de.kitshn.api.tandoor.TandoorClient
import de.kitshn.api.tandoor.model.TandoorFood
import de.kitshn.api.tandoor.model.TandoorMealPlan
import de.kitshn.api.tandoor.model.TandoorUnit
import de.kitshn.api.tandoor.model.recipe.TandoorRecipeOverview
import de.kitshn.api.tandoor.patchObject
import de.kitshn.json
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject

@Serializable
data class TandoorParsedIngredient(
    val food: TandoorFood? = null,
    val unit: TandoorUnit? = null,
    val amount: Double?,
    val note: String? = null,
)

@Serializable
class TandoorShoppingListEntry(
    val id: Int,
    val list_recipe: Long? = null,
    val shopping_lists: List<TandoorShoppingList> = listOf(),
    val food: TandoorShoppingListEntryFood,
    val unit: TandoorUnit? = null,
    val amount: Double,
    val order: Long,
    @SerialName("checked")
    var _checked: Boolean,
    val created_by: TandoorShoppingListEntryCreatedBy,
    val created_at: String? = null,
    val list_recipe_data: TandoorShoppingListEntryListRecipeData? = null,
    /** Needs a Tandoor server with the shopping note/priority fields; older servers omit them. */
    val note: String = "",
    val priority: String = TandoorShoppingListEntryPriority.NORMAL
) {
    @Transient
    var client: TandoorClient? = null

    var checked by mutableStateOf(_checked)

    var destroyed = false
    @Transient
    var _destroyed = destroyed

    suspend fun partialUpdate(
        amount: Double? = null
    ): TandoorShoppingListEntry {
        val data = buildJsonObject {
            if(amount != null) put("amount", JsonPrimitive(amount))
        }

        return parse(
            client!!,
            client!!.patchObject("/shopping-list-entry/${id}/", data).toString()
        )
    }

    companion object {
        fun parse(client: TandoorClient, data: String): TandoorShoppingListEntry {
            val obj = json.decodeFromString<TandoorShoppingListEntry>(data)
            obj.client = client
            return obj
        }
    }
}

object TandoorShoppingListEntryPriority {
    const val OPTIONAL = "OPTIONAL"
    const val NORMAL = "NORMAL"
    const val URGENT = "URGENT"
}

/** Urgent if any open entry is urgent; optional only if every open entry is optional. */
fun List<TandoorShoppingListEntry>.combinedPriority(): String {
    val relevant = filter { !it.checked }.ifEmpty { this }
    return when {
        relevant.any { it.priority == TandoorShoppingListEntryPriority.URGENT } ->
            TandoorShoppingListEntryPriority.URGENT
        relevant.isNotEmpty() && relevant.all { it.priority == TandoorShoppingListEntryPriority.OPTIONAL } ->
            TandoorShoppingListEntryPriority.OPTIONAL
        else -> TandoorShoppingListEntryPriority.NORMAL
    }
}

/** Distinct, non-blank notes of these entries. */
fun List<TandoorShoppingListEntry>.combinedNotes(): List<String> =
    map { it.note.trim() }.filter { it.isNotEmpty() }.distinct()

@Serializable
data class TandoorShoppingListEntryFood(
    val id: Int,
    val name: String,
    val plural_name: String? = null,
    var supermarket_category: TandoorSupermarketCategory? = null
)

@Serializable
data class TandoorShoppingList(
    val id: Long,
    val name: String,
    val description: String,
    val color: String? = null
)

@Serializable
data class TandoorShoppingListEntryListRecipeData(
    val id: Long,
    val name: String,
    val recipe: Int? = null,
    val recipe_data: TandoorRecipeOverview? = null,
    val mealplan: Int? = null,
    val meal_plan_data: TandoorMealPlan? = null,
    val servings: Double
)

@Serializable
data class TandoorShoppingListEntryCreatedBy(
    val id: Int,
    val username: String,
    val display_name: String
)