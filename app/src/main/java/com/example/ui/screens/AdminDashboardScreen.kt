package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.Category
import com.example.model.Coupon
import com.example.model.Order
import com.example.model.OrderStage
import com.example.model.Product
import com.example.model.UserProfile
import com.example.model.formatCurrency
import com.example.ui.components.OrderStatusChip
import com.example.ui.components.ProductArtwork
import com.example.ui.theme.VerveEmerald
import com.example.ui.theme.VerveTerracotta

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminDashboardScreen(
    products: List<Product>,
    categories: List<Category>,
    coupons: List<Coupon>,
    orders: List<Order>,
    customers: List<UserProfile>,
    onBack: () -> Unit,
    onSeedCatalog: () -> Unit,
    onSaveProduct: (Product, isNew: Boolean) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onSaveCategory: (Category, isNew: Boolean) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onSaveCoupon: (Coupon, isNew: Boolean) -> Unit,
    onDeleteCoupon: (String) -> Unit,
    onUpdateOrderStatus: (orderId: String, status: String, paymentStatus: String, tracking: String) -> Unit,
) {
    var activeTab by remember { mutableIntStateOf(0) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var isNewProduct by remember { mutableStateOf(true) }
    var editingCategory by remember { mutableStateOf<Category?>(null) }
    var isNewCategory by remember { mutableStateOf(true) }
    var editingCoupon by remember { mutableStateOf<Coupon?>(null) }
    var isNewCoupon by remember { mutableStateOf(true) }
    var editingOrder by remember { mutableStateOf<Order?>(null) }

    val totalRevenueCents = remember(orders) {
        orders.filter { it.status != "cancelled" }.sumOf { it.totalCents }
    }
    val lowStockProducts = remember(products) { products.filter { it.stock <= 10L } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Verve Admin Console", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("admin_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = onSeedCatalog,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("admin_seed_catalog_button"),
                    ) {
                        Icon(Icons.Filled.CloudSync, contentDescription = "Sync Default Catalog")
                    }
                },
            )
        },
        floatingActionButton = {
            when (activeTab) {
                1 -> FloatingActionButton(
                    onClick = {
                        isNewProduct = true
                        editingProduct = Product(
                            categoryId = categories.firstOrNull()?.id ?: "cat_electronics",
                            categoryName = categories.firstOrNull()?.name ?: "Electronics",
                            sizes = listOf("Standard"),
                            colors = listOf("Obsidian"),
                            priceCents = 9900L,
                            originalPriceCents = 12900L,
                            stock = 20L,
                        )
                    },
                    modifier = Modifier.testTag("admin_add_product_fab"),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add Product")
                }
                3 -> FloatingActionButton(
                    onClick = {
                        isNewCoupon = true
                        editingCoupon = Coupon(code = "VIP25", discountPercent = 25L, minOrderCents = 10000L, maxDiscountCents = 8000L)
                    },
                    modifier = Modifier.testTag("admin_add_coupon_fab"),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add Coupon")
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            ScrollableTabRow(selectedTabIndex = activeTab, edgePadding = 12.dp) {
                listOf("Analytics", "Products (${products.size})", "Orders (${orders.size})", "Categories & Coupons", "Customers (${customers.size})")
                    .forEachIndexed { idx, label ->
                        Tab(
                            selected = activeTab == idx,
                            onClick = { activeTab = idx },
                            text = { Text(label) },
                            modifier = Modifier.testTag("admin_tab_$idx"),
                        )
                    }
            }

            when (activeTab) {
                0 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                KpiTile("Revenue", formatCurrency(totalRevenueCents), Modifier.weight(1f))
                                KpiTile("Orders", "${orders.size}", Modifier.weight(1f))
                            }
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                KpiTile("Catalog SKUs", "${products.size}", Modifier.weight(1f))
                                KpiTile("Low Stock", "${lowStockProducts.size}", Modifier.weight(1f))
                            }
                        }
                        item {
                            Card(
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text("Catalog Stock Distribution", style = MaterialTheme.typography.titleMedium)
                                    val chartData = categories.take(4).map { cat ->
                                        cat.name to products.filter { it.categoryId == cat.id }.sumOf { it.stock }.toFloat()
                                    }
                                    val maxVal = (chartData.maxOfOrNull { it.second } ?: 1f).coerceAtLeast(1f)
                                    Canvas(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(140.dp),
                                    ) {
                                        val barCount = chartData.size.coerceAtLeast(1)
                                        val slotW = size.width / barCount
                                        val barW = slotW * 0.48f
                                        chartData.forEachIndexed { index, (_, value) ->
                                            val h = (value / maxVal) * (size.height - 16.dp.toPx())
                                            val x = index * slotW + (slotW - barW) / 2f
                                            drawRoundRect(
                                                color = if (index % 2 == 0) VerveTerracotta else VerveEmerald,
                                                topLeft = Offset(x, size.height - h),
                                                size = Size(barW, h),
                                                cornerRadius = CornerRadius(12f, 12f),
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceAround,
                                    ) {
                                        chartData.forEach { (name, units) ->
                                            Text(
                                                text = "$name\n(${units.toInt()})",
                                                style = MaterialTheme.typography.labelSmall,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (lowStockProducts.isNotEmpty()) {
                            item {
                                Text("Low Stock Alerts (<= 10 units)", style = MaterialTheme.typography.titleMedium)
                            }
                            items(lowStockProducts, key = { it.id }) { item ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(item.name, style = MaterialTheme.typography.titleSmall)
                                        Text("${item.stock} left", style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 84.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(products, key = { it.id }) { prod ->
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    ProductArtwork(
                                        imageKey = prod.imageKey,
                                        contentDescription = prod.name,
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(MaterialTheme.shapes.small),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(prod.name, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "${prod.categoryName} • ${formatCurrency(prod.priceCents)} • Stock: ${prod.stock}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            isNewProduct = false
                                            editingProduct = prod
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    ) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Edit ${prod.name}")
                                    }
                                    IconButton(
                                        onClick = { onDeleteProduct(prod.id) },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    ) {
                                        Icon(
                                            Icons.Filled.DeleteOutline,
                                            contentDescription = "Delete ${prod.name}",
                                            tint = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(orders, key = { it.id }) { order ->
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "${order.customerName} • #${order.trackingNumber}",
                                            style = MaterialTheme.typography.titleSmall,
                                        )
                                        OrderStatusChip(statusWire = order.status)
                                    }
                                    Text(
                                        text = "${order.itemCount} item(s) • ${formatCurrency(order.totalCents)} • ${order.paymentMethod.uppercase()} (${order.paymentStatus})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    OutlinedButton(
                                        onClick = { editingOrder = order },
                                    ) {
                                        Text("Update Fulfillment / Tracking")
                                    }
                                }
                            }
                        }
                    }
                }

                3 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 84.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Categories", style = MaterialTheme.typography.titleMedium)
                                OutlinedButton(
                                    onClick = {
                                        isNewCategory = true
                                        editingCategory = Category(sortOrder = (categories.size + 1).toLong())
                                    },
                                ) {
                                    Text("+ Category")
                                }
                            }
                        }
                        items(categories, key = { it.id }) { cat ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(cat.name, style = MaterialTheme.typography.titleSmall)
                                        Text(cat.tagline, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = {
                                        isNewCategory = false
                                        editingCategory = cat
                                    }) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Edit category")
                                    }
                                    IconButton(onClick = { onDeleteCategory(cat.id) }) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete category", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                        item {
                            Text("Active & Draft Coupons", style = MaterialTheme.typography.titleMedium)
                        }
                        items(coupons, key = { it.id }) { coupon ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${coupon.code} • ${coupon.discountPercent}% OFF", style = MaterialTheme.typography.titleSmall)
                                        Text(coupon.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = {
                                        isNewCoupon = false
                                        editingCoupon = coupon
                                    }) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Edit coupon")
                                    }
                                    IconButton(onClick = { onDeleteCoupon(coupon.id) }) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete coupon", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }

                4 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(customers, key = { it.userId }) { customer ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(customer.displayName, style = MaterialTheme.typography.titleSmall)
                                    Text(customer.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        text = if (customer.newsletterOptIn) "Newsletter: Subscribed" else "Newsletter: Off",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingProduct?.let { draft ->
        ProductEditorDialog(
            initial = draft,
            categories = categories,
            onDismiss = { editingProduct = null },
            onSave = { saved ->
                onSaveProduct(saved, isNewProduct)
                editingProduct = null
            },
        )
    }

    editingCategory?.let { draft ->
        CategoryEditorDialog(
            initial = draft,
            onDismiss = { editingCategory = null },
            onSave = { saved ->
                onSaveCategory(saved, isNewCategory)
                editingCategory = null
            },
        )
    }

    editingCoupon?.let { draft ->
        CouponEditorDialog(
            initial = draft,
            onDismiss = { editingCoupon = null },
            onSave = { saved ->
                onSaveCoupon(saved, isNewCoupon)
                editingCoupon = null
            },
        )
    }

    editingOrder?.let { order ->
        var status by remember(order) { mutableStateOf(order.status) }
        var payStatus by remember(order) { mutableStateOf(order.paymentStatus) }
        var tracking by remember(order) { mutableStateOf(order.trackingNumber) }

        AlertDialog(
            onDismissRequest = { editingOrder = null },
            title = { Text("Manage Order #${order.trackingNumber}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Fulfillment Status", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OrderStage.entries.forEach { stage ->
                            FilterChip(
                                selected = status == stage.wireKey,
                                onClick = { status = stage.wireKey },
                                label = { Text(stage.wireKey) },
                            )
                        }
                    }
                    Text("Payment Status", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("paid", "pending_cod", "refunded").forEach { ps ->
                            FilterChip(
                                selected = payStatus == ps,
                                onClick = { payStatus = ps },
                                label = { Text(ps) },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = tracking,
                        onValueChange = { tracking = it },
                        label = { Text("Tracking Code") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateOrderStatus(order.id, status, payStatus, tracking)
                    editingOrder = null
                }) {
                    Text("Update")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingOrder = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun KpiTile(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProductEditorDialog(
    initial: Product,
    categories: List<Category>,
    onDismiss: () -> Unit,
    onSave: (Product) -> Unit,
) {
    var name by remember { mutableStateOf(initial.name) }
    var desc by remember { mutableStateOf(initial.description) }
    var priceDollars by remember { mutableStateOf((initial.priceCents / 100L).toString()) }
    var origDollars by remember { mutableStateOf((initial.originalPriceCents / 100L).toString()) }
    var stock by remember { mutableStateOf(initial.stock.toString()) }
    var imageKey by remember { mutableStateOf(initial.imageKey) }
    var selectedCatId by remember { mutableStateOf(initial.categoryId) }
    var sizesText by remember { mutableStateOf(initial.sizes.joinToString(", ")) }
    var colorsText by remember { mutableStateOf(initial.colors.joinToString(", ")) }
    var featured by remember { mutableStateOf(initial.featured) }
    var trending by remember { mutableStateOf(initial.trending) }
    var error by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            imageKey = uri.toString()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Add Product" else "Edit Product") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true)
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, minLines = 2)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = priceDollars, onValueChange = { priceDollars = it }, label = { Text("Price ($)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = origDollars, onValueChange = { origDollars = it }, label = { Text("MRP ($)") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = stock, onValueChange = { stock = it }, label = { Text("Stock Units") }, singleLine = true)
                Text("Category", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCatId == cat.id,
                            onClick = { selectedCatId = cat.id },
                            label = { Text(cat.name) },
                        )
                    }
                }
                Text("Image Preset or Photo Picker", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("electronics", "fashion", "home", "hero").forEach { key ->
                        FilterChip(
                            selected = imageKey == key,
                            onClick = { imageKey = key },
                            label = { Text(key) },
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                ) {
                    Icon(Icons.Filled.Image, contentDescription = "Pick Photo", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Pick from Gallery")
                }
                OutlinedTextField(value = sizesText, onValueChange = { sizesText = it }, label = { Text("Sizes (comma separated)") }, singleLine = true)
                OutlinedTextField(value = colorsText, onValueChange = { colorsText = it }, label = { Text("Colors (comma separated)") }, singleLine = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = featured, onCheckedChange = { featured = it })
                    Text("Featured")
                    Spacer(modifier = Modifier.width(10.dp))
                    Checkbox(checked = trending, onCheckedChange = { trending = it })
                    Text("Trending")
                }
                if (error != null) {
                    Text(error ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val price = (priceDollars.toLongOrNull() ?: 0L) * 100L
                    val orig = maxOf((origDollars.toLongOrNull() ?: 0L) * 100L, price)
                    val stockNum = stock.toLongOrNull() ?: -1L
                    val cat = categories.firstOrNull { it.id == selectedCatId }
                    if (name.trim().length < 2 || desc.trim().length < 5 || price < 100L || stockNum < 0L) {
                        error = "Enter valid name, description, price (>= $1), and stock (>= 0)."
                    } else {
                        onSave(
                            initial.copy(
                                name = name,
                                description = desc,
                                categoryId = cat?.id ?: initial.categoryId,
                                categoryName = cat?.name ?: initial.categoryName,
                                priceCents = price,
                                originalPriceCents = orig,
                                stock = stockNum,
                                imageKey = imageKey.ifBlank { "electronics" },
                                sizes = sizesText.split(",").map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { listOf("Standard") },
                                colors = colorsText.split(",").map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { listOf("Default") },
                                featured = featured,
                                trending = trending,
                            ),
                        )
                    }
                },
            ) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryEditorDialog(
    initial: Category,
    onDismiss: () -> Unit,
    onSave: (Category) -> Unit,
) {
    var name by remember { mutableStateOf(initial.name) }
    var tagline by remember { mutableStateOf(initial.tagline) }
    var imageKey by remember { mutableStateOf(initial.imageKey) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "New Category" else "Edit Category") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Category Name") }, singleLine = true)
                OutlinedTextField(value = tagline, onValueChange = { tagline = it }, label = { Text("Tagline") }, singleLine = true)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("electronics", "fashion", "home", "hero").forEach { key ->
                        FilterChip(selected = imageKey == key, onClick = { imageKey = key }, label = { Text(key) })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (name.trim().length >= 2) {
                    onSave(initial.copy(name = name, tagline = tagline, imageKey = imageKey))
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun CouponEditorDialog(
    initial: Coupon,
    onDismiss: () -> Unit,
    onSave: (Coupon) -> Unit,
) {
    var code by remember { mutableStateOf(initial.code) }
    var desc by remember { mutableStateOf(initial.description) }
    var pct by remember { mutableStateOf(initial.discountPercent.toString()) }
    var minDollars by remember { mutableStateOf((initial.minOrderCents / 100L).toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "New Coupon" else "Edit Coupon") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = code, onValueChange = { code = it.uppercase() }, label = { Text("Promo Code") }, singleLine = true)
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Offer Description") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = pct, onValueChange = { pct = it }, label = { Text("Discount %") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = minDollars, onValueChange = { minDollars = it }, label = { Text("Min Spend ($)") }, singleLine = true, modifier = Modifier.weight(1f))
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val p = pct.toLongOrNull() ?: 10L
                val minC = (minDollars.toLongOrNull() ?: 0L) * 100L
                if (code.trim().length >= 3) {
                    onSave(initial.copy(code = code, description = desc, discountPercent = p, minOrderCents = minC))
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
