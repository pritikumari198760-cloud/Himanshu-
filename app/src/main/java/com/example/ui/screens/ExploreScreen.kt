package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.Category
import com.example.model.Product
import com.example.model.SortOption
import com.example.ui.components.EmptyStateBanner
import com.example.ui.components.ProductCard
import com.example.ui.viewmodel.CatalogFilterState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExploreScreen(
    products: List<Product>,
    categories: List<Category>,
    filterState: CatalogFilterState,
    wishlistProductIds: Set<String>,
    onSearchChange: (String) -> Unit,
    onCategorySelect: (String?) -> Unit,
    onUpdateFilters: (SortOption, Double, Long, Boolean) -> Unit,
    onResetFilters: () -> Unit,
    onProductClick: (Product) -> Unit,
    onToggleWishlist: (Product) -> Unit,
    onQuickAddCart: (Product) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showFilterSheet by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        // Search & Filter Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = filterState.searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search products or categories") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Search",
                        )
                    },
                    trailingIcon = {
                        if (filterState.searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchChange("") },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Clear search",
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("shop_search_input"),
                )

                OutlinedButton(
                    onClick = { showFilterSheet = true },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .height(54.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("open_filters_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.FilterList,
                        contentDescription = "Filter & Sort",
                    )
                }
            }

            // Category Filter Chips
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    FilterChip(
                        selected = filterState.selectedCategoryId == null,
                        onClick = { onCategorySelect(null) },
                        label = { Text("All") },
                        modifier = Modifier.testTag("filter_cat_all"),
                    )
                }
                items(categories.filter { it.active }, key = { it.id }) { cat ->
                    FilterChip(
                        selected = filterState.selectedCategoryId == cat.id,
                        onClick = {
                            onCategorySelect(if (filterState.selectedCategoryId == cat.id) null else cat.id)
                        },
                        label = { Text(cat.name) },
                        modifier = Modifier.testTag("filter_cat_${cat.id}"),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${products.size} items • ${filterState.sortOption.label}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (filterState.searchQuery.isNotBlank() ||
                    filterState.selectedCategoryId != null ||
                    filterState.minRating > 0.0 ||
                    filterState.inStockOnly
                ) {
                    OutlinedButton(
                        onClick = onResetFilters,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("reset_filters_button"),
                    ) {
                        Text("Reset", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        if (products.isEmpty()) {
            EmptyStateBanner(
                icon = Icons.Filled.SearchOff,
                title = "No matching products",
                message = "Try adjusting your search keywords, price cap, or category filters.",
                actionLabel = "Reset All Filters",
                onAction = onResetFilters,
                modifier = Modifier.padding(16.dp),
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 166.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp, top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(products, key = { it.id }) { product ->
                    ProductCard(
                        product = product,
                        isWishlisted = product.id in wishlistProductIds,
                        onProductClick = { onProductClick(product) },
                        onToggleWishlist = { onToggleWishlist(product) },
                        onQuickAddCart = { onQuickAddCart(product) },
                    )
                }
            }
        }
    }

    if (showFilterSheet) {
        var sortOption by remember(filterState) { mutableStateOf(filterState.sortOption) }
        var minRating by remember(filterState) { mutableDoubleStateOf(filterState.minRating) }
        var maxPriceDollars by remember(filterState) { mutableLongStateOf(filterState.maxPriceCents / 100L) }
        var inStockOnly by remember(filterState) { mutableStateOf(filterState.inStockOnly) }

        ModalBottomSheet(onDismissRequest = { showFilterSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text("Sort & Filter", style = MaterialTheme.typography.headlineSmall)

                Text("Sort By", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SortOption.entries.forEach { option ->
                        FilterChip(
                            selected = sortOption == option,
                            onClick = { sortOption = option },
                            label = { Text(option.label) },
                            modifier = Modifier.testTag("sort_${option.name.lowercase()}"),
                        )
                    }
                }

                Text("Minimum Rating", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0.0 to "All", 4.0 to "4.0+", 4.5 to "4.5+", 4.8 to "4.8+").forEach { (r, label) ->
                        FilterChip(
                            selected = minRating == r,
                            onClick = { minRating = r },
                            label = { Text(label) },
                        )
                    }
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Maximum Price", style = MaterialTheme.typography.titleSmall)
                        Text("Up to $$maxPriceDollars", style = MaterialTheme.typography.labelLarge)
                    }
                    Slider(
                        value = maxPriceDollars.toFloat(),
                        onValueChange = { maxPriceDollars = it.toLong() },
                        valueRange = 50f..1000f,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("In-Stock Items Only", style = MaterialTheme.typography.titleSmall)
                    Switch(
                        checked = inStockOnly,
                        onCheckedChange = { inStockOnly = it },
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            onResetFilters()
                            showFilterSheet = false
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Reset")
                    }
                    Button(
                        onClick = {
                            onUpdateFilters(sortOption, minRating, maxPriceDollars * 100L, inStockOnly)
                            showFilterSheet = false
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("apply_filters_button"),
                    ) {
                        Text("Apply")
                    }
                }
            }
        }
    }
}
