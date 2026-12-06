package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.CatalogRepository
import com.example.data.CustomerRepository
import com.example.data.authStateFlow
import com.example.data.signOut
import com.example.model.UiState
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CartCheckoutScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.theme.VerveTheme
import com.example.ui.viewmodel.StoreViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VerveTheme {
                VerveAppRoot()
            }
        }
    }
}

private enum class StoreTab(val route: String, val label: String) {
    HOME("home", "Home"),
    SHOP("shop", "Shop"),
    CART("cart", "Cart"),
    ACCOUNT("account", "Account"),
}

@Composable
fun VerveAppRoot(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { /* Reactive authStateFlow transitions automatically */ })
    } else {
        key(user.uid) {
            VerveStorefrontShell(currentUserId = user.uid)
        }
    }
}

@Composable
fun VerveStorefrontShell(currentUserId: String) {
    val viewModel: StoreViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                StoreViewModel(
                    catalogRepo = CatalogRepository(db),
                    customerRepo = CustomerRepository(db),
                    currentUserId = currentUserId,
                )
            }
        },
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val productsUi by viewModel.productsState.collectAsStateWithLifecycle()
    val categoriesUi by viewModel.categoriesState.collectAsStateWithLifecycle()
    val couponsUi by viewModel.couponsState.collectAsStateWithLifecycle()
    val userProfileUi by viewModel.userProfileState.collectAsStateWithLifecycle()
    val addressesUi by viewModel.addressesState.collectAsStateWithLifecycle()
    val cartUi by viewModel.cartState.collectAsStateWithLifecycle()
    val wishlistUi by viewModel.wishlistState.collectAsStateWithLifecycle()
    val ordersUi by viewModel.customerOrdersState.collectAsStateWithLifecycle()
    val adminOrdersUi by viewModel.adminOrdersState.collectAsStateWithLifecycle()
    val adminCustomersUi by viewModel.adminCustomersState.collectAsStateWithLifecycle()
    val reviewsUi by viewModel.productReviewsState.collectAsStateWithLifecycle()

    val filteredProducts by viewModel.filteredProducts.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val cartPricing by viewModel.cartPricing.collectAsStateWithLifecycle()
    val appliedCouponCode by viewModel.appliedCouponCode.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val confirmedOrder by viewModel.latestConfirmedOrder.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()

    val products = (productsUi as? UiState.Success)?.data ?: emptyList()
    val categories = (categoriesUi as? UiState.Success)?.data ?: emptyList()
    val coupons = (couponsUi as? UiState.Success)?.data ?: emptyList()
    val userProfile = (userProfileUi as? UiState.Success)?.data
    val addresses = (addressesUi as? UiState.Success)?.data ?: emptyList()
    val cartItems = (cartUi as? UiState.Success)?.data ?: emptyList()
    val wishlist = (wishlistUi as? UiState.Success)?.data ?: emptyList()
    val orders = (ordersUi as? UiState.Success)?.data ?: emptyList()
    val adminOrders = (adminOrdersUi as? UiState.Success)?.data ?: emptyList()
    val adminCustomers = (adminCustomersUi as? UiState.Success)?.data ?: emptyList()
    val reviews = (reviewsUi as? UiState.Success)?.data ?: emptyList()
    val wishlistProductIds = remember(wishlist) { wishlist.map { it.productId }.toSet() }

    var activeTab by remember { mutableStateOf(StoreTab.HOME) }
    var activeDetailProductId by remember { mutableStateOf<String?>(null) }
    var showAdminDashboard by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    // Secondary sub-screen BackHandlers
    if (showAdminDashboard) {
        BackHandler { showAdminDashboard = false }
        AdminDashboardScreen(
            products = products,
            categories = categories,
            coupons = coupons,
            orders = adminOrders,
            customers = adminCustomers,
            onBack = { showAdminDashboard = false },
            onSeedCatalog = { viewModel.seedCatalogAdmin() },
            onSaveProduct = { p, isNew -> viewModel.saveProductAdmin(p, isNew) },
            onDeleteProduct = { id -> viewModel.deleteProductAdmin(id) },
            onSaveCategory = { c, isNew -> viewModel.saveCategoryAdmin(c, isNew) },
            onDeleteCategory = { id -> viewModel.deleteCategoryAdmin(id) },
            onSaveCoupon = { c, isNew -> viewModel.saveCouponAdmin(c, isNew) },
            onDeleteCoupon = { id -> viewModel.deleteCouponAdmin(id) },
            onUpdateOrderStatus = { id, st, ps, trk ->
                viewModel.updateOrderStatusAdmin(id, st, ps, trk)
            },
        )
        return
    }

    val detailProduct = activeDetailProductId?.let { id -> products.firstOrNull { it.id == id } }
    if (detailProduct != null) {
        BackHandler { activeDetailProductId = null }
        ProductDetailScreen(
            product = detailProduct,
            reviews = reviews,
            isWishlisted = detailProduct.id in wishlistProductIds,
            onBack = { activeDetailProductId = null },
            onToggleWishlist = { viewModel.toggleWishlist(detailProduct) },
            onAddToCart = { size, color, qty ->
                viewModel.addToCart(detailProduct, size, color, qty)
            },
            onBuyNow = { size, color, qty ->
                viewModel.addToCart(detailProduct, size, color, qty)
                activeDetailProductId = null
                activeTab = StoreTab.CART
            },
            onSubmitReview = { rating, title, comment ->
                viewModel.submitReview(detailProduct.id, rating, title, comment)
            },
        )
        return
    }

    val openProductDetail: (String) -> Unit = { id ->
        viewModel.selectProductForReviews(id)
        activeDetailProductId = id
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(windowInsets = WindowInsets.navigationBars) {
                        StoreTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    TabIcon(tab = tab, selected = selected, cartCount = cartPricing.itemCount)
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_${tab.route}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail {
                        StoreTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    TabIcon(tab = tab, selected = selected, cartCount = cartPricing.itemCount)
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("rail_${tab.route}"),
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    val contentModifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 1080.dp)

                    if (productsUi is UiState.Loading && products.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    } else {
                        when (activeTab) {
                            StoreTab.HOME -> HomeScreen(
                                products = products,
                                categories = categories,
                                coupons = coupons,
                                wishlistProductIds = wishlistProductIds,
                                cartCount = cartPricing.itemCount,
                                userProfile = userProfile,
                                onNavigateToShop = { categoryId ->
                                    viewModel.selectCategoryFilter(categoryId)
                                    activeTab = StoreTab.SHOP
                                },
                                onNavigateToCart = { activeTab = StoreTab.CART },
                                onProductClick = { openProductDetail(it.id) },
                                onToggleWishlist = { viewModel.toggleWishlist(it) },
                                onQuickAddCart = { p ->
                                    viewModel.addToCart(
                                        p,
                                        p.sizes.firstOrNull() ?: "Standard",
                                        p.colors.firstOrNull() ?: "Default",
                                    )
                                },
                                onApplyCouponAndGoCart = { code ->
                                    viewModel.applyCoupon(code)
                                    activeTab = StoreTab.CART
                                },
                                onToggleNewsletter = { viewModel.subscribeNewsletter(it) },
                                modifier = contentModifier,
                            )

                            StoreTab.SHOP -> ExploreScreen(
                                products = filteredProducts,
                                categories = categories,
                                filterState = filterState,
                                wishlistProductIds = wishlistProductIds,
                                onSearchChange = viewModel::updateSearchQuery,
                                onCategorySelect = viewModel::selectCategoryFilter,
                                onUpdateFilters = viewModel::updateFilters,
                                onResetFilters = viewModel::resetFilters,
                                onProductClick = { openProductDetail(it.id) },
                                onToggleWishlist = { viewModel.toggleWishlist(it) },
                                onQuickAddCart = { p ->
                                    viewModel.addToCart(
                                        p,
                                        p.sizes.firstOrNull() ?: "Standard",
                                        p.colors.firstOrNull() ?: "Default",
                                    )
                                },
                                modifier = contentModifier,
                            )

                            StoreTab.CART -> CartCheckoutScreen(
                                cartItems = cartItems,
                                pricing = cartPricing,
                                coupons = coupons,
                                addresses = addresses,
                                appliedCouponCode = appliedCouponCode,
                                confirmedOrder = confirmedOrder,
                                onUpdateQuantity = viewModel::updateCartQuantity,
                                onRemoveItem = viewModel::removeFromCart,
                                onApplyCoupon = viewModel::applyCoupon,
                                onSaveAddress = { addr -> viewModel.saveAddress(addr, isNew = true) },
                                onPlaceOrder = { summary, rail, ref ->
                                    viewModel.placeOrder(summary, rail, ref) { /* confirmation shown automatically */ }
                                },
                                onExploreShop = { activeTab = StoreTab.SHOP },
                                onViewOrders = { activeTab = StoreTab.ACCOUNT },
                                onClearConfirmedOrder = viewModel::clearConfirmedOrder,
                                modifier = contentModifier,
                            )

                            StoreTab.ACCOUNT -> AccountScreen(
                                userProfile = userProfile,
                                isAdmin = isAdmin,
                                orders = orders,
                                wishlist = wishlist,
                                addresses = addresses,
                                products = products,
                                onUpdateProfile = viewModel::updateProfile,
                                onSaveAddress = viewModel::saveAddress,
                                onDeleteAddress = viewModel::deleteAddress,
                                onCancelOrder = viewModel::cancelOrder,
                                onProductClick = { openProductDetail(it.id) },
                                onAddWishlistToCart = { p ->
                                    viewModel.addToCart(
                                        p,
                                        p.sizes.firstOrNull() ?: "Standard",
                                        p.colors.firstOrNull() ?: "Default",
                                    )
                                },
                                onToggleWishlist = { viewModel.toggleWishlist(it) },
                                onOpenAdminDashboard = { showAdminDashboard = true },
                                onSignOut = {
                                    signOut(credentialManager, scope)
                                },
                                modifier = contentModifier,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabIcon(tab: StoreTab, selected: Boolean, cartCount: Long) {
    val icon = when (tab) {
        StoreTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
        StoreTab.SHOP -> if (selected) Icons.Filled.Storefront else Icons.Outlined.Storefront
        StoreTab.CART -> if (selected) Icons.Filled.ShoppingBag else Icons.Outlined.ShoppingBag
        StoreTab.ACCOUNT -> if (selected) Icons.Filled.Person else Icons.Outlined.Person
    }
    if (tab == StoreTab.CART && cartCount > 0L) {
        BadgedBox(badge = { Badge { Text("$cartCount") } }) {
            Icon(imageVector = icon, contentDescription = tab.label)
        }
    } else {
        Icon(imageVector = icon, contentDescription = tab.label)
    }
}
