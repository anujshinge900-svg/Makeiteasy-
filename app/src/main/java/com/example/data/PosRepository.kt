package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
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
import kotlin.math.max

class PosRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUid: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        if (expectedUid != null && uid != expectedUid) {
            throw IllegalStateException("Signed-in user changed; refusing cross-user operation.")
        }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun <T> Flow<T>.logFirestoreErrors(
        uid: String,
        operationType: OperationType,
        path: String
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val toLog = firestoreError ?: (error as? Exception)
        if (toLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(toLog, operationType, path)
        }
        throw error
    }

    // --- REALTIME OBSERVERS ---

    fun observeProfile(userId: String): Flow<RestaurantProfile?> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            RestaurantProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .logFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    fun observeCategories(userId: String): Flow<List<MenuCategory>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/categories"
        emitAll(
            userDoc(uid).collection("categories").snapshots()
                .map { snap ->
                    snap.toObjects(
                        MenuCategory::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.sortOrder }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeMenuItems(userId: String): Flow<List<MenuItem>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/menu_items"
        emitAll(
            userDoc(uid).collection("menu_items").snapshots()
                .map { snap ->
                    snap.toObjects(
                        MenuItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.name.lowercase() }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeTables(userId: String): Flow<List<RestaurantTable>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/tables"
        emitAll(
            userDoc(uid).collection("tables").snapshots()
                .map { snap ->
                    snap.toObjects(
                        RestaurantTable::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.tableNumber }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeOrders(userId: String): Flow<List<PosOrder>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/orders"
        emitAll(
            userDoc(uid).collection("orders").snapshots()
                .map { snap ->
                    snap.toObjects(
                        PosOrder::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observePayments(userId: String): Flow<List<PaymentRecord>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/payments"
        emitAll(
            userDoc(uid).collection("payments").snapshots()
                .map { snap ->
                    snap.toObjects(
                        PaymentRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeInventory(userId: String): Flow<List<InventoryItem>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/inventory_items"
        emitAll(
            userDoc(uid).collection("inventory_items").snapshots()
                .map { snap ->
                    snap.toObjects(
                        InventoryItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.name.lowercase() }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeInventoryMovements(userId: String): Flow<List<InventoryMovement>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/inventory_movements"
        emitAll(
            userDoc(uid).collection("inventory_movements").snapshots()
                .map { snap ->
                    snap.toObjects(
                        InventoryMovement::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeStaff(userId: String): Flow<List<StaffMember>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/staff"
        emitAll(
            userDoc(uid).collection("staff").snapshots()
                .map { snap ->
                    snap.toObjects(
                        StaffMember::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.name.lowercase() }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeShifts(userId: String): Flow<List<WorkShift>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/shifts"
        emitAll(
            userDoc(uid).collection("shifts").snapshots()
                .map { snap ->
                    snap.toObjects(
                        WorkShift::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    // --- PROFILE & ONBOARDING ---

    suspend fun saveProfile(profile: RestaurantProfile, isCreate: Boolean): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            path = ref.path
            val safeOwner = profile.ownerName.trim().ifBlank { "Owner" }.take(100)
            val safeRestName = profile.restaurantName.trim().ifBlank { "My Restaurant" }.take(100)
            val safePrefix = profile.orderPrefix.trim().ifBlank { "ORD-" }.take(12)
            val safeCurrency = profile.currencySymbol.trim().ifBlank { "₹" }.take(8)
            val safeTax = profile.taxRatePercent.coerceIn(0.0, 50.0)
            val safeDiscount = profile.defaultDiscountPercent.coerceIn(0.0, 100.0)
            val safeNextNum = profile.nextOrderNumber.coerceIn(1L, 9999999L)
            val safePrinter = if (profile.printerType in listOf("SYSTEM", "BLUETOOTH", "NETWORK")) profile.printerType else "SYSTEM"
            val safePaper = if (profile.printerPaperWidth in listOf("58mm", "80mm")) profile.printerPaperWidth else "80mm"
            val safeRole = if (profile.activeRole in listOf("OWNER", "MANAGER", "CASHIER")) profile.activeRole else "OWNER"

            if (isCreate) {
                val payload = mapOf(
                    "userId" to uid,
                    "ownerName" to safeOwner,
                    "ownerEmail" to profile.ownerEmail.trim().take(150),
                    "restaurantName" to safeRestName,
                    "restaurantType" to profile.restaurantType.trim().take(60),
                    "cuisine" to profile.cuisine.trim().take(80),
                    "phone" to profile.phone.trim().take(30),
                    "address" to profile.address.trim().take(250),
                    "logoKey" to profile.logoKey.trim().take(40),
                    "currencySymbol" to safeCurrency,
                    "taxRatePercent" to safeTax,
                    "taxName" to profile.taxName.trim().take(40),
                    "defaultDiscountPercent" to safeDiscount,
                    "operatingHours" to profile.operatingHours.trim().take(120),
                    "operatingDays" to profile.operatingDays.trim().take(100),
                    "orderPrefix" to safePrefix,
                    "nextOrderNumber" to safeNextNum,
                    "receiptFooter" to profile.receiptFooter.trim().take(200),
                    "printerType" to safePrinter,
                    "printerPaperWidth" to safePaper,
                    "notifyOrders" to profile.notifyOrders,
                    "notifyPayments" to profile.notifyPayments,
                    "notifyInventory" to profile.notifyInventory,
                    "onboardingCompleted" to profile.onboardingCompleted,
                    "autoDeductInventory" to profile.autoDeductInventory,
                    "activeRole" to safeRole,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            } else {
                val payload = mapOf(
                    "ownerName" to safeOwner,
                    "ownerEmail" to profile.ownerEmail.trim().take(150),
                    "restaurantName" to safeRestName,
                    "restaurantType" to profile.restaurantType.trim().take(60),
                    "cuisine" to profile.cuisine.trim().take(80),
                    "phone" to profile.phone.trim().take(30),
                    "address" to profile.address.trim().take(250),
                    "logoKey" to profile.logoKey.trim().take(40),
                    "currencySymbol" to safeCurrency,
                    "taxRatePercent" to safeTax,
                    "taxName" to profile.taxName.trim().take(40),
                    "defaultDiscountPercent" to safeDiscount,
                    "operatingHours" to profile.operatingHours.trim().take(120),
                    "operatingDays" to profile.operatingDays.trim().take(100),
                    "orderPrefix" to safePrefix,
                    "nextOrderNumber" to safeNextNum,
                    "receiptFooter" to profile.receiptFooter.trim().take(200),
                    "printerType" to safePrinter,
                    "printerPaperWidth" to safePaper,
                    "notifyOrders" to profile.notifyOrders,
                    "notifyPayments" to profile.notifyPayments,
                    "notifyInventory" to profile.notifyInventory,
                    "onboardingCompleted" to profile.onboardingCompleted,
                    "autoDeductInventory" to profile.autoDeductInventory,
                    "activeRole" to safeRole,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateActiveRole(role: StaffRole): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            path = ref.path
            ref.update(
                mapOf(
                    "activeRole" to role.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- CATEGORIES CRUD ---

    suspend fun saveCategory(category: MenuCategory): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/categories"
        return try {
            val uid = requireUserId()
            val name = category.name.trim().take(60)
            require(name.isNotEmpty()) { "Category name cannot be empty." }
            val safeColor = if (category.colorKey in listOf("coral", "lavender", "orange", "yellow", "teal", "pink")) category.colorKey else "coral"
            val col = userDoc(uid).collection("categories")
            val isNew = category.id.isBlank()
            val ref = if (isNew) col.document() else col.document(category.id)
            path = ref.path

            if (isNew) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "name" to name,
                        "colorKey" to safeColor,
                        "sortOrder" to category.sortOrder.coerceIn(0L, 1000L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "name" to name,
                        "colorKey" to safeColor,
                        "sortOrder" to category.sortOrder.coerceIn(0L, 1000L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCategory(categoryId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/categories/$categoryId"
        return try {
            val uid = requireUserId()
            require(categoryId.isNotBlank()) { "Category ID required." }
            val ref = userDoc(uid).collection("categories").document(categoryId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- MENU ITEMS CRUD ---

    suspend fun saveMenuItem(item: MenuItem): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/menu_items"
        return try {
            val uid = requireUserId()
            val name = item.name.trim().take(100)
            require(name.isNotEmpty()) { "Menu item name is required." }
            val col = userDoc(uid).collection("menu_items")
            val isNew = item.id.isBlank()
            val ref = if (isNew) col.document() else col.document(item.id)
            path = ref.path

            val baseFields = mutableMapOf<String, Any>(
                "name" to name,
                "description" to item.description.trim().take(300),
                "categoryId" to item.categoryId.ifBlank { "general" }.take(128),
                "categoryName" to item.categoryName.ifBlank { "Food" }.take(60),
                "price" to item.price.coerceIn(0.0, 1000000.0),
                "cost" to item.cost.coerceIn(0.0, 1000000.0),
                "sku" to item.sku.trim().take(40),
                "taxRate" to item.taxRate.coerceIn(0.0, 50.0),
                "available" to item.available,
                "popular" to item.popular,
                "prepTimeMinutes" to item.prepTimeMinutes.coerceIn(0L, 240L),
                "imageKey" to item.imageKey.trim().take(500),
                "variants" to item.variants.take(15),
                "addons" to item.addons.take(15),
                "linkedInventoryId" to item.linkedInventoryId.trim().take(128),
                "linkedInventoryQty" to item.linkedInventoryQty.coerceIn(0.0, 1000.0),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                baseFields["userId"] = uid
                baseFields["createdAt"] = FieldValue.serverTimestamp()
                ref.set(baseFields).await()
            } else {
                ref.update(baseFields).await()
            }
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleMenuItemAvailability(itemId: String, available: Boolean): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/menu_items/$itemId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("menu_items").document(itemId)
            path = ref.path
            ref.update(
                mapOf(
                    "available" to available,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMenuItem(itemId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/menu_items/$itemId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("menu_items").document(itemId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- TABLES CRUD ---

    suspend fun saveTable(table: RestaurantTable): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tables"
        return try {
            val uid = requireUserId()
            val num = table.tableNumber.trim().take(20)
            require(num.isNotEmpty()) { "Table number required." }
            val col = userDoc(uid).collection("tables")
            val isNew = table.id.isBlank()
            val ref = if (isNew) col.document() else col.document(table.id)
            path = ref.path
            val safeStatus = TableStatus.fromRaw(table.status).name

            val fields = mutableMapOf<String, Any>(
                "tableNumber" to num,
                "capacity" to table.capacity.coerceIn(1L, 50L),
                "guestCount" to table.guestCount.coerceIn(0L, 50L),
                "status" to safeStatus,
                "activeOrderId" to table.activeOrderId.take(128),
                "activeOrderTotal" to table.activeOrderTotal.coerceIn(0.0, 10000000.0),
                "zone" to table.zone.trim().take(40),
                "floorX" to table.floorX.coerceIn(0.0, 1.0),
                "floorY" to table.floorY.coerceIn(0.0, 1.0),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                fields["userId"] = uid
                fields["createdAt"] = FieldValue.serverTimestamp()
                ref.set(fields).await()
            } else {
                ref.update(fields).await()
            }
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTable(tableId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tables/$tableId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("tables").document(tableId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- ORDERS & CHECKOUT ---

    suspend fun placeOrderAndOptionalPayment(
        order: PosOrder,
        payment: PaymentRecord?,
        nextOrderNumber: Long,
        activeShift: WorkShift?,
        linkedInventoryDeductions: List<Triple<InventoryItem, Double, String>>
    ): Result<PosOrder> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/orders"
        return try {
            val uid = requireUserId()
            val isNewOrder = order.id.isBlank()
            val orderRef = if (isNewOrder) {
                userDoc(uid).collection("orders").document()
            } else {
                userDoc(uid).collection("orders").document(order.id)
            }
            path = orderRef.path

            val safeLineItems = order.lineItems.take(50)
            val orderFields = mutableMapOf<String, Any>(
                "orderType" to OrderType.fromRaw(order.orderType).name,
                "status" to OrderStatus.fromRaw(order.status).name,
                "paymentStatus" to PaymentStatus.fromRaw(order.paymentStatus).name,
                "paymentMethod" to PaymentMethod.fromRaw(order.paymentMethod).name,
                "tableId" to order.tableId.take(128),
                "tableName" to order.tableName.take(30),
                "customerName" to order.customerName.trim().take(100),
                "customerPhone" to order.customerPhone.trim().take(30),
                "deliveryAddress" to order.deliveryAddress.trim().take(250),
                "itemsSummary" to order.itemsSummary.take(500),
                "lineItems" to safeLineItems,
                "subtotal" to order.subtotal.coerceIn(0.0, 10000000.0),
                "taxAmount" to order.taxAmount.coerceIn(0.0, 10000000.0),
                "discountAmount" to order.discountAmount.coerceIn(0.0, 10000000.0),
                "totalAmount" to order.totalAmount.coerceIn(0.0, 10000000.0),
                "costTotal" to order.costTotal.coerceIn(0.0, 10000000.0),
                "notes" to order.notes.trim().take(300),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNewOrder) {
                orderFields["userId"] = uid
                orderFields["orderNumber"] = order.orderNumber.take(30)
                orderFields["staffName"] = order.staffName.take(100)
                orderFields["shiftId"] = order.shiftId.take(128)
                orderFields["createdAt"] = FieldValue.serverTimestamp()
                orderRef.set(orderFields).await()

                // Increment sequential order number in profile
                userDoc(uid).update(
                    mapOf(
                        "nextOrderNumber" to nextOrderNumber.coerceIn(1L, 9999999L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                orderRef.update(orderFields).await()
            }

            // Record payment if provided
            if (payment != null) {
                val payRef = userDoc(uid).collection("payments").document()
                val payPayload = mapOf(
                    "userId" to uid,
                    "orderId" to orderRef.id,
                    "orderNumber" to order.orderNumber.take(30),
                    "amount" to payment.amount.coerceIn(0.0, 10000000.0),
                    "cashReceived" to payment.cashReceived.coerceIn(0.0, 10000000.0),
                    "changeGiven" to payment.changeGiven.coerceIn(0.0, 10000000.0),
                    "refundedAmount" to 0.0,
                    "paymentMethod" to PaymentMethod.fromRaw(payment.paymentMethod).name,
                    "splitSummary" to payment.splitSummary.take(200),
                    "status" to "PAID",
                    "staffName" to payment.staffName.take(100),
                    "shiftId" to (activeShift?.id ?: "").take(128),
                    "refundReason" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                payRef.set(payPayload).await()

                // Update active shift register if one is open
                if (activeShift != null && activeShift.status == "OPEN") {
                    val addCash = if (payment.paymentMethod == "CASH") payment.amount else 0.0
                    val addUpi = if (payment.paymentMethod == "UPI") payment.amount else 0.0
                    val addCard = if (payment.paymentMethod == "CARD") payment.amount else 0.0
                    val newCashSales = activeShift.cashSales + addCash
                    val newExpectedCash = activeShift.openingCash + newCashSales
                    userDoc(uid).collection("shifts").document(activeShift.id).update(
                        mapOf(
                            "totalOrders" to (activeShift.totalOrders + 1L),
                            "totalSales" to (activeShift.totalSales + payment.amount),
                            "cashSales" to newCashSales,
                            "upiSales" to (activeShift.upiSales + addUpi),
                            "cardSales" to (activeShift.cardSales + addCard),
                            "expectedCash" to newExpectedCash,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            // Update dine-in table state
            if (order.tableId.isNotBlank()) {
                val tableRef = userDoc(uid).collection("tables").document(order.tableId)
                if (order.status == "COMPLETED" || order.status == "CANCELLED") {
                    tableRef.update(
                        mapOf(
                            "status" to "CLEANING",
                            "guestCount" to 0L,
                            "activeOrderId" to "",
                            "activeOrderTotal" to 0.0,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    tableRef.update(
                        mapOf(
                            "status" to "OCCUPIED",
                            "activeOrderId" to orderRef.id,
                            "activeOrderTotal" to order.totalAmount.coerceIn(0.0, 10000000.0),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            // Deduct linked inventory if configured
            for ((invItem, deductQty, staffName) in linkedInventoryDeductions) {
                if (deductQty > 0.0) {
                    val newQty = max(0.0, invItem.quantity - deductQty)
                    userDoc(uid).collection("inventory_items").document(invItem.id).update(
                        mapOf(
                            "quantity" to newQty,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    userDoc(uid).collection("inventory_movements").document().set(
                        mapOf(
                            "userId" to uid,
                            "inventoryItemId" to invItem.id,
                            "itemName" to invItem.name.take(100),
                            "delta" to -deductQty,
                            "resultingQty" to newQty,
                            "movementType" to "ORDER_DEDUCTION",
                            "reason" to "Order ${order.orderNumber}".take(200),
                            "staffName" to staffName.take(100),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            Result.success(order.copy(id = orderRef.id))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(
        order: PosOrder,
        newStatus: OrderStatus
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/orders/${order.id}"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("orders").document(order.id)
            path = ref.path
            ref.update(
                mapOf(
                    "status" to newStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (order.tableId.isNotBlank() && (newStatus == OrderStatus.COMPLETED || newStatus == OrderStatus.CANCELLED)) {
                userDoc(uid).collection("tables").document(order.tableId).update(
                    mapOf(
                        "status" to if (newStatus == OrderStatus.COMPLETED) "CLEANING" else "AVAILABLE",
                        "guestCount" to 0L,
                        "activeOrderId" to "",
                        "activeOrderTotal" to 0.0,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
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

    suspend fun markOrderPaid(
        order: PosOrder,
        method: PaymentMethod,
        cashReceived: Double,
        staffName: String,
        activeShift: WorkShift?
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/orders/${order.id}"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("orders").document(order.id)
            path = ref.path
            val updateMap = if (order.status == "COMPLETED") {
                mapOf(
                    "paymentStatus" to "PAID",
                    "paymentMethod" to method.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            } else {
                mapOf(
                    "status" to "COMPLETED",
                    "paymentStatus" to "PAID",
                    "paymentMethod" to method.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            ref.update(updateMap).await()

            val change = if (method == PaymentMethod.CASH) max(0.0, cashReceived - order.totalAmount) else 0.0
            userDoc(uid).collection("payments").document().set(
                mapOf(
                    "userId" to uid,
                    "orderId" to order.id,
                    "orderNumber" to order.orderNumber.take(30),
                    "amount" to order.totalAmount.coerceIn(0.0, 10000000.0),
                    "cashReceived" to cashReceived.coerceIn(0.0, 10000000.0),
                    "changeGiven" to change,
                    "refundedAmount" to 0.0,
                    "paymentMethod" to method.name,
                    "splitSummary" to "",
                    "status" to "PAID",
                    "staffName" to staffName.take(100),
                    "shiftId" to (activeShift?.id ?: "").take(128),
                    "refundReason" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (activeShift != null && activeShift.status == "OPEN") {
                val addCash = if (method == PaymentMethod.CASH) order.totalAmount else 0.0
                val addUpi = if (method == PaymentMethod.UPI) order.totalAmount else 0.0
                val addCard = if (method == PaymentMethod.CARD) order.totalAmount else 0.0
                val newCashSales = activeShift.cashSales + addCash
                userDoc(uid).collection("shifts").document(activeShift.id).update(
                    mapOf(
                        "totalOrders" to (activeShift.totalOrders + 1L),
                        "totalSales" to (activeShift.totalSales + order.totalAmount),
                        "cashSales" to newCashSales,
                        "upiSales" to (activeShift.upiSales + addUpi),
                        "cardSales" to (activeShift.cardSales + addCard),
                        "expectedCash" to (activeShift.openingCash + newCashSales),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            if (order.tableId.isNotBlank()) {
                userDoc(uid).collection("tables").document(order.tableId).update(
                    mapOf(
                        "status" to "CLEANING",
                        "guestCount" to 0L,
                        "activeOrderId" to "",
                        "activeOrderTotal" to 0.0,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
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

    suspend fun recordRefund(
        payment: PaymentRecord,
        refundAmount: Double,
        reason: String
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/payments/${payment.id}"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("payments").document(payment.id)
            path = ref.path
            val totalRefunded = (payment.refundedAmount + refundAmount).coerceIn(0.0, payment.amount)
            val newStatus = if (totalRefunded >= payment.amount - 0.01) "REFUNDED" else "PARTIAL_REFUND"
            ref.update(
                mapOf(
                    "refundedAmount" to totalRefunded,
                    "status" to newStatus,
                    "refundReason" to reason.trim().take(200),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (payment.orderId.isNotBlank()) {
                userDoc(uid).collection("orders").document(payment.orderId).update(
                    mapOf(
                        "paymentStatus" to newStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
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

    suspend fun moveTableOrder(
        fromTable: RestaurantTable,
        toTable: RestaurantTable,
        order: PosOrder?
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tables/${fromTable.id}"
        return try {
            val uid = requireUserId()
            userDoc(uid).collection("tables").document(toTable.id).update(
                mapOf(
                    "status" to "OCCUPIED",
                    "guestCount" to fromTable.guestCount,
                    "activeOrderId" to fromTable.activeOrderId,
                    "activeOrderTotal" to fromTable.activeOrderTotal,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            userDoc(uid).collection("tables").document(fromTable.id).update(
                mapOf(
                    "status" to "AVAILABLE",
                    "guestCount" to 0L,
                    "activeOrderId" to "",
                    "activeOrderTotal" to 0.0,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (order != null && order.status != "COMPLETED" && order.status != "CANCELLED") {
                userDoc(uid).collection("orders").document(order.id).update(
                    mapOf(
                        "tableId" to toTable.id,
                        "tableName" to toTable.tableNumber,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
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

    suspend fun combineTableOrders(
        sourceTable: RestaurantTable,
        targetTable: RestaurantTable,
        sourceOrder: PosOrder,
        targetOrder: PosOrder
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/orders/${targetOrder.id}"
        return try {
            val uid = requireUserId()
            val mergedItems = (targetOrder.lineItems + sourceOrder.lineItems).take(50)
            val newSubtotal = targetOrder.subtotal + sourceOrder.subtotal
            val newTax = targetOrder.taxAmount + sourceOrder.taxAmount
            val newDiscount = targetOrder.discountAmount + sourceOrder.discountAmount
            val newTotal = targetOrder.totalAmount + sourceOrder.totalAmount
            val newCost = targetOrder.costTotal + sourceOrder.costTotal
            val mergedSummary = "${targetOrder.itemsSummary}, ${sourceOrder.itemsSummary}".take(500)

            userDoc(uid).collection("orders").document(targetOrder.id).update(
                mapOf(
                    "lineItems" to mergedItems,
                    "itemsSummary" to mergedSummary,
                    "subtotal" to newSubtotal,
                    "taxAmount" to newTax,
                    "discountAmount" to newDiscount,
                    "totalAmount" to newTotal,
                    "costTotal" to newCost,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            userDoc(uid).collection("orders").document(sourceOrder.id).update(
                mapOf(
                    "status" to "CANCELLED",
                    "notes" to "Merged into ${targetTable.tableNumber} (${targetOrder.orderNumber})".take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            userDoc(uid).collection("tables").document(targetTable.id).update(
                mapOf(
                    "guestCount" to (targetTable.guestCount + sourceTable.guestCount).coerceAtMost(50L),
                    "activeOrderTotal" to newTotal,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            userDoc(uid).collection("tables").document(sourceTable.id).update(
                mapOf(
                    "status" to "AVAILABLE",
                    "guestCount" to 0L,
                    "activeOrderId" to "",
                    "activeOrderTotal" to 0.0,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- INVENTORY CRUD & STOCKTAKE ---

    suspend fun saveInventoryItem(item: InventoryItem): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/inventory_items"
        return try {
            val uid = requireUserId()
            val name = item.name.trim().take(100)
            require(name.isNotEmpty()) { "Inventory item name is required." }
            val col = userDoc(uid).collection("inventory_items")
            val isNew = item.id.isBlank()
            val ref = if (isNew) col.document() else col.document(item.id)
            path = ref.path

            val fields = mutableMapOf<String, Any>(
                "name" to name,
                "category" to item.category.trim().ifBlank { "General" }.take(60),
                "sku" to item.sku.trim().take(40),
                "quantity" to item.quantity.coerceIn(0.0, 1000000.0),
                "unit" to item.unit.trim().ifBlank { "pcs" }.take(20),
                "unitCost" to item.unitCost.coerceIn(0.0, 1000000.0),
                "supplier" to item.supplier.trim().take(100),
                "minStock" to item.minStock.coerceIn(0.0, 1000000.0),
                "expiryDate" to item.expiryDate.trim().take(30),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                fields["userId"] = uid
                fields["createdAt"] = FieldValue.serverTimestamp()
                ref.set(fields).await()
            } else {
                ref.update(fields).await()
            }
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adjustInventory(
        item: InventoryItem,
        newQuantity: Double,
        movementType: String,
        reason: String,
        staffName: String
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/inventory_items/${item.id}"
        return try {
            val uid = requireUserId()
            val safeNewQty = newQuantity.coerceIn(0.0, 1000000.0)
            val delta = safeNewQty - item.quantity
            val safeType = if (movementType in listOf("ADD", "REDUCE", "ADJUSTMENT", "STOCKTAKE", "ORDER_DEDUCTION")) movementType else "ADJUSTMENT"

            userDoc(uid).collection("inventory_items").document(item.id).update(
                mapOf(
                    "quantity" to safeNewQty,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            userDoc(uid).collection("inventory_movements").document().set(
                mapOf(
                    "userId" to uid,
                    "inventoryItemId" to item.id,
                    "itemName" to item.name.take(100),
                    "delta" to delta.coerceIn(-1000000.0, 1000000.0),
                    "resultingQty" to safeNewQty,
                    "movementType" to safeType,
                    "reason" to reason.trim().take(200),
                    "staffName" to staffName.trim().take(100),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteInventoryItem(itemId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/inventory_items/$itemId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("inventory_items").document(itemId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- STAFF CRUD ---

    suspend fun saveStaffMember(member: StaffMember): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/staff"
        return try {
            val uid = requireUserId()
            val name = member.name.trim().take(100)
            require(name.isNotEmpty()) { "Staff name is required." }
            val col = userDoc(uid).collection("staff")
            val isNew = member.id.isBlank()
            val ref = if (isNew) col.document() else col.document(member.id)
            path = ref.path
            val safeRole = StaffRole.fromRaw(member.role).name

            val fields = mutableMapOf<String, Any>(
                "name" to name,
                "email" to member.email.trim().take(150),
                "phone" to member.phone.trim().take(30),
                "role" to safeRole,
                "active" to member.active,
                "shiftLabel" to member.shiftLabel.trim().take(60),
                "canManageOrders" to member.canManageOrders,
                "canManageMenu" to member.canManageMenu,
                "canManageInventory" to member.canManageInventory,
                "canViewInsights" to member.canViewInsights,
                "canProcessRefunds" to member.canProcessRefunds,
                "canManageStaff" to member.canManageStaff,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                fields["userId"] = uid
                fields["createdAt"] = FieldValue.serverTimestamp()
                ref.set(fields).await()
            } else {
                ref.update(fields).await()
            }
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStaffMember(staffId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/staff/$staffId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("staff").document(staffId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- SHIFTS ---

    suspend fun openShift(staffName: String, openingCash: Double, notes: String): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/shifts"
        return try {
            val uid = requireUserId()
            val safeCash = openingCash.coerceIn(0.0, 10000000.0)
            val ref = userDoc(uid).collection("shifts").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "staffName" to staffName.trim().ifBlank { "Owner" }.take(100),
                    "status" to "OPEN",
                    "openingCash" to safeCash,
                    "expectedCash" to safeCash,
                    "actualCash" to 0.0,
                    "discrepancy" to 0.0,
                    "totalOrders" to 0L,
                    "totalSales" to 0.0,
                    "cashSales" to 0.0,
                    "upiSales" to 0.0,
                    "cardSales" to 0.0,
                    "notes" to notes.trim().take(300),
                    "closedAtMillis" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun closeShift(shift: WorkShift, actualCash: Double, notes: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/shifts/${shift.id}"
        return try {
            val uid = requireUserId()
            val safeActual = actualCash.coerceIn(0.0, 10000000.0)
            val discrepancy = safeActual - shift.expectedCash
            val ref = userDoc(uid).collection("shifts").document(shift.id)
            path = ref.path
            ref.update(
                mapOf(
                    "status" to "CLOSED",
                    "actualCash" to safeActual,
                    "discrepancy" to discrepancy,
                    "notes" to notes.trim().take(300),
                    "closedAtMillis" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- OPTIONAL STARTER SETUP (EXPLICITLY REQUESTED BY USER IN ONBOARDING OR SETTINGS) ---

    suspend fun seedStarterRestaurantData(
        ownerName: String,
        ownerEmail: String,
        tableCount: Int,
        taxRate: Double
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            // 1. Categories
            val catFoodId = saveCategory(MenuCategory(name = "Food", colorKey = "coral", sortOrder = 1)).getOrThrow()
            val catDrinksId = saveCategory(MenuCategory(name = "Drinks", colorKey = "lavender", sortOrder = 2)).getOrThrow()
            val catDessertsId = saveCategory(MenuCategory(name = "Desserts", colorKey = "yellow", sortOrder = 3)).getOrThrow()

            // 2. Inventory items
            val invBunsId = saveInventoryItem(
                InventoryItem(
                    name = "Brioche Burger Buns",
                    category = "Bakery",
                    sku = "BAK-101",
                    quantity = 42.0,
                    unit = "pcs",
                    unitCost = 18.0,
                    supplier = "Artisan Bakehouse",
                    minStock = 15.0
                )
            ).getOrThrow()
            val invCoffeeId = saveInventoryItem(
                InventoryItem(
                    name = "Single-Origin Espresso Beans",
                    category = "Beverages",
                    sku = "BEV-201",
                    quantity = 3.5,
                    unit = "kg",
                    unitCost = 920.0,
                    supplier = "Coorg Roasters",
                    minStock = 5.0
                )
            ).getOrThrow()
            saveInventoryItem(
                InventoryItem(
                    name = "Ceremonial Matcha Powder",
                    category = "Beverages",
                    sku = "BEV-204",
                    quantity = 1.2,
                    unit = "kg",
                    unitCost = 1800.0,
                    supplier = "Uji Direct",
                    minStock = 1.5
                )
            )
            saveInventoryItem(
                InventoryItem(
                    name = "Mascarpone Cheese",
                    category = "Dairy",
                    sku = "DRY-301",
                    quantity = 0.0,
                    unit = "kg",
                    unitCost = 650.0,
                    supplier = "Valley Creamery",
                    minStock = 2.0
                )
            )

            // 3. Menu items
            saveMenuItem(
                MenuItem(
                    name = "Truffle Smash Burger",
                    description = "Double seared patty, aged cheddar, truffle aioli on toasted brioche.",
                    categoryId = catFoodId,
                    categoryName = "Food",
                    price = 340.0,
                    cost = 125.0,
                    sku = "FD-01",
                    taxRate = taxRate,
                    available = true,
                    popular = true,
                    prepTimeMinutes = 12,
                    imageKey = "main",
                    variants = listOf("Single|0", "Double|110"),
                    addons = listOf("Extra Cheddar|40", "Truffle Fries|95"),
                    linkedInventoryId = invBunsId,
                    linkedInventoryQty = 1.0
                )
            )
            saveMenuItem(
                MenuItem(
                    name = "Smoked Herb Flatbread",
                    description = "Wood-fired sourdough flatbread with burrata, pesto, and heirloom tomato.",
                    categoryId = catFoodId,
                    categoryName = "Food",
                    price = 290.0,
                    cost = 95.0,
                    sku = "FD-02",
                    taxRate = taxRate,
                    available = true,
                    popular = true,
                    prepTimeMinutes = 10,
                    imageKey = "main",
                    variants = listOf("Regular|0", "Large Share|120"),
                    addons = listOf("Chili Honey|35", "Extra Burrata|80")
                )
            )
            saveMenuItem(
                MenuItem(
                    name = "Iced Caramel Oat Latte",
                    description = "Double ristretto layered over creamy oat milk and salted caramel.",
                    categoryId = catDrinksId,
                    categoryName = "Drinks",
                    price = 210.0,
                    cost = 60.0,
                    sku = "DR-01",
                    taxRate = taxRate,
                    available = true,
                    popular = true,
                    prepTimeMinutes = 4,
                    imageKey = "drink",
                    variants = listOf("Regular|0", "Large|45"),
                    addons = listOf("Extra Shot|45", "Vanilla Cold Foam|35"),
                    linkedInventoryId = invCoffeeId,
                    linkedInventoryQty = 0.02
                )
            )
            saveMenuItem(
                MenuItem(
                    name = "Cloud Ceremonial Matcha",
                    description = "Stone-ground Japanese matcha whisked over chilled milk with sweet cream.",
                    categoryId = catDrinksId,
                    categoryName = "Drinks",
                    price = 240.0,
                    cost = 75.0,
                    sku = "DR-02",
                    taxRate = taxRate,
                    available = true,
                    popular = false,
                    prepTimeMinutes = 5,
                    imageKey = "drink",
                    variants = listOf("Iced|0", "Hot|0"),
                    addons = listOf("Oat Milk|30", "Honey Drizzle|25")
                )
            )
            saveMenuItem(
                MenuItem(
                    name = "Berry Mascarpone Tiramisu",
                    description = "Espresso-soaked savoiardi layered with whipped mascarpone and wild berries.",
                    categoryId = catDessertsId,
                    categoryName = "Desserts",
                    price = 260.0,
                    cost = 85.0,
                    sku = "DS-01",
                    taxRate = taxRate,
                    available = true,
                    popular = true,
                    prepTimeMinutes = 5,
                    imageKey = "dessert",
                    variants = listOf("Classic Cup|0", "Sharing Bowl|150"),
                    addons = listOf("Berry Compote|40")
                )
            )
            saveMenuItem(
                MenuItem(
                    name = "Pistachio Cream Croissant",
                    description = "Flaky laminated butter croissant filled with roasted Sicilian pistachio cream.",
                    categoryId = catDessertsId,
                    categoryName = "Desserts",
                    price = 195.0,
                    cost = 62.0,
                    sku = "DS-02",
                    taxRate = taxRate,
                    available = true,
                    popular = false,
                    prepTimeMinutes = 3,
                    imageKey = "dessert",
                    variants = listOf("Warm|0", "Room Temp|0"),
                    addons = listOf("Extra Pistachio Dip|45")
                )
            )

            // 4. Tables
            val safeTables = tableCount.coerceIn(2, 12)
            for (i in 1..safeTables) {
                val col = (i - 1) % 3
                val row = (i - 1) / 3
                saveTable(
                    RestaurantTable(
                        tableNumber = "T$i",
                        capacity = if (i % 3 == 0) 6L else if (i % 2 == 0) 4L else 2L,
                        guestCount = 0L,
                        status = "AVAILABLE",
                        zone = if (i <= (safeTables + 1) / 2) "Main Hall" else "Patio",
                        floorX = (0.18 + col * 0.32).coerceIn(0.1, 0.9),
                        floorY = (0.20 + row * 0.25).coerceIn(0.1, 0.9)
                    )
                )
            }

            // 5. Staff owner profile
            saveStaffMember(
                StaffMember(
                    name = ownerName.ifBlank { "Restaurant Owner" },
                    email = ownerEmail,
                    role = "OWNER",
                    active = true,
                    shiftLabel = "All Day",
                    canManageOrders = true,
                    canManageMenu = true,
                    canManageInventory = true,
                    canViewInsights = true,
                    canProcessRefunds = true,
                    canManageStaff = true
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
