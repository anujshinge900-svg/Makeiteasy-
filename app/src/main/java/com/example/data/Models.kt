package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class StaffRole(val displayName: String) {
    OWNER("Owner"),
    MANAGER("Manager"),
    CASHIER("Cashier");

    companion object {
        fun fromRaw(raw: String): StaffRole =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OWNER
    }
}

enum class OrderType(val label: String) {
    DINE_IN("Dine-in"),
    TAKEAWAY("Takeaway"),
    DELIVERY("Delivery");

    companion object {
        fun fromRaw(raw: String): OrderType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DINE_IN
    }
}

enum class OrderStatus(val label: String) {
    ACTIVE("Active"),
    PREPARING("Preparing"),
    READY("Ready"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    companion object {
        fun fromRaw(raw: String): OrderStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ACTIVE
    }
}

enum class PaymentStatus(val label: String) {
    UNPAID("Unpaid"),
    PAID("Paid"),
    PENDING("Pending"),
    FAILED("Failed"),
    REFUNDED("Refunded"),
    PARTIAL_REFUND("Partial Refund");

    companion object {
        fun fromRaw(raw: String): PaymentStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: UNPAID
    }
}

enum class PaymentMethod(val label: String) {
    NONE("None"),
    CASH("Cash"),
    UPI("UPI"),
    CARD("Card"),
    SPLIT("Split"),
    OTHER("Other");

    companion object {
        fun fromRaw(raw: String): PaymentMethod =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CASH
    }
}

enum class TableStatus(val label: String) {
    AVAILABLE("Available"),
    OCCUPIED("Occupied"),
    RESERVED("Reserved"),
    CLEANING("Cleaning");

    companion object {
        fun fromRaw(raw: String): TableStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: AVAILABLE
    }
}

@Keep
@IgnoreExtraProperties
data class RestaurantProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val ownerName: String = "",
    val ownerEmail: String = "",
    val restaurantName: String = "",
    val restaurantType: String = "Cafe & Bistro",
    val cuisine: String = "Modern Kitchen",
    val phone: String = "",
    val address: String = "",
    val logoKey: String = "coffee",
    val currencySymbol: String = "₹",
    val taxRatePercent: Double = 5.0,
    val taxName: String = "GST",
    val defaultDiscountPercent: Double = 0.0,
    val operatingHours: String = "08:00 AM - 11:00 PM",
    val operatingDays: String = "Mon - Sun",
    val orderPrefix: String = "ORD-",
    val nextOrderNumber: Long = 1001L,
    val receiptFooter: String = "Thank you for visiting! Powered by makeiteasy",
    val printerType: String = "SYSTEM",
    val printerPaperWidth: String = "80mm",
    val notifyOrders: Boolean = true,
    val notifyPayments: Boolean = true,
    val notifyInventory: Boolean = true,
    val onboardingCompleted: Boolean = false,
    val autoDeductInventory: Boolean = true,
    val activeRole: String = "OWNER",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MenuCategory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val colorKey: String = "coral",
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class MenuOption(
    val name: String,
    val priceDelta: Double
) {
    fun encode(): String = "${name.replace("|", " ").trim()}|$priceDelta"

    companion object {
        fun decode(raw: String): MenuOption {
            val parts = raw.split("|")
            val name = parts.getOrNull(0)?.trim().orEmpty().ifEmpty { "Standard" }
            val price = parts.getOrNull(1)?.trim()?.toDoubleOrNull() ?: 0.0
            return MenuOption(name = name, priceDelta = price)
        }
    }
}

@Keep
@IgnoreExtraProperties
data class MenuItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val description: String = "",
    val categoryId: String = "",
    val categoryName: String = "",
    val price: Double = 0.0,
    val cost: Double = 0.0,
    val sku: String = "",
    val taxRate: Double = 5.0,
    val available: Boolean = true,
    val popular: Boolean = false,
    val prepTimeMinutes: Long = 10L,
    val imageKey: String = "main",
    val variants: List<String> = emptyList(),
    val addons: List<String> = emptyList(),
    val linkedInventoryId: String = "",
    val linkedInventoryQty: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedVariants(): List<MenuOption> = variants.map { MenuOption.decode(it) }
    fun parsedAddons(): List<MenuOption> = addons.map { MenuOption.decode(it) }
}

