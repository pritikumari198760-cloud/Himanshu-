package com.example.data

import com.example.model.CatalogDefaults
import com.example.model.Category
import com.example.model.Coupon
import com.example.model.Product
import com.example.model.Review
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
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CatalogRepository(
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

    fun observeProducts(): Flow<List<Product>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("products")
                .snapshots()
                .map { snapshot ->
                    val items = snapshot.toObjects(
                        Product::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                    if (items.isEmpty()) {
                        CatalogDefaults.products
                    } else {
                        items.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                    }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, "products")
                    }
                    throw error
                },
        )
    }

    fun observeCategories(): Flow<List<Category>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("categories")
                .snapshots()
                .map { snapshot ->
                    val items = snapshot.toObjects(
                        Category::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                    if (items.isEmpty()) {
                        CatalogDefaults.categories
                    } else {
                        items.sortedBy { it.sortOrder }
                    }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, "categories")
                    }
                    throw error
                },
        )
    }

    fun observeCoupons(): Flow<List<Coupon>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("coupons")
                .snapshots()
                .map { snapshot ->
                    val items = snapshot.toObjects(
                        Coupon::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                    if (items.isEmpty()) {
                        CatalogDefaults.coupons
                    } else {
                        items.sortedByDescending { it.discountPercent }
                    }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, "coupons")
                    }
                    throw error
                },
        )
    }

    fun observeReviews(productId: String): Flow<List<Review>> = flow {
        val uid = requireUserId()
        val path = "products/$productId/reviews"
        emitAll(
            db.collection("products")
                .document(productId)
                .collection("reviews")
                .snapshots()
                .map { snapshot ->
                    val remote = snapshot.toObjects(
                        Review::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                    val fallback = CatalogDefaults.sampleTestimonials.filter { it.productId == productId }
                    if (remote.isEmpty()) fallback else remote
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

    suspend fun submitReview(
        productId: String,
        rating: Int,
        title: String,
        comment: String,
    ): Result<Unit> {
        val path = "products/$productId/reviews"
        return try {
            val user = auth.currentUser ?: error("Sign in required to review products.")
            val cleanTitle = title.trim().take(100)
            val cleanComment = comment.trim().take(600)
            require(cleanTitle.isNotEmpty()) { "Review title cannot be empty." }
            require(cleanComment.isNotEmpty()) { "Review comment cannot be empty." }
            require(rating in 1..5) { "Rating must be between 1 and 5." }

            // Ensure parent product exists in Firestore before posting review
            val productDoc = db.collection("products").document(productId).get().await()
            if (!productDoc.exists()) {
                return Result.failure(
                    IllegalStateException("Catalog item is in preview mode; an admin must sync catalog before posting live reviews."),
                )
            }

            val reviewRef = db.collection("products")
                .document(productId)
                .collection("reviews")
                .document()
            val payload = mapOf(
                "productId" to productId,
                "userId" to user.uid,
                "authorName" to (user.displayName?.takeIf { it.isNotBlank() } ?: "Verified Shopper").take(80),
                "rating" to rating.toLong(),
                "title" to cleanTitle,
                "comment" to cleanComment,
                "verifiedPurchase" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            reviewRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun seedCatalogIfEmpty(): Result<Unit> {
        return try {
            requireUserId()
            val existingProducts = db.collection("products").limit(1).get().await()
            val existingCats = db.collection("categories").limit(1).get().await()
            val existingCoupons = db.collection("coupons").limit(1).get().await()
            if (!existingProducts.isEmpty && !existingCats.isEmpty && !existingCoupons.isEmpty) {
                return Result.success(Unit)
            }

            val batch = db.batch()
            if (existingCats.isEmpty) {
                CatalogDefaults.categories.forEach { cat ->
                    val ref = db.collection("categories").document(cat.id)
                    batch.set(ref, categoryCreatePayload(cat))
                }
            }
            if (existingProducts.isEmpty) {
                CatalogDefaults.products.forEach { product ->
                    val ref = db.collection("products").document(product.id)
                    batch.set(ref, productCreatePayload(product))
                }
            }
            if (existingCoupons.isEmpty) {
                CatalogDefaults.coupons.forEach { coupon ->
                    val ref = db.collection("coupons").document(coupon.id)
                    batch.set(ref, couponCreatePayload(coupon))
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "catalog_seed")
            Result.failure(e)
        }
    }

    suspend fun saveProduct(product: Product, isNew: Boolean): Result<Unit> {
        val docId = if (isNew || product.id.isBlank()) {
            db.collection("products").document().id
        } else {
            product.id
        }
        val path = "products/$docId"
        return try {
            requireUserId()
            val cleanName = product.name.trim().take(120)
            val cleanDesc = product.description.trim().take(1200)
            require(cleanName.length >= 2) { "Product name must be at least 2 characters." }
            require(cleanDesc.length >= 5) { "Description must be at least 5 characters." }
            require(product.priceCents >= 100L) { "Price must be at least $1.00." }
            val safeOrig = maxOf(product.originalPriceCents, product.priceCents)

            val docRef = db.collection("products").document(docId)
            val normalized = product.copy(
                id = docId,
                name = cleanName,
                description = cleanDesc,
                originalPriceCents = safeOrig,
                stock = product.stock.coerceIn(0L, 100000L),
            )
            if (isNew || !docRef.get().await().exists()) {
                docRef.set(productCreatePayload(normalized)).await()
            } else {
                docRef.update(productUpdatePayload(normalized)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProduct(productId: String): Result<Unit> {
        val path = "products/$productId"
        return try {
            requireUserId()
            require(productId.isNotBlank()) { "Product ID required" }
            db.collection("products").document(productId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveCategory(category: Category, isNew: Boolean): Result<Unit> {
        val docId = if (isNew || category.id.isBlank()) {
            "cat_${System.currentTimeMillis()}"
        } else {
            category.id
        }
        val path = "categories/$docId"
        return try {
            requireUserId()
            val cleanName = category.name.trim().take(64)
            require(cleanName.length >= 2) { "Category name must be at least 2 characters." }
            val cleanSlug = category.slug.ifBlank {
                cleanName.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')
            }.take(64).ifBlank { "category" }
            val normalized = category.copy(
                id = docId,
                name = cleanName,
                slug = cleanSlug,
                tagline = category.tagline.trim().ifBlank { "Curated $cleanName essentials" }.take(140),
            )
            val docRef = db.collection("categories").document(docId)
            if (isNew || !docRef.get().await().exists()) {
                docRef.set(categoryCreatePayload(normalized)).await()
            } else {
                docRef.update(
                    mapOf(
                        "name" to normalized.name,
                        "slug" to normalized.slug,
                        "tagline" to normalized.tagline,
                        "imageKey" to normalized.imageKey.take(500),
                        "sortOrder" to normalized.sortOrder.coerceIn(0L, 1000L),
                        "active" to normalized.active,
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

    suspend fun deleteCategory(categoryId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("categories").document(categoryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "categories/$categoryId")
            Result.failure(e)
        }
    }

    suspend fun saveCoupon(coupon: Coupon, isNew: Boolean): Result<Unit> {
        val cleanCode = coupon.code.trim().uppercase().replace(Regex("[^A-Z0-9_\\-]"), "").take(32)
        val docId = if (isNew || coupon.id.isBlank()) {
            "coup_${cleanCode.lowercase()}"
        } else {
            coupon.id
        }
        val path = "coupons/$docId"
        return try {
            requireUserId()
            require(cleanCode.length >= 3) { "Coupon code must be at least 3 alphanumeric characters." }
            val normalized = coupon.copy(
                id = docId,
                code = cleanCode,
                description = coupon.description.trim().ifBlank { "${coupon.discountPercent}% off your order" }.take(160),
                discountPercent = coupon.discountPercent.coerceIn(1L, 90L),
                minOrderCents = coupon.minOrderCents.coerceIn(0L, 10000000L),
                maxDiscountCents = coupon.maxDiscountCents.coerceIn(0L, 10000000L),
            )
            val docRef = db.collection("coupons").document(docId)
            if (isNew || !docRef.get().await().exists()) {
                docRef.set(couponCreatePayload(normalized)).await()
            } else {
                docRef.update(
                    mapOf(
                        "code" to normalized.code,
                        "description" to normalized.description,
                        "discountPercent" to normalized.discountPercent,
                        "minOrderCents" to normalized.minOrderCents,
                        "maxDiscountCents" to normalized.maxDiscountCents,
                        "active" to normalized.active,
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

    suspend fun deleteCoupon(couponId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("coupons").document(couponId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "coupons/$couponId")
            Result.failure(e)
        }
    }

    private fun productCreatePayload(p: Product): Map<String, Any> = mapOf(
        "name" to p.name,
        "description" to p.description,
        "categoryId" to p.categoryId,
        "categoryName" to p.categoryName,
        "priceCents" to p.priceCents,
        "originalPriceCents" to maxOf(p.originalPriceCents, p.priceCents),
        "stock" to p.stock,
        "ratingAvg" to p.ratingAvg.coerceIn(0.0, 5.0),
        "ratingCount" to p.ratingCount.coerceAtLeast(0L),
        "imageKey" to p.imageKey.ifBlank { "electronics" }.take(500),
        "sizes" to p.sizes.take(12),
        "colors" to p.colors.take(12),
        "featured" to p.featured,
        "trending" to p.trending,
        "newArrival" to p.newArrival,
        "bestSeller" to p.bestSeller,
        "active" to p.active,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    private fun productUpdatePayload(p: Product): Map<String, Any> = mapOf(
        "name" to p.name,
        "description" to p.description,
        "categoryId" to p.categoryId,
        "categoryName" to p.categoryName,
        "priceCents" to p.priceCents,
        "originalPriceCents" to maxOf(p.originalPriceCents, p.priceCents),
        "stock" to p.stock,
        "ratingAvg" to p.ratingAvg.coerceIn(0.0, 5.0),
        "ratingCount" to p.ratingCount.coerceAtLeast(0L),
        "imageKey" to p.imageKey.ifBlank { "electronics" }.take(500),
        "sizes" to p.sizes.take(12),
        "colors" to p.colors.take(12),
        "featured" to p.featured,
        "trending" to p.trending,
        "newArrival" to p.newArrival,
        "bestSeller" to p.bestSeller,
        "active" to p.active,
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    private fun categoryCreatePayload(c: Category): Map<String, Any> = mapOf(
        "name" to c.name,
        "slug" to c.slug,
        "tagline" to c.tagline,
        "imageKey" to c.imageKey.ifBlank { "electronics" }.take(500),
        "sortOrder" to c.sortOrder,
        "active" to c.active,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    private fun couponCreatePayload(c: Coupon): Map<String, Any> = mapOf(
        "code" to c.code,
        "description" to c.description,
        "discountPercent" to c.discountPercent,
        "minOrderCents" to c.minOrderCents,
        "maxDiscountCents" to c.maxDiscountCents,
        "active" to c.active,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )
}
