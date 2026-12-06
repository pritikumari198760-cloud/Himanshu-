package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val categoryId: String = "",
    val categoryName: String = "",
    val priceCents: Long = 0L,
    val originalPriceCents: Long = 0L,
    val stock: Long = 0L,
    val ratingAvg: Double = 4.5,
    val ratingCount: Long = 0L,
    val imageKey: String = "electronics",
    val sizes: List<String> = emptyList(),
    val colors: List<String> = emptyList(),
    val featured: Boolean = false,
    val trending: Boolean = false,
    val newArrival: Boolean = false,
    val bestSeller: Boolean = false,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val discountPercent: Int
        get() = if (originalPriceCents > priceCents && originalPriceCents > 0L) {
            (((originalPriceCents - priceCents) * 100L) / originalPriceCents).toInt().coerceIn(0, 95)
        } else 0
}

@Keep
@IgnoreExtraProperties
data class Review(
    @DocumentId val id: String = "",
    val productId: String = "",
    val userId: String = "",
    val authorName: String = "",
    val rating: Long = 5L,
    val title: String = "",
    val comment: String = "",
    val verifiedPurchase: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Category(
    @DocumentId val id: String = "",
    val name: String = "",
    val slug: String = "",
    val tagline: String = "",
    val imageKey: String = "electronics",
    val sortOrder: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Coupon(
    @DocumentId val id: String = "",
    val code: String = "",
    val description: String = "",
    val discountPercent: Long = 10L,
    val minOrderCents: Long = 0L,
    val maxDiscountCents: Long = 10000L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val phone: String = "",
    val photoUrl: String = "",
    val newsletterOptIn: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Address(
    @DocumentId val id: String = "",
    val userId: String = "",
    val label: String = "Home",
    val recipientName: String = "",
    val phone: String = "",
    val line1: String = "",
    val line2: String = "",
    val city: String = "",
    val state: String = "",
    val postalCode: String = "",
    val country: String = "India",
    val defaultAddress: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun formattedSummary(): String = buildString {
        append(recipientName)
        append(" • ")
        append(line1)
        if (line2.isNotBlank()) {
            append(", ")
            append(line2)
        }
        append(", ")
        append(city)
        append(", ")
        append(state)
        append(" ")
        append(postalCode)
        append(" (")
        append(phone)
        append(")")
    }
}

@Keep
@IgnoreExtraProperties
data class CartItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productId: String = "",
    val productName: String = "",
    val imageKey: String = "electronics",
    val unitPriceCents: Long = 0L,
    val originalPriceCents: Long = 0L,
    val selectedSize: String = "",
    val selectedColor: String = "",
    val quantity: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WishlistItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productId: String = "",
    val productName: String = "",
    val categoryName: String = "",
    val imageKey: String = "electronics",
    val priceCents: Long = 0L,
    val originalPriceCents: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class OrderLineItem(
    val productId: String = "",
    val productName: String = "",
    val unitPriceCents: Long = 0L,
    val quantity: Long = 1L,
    val selectedSize: String = "",
    val selectedColor: String = "",
)

@Keep
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val customerEmail: String = "",
    val shippingSummary: String = "",
    val items: List<OrderLineItem> = emptyList(),
    val itemCount: Long = 0L,
    val subtotalCents: Long = 0L,
    val discountCents: Long = 0L,
    val shippingCents: Long = 0L,
    val totalCents: Long = 0L,
    val couponCode: String = "",
    val paymentMethod: String = "upi",
    val paymentStatus: String = "paid",
    val paymentReference: String = "",
    val status: String = "placed",
    val trackingNumber: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

enum class SortOption(val label: String) {
    FEATURED("Featured"),
    POPULARITY("Popularity"),
    PRICE_LOW_HIGH("Price: Low to High"),
    PRICE_HIGH_LOW("Price: High to Low"),
    TOP_RATED("Highest Rated"),
}

enum class PaymentRail(
    val wireKey: String,
    val title: String,
    val subtitle: String,
) {
    UPI("upi", "UPI Instant Pay", "GPay, PhonePe, Paytm or UPI ID via Razorpay"),
    CARD("card", "Credit / Debit Card", "Visa, Mastercard, RuPay via Stripe"),
    NET_BANKING("netbanking", "Net Banking", "Instant bank authorization"),
    COD("cod", "Cash on Delivery", "Pay upon doorstep delivery"),
}

enum class OrderStage(val wireKey: String, val label: String) {
    PLACED("placed", "Order Placed"),
    PACKED("packed", "Packed & Quality Checked"),
    SHIPPED("shipped", "In Transit"),
    DELIVERED("delivered", "Delivered"),
    CANCELLED("cancelled", "Cancelled");

    companion object {
        fun fromWire(raw: String): OrderStage =
            entries.firstOrNull { it.wireKey == raw } ?: PLACED
    }
}

fun formatCurrency(cents: Long): String {
    val dollars = cents / 100.0
    return if (cents % 100L == 0L) {
        "$${cents / 100L}"
    } else {
        "$${"%.2f".format(dollars)}"
    }
}