@Keep
@IgnoreExtraProperties
data class RestaurantTable(
    @DocumentId val id: String = "",
    val userId: String = "",
    val tableNumber: String = "",
    val capacity: Long = 4L,
    val guestCount: Long = 0L,
    val status: String = "AVAILABLE",
    val activeOrderId: String = "",
    val activeOrderTotal: Double = 0.0,
    val zone: String = "Main Hall",
    val floorX: Double = 0.5,
    val floorY: Double = 0.5,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OrderLineItem(
    val menuItemId: String = "",
    val name: String = "",
    val unitPrice: Double = 0.0,
    val unitCost: Double = 0.0,
    val quantity: Long = 1L,
    val variant: String = "",
    val addons: String = "",
    val notes: String = "",
    val lineTotal: Double = 0.0
) {
    fun toMap(): Map<String, Any> = mapOf(
        "menuItemId" to menuItemId,
        "name" to name,
        "unitPrice" to unitPrice,
        "unitCost" to unitCost,
        "quantity" to quantity,
        "variant" to variant,
        "addons" to addons,
        "notes" to notes,
        "lineTotal" to lineTotal
    )

    companion object {
        fun fromMap(map: Map<String, Any?>): OrderLineItem {
            return OrderLineItem(
                menuItemId = map["menuItemId"] as? String ?: "",
                name = map["name"] as? String ?: "",
                unitPrice = (map["unitPrice"] as? Number)?.toDouble() ?: 0.0,
                unitCost = (map["unitCost"] as? Number)?.toDouble() ?: 0.0,
                quantity = (map["quantity"] as? Number)?.toLong() ?: 1L,
                variant = map["variant"] as? String ?: "",
                addons = map["addons"] as? String ?: "",
                notes = map["notes"] as? String ?: "",
                lineTotal = (map["lineTotal"] as? Number)?.toDouble() ?: 0.0
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class PosOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val orderNumber: String = "",
    val orderType: String = "DINE_IN",
    val status: String = "ACTIVE",
    val paymentStatus: String = "UNPAID",
    val paymentMethod: String = "NONE",
    val tableId: String = "",
    val tableName: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val deliveryAddress: String = "",
    val staffName: String = "",
    val shiftId: String = "",
    val itemsSummary: String = "",
    val lineItems: List<Map<String, Any>> = emptyList(),
    val subtotal: Double = 0.0,
    val taxAmount: Double = 0.0,
    val discountAmount: Double = 0.0,
    val totalAmount: Double = 0.0,
    val costTotal: Double = 0.0,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedLineItems(): List<OrderLineItem> = lineItems.map { OrderLineItem.fromMap(it) }
}

@Keep
@IgnoreExtraProperties
data class PaymentRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val orderId: String = "",
    val orderNumber: String = "",
    val amount: Double = 0.0,
    val cashReceived: Double = 0.0,
    val changeGiven: Double = 0.0,
    val refundedAmount: Double = 0.0,
    val paymentMethod: String = "CASH",
    val splitSummary: String = "",
    val status: String = "PAID",
    val staffName: String = "",
    val shiftId: String = "",
    val refundReason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InventoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = "",
    val sku: String = "",
    val quantity: Double = 0.0,
    val unit: String = "pcs",
    val unitCost: Double = 0.0,
    val supplier: String = "",
    val minStock: Double = 5.0,
    val expiryDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val stockStatus: String
        get() = when {
            quantity <= 0.0 -> "OUT"
            quantity <= minStock -> "LOW"
            else -> "HEALTHY"
        }
}

@Keep
@IgnoreExtraProperties
data class InventoryMovement(
    @DocumentId val id: String = "",
    val userId: String = "",
    val inventoryItemId: String = "",
    val itemName: String = "",
    val delta: Double = 0.0,
    val resultingQty: Double = 0.0,
    val movementType: String = "ADJUSTMENT",
    val reason: String = "",
    val staffName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StaffMember(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = "CASHIER",
    val active: Boolean = true,
    val shiftLabel: String = "Morning",
    val canManageOrders: Boolean = true,
    val canManageMenu: Boolean = false,
    val canManageInventory: Boolean = false,
    val canViewInsights: Boolean = false,
    val canProcessRefunds: Boolean = false,
    val canManageStaff: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WorkShift(
    @DocumentId val id: String = "",
    val userId: String = "",
    val staffName: String = "",
    val status: String = "OPEN",
    val openingCash: Double = 0.0,
    val expectedCash: Double = 0.0,
    val actualCash: Double = 0.0,
    val discrepancy: Double = 0.0,
    val totalOrders: Long = 0L,
    val totalSales: Double = 0.0,
    val cashSales: Double = 0.0,
    val upiSales: Double = 0.0,
    val cardSales: Double = 0.0,
    val notes: String = "",
    val closedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// Client-side POS Cart state
data class CartItem(
    val cartKey: String,
    val menuItem: MenuItem,
    val quantity: Int = 1,
    val selectedVariant: MenuOption? = null,
    val selectedAddons: List<MenuOption> = emptyList(),
    val notes: String = ""
) {
    val unitPrice: Double
        get() = menuItem.price + (selectedVariant?.priceDelta ?: 0.0) + selectedAddons.sumOf { it.priceDelta }

    val lineTotal: Double
        get() = unitPrice * quantity

    fun toOrderLineItem(): OrderLineItem = OrderLineItem(
        menuItemId = menuItem.id,
        name = menuItem.name,
        unitPrice = unitPrice,
        unitCost = menuItem.cost,
        quantity = quantity.toLong(),
        variant = selectedVariant?.name ?: "",
        addons = selectedAddons.joinToString(", ") { it.name },
        notes = notes,
        lineTotal = lineTotal
    )
}

data class SplitPaymentEntry(
    val method: PaymentMethod,
    val amount: Double
)

fun formatCurrency(amount: Double, symbol: String = "₹"): String {
    val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
        minimumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
        maximumFractionDigits = 2
    }
    val prefix = if (amount < 0) "-" else ""
    return "$prefix$symbol${formatter.format(kotlin.math.abs(amount))}"
}

fun formatTimestamp(ts: Timestamp?, pattern: String = "dd MMM, hh:mm a"): String {
    val date = ts?.toDate() ?: Date()
    return SimpleDateFormat(pattern, Locale.getDefault()).format(date)
}

fun formatShortTime(ts: Timestamp?): String {
    val date = ts?.toDate() ?: Date()
    return SimpleDateFormat("hh:mm a", Locale.getDefault()).format(date)
}
