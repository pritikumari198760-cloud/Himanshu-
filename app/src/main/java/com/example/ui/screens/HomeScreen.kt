package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CatalogDefaults
import com.example.model.Category
import com.example.model.Coupon
import com.example.model.Product
import com.example.model.UserProfile
import com.example.ui.components.ProductArtwork
import com.example.ui.components.ProductCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.VerveAmber
import com.example.ui.theme.VerveEmerald
import com.example.ui.theme.VerveEmeraldSoft

@Composable
fun HomeScreen(
    products: List<Product>,
    categories: List<Category>,
    coupons: List<Coupon>,
    wishlistProductIds: Set<String>,
    cartCount: Long,
    userProfile: UserProfile?,
    onNavigateToShop: (categoryId: String?) -> Unit,
    onNavigateToCart: () -> Unit,
    onProductClick: (Product) -> Unit,
    onToggleWishlist: (Product) -> Unit,
    onQuickAddCart: (Product) -> Unit,
    onApplyCouponAndGoCart: (String) -> Unit,
    onToggleNewsletter: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var footerDialogTitle by remember { mutableStateOf<String?>(null) }
    var footerDialogBody by remember { mutableStateOf("") }

    val featured = remember(products) { products.filter { it.active && it.featured } }
    val trending = remember(products) { products.filter { it.active && it.trending } }
    val newArrivals = remember(products) { products.filter { it.active && it.newArrival } }
    val bestSellers = remember(products) { products.filter { it.active && it.bestSeller } }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        // Editorial Top Bar + Search Trigger
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.verve_app_icon),
                            contentDescription = "Verve Logo",
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp)),
                            contentScale = ContentScale.Crop,
                        )
                        Column {
                            Text(
                                text = "VERVE",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Autumn Atelier • Flagship",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onNavigateToCart)
                            .minimumInteractiveComponentSize()
                            .testTag("home_cart_pill"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ShoppingBag,
                                contentDescription = "Open Cart",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "$cartCount",
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }

                // Interactive Search Bar Pill
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    shadowElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .clickable { onNavigateToShop(null) }
                        .testTag("home_search_bar"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Search catalog",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "Search headphones, leather bags, lamps...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // Hero Promotional Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(226.dp)
                    .clip(MaterialTheme.shapes.large)
                    .clickable { onNavigateToShop(null) }
                    .testTag("hero_banner"),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_editorial),
                    contentDescription = "Autumn Atelier Hero Banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(Color(0xDD111319), Color(0x55111319), Color.Transparent),
                            ),
                        ),
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primary,
                    ) {
                        Text(
                            text = "SEASONAL EDIT • UP TO 25% OFF",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    Text(
                        text = "Refined Tech &\nTactile Craft",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                    )
                    Button(
                        onClick = { onNavigateToShop(null) },
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.testTag("hero_shop_now_button"),
                    ) {
                        Text("Shop Collection")
                    }
                }
            }
        }

        // Special Discounts & Seasonal Coupon Strip
        if (coupons.any { it.active }) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = "Seasonal Offers",
                        subtitle = "Tap any offer to apply to your cart",
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(coupons.filter { it.active }, key = { it.id }) { coupon ->
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                                modifier = Modifier
                                    .width(248.dp)
                                    .clip(MaterialTheme.shapes.medium)
                                    .clickable { onApplyCouponAndGoCart(coupon.code) }
                                    .testTag("coupon_banner_${coupon.code}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(38.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.LocalOffer,
                                                contentDescription = coupon.code,
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${coupon.code} • ${coupon.discountPercent}% OFF",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        )
                                        Text(
                                            text = coupon.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Product Categories with Imagery
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(
                    title = "Shop by Category",
                    actionLabel = "All",
                    onActionClick = { onNavigateToShop(null) },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(categories.filter { it.active }, key = { it.id }) { category ->
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .width(164.dp)
                                .height(132.dp)
                                .clip(MaterialTheme.shapes.medium)
                                .clickable { onNavigateToShop(category.id) }
                                .testTag("category_card_${category.id}"),
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                ProductArtwork(
                                    imageKey = category.imageKey,
                                    contentDescription = category.name,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(Color.Transparent, Color(0xCC111319)),
                                            ),
                                        ),
                                )
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(12.dp),
                                ) {
                                    Text(
                                        text = category.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
                                    )
                                    Text(
                                        text = category.tagline,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Featured Products
        if (featured.isNotEmpty()) {
            item {
                ProductRailSection(
                    title = "Featured Pieces",
                    subtitle = "Handpicked flagship releases",
                    products = featured,
                    wishlistProductIds = wishlistProductIds,
                    onSeeAll = { onNavigateToShop(null) },
                    onProductClick = onProductClick,
                    onToggleWishlist = onToggleWishlist,
                    onQuickAddCart = onQuickAddCart,
                )
            }
        }

        // Trending Products
        if (trending.isNotEmpty()) {
            item {
                ProductRailSection(
                    title = "Trending Now",
                    subtitle = "Most sought after this week",
                    products = trending,
                    wishlistProductIds = wishlistProductIds,
                    onSeeAll = { onNavigateToShop(null) },
                    onProductClick = onProductClick,
                    onToggleWishlist = onToggleWishlist,
                    onQuickAddCart = onQuickAddCart,
                )
            }
        }

        // New Arrivals
        if (newArrivals.isNotEmpty()) {
            item {
                ProductRailSection(
                    title = "New Arrivals",
                    subtitle = "Fresh from the studio",
                    products = newArrivals,
                    wishlistProductIds = wishlistProductIds,
                    onSeeAll = { onNavigateToShop(null) },
                    onProductClick = onProductClick,
                    onToggleWishlist = onToggleWishlist,
                    onQuickAddCart = onQuickAddCart,
                )
            }
        }

        // Best Sellers
        if (bestSellers.isNotEmpty()) {
            item {
                ProductRailSection(
                    title = "Best Sellers",
                    subtitle = "Top-rated community icons",
                    products = bestSellers,
                    wishlistProductIds = wishlistProductIds,
                    onSeeAll = { onNavigateToShop(null) },
                    onProductClick = onProductClick,
                    onToggleWishlist = onToggleWishlist,
                    onQuickAddCart = onQuickAddCart,
                )
            }
        }

        // Customer Reviews & Testimonials
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(
                    title = "Customer Stories",
                    subtitle = "Verified buyer impressions",
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(CatalogDefaults.sampleTestimonials, key = { it.id }) { review ->
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.width(280.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    repeat(review.rating.toInt().coerceIn(1, 5)) {
                                        Icon(
                                            imageVector = Icons.Filled.Star,
                                            contentDescription = "Star",
                                            tint = VerveAmber,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                    Spacer(modifier = Modifier.weight(1f))
                                    Icon(
                                        imageVector = Icons.Filled.Verified,
                                        contentDescription = "Verified Buyer",
                                        tint = VerveEmerald,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                                Text(
                                    text = "\"${review.title}\"",
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(
                                    text = review.comment,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "— ${review.authorName}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Newsletter Subscription Section
        item {
            val subscribed = userProfile?.newsletterOptIn == true
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MarkEmailRead,
                            contentDescription = "Newsletter",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "Join the Verve Dispatch",
                            style = MaterialTheme.typography.titleLarge,
                        )
                    }
                    Text(
                        text = "Early access to limited studio drops, seasonal coupon codes, and curated design notes.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    AnimatedVisibility(visible = subscribed) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = VerveEmeraldSoft,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Subscribed",
                                    tint = VerveEmerald,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "Subscribed with ${userProfile?.email ?: "your account"}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = VerveEmerald,
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (!subscribed) {
                            Button(
                                onClick = { onToggleNewsletter(true) },
                                modifier = Modifier.testTag("newsletter_subscribe_button"),
                            ) {
                                Text("Subscribe Free")
                            }
                        } else {
                            OutlinedButton(
                                onClick = { onToggleNewsletter(false) },
                                modifier = Modifier.testTag("newsletter_unsubscribe_button"),
                            ) {
                                Text("Manage / Unsubscribe")
                            }
                        }
                    }
                }
            }
        }

        // Professional Footer with Interactive Policy & Support Links
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = "VERVE FLAGSHIP",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FooterLinkChip("Shipping") {
                        footerDialogTitle = "Express Shipping Policy"
                        footerDialogBody = "Orders above $100 ship free worldwide via insured express courier. Orders under $100 ship for a flat $9 fee with real-time tracking."
                    }
                    FooterLinkChip("Returns") {
                        footerDialogTitle = "30-Day Atelier Guarantee"
                        footerDialogBody = "Unused items in original packaging qualify for complimentary pickup and full refund within 30 days of delivery."
                    }
                    FooterLinkChip("Payments") {
                        footerDialogTitle = "Secure Multi-Rail Checkout"
                        footerDialogBody = "We accept UPI Instant Pay, Visa/Mastercard/RuPay cards, Net Banking, and Cash on Delivery."
                    }
                    FooterLinkChip("Support") {
                        footerDialogTitle = "Concierge Support"
                        footerDialogBody = "Reach Verve Concierge 7 days a week via your Account > Order History tab for instant cancellation or tracking updates."
                    }
                }
                Text(
                    text = "© 2026 Verve Commerce. Crafted for enduring everyday objects.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (footerDialogTitle != null) {
        AlertDialog(
            onDismissRequest = { footerDialogTitle = null },
            title = { Text(footerDialogTitle ?: "") },
            text = { Text(footerDialogBody) },
            confirmButton = {
                TextButton(onClick = { footerDialogTitle = null }) {
                    Text("Close")
                }
            },
        )
    }
}

@Composable
private fun ProductRailSection(
    title: String,
    subtitle: String,
    products: List<Product>,
    wishlistProductIds: Set<String>,
    onSeeAll: () -> Unit,
    onProductClick: (Product) -> Unit,
    onToggleWishlist: (Product) -> Unit,
    onQuickAddCart: (Product) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(
            title = title,
            subtitle = subtitle,
            actionLabel = "See All",
            onActionClick = onSeeAll,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(products, key = { "${title}_${it.id}" }) { product ->
                ProductCard(
                    product = product,
                    isWishlisted = product.id in wishlistProductIds,
                    onProductClick = { onProductClick(product) },
                    onToggleWishlist = { onToggleWishlist(product) },
                    onQuickAddCart = { onQuickAddCart(product) },
                    modifier = Modifier.width(184.dp),
                )
            }
        }
    }
}

@Composable
private fun FooterLinkChip(label: String, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize(),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
        )
    }
}
