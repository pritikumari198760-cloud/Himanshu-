package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CatalogRepository
import com.example.data.CustomerRepository
import com.example.model.Address
import com.example.model.CartItem
import com.example.model.Category
import com.example.model.Coupon
import com.example.model.Order
import com.example.model.PaymentRail
import com.example.model.Product
import com.example.model.Review
import com.example.model.SortOption
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.WishlistItem
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CatalogFilterState(
    val searchQuery: String = "",
    val selectedCategoryId: String? = null,
    val sortOption: SortOption = SortOption.FEATURED,
    val minRating: Double = 0.0,
    val maxPriceCents: Long = 100000L,
    val inStockOnly: Boolean = false,
)

data class CartPricingSummary(
    val itemCount: Long = 0L,
    val subtotalCents: Long = 0L,
    val discountCents: Long = 0L,
    val shippingCents: Long = 0L,
    val totalCents: Long = 0L,
    val appliedCoupon: Coupon? = null,
)

class StoreViewModel(
    private val catalogRepo: CatalogRepository,
    private val customerRepo: CustomerRepository,
    val currentUserId: String,
) : ViewModel() {

    private fun <T> Flow<T>.toUiStateFlow(): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                emit(UiState.Error(rootError.message ?: "Unable to sync data"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading,
            )

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    val productsState: StateFlow<UiState<List<Product>>> = catalogRepo.observeProducts().toUiStateFlow()
    val categoriesState: StateFlow<UiState<List<Category>>> = catalogRepo.observeCategories().toUiStateFlow()
    val couponsState: StateFlow<UiState<List<Coupon>>> = catalogRepo.observeCoupons().toUiStateFlow()

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        customerRepo.observeUserProfile(currentUserId).toUiStateFlow()
    val addressesState: StateFlow<UiState<List<Address>>> =
        customerRepo.observeAddresses(currentUserId).toUiStateFlow()
    val cartState: StateFlow<UiState<List<CartItem>>> =
        customerRepo.observeCart(currentUserId).toUiStateFlow()
    val wishlistState: StateFlow<UiState<List<WishlistItem>>> =
        customerRepo.observeWishlist(currentUserId).toUiStateFlow()
    val customerOrdersState: StateFlow<UiState<List<Order>>> =
        customerRepo.observeCustomerOrders(currentUserId).toUiStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val adminOrdersState: StateFlow<UiState<List<Order>>> = _isAdmin
        .flatMapLatest { admin ->
            if (admin) {
                customerRepo.observeAllOrdersAdmin().map<List<Order>, UiState<List<Order>>> { UiState.Success(it) }
            } else {
                flowOf(UiState.Success(emptyList()))
            }
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(UiState.Error((firestoreError ?: error).message ?: "Failed to load admin orders"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    @OptIn(ExperimentalCoroutinesApi::class)
    val adminCustomersState: StateFlow<UiState<List<UserProfile>>> = _isAdmin
        .flatMapLatest { admin ->
            if (admin) {
                customerRepo.observeAllCustomersAdmin().map<List<UserProfile>, UiState<List<UserProfile>>> { UiState.Success(it) }
            } else {
                flowOf(UiState.Success(emptyList()))
            }
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(UiState.Error((firestoreError ?: error).message ?: "Failed to load customers"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val _selectedProductId = MutableStateFlow<String?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val productReviewsState: StateFlow<UiState<List<Review>>> = _selectedProductId
        .flatMapLatest { productId ->
            if (productId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                catalogRepo.observeReviews(productId).map<List<Review>, UiState<List<Review>>> { UiState.Success(it) }
            }
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(UiState.Error((firestoreError ?: error).message ?: "Failed to load reviews"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val _filterState = MutableStateFlow(CatalogFilterState())
    val filterState: StateFlow<CatalogFilterState> = _filterState.asStateFlow()

    val filteredProducts: StateFlow<List<Product>> = combine(productsState, _filterState) { state, filter ->
        val all = (state as? UiState.Success)?.data ?: emptyList()
        val query = filter.searchQuery.trim().lowercase()
        all.asSequence()
            .filter { it.active }
            .filter { product ->
                if (query.isEmpty()) true
                else product.name.lowercase().contains(query) ||
                    product.categoryName.lowercase().contains(query) ||
                    product.description.lowercase().contains(query)
            }
            .filter { product ->
                filter.selectedCategoryId == null || product.categoryId == filter.selectedCategoryId
            }
            .filter { it.ratingAvg >= filter.minRating }
            .filter { it.priceCents <= filter.maxPriceCents }
            .filter { !filter.inStockOnly || it.stock > 0L }
            .let { seq ->
                when (filter.sortOption) {
                    SortOption.FEATURED -> seq.sortedByDescending { if (it.featured) 1 else 0 }
                    SortOption.POPULARITY -> seq.sortedByDescending { it.ratingCount }
                    SortOption.PRICE_LOW_HIGH -> seq.sortedBy { it.priceCents }
                    SortOption.PRICE_HIGH_LOW -> seq.sortedByDescending { it.priceCents }
                    SortOption.TOP_RATED -> seq.sortedByDescending { it.ratingAvg }
                }
            }
            .toList()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _appliedCouponCode = MutableStateFlow("")
    val appliedCouponCode: StateFlow<String> = _appliedCouponCode.asStateFlow()

    val cartPricing: StateFlow<CartPricingSummary> = combine(
        cartState,
        couponsState,
        _appliedCouponCode,
    ) { cartUi, couponsUi, code ->
        val items = (cartUi as? UiState.Success)?.data ?: emptyList()
        val coupons = (couponsUi as? UiState.Success)?.data ?: emptyList()
        val subtotal = items.sumOf { it.unitPriceCents * it.quantity }
        val count = items.sumOf { it.quantity }
        val matched = coupons.firstOrNull {
            it.active && it.code.equals(code.trim(), ignoreCase = true)
        }
        val validCoupon = matched?.takeIf { subtotal >= it.minOrderCents }
        val rawDiscount = if (validCoupon != null) {
            (subtotal * validCoupon.discountPercent) / 100L
        } else 0L
        val discount = if (validCoupon != null && validCoupon.maxDiscountCents > 0L) {
            minOf(rawDiscount, validCoupon.maxDiscountCents).coerceAtMost(subtotal)
        } else {
            rawDiscount.coerceAtMost(subtotal)
        }
        val afterDiscount = (subtotal - discount).coerceAtLeast(0L)
        val shipping = if (items.isEmpty() || afterDiscount >= 10000L) 0L else 900L
        CartPricingSummary(
            itemCount = count,
            subtotalCents = subtotal,
            discountCents = discount,
            shippingCents = shipping,
            totalCents = afterDiscount + shipping,
            appliedCoupon = validCoupon,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), CartPricingSummary())

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _latestConfirmedOrder = MutableStateFlow<Order?>(null)
    val latestConfirmedOrder: StateFlow<Order?> = _latestConfirmedOrder.asStateFlow()

    init {
        viewModelScope.launch {
            customerRepo.ensureUserProfile()
            val admin = customerRepo.checkIsAdmin()
            _isAdmin.value = admin
            if (admin) {
                catalogRepo.seedCatalogIfEmpty()
            }
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun selectProductForReviews(productId: String) {
        _selectedProductId.value = productId
    }

    fun updateSearchQuery(query: String) {
        _filterState.value = _filterState.value.copy(searchQuery = query)
    }

    fun selectCategoryFilter(categoryId: String?) {
        _filterState.value = _filterState.value.copy(selectedCategoryId = categoryId)
    }

    fun updateFilters(
        sortOption: SortOption,
        minRating: Double,
        maxPriceCents: Long,
        inStockOnly: Boolean,
    ) {
        _filterState.value = _filterState.value.copy(
            sortOption = sortOption,
            minRating = minRating,
            maxPriceCents = maxPriceCents,
            inStockOnly = inStockOnly,
        )
    }

    fun resetFilters() {
        _filterState.value = CatalogFilterState()
    }

    fun applyCoupon(code: String) {
        val trimmed = code.trim().uppercase()
        if (trimmed.isEmpty()) {
            _appliedCouponCode.value = ""
            _statusMessage.value = "Coupon removed"
            return
        }
        val coupons = (couponsState.value as? UiState.Success)?.data ?: emptyList()
        val coupon = coupons.firstOrNull { it.active && it.code.equals(trimmed, ignoreCase = true) }
        if (coupon == null) {
            _statusMessage.value = "Invalid or expired coupon code: $trimmed"
            return
        }
        val subtotal = cartPricing.value.subtotalCents
        if (subtotal < coupon.minOrderCents) {
            _statusMessage.value = "Requires minimum order of $${coupon.minOrderCents / 100}"
            return
        }
        _appliedCouponCode.value = coupon.code
        _statusMessage.value = "Applied ${coupon.code} (${coupon.discountPercent}% off)"
    }

    fun addToCart(product: Product, selectedSize: String, selectedColor: String, quantity: Long = 1L) {
        viewModelScope.launch {
            if (product.stock <= 0L) {
                _statusMessage.value = "${product.name} is currently out of stock"
                return@launch
            }
            val result = customerRepo.addToCart(product, selectedSize, selectedColor, quantity)
            _statusMessage.value = result.fold(
                onSuccess = { "Added ${product.name} to cart" },
                onFailure = { it.localizedMessage ?: "Failed to add item to cart" },
            )
        }
    }

    fun updateCartQuantity(cartItemId: String, newQuantity: Long) {
        viewModelScope.launch {
            customerRepo.updateCartQuantity(cartItemId, newQuantity)
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to update quantity" }
        }
    }

    fun removeFromCart(cartItemId: String) {
        viewModelScope.launch {
            customerRepo.removeFromCart(cartItemId)
                .onSuccess { _statusMessage.value = "Removed item from cart" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to remove item" }
        }
    }

    fun toggleWishlist(product: Product) {
        viewModelScope.launch {
            customerRepo.toggleWishlist(product).fold(
                onSuccess = { added ->
                    _statusMessage.value = if (added) "Saved ${product.name} to wishlist" else "Removed from wishlist"
                },
                onFailure = {
                    _statusMessage.value = it.localizedMessage ?: "Failed to update wishlist"
                },
            )
        }
    }

    fun submitReview(productId: String, rating: Int, title: String, comment: String) {
        viewModelScope.launch {
            catalogRepo.submitReview(productId, rating, title, comment).fold(
                onSuccess = { _statusMessage.value = "Thank you! Review published." },
                onFailure = { _statusMessage.value = it.localizedMessage ?: "Unable to submit review" },
            )
        }
    }

    fun updateProfile(displayName: String, phone: String, newsletterOptIn: Boolean) {
        viewModelScope.launch {
            customerRepo.updateProfile(displayName, phone, newsletterOptIn).fold(
                onSuccess = { _statusMessage.value = "Profile updated" },
                onFailure = { _statusMessage.value = it.localizedMessage ?: "Failed to update profile" },
            )
        }
    }

    fun subscribeNewsletter(optIn: Boolean) {
        viewModelScope.launch {
            customerRepo.updateNewsletterPreference(optIn).fold(
                onSuccess = {
                    _statusMessage.value = if (optIn) {
                        "Subscribed to Verve Journal & VIP Drops!"
                    } else {
                        "Unsubscribed from newsletter"
                    }
                },
                onFailure = { _statusMessage.value = it.localizedMessage ?: "Failed to update preference" },
            )
        }
    }

    fun saveAddress(address: Address, isNew: Boolean) {
        viewModelScope.launch {
            customerRepo.saveAddress(address, isNew).fold(
                onSuccess = { _statusMessage.value = "Shipping address saved" },
                onFailure = { _statusMessage.value = it.localizedMessage ?: "Failed to save address" },
            )
        }
    }

    fun deleteAddress(addressId: String) {
        viewModelScope.launch {
            customerRepo.deleteAddress(addressId).fold(
                onSuccess = { _statusMessage.value = "Address removed" },
                onFailure = { _statusMessage.value = it.localizedMessage ?: "Failed to delete address" },
            )
        }
    }

    fun placeOrder(
        addressSummary: String,
        paymentRail: PaymentRail,
        paymentReference: String,
        onOrderSuccess: (Order) -> Unit,
    ) {
        val items = (cartState.value as? UiState.Success)?.data ?: emptyList()
        val pricing = cartPricing.value
        if (items.isEmpty()) {
            _statusMessage.value = "Your cart is empty"
            return
        }
        viewModelScope.launch {
            customerRepo.placeOrder(
                cartItems = items,
                shippingSummary = addressSummary,
                subtotalCents = pricing.subtotalCents,
                discountCents = pricing.discountCents,
                shippingCents = pricing.shippingCents,
                totalCents = pricing.totalCents,
                couponCode = pricing.appliedCoupon?.code ?: "",
                paymentMethod = paymentRail.wireKey,
                paymentReference = paymentReference,
            ).fold(
                onSuccess = { order ->
                    _appliedCouponCode.value = ""
                    _latestConfirmedOrder.value = order
                    _statusMessage.value = "Order ${order.trackingNumber} confirmed!"
                    onOrderSuccess(order)
                },
                onFailure = { _statusMessage.value = it.localizedMessage ?: "Checkout failed" },
            )
        }
    }

    fun clearConfirmedOrder() {
        _latestConfirmedOrder.value = null
    }

    fun cancelOrder(orderId: String) {
        viewModelScope.launch {
            customerRepo.cancelOrder(orderId).fold(
                onSuccess = { _statusMessage.value = "Order cancelled" },
                onFailure = { _statusMessage.value = it.localizedMessage ?: "Cannot cancel order" },
            )
        }
    }

    // --- ADMIN OPERATIONS ---
    fun seedCatalogAdmin() {
        viewModelScope.launch {
            catalogRepo.seedCatalogIfEmpty().fold(
                onSuccess = { _statusMessage.value = "Catalog synced with Firestore" },
                onFailure = { _statusMessage.value = it.localizedMessage ?: "Failed to seed catalog" },
            )
        }
    }

    fun saveProductAdmin(product: Product, isNew: Boolean) {
        viewModelScope.launch {
            catalogRepo.saveProduct(product, isNew).fold(
                onSuccess = { _statusMessage.value = if (isNew) "Product added" else "Product updated" },
                onFailure = { _statusMessage.value = it.localizedMessage ?: "Failed to save product" },
            )
        }
    }

    fun deleteProductAdmin(productId: String) {
        viewModelScope.launch {
            catalogRepo.deleteProduct(productId).fold(
                onSuccess = { _statusMessage.value = "Product deleted" },
                onFailure = { _statusMessage.value = it.localizedMessage ?: "Failed to delete product" },
            )
        }
    }

    fun saveCategoryAdmin(category: Category, isNew: Boolean) {
        viewModelScope.launch {
            catalogRepo.saveCategory(category, isNew).fold(
                onSuccess = { _statusMessage.value = "Category saved" },
                onFailure = { _statusMessage.value = it.localizedMessage ?: "Failed to save category" },
            )
        }
    }

    fun deleteCategoryAdmin(categoryId: String) {
        viewModelScope.launch {
            catalogRepo.deleteCategory(categoryId).fold(
                onSuccess = { _statusMessage.value = "Category removed" },
                onFailure = { _statusMessage.value = it.localizedMessage ?: "Failed to delete category" },
            )
        }
    }

    fun saveCouponAdmin(coupon: Coupon, isNew: Boolean) {
        viewModelScope.launch {
            catalogRepo.saveCoupon(coupon, isNew).fold(
                onSuccess = { _statusMessage.value = "Coupon ${coupon.code.uppercase()} saved" },
                onFailure = { _statusMessage.value = it.localizedMessage ?: "Failed to save coupon" },
            )
        }
    }

    fun deleteCouponAdmin(couponId: String) {
        viewModelScope.launch {
            catalogRepo.deleteCoupon(couponId).fold(
                onSuccess = { _statusMessage.value = "Coupon deleted" },
                onFailure = { _statusMessage.value = it.localizedMessage ?: "Failed to delete coupon" },
            )
        }
    }

    fun updateOrderStatusAdmin(orderId: String, status: String, paymentStatus: String, tracking: String) {
        viewModelScope.launch {
            customerRepo.updateOrderStatusAdmin(orderId, status, paymentStatus, tracking).fold(
                onSuccess = { _statusMessage.value = "Order updated to $status" },
                onFailure = { _statusMessage.value = it.localizedMessage ?: "Failed to update order" },
            )
        }
    }
}
