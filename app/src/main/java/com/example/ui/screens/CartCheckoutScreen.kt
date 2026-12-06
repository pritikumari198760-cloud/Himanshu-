package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.Address
import com.example.model.CartItem
import com.example.model.Coupon
import com.example.model.Order
import com.example.model.PaymentRail
import com.example.model.formatCurrency
import com.example.ui.components.EmptyStateBanner
import com.example.ui.components.ProductArtwork
import com.example.ui.theme.VerveEmerald
import com.example.ui.theme.VerveEmeraldSoft
import com.example.ui.viewmodel.CartPricingSummary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CartCheckoutScreen(
    cartItems: List<CartItem>,
    pricing: CartPricingSummary,
    coupons: List<Coupon>,
    addresses: List<Address>,
    appliedCouponCode: String,
    confirmedOrder: Order?,
    onUpdateQuantity: (cartItemId: String, newQty: Long) -> Unit,
    onRemoveItem: (cartItemId: String) -> Unit,
    onApplyCoupon: (String) -> Unit,
    onSaveAddress: (Address) -> Unit,
    onPlaceOrder: (
        addressSummary: String,
        paymentRail: PaymentRail,
        paymentReference: String,
    ) -> Unit,
    onExploreShop: () -> Unit,
    onViewOrders: () -> Unit,
    onClearConfirmedOrder: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var inCheckoutStep by remember { mutableStateOf(false) }

    if (confirmedOrder != null) {
        OrderConfirmationView(
            order = confirmedOrder,
            onViewOrders = {
                inCheckoutStep = false
                onClearConfirmedOrder()
                onViewOrders()
            },
            onContinueShopping = {
                inCheckoutStep = false
                onClearConfirmedOrder()
                onExploreShop()
            },
            modifier = modifier,
        )
        return
    }

    if (cartItems.isEmpty()) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            EmptyStateBanner(
                icon = Icons.Filled.ShoppingBag,
                title = "Your shopping bag is empty",
                message = "Discover flagship audio, tailored outerwear, and sculptural home pieces curated for everyday living.",
                actionLabel = "Explore Catalog",
                onAction = onExploreShop,
            )
        }
        return
    }

    if (!inCheckoutStep) {
        var couponInput by remember(appliedCouponCode) { mutableStateOf(appliedCouponCode) }
        val freeShippingProgress = (pricing.subtotalCents / 10000f).coerceIn(0f, 1f)

        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Text(
                    text = "Shopping Bag (${pricing.itemCount})",
                    style = MaterialTheme.typography.headlineSmall,
                )
            }

            // Free Shipping Threshold Progress
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocalShipping,
                                contentDescription = "Shipping",
                                tint = VerveEmerald,
                                modifier = Modifier.size(18.dp),
                            )
                            val remaining = (10000L - pricing.subtotalCents).coerceAtLeast(0L)
                            Text(
                                text = if (remaining == 0L) {
                                    "You unlocked complimentary express shipping!"
                                } else {
                                    "Add ${formatCurrency(remaining)} more for free express shipping"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { freeShippingProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50)),
                            color = VerveEmerald,
                        )
                    }
                }
            }

            items(cartItems, key = { it.id }) { item ->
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
                                .size(82.dp)
                                .clip(MaterialTheme.shapes.small),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = item.productName,
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = "${item.selectedSize} • ${item.selectedColor}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = formatCurrency(item.unitPriceCents * item.quantity),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { onUpdateQuantity(item.id, item.quantity - 1L) },
                                            modifier = Modifier
                                                .size(36.dp)
                                                .testTag("cart_dec_${item.id}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Remove,
                                                contentDescription = "Decrease quantity",
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                        Text(
                                            text = "${item.quantity}",
                                            style = MaterialTheme.typography.labelLarge,
                                            modifier = Modifier.padding(horizontal = 6.dp),
                                        )
                                        IconButton(
                                            onClick = { onUpdateQuantity(item.id, item.quantity + 1L) },
                                            modifier = Modifier
                                                .size(36.dp)
                                                .testTag("cart_inc_${item.id}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Add,
                                                contentDescription = "Increase quantity",
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.weight(1f))
                                IconButton(
                                    onClick = { onRemoveItem(item.id) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("cart_remove_${item.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "Remove ${item.productName}",
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Discount Coupon Section
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocalOffer,
                                contentDescription = "Promo code",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text("Promo & Discount Coupons", style = MaterialTheme.typography.titleSmall)
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedTextField(
                                value = couponInput,
                                onValueChange = { couponInput = it.uppercase() },
                                label = { Text("Coupon Code") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("coupon_code_input"),
                            )
                            Button(
                                onClick = { onApplyCoupon(couponInput) },
                                modifier = Modifier
                                    .height(54.dp)
                                    .testTag("apply_coupon_button"),
                            ) {
                                Text("Apply")
                            }
                        }
                        if (coupons.any { it.active }) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                coupons.filter { it.active }.forEach { c ->
                                    FilterChip(
                                        selected = pricing.appliedCoupon?.code == c.code,
                                        onClick = {
                                            couponInput = c.code
                                            onApplyCoupon(c.code)
                                        },
                                        label = { Text("${c.code} (${c.discountPercent}% off)") },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Pricing Summary
            item {
                OrderTotalsCard(pricing = pricing)
            }

            item {
                Button(
                    onClick = { inCheckoutStep = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("proceed_checkout_button"),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Proceed to Checkout • ${formatCurrency(pricing.totalCents)}")
                }
            }
        }
    } else {
        CheckoutFlowView(
            pricing = pricing,
            addresses = addresses,
            onBackToCart = { inCheckoutStep = false },
            onSaveAddress = onSaveAddress,
            onPlaceOrder = onPlaceOrder,
            modifier = modifier,
        )
    }
}

@Composable
private fun OrderTotalsCard(pricing: CartPricingSummary) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Order Summary", style = MaterialTheme.typography.titleMedium)
            SummaryLine("Subtotal", formatCurrency(pricing.subtotalCents))
            if (pricing.discountCents > 0L) {
                SummaryLine(
                    label = "Coupon (${pricing.appliedCoupon?.code ?: ""})",
                    value = "-${formatCurrency(pricing.discountCents)}",
                    highlight = true,
                )
            }
            SummaryLine(
                label = "Express Shipping",
                value = if (pricing.shippingCents == 0L) "FREE" else formatCurrency(pricing.shippingCents),
                highlight = pricing.shippingCents == 0L,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Total", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = formatCurrency(pricing.totalCents),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun SummaryLine(label: String, value: String, highlight: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = if (highlight) VerveEmerald else MaterialTheme.colorScheme.onSurface,
            fontWeight = if (highlight) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CheckoutFlowView(
    pricing: CartPricingSummary,
    addresses: List<Address>,
    onBackToCart: () -> Unit,
    onSaveAddress: (Address) -> Unit,
    onPlaceOrder: (String, PaymentRail, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedAddressId by remember(addresses) {
        mutableStateOf(addresses.firstOrNull { it.defaultAddress }?.id ?: addresses.firstOrNull()?.id)
    }
    var showNewAddressForm by remember(addresses) { mutableStateOf(addresses.isEmpty()) }

    // Inline address form fields
    var label by remember { mutableStateOf("Home") }
    var recipient by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var line1 by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var state by remember { mutableStateOf("") }
    var postalCode by remember { mutableStateOf("") }

    // Payment state
    var selectedPayment by remember { mutableStateOf(PaymentRail.UPI) }
    var upiId by remember { mutableStateOf("") }
    var cardNumber by remember { mutableStateOf("") }
    var cardExpiry by remember { mutableStateOf("") }
    var cardCvv by remember { mutableStateOf("") }
    var selectedBank by remember { mutableStateOf("HDFC Bank") }
    var checkoutError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconButton(
                onClick = onBackToCart,
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Bag")
            }
            Text("Secure Checkout", style = MaterialTheme.typography.headlineSmall)
        }

        // 1. Shipping Address Selection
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
                    Text("1. Shipping Address", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { showNewAddressForm = !showNewAddressForm }) {
                        Text(if (showNewAddressForm && addresses.isNotEmpty()) "Use Saved" else "+ New Address")
                    }
                }

                if (!showNewAddressForm && addresses.isNotEmpty()) {
                    addresses.forEach { addr ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = selectedAddressId == addr.id,
                                onClick = { selectedAddressId = addr.id },
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${addr.label} • ${addr.recipientName}",
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(
                                    text = "${addr.line1}, ${addr.city}, ${addr.state} ${addr.postalCode}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = showNewAddressForm || addresses.isEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = label,
                            onValueChange = { label = it },
                            label = { Text("Label (Home / Office)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = recipient,
                            onValueChange = { recipient = it },
                            label = { Text("Recipient Full Name") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_name_input"),
                        )
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = { Text("Phone Number") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_phone_input"),
                        )
                        OutlinedTextField(
                            value = line1,
                            onValueChange = { line1 = it },
                            label = { Text("Street Address") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_street_input"),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = city,
                                onValueChange = { city = it },
                                label = { Text("City") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = state,
                                onValueChange = { state = it },
                                label = { Text("State") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        OutlinedTextField(
                            value = postalCode,
                            onValueChange = { postalCode = it },
                            label = { Text("Postal / ZIP Code") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (addresses.isNotEmpty()) {
                            OutlinedButton(
                                onClick = {
                                    if (recipient.trim().length >= 2 && line1.trim().length >= 3 &&
                                        city.trim().length >= 2 && postalCode.trim().length >= 3 && phone.trim().length >= 5
                                    ) {
                                        onSaveAddress(
                                            Address(
                                                label = label,
                                                recipientName = recipient,
                                                phone = phone,
                                                line1 = line1,
                                                city = city,
                                                state = state.ifBlank { "CA" },
                                                postalCode = postalCode,
                                                defaultAddress = true,
                                            ),
                                        )
                                        showNewAddressForm = false
                                        checkoutError = null
                                    } else {
                                        checkoutError = "Complete all address fields before saving."
                                    }
                                },
                            ) {
                                Text("Save Address to Account")
                            }
                        }
                    }
                }
            }
        }

        // 2. Payment Gateway Selection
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
                Text("2. Payment Method", style = MaterialTheme.typography.titleMedium)
                PaymentRail.entries.forEach { rail ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = selectedPayment == rail,
                            onClick = { selectedPayment = rail },
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rail.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = rail.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                when (selectedPayment) {
                    PaymentRail.UPI -> {
                        OutlinedTextField(
                            value = upiId,
                            onValueChange = { upiId = it },
                            label = { Text("UPI ID (e.g. name@okaxis)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("upi_id_input"),
                        )
                    }
                    PaymentRail.CARD -> {
                        OutlinedTextField(
                            value = cardNumber,
                            onValueChange = { if (it.length <= 19) cardNumber = it },
                            label = { Text("Card Number (16 digits)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = cardExpiry,
                                onValueChange = { if (it.length <= 5) cardExpiry = it },
                                label = { Text("MM/YY") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = cardCvv,
                                onValueChange = { if (it.length <= 4) cardCvv = it },
                                label = { Text("CVV") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    PaymentRail.NET_BANKING -> {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("HDFC Bank", "ICICI Bank", "SBI", "Axis Bank", "Chase", "Citibank").forEach { bank ->
                                FilterChip(
                                    selected = selectedBank == bank,
                                    onClick = { selectedBank = bank },
                                    label = { Text(bank) },
                                )
                            }
                        }
                    }
                    PaymentRail.COD -> {
                        Text(
                            text = "Pay cash or scan UPI QR upon doorstep delivery.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        OrderTotalsCard(pricing = pricing)

        if (!checkoutError.isNullOrBlank()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
            ) {
                Text(
                    text = checkoutError ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        Button(
            onClick = {
                val chosenAddress = addresses.firstOrNull { it.id == selectedAddressId }
                val addressSummary = if (!showNewAddressForm && chosenAddress != null) {
                    chosenAddress.formattedSummary()
                } else {
                    if (recipient.trim().length < 2 || phone.trim().length < 5 ||
                        line1.trim().length < 3 || city.trim().length < 2 || postalCode.trim().length < 3
                    ) {
                        checkoutError = "Please complete all required shipping address fields."
                        return@Button
                    }
                    val draftAddress = Address(
                        label = label,
                        recipientName = recipient,
                        phone = phone,
                        line1 = line1,
                        city = city,
                        state = state.ifBlank { "CA" },
                        postalCode = postalCode,
                        defaultAddress = addresses.isEmpty(),
                    )
                    onSaveAddress(draftAddress)
                    draftAddress.formattedSummary()
                }

                val paymentRef = when (selectedPayment) {
                    PaymentRail.UPI -> {
                        if (!upiId.contains("@") || upiId.trim().length < 5) {
                            checkoutError = "Enter a valid UPI ID (e.g. alex@okaxis)."
                            return@Button
                        }
                        "RZP-UPI-${upiId.trim()}"
                    }
                    PaymentRail.CARD -> {
                        val digits = cardNumber.filter { it.isDigit() }
                        if (digits.length < 13 || cardExpiry.length < 4 || cardCvv.length < 3) {
                            checkoutError = "Enter valid card number, expiry (MM/YY), and CVV."
                            return@Button
                        }
                        "STRIPE-CARD-****${digits.takeLast(4)}"
                    }
                    PaymentRail.NET_BANKING -> "RZP-NB-${selectedBank.replace(" ", "").uppercase()}"
                    PaymentRail.COD -> "COD-DOORSTEP"
                }

                checkoutError = null
                onPlaceOrder(addressSummary, selectedPayment, paymentRef)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .testTag("place_order_button"),
            shape = MaterialTheme.shapes.medium,
        ) {
            Text(
                text = if (selectedPayment == PaymentRail.COD) {
                    "Confirm COD Order • ${formatCurrency(pricing.totalCents)}"
                } else {
                    "Pay ${formatCurrency(pricing.totalCents)} & Place Order"
                },
            )
        }
    }
}

@Composable
private fun OrderConfirmationView(
    order: Order,
    onViewOrders: () -> Unit,
    onContinueShopping: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        Surface(
            shape = RoundedCornerShape(50),
            color = VerveEmeraldSoft,
            modifier = Modifier.size(76.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = "Order Confirmed",
                tint = VerveEmerald,
                modifier = Modifier.padding(18.dp),
            )
        }
        Text("Order Confirmed!", style = MaterialTheme.typography.headlineMedium)
        Text(
            text = "Tracking #${order.trackingNumber}",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )

        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Receipt Details", style = MaterialTheme.typography.titleMedium)
                SummaryLine("Payment Method", order.paymentMethod.uppercase())
                SummaryLine("Payment Reference", order.paymentReference)
                SummaryLine("Items", "${order.itemCount} unit(s)")
                SummaryLine("Total Charged", formatCurrency(order.totalCents), highlight = true)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text("Delivering To", style = MaterialTheme.typography.labelLarge)
                Text(
                    text = order.shippingSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Button(
            onClick = onViewOrders,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("confirmation_view_orders_button"),
        ) {
            Text("Track Order in Account")
        }
        OutlinedButton(
            onClick = onContinueShopping,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
        ) {
            Text("Continue Shopping")
        }
    }
}
