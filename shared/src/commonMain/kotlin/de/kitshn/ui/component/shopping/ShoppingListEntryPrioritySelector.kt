package de.kitshn.ui.component.shopping

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.kitshn.api.tandoor.model.shopping.TandoorShoppingListEntryPriority
import kitshn.shared.generated.resources.Res
import kitshn.shared.generated.resources.shopping_list_entry_priority_normal
import kitshn.shared.generated.resources.shopping_list_entry_priority_optional
import kitshn.shared.generated.resources.shopping_list_entry_priority_urgent
import org.jetbrains.compose.resources.stringResource

@Composable
fun ShoppingListEntryPrioritySelector(
    modifier: Modifier = Modifier,
    priority: String,
    onChange: (priority: String) -> Unit
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = priority == TandoorShoppingListEntryPriority.OPTIONAL,
            onClick = { onChange(TandoorShoppingListEntryPriority.OPTIONAL) },
            label = { Text(stringResource(Res.string.shopping_list_entry_priority_optional)) }
        )

        FilterChip(
            selected = priority == TandoorShoppingListEntryPriority.NORMAL,
            onClick = { onChange(TandoorShoppingListEntryPriority.NORMAL) },
            label = { Text(stringResource(Res.string.shopping_list_entry_priority_normal)) }
        )

        FilterChip(
            selected = priority == TandoorShoppingListEntryPriority.URGENT,
            onClick = { onChange(TandoorShoppingListEntryPriority.URGENT) },
            leadingIcon = {
                Icon(
                    Icons.Rounded.PriorityHigh,
                    contentDescription = null,
                    modifier = Modifier.size(FilterChipDefaults.IconSize)
                )
            },
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer,
                selectedLeadingIconColor = MaterialTheme.colorScheme.onErrorContainer
            ),
            label = { Text(stringResource(Res.string.shopping_list_entry_priority_urgent)) }
        )
    }
}
