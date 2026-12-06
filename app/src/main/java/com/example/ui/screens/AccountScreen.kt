package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.Address
import com.example.model.Order
import com.example.model.OrderStage
import com.example.model.Product
import com.example.model.UserProfile
import com.example.model.WishlistItem
import com.example.model.formatCurrency
import com.example.ui.components.EmptyStateBanner
import com.example.ui.components.OrderStatusChip
import com.example.ui.components.ProductArtwork
import com.example.ui.theme.VerveEmerald

@Composable
fun AccountScreen(
    userProfile: UserProfile?,
    isAdmin: Boolean,
    orders: List<Order>,
    wishlist: List<WishlistItem>,
    addresses: List<Address>,
    products: List<Product>,
    onUpdateProfile: (displayName: String, phone: String, newsletterOptIn: Boolean) -> Unit,
    onSaveAddress: (Address, isNew: Boolean) -> Unit,
    onDeleteAddress: (String) -> Unit,
    onCancelOrder: (String) -> Unit,
    onProductClick: (Product) -> Unit,
    onAddWishlistToCart: (Product) -> Unit,
    onToggleWishlist: (Product) -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showEditProfile by remember { mutableStateOf(false) }
    var editingAddress by remember { mutableStateOf<Address?>(null) }
    var isNewAddress by remember { mutableStateOf(true) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Profile Header Card
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(56.dp),
                        ) {
                            val photoUrl = userProfile?.photoUrl.orEmpty()
                            if (photoUrl.isNotBlank()) {
                                AsyncImage(
                                    model = photoUrl,
                                    contentDescription = "Profile Photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Person,
                                        contentDescription = "Profile",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = userProfile?.displayName?.ifBlank { "Verve Member" } ?: "Verve Member",
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Text(
                                text = userProfile?.email.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (!userProfile?.phone.isNullOrBlank()) {
                                Text(
                                    text = userProfile.phone,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        IconButton(
                            onClick = { showEditProfile = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("edit_profile_button"),
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit Profile")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (isAdmin) {
                            Button(
                                onClick = onOpenAdminDashboard,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("open_admin_dashboard_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AdminPanelSettings,
                                    contentDescription = "Admin Console",
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Admin Console")
                            }
                        }
                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sign_out_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = "Sign Out",
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sign Out")
                        }
                    }
                }
            }
        }

        // Sub-navigation Tabs
        item {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Orders (${orders.size})") },
                    modifier = Modifier.testTag("account_tab_orders"),
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Wishlist (${wishlist.size})") },
                    modifier = Modifier.testTag("account_tab_wishlist"),
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Addresses (${addresses.size})") },
                    modifier = Modifier.testTag("account_tab_addresses"),
                )
            }
        }

        when (selectedTab) {
            0 -> {
                if (orders.isEmpty()) {
                    item {
                        EmptyStateBanner(
                            icon = Icons.Filled.LocalShipping,
                            title = "No orders yet",
                            message = "Your order receipts and live delivery timelines will appear here.",
                        )
                    }
                } else {
                    items(orders, key = { it.id }) { order ->
                        OrderTrackingCard(
                            order = order,
                            onCancelOrder = { onCancelOrder(order.id) },
                        )
                    }
                }
            }

            1 -> {
                if (wishlist.isEmpty()) {
                    item {
                        EmptyStateBanner(
                            icon = Icons.Filled.Favorite,
                            title = "Your wishlist is empty",
                            message = "Tap the heart icon on any product to save it for later.",
                        )
                    }
                } else {
                    items(wishlist, key = { it.id }) { item ->
                        val matchedProduct = products.firstOrNull { it.id == item.productId }
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ProductArtwork(
                                    imageKey = item.imageKey,
                                    contentDescription = item.productName,
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(MaterialTheme.shapes.small),
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(item.productName, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = formatCurrency(item.priceCents),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (matchedProduct != null) {
                                            Button(
                                                onClick = { onAddWishlistToCart(matchedProduct) },
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.ShoppingBag,
                                                    contentDescription = "Move to cart",
                                                    modifier = Modifier.size(16.dp),
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Move to Cart", style = MaterialTheme.typography.labelMedium)
                                            }
                                            OutlinedButton(
                                                onClick = { onProductClick(matchedProduct) },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            ) {
                                                Text("View", style = MaterialTheme.typography.labelMedium)
                                            }
                                        }
                                    }
                                }
                                if (matchedProduct != null) {
                                    IconButton(
                                        onClick = { onToggleWishlist(matchedProduct) },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = "Remove from wishlist",
                                            tint = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                item {
                    OutlinedButton(
                        onClick = {
                            isNewAddress = true
                            editingAddress = Address(defaultAddress = addresses.isEmpty())
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_address_button"),
                    ) {
                        Icon(Icons.Filled.AddLocationAlt, contentDescription = "Add Address")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Add Shipping Address")
                    }
                }

                if (addresses.isEmpty()) {
                    item {
                        EmptyStateBanner(
                            icon = Icons.Filled.LocationOn,
                            title = "No saved addresses",
                            message = "Save home or office delivery addresses for one-tap checkout.",
                        )
                    }
                } else {
                    items(addresses, key = { it.id }) { addr ->
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(addr.label, style = MaterialTheme.typography.titleSmall)
                                        if (addr.defaultAddress) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                            ) {
                                                Text(
                                                    text = "Default",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                    }
                                    Text(addr.recipientName, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        text = "${addr.line1}, ${addr.city}, ${addr.state} ${addr.postalCode}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = addr.phone,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        isNewAddress = false
                                        editingAddress = addr
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit address")
                                }
                                IconButton(
                                    onClick = { onDeleteAddress(addr.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Icon(
                                        Icons.Filled.DeleteOutline,
                                        contentDescription = "Delete address",
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditProfile) {
        var name by remember(userProfile) { mutableStateOf(userProfile?.displayName ?: "") }
        var phone by remember(userProfile) { mutableStateOf(userProfile?.phone ?: "") }
        var newsletter by remember(userProfile) { mutableStateOf(userProfile?.newsletterOptIn ?: false) }

        AlertDialog(
            onDismissRequest = { showEditProfile = false },
            title = { Text("Edit Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Display Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Phone Number") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = newsletter, onCheckedChange = { newsletter = it })
                        Text("Subscribe to Verve Dispatch newsletter")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.trim().isNotEmpty()) {
                            onUpdateProfile(name, phone, newsletter)
                            showEditProfile = false
                        }
                    },
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfile = false }) { Text("Cancel") }
            },
        )
    }

    editingAddress?.let { draft ->
        AddressEditorDialog(
            initial = draft,
            onDismiss = { editingAddress = null },
            onSave = { saved ->
                onSaveAddress(saved, isNewAddress)
                editingAddress = null
            },
        )
    }
}

@Composable
private fun OrderTrackingCard(
    order: Order,
    onCancelOrder: () -> Unit,
) {
    val stage = OrderStage.fromWire(order.status)
    val stages = listOf(OrderStage.PLACED, OrderStage.PACKED, OrderStage.SHIPPED, OrderStage.DELIVERED)
    val activeStepIdx = stages.indexOf(stage)

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Tracking #${order.trackingNumber.ifBlank { order.id.take(8) }}",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = "${order.itemCount} item(s) • ${order.paymentMethod.uppercase()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OrderStatusChip(statusWire = order.status)
            }

            if (stage != OrderStage.CANCELLED) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    stages.forEachIndexed { idx, step ->
                        val completed = activeStepIdx >= idx
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = step.label,
                                tint = if (completed) VerveEmerald else MaterialTheme.colorScheme.outlineVariant,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = step.wireKey.replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (completed) VerveEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            order.items.take(3).forEach { line ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "${line.quantity}x ${line.productName}",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = formatCurrency(line.unitPriceCents * line.quantity),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Total: ${formatCurrency(order.totalCents)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                if (stage == OrderStage.PLACED || stage == OrderStage.PACKED) {
                    OutlinedButton(
                        onClick = onCancelOrder,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    ) {
                        Text("Cancel Order", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun AddressEditorDialog(
    initial: Address,
    onDismiss: () -> Unit,
    onSave: (Address) -> Unit,
) {
    var label by remember { mutableStateOf(initial.label) }
    var recipient by remember { mutableStateOf(initial.recipientName) }
    var phone by remember { mutableStateOf(initial.phone) }
    var line1 by remember { mutableStateOf(initial.line1) }
    var city by remember { mutableStateOf(initial.city) }
    var state by remember { mutableStateOf(initial.state) }
    var postal by remember { mutableStateOf(initial.postalCode) }
    var country by remember { mutableStateOf(initial.country) }
    var isDefault by remember { mutableStateOf(initial.defaultAddress) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "New Shipping Address" else "Edit Address") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Label") }, singleLine = true)
                OutlinedTextField(value = recipient, onValueChange = { recipient = it }, label = { Text("Recipient Name") }, singleLine = true)
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, singleLine = true)
                OutlinedTextField(value = line1, onValueChange = { line1 = it }, label = { Text("Street Address") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = state, onValueChange = { state = it }, label = { Text("State") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = postal, onValueChange = { postal = it }, label = { Text("Postal Code") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = country, onValueChange = { country = it }, label = { Text("Country") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isDefault, onCheckedChange = { isDefault = it })
                    Text("Set as default address")
                }
                if (error != null) {
                    Text(error ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (recipient.trim().length < 2 || phone.trim().length < 5 || line1.trim().length < 3 || city.trim().length < 2 || postal.trim().length < 3) {
                        error = "Please fill in all required address fields."
                    } else {
                        onSave(
                            initial.copy(
                                label = label.ifBlank { "Home" },
                                recipientName = recipient,
                                phone = phone,
                                line1 = line1,
                                city = city,
                                state = state.ifBlank { "CA" },
                                postalCode = postal,
                                country = country.ifBlank { "India" },
                                defaultAddress = isDefault,
                            ),
                        )
                    }
                },
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
