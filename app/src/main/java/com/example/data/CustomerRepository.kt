package com.example.data

import com.example.model.Address
import com.example.model.CartItem
import com.example.model.Order
import com.example.model.OrderLineItem
import com.example.model.Product
import com.example.model.UserProfile
import com.example.model.WishlistItem
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CustomerRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    suspend fun checkIsAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        if (user.email.equals(ADMIN_BOOTSTRAP_EMAIL, ignoreCase = true) && user.isEmailVerified) {
            return true
        }
        return try {
            db.collection("admins").document(user.uid).get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    suspend fun ensureUserProfile(): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/${user.uid}"
        return try {
            val docRef = db.collection("users").document(user.uid)
            val snap = docRef.get().await()
            val displayName = (user.displayName?.takeIf { it.isNotBlank() } ?: "Verve Member").take(80)
            val email = (user.email ?: "").take(160)
            val photoUrl = (user.photoUrl?.toString() ?: "").take(500)
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to user.uid,
                    "displayName" to displayName,
                    "email" to email,
                    "phone" to "",
                    "photoUrl" to photoUrl,
                    "newsletterOptIn" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "photoUrl" to photoUrl,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user profile observation" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                    }
                    throw error
                },
        )
    }

    suspend fun updateProfile(displayName: String, phone: String, newsletterOptIn: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val cleanName = displayName.trim().take(80)
            require(cleanName.isNotEmpty()) { "Display name cannot be empty." }
            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to cleanName,
                    "phone" to phone.trim().take(32),
                    "newsletterOptIn" to newsletterOptIn,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateNewsletterPreference(optIn: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "newsletterOptIn" to optIn,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeAddresses(userId: String): Flow<List<Address>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/addresses"
        emitAll(
            db.collection("users").document(uid).collection("addresses")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Address::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.defaultAddress }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    suspend fun saveAddress(address: Address, isNew: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val addressesCol = db.collection("users").document(uid).collection("addresses")
        val docId = if (isNew || address.id.isBlank()) addressesCol.document().id else address.id
        val path = "users/$uid/addresses/$docId"
        return try {
            require(address.recipientName.trim().length >= 2) { "Recipient name is required." }
            require(address.phone.trim().length >= 5) { "Valid phone number is required." }
            require(address.line1.trim().length >= 3) { "Street address is required." }
            require(address.city.trim().length >= 2) { "City is required." }
            require(address.state.trim().length >= 2) { "State is required." }
            require(address.postalCode.trim().length >= 3) { "Postal code is required." }

            if (address.defaultAddress) {
                val existing = addressesCol.get().await()
                val batch = db.batch()
                existing.documents.forEach { doc ->
                    if (doc.id != docId && doc.getBoolean("defaultAddress") == true) {
                        batch.update(
                            doc.reference,
                            mapOf(
                                "defaultAddress" to false,
                                "updatedAt" to FieldValue.serverTimestamp(),
                            ),
                        )
                    }
                }
                batch.commit().await()
            }

            val payloadBase = mutableMapOf<String, Any>(
                "userId" to uid,
                "label" to address.label.trim().ifBlank { "Home" }.take(40),
                "recipientName" to address.recipientName.trim().take(80),
                "phone" to address.phone.trim().take(32),
                "line1" to address.line1.trim().take(160),
                "city" to address.city.trim().take(80),
                "state" to address.state.trim().take(80),
                "postalCode" to address.postalCode.trim().take(20),
                "country" to address.country.trim().ifBlank { "India" }.take(64),
                "defaultAddress" to address.defaultAddress,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            val line2Trimmed = address.line2.trim().take(160)
            if (line2Trimmed.isNotEmpty()) {
                payloadBase["line2"] = line2Trimmed
            }

            val docRef = addressesCol.document(docId)
            if (isNew || !docRef.get().await().exists()) {
                payloadBase["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payloadBase).await()
            } else {
                payloadBase.remove("userId")
                docRef.update(payloadBase).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAddress(addressId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            db.collection("users").document(uid).collection("addresses").document(addressId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid/addresses/$addressId")
            Result.failure(e)
        }
    }

    fun observeCart(userId: String): Flow<List<CartItem>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/cart"
        emitAll(
            db.collection("users").document(uid).collection("cart")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CartItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    suspend fun addToCart(
        product: Product,
        selectedSize: String,
        selectedColor: String,
        quantityToAdd: Long = 1L,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val safeKey = "${product.id}_${selectedSize}_${selectedColor}"
            .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            .take(120)
        val path = "users/$uid/cart/$safeKey"
        return try {
            val docRef = db.collection("users").document(uid).collection("cart").document(safeKey)
            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                val currentQty = existingSnap.getLong("quantity") ?: 1L
                val newQty = (currentQty + quantityToAdd).coerceIn(1L, 20L)
                docRef.update(
                    mapOf(
                        "quantity" to newQty,
                        "unitPriceCents" to product.priceCents,
                        "originalPriceCents" to maxOf(product.originalPriceCents, product.priceCents),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "productId" to product.id.take(128),
                    "productName" to product.name.take(120),
                    "imageKey" to product.imageKey.take(500),
                    "unitPriceCents" to product.priceCents,
                    "originalPriceCents" to maxOf(product.originalPriceCents, product.priceCents),
                    "selectedSize" to selectedSize.take(32),
                    "selectedColor" to selectedColor.take(32),
                    "quantity" to quantityToAdd.coerceIn(1L, 20L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCartQuantity(cartItemId: String, newQuantity: Long): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/cart/$cartItemId"
        return try {
            val docRef = db.collection("users").document(uid).collection("cart").document(cartItemId)
            if (newQuantity <= 0L) {
                docRef.delete().await()
            } else {
                docRef.update(
                    mapOf(
                        "quantity" to newQuantity.coerceIn(1L, 20L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeFromCart(cartItemId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            db.collection("users").document(uid).collection("cart").document(cartItemId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid/cart/$cartItemId")
            Result.failure(e)
        }
    }

    fun observeWishlist(userId: String): Flow<List<WishlistItem>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/wishlist"
        emitAll(
            db.collection("users").document(uid).collection("wishlist")
                .snapshots()
                .map { snap ->
                    snap.toObjects(WishlistItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    suspend fun toggleWishlist(product: Product): Result<Boolean> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val safeId = product.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
        val path = "users/$uid/wishlist/$safeId"
        return try {
            val docRef = db.collection("users").document(uid).collection("wishlist").document(safeId)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.delete().await()
                Result.success(false)
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "productId" to product.id.take(128),
                    "productName" to product.name.take(120),
                    "categoryName" to product.categoryName.ifBlank { "Curated" }.take(64),
                    "imageKey" to product.imageKey.take(500),
                    "priceCents" to product.priceCents,
                    "originalPriceCents" to maxOf(product.originalPriceCents, product.priceCents),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeCustomerOrders(userId: String): Flow<List<Order>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "orders"
        emitAll(
            db.collection("orders")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    fun observeAllOrdersAdmin(): Flow<List<Order>> = flow {
        val uid = requireUserId()
        val path = "orders"
        emitAll(
            db.collection("orders")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    fun observeAllCustomersAdmin(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        val path = "users"
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    suspend fun placeOrder(
        cartItems: List<CartItem>,
        shippingSummary: String,
        subtotalCents: Long,
        discountCents: Long,
        shippingCents: Long,
        totalCents: Long,
        couponCode: String,
        paymentMethod: String,
        paymentReference: String,
    ): Result<Order> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        val orderRef = db.collection("orders").document()
        val path = "orders/${orderRef.id}"
        return try {
            require(cartItems.isNotEmpty()) { "Your cart is empty." }
            require(shippingSummary.trim().length >= 5) { "Valid shipping address required." }

            val boundedItems = cartItems.take(30)
            val lineItemMaps = boundedItems.map { item ->
                mapOf(
                    "productId" to item.productId,
                    "productName" to item.productName,
                    "unitPriceCents" to item.unitPriceCents,
                    "quantity" to item.quantity,
                    "selectedSize" to item.selectedSize,
                    "selectedColor" to item.selectedColor,
                )
            }
            val itemCount = boundedItems.sumOf { it.quantity }.coerceIn(1L, 200L)
            val customerName = (user.displayName?.takeIf { it.isNotBlank() } ?: "Verve Shopper").take(80)
            val customerEmail = (user.email ?: "").take(160)
            val paymentStatus = if (paymentMethod == "cod") "pending_cod" else "paid"
            val trackingCode = "VRV-${(100000..999999).random()}"

            val payload = mapOf(
                "userId" to user.uid,
                "customerName" to customerName,
                "customerEmail" to customerEmail,
                "shippingSummary" to shippingSummary.trim().take(400),
                "items" to lineItemMaps,
                "itemCount" to itemCount,
                "subtotalCents" to subtotalCents,
                "discountCents" to discountCents.coerceIn(0L, subtotalCents),
                "shippingCents" to shippingCents.coerceIn(0L, 500000L),
                "totalCents" to totalCents,
                "couponCode" to couponCode.trim().take(32),
                "paymentMethod" to paymentMethod,
                "paymentStatus" to paymentStatus,
                "paymentReference" to paymentReference.take(100),
                "status" to "placed",
                "trackingNumber" to trackingCode,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )

            val batch = db.batch()
            batch.set(orderRef, payload)
            cartItems.forEach { item ->
                if (item.id.isNotBlank()) {
                    val cartDoc = db.collection("users").document(user.uid).collection("cart").document(item.id)
                    batch.delete(cartDoc)
                }
            }
            batch.commit().await()

            val createdOrder = Order(
                id = orderRef.id,
                userId = user.uid,
                customerName = customerName,
                customerEmail = customerEmail,
                shippingSummary = shippingSummary,
                items = boundedItems.map {
                    OrderLineItem(
                        productId = it.productId,
                        productName = it.productName,
                        unitPriceCents = it.unitPriceCents,
                        quantity = it.quantity,
                        selectedSize = it.selectedSize,
                        selectedColor = it.selectedColor,
                    )
                },
                itemCount = itemCount,
                subtotalCents = subtotalCents,
                discountCents = discountCents,
                shippingCents = shippingCents,
                totalCents = totalCents,
                couponCode = couponCode,
                paymentMethod = paymentMethod,
                paymentStatus = paymentStatus,
                paymentReference = paymentReference,
                status = "placed",
                trackingNumber = trackingCode,
            )
            Result.success(createdOrder)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelOrder(orderId: String): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId()
            db.collection("orders").document(orderId).update(
                mapOf(
                    "status" to "cancelled",
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatusAdmin(
        orderId: String,
        newStatus: String,
        paymentStatus: String,
        trackingNumber: String,
    ): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId()
            db.collection("orders").document(orderId).update(
                mapOf(
                    "status" to newStatus,
                    "paymentStatus" to paymentStatus,
                    "trackingNumber" to trackingNumber.trim().take(64),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    companion object {
        const val ADMIN_BOOTSTRAP_EMAIL = "pritikumari198760@gmail.com"
    }
}
