package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.roundToInt

data class CartState(
    val editingOrderId: String? = null,
    val editingOrderNumber: String? = null,
    val items: List<CartItem> = emptyList(),
    val orderType: OrderType = OrderType.DINE_IN,
    val selectedTableId: String = "",
    val selectedTableName: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val deliveryAddress: String = "",
    val discountPercent: Double = 0.0,
    val discountFixed: Double = 0.0,
    val orderNotes: String = ""
) {
    val itemCount: Int get() = items.sumOf { it.quantity }
    val subtotal: Double get() = items.sumOf { it.lineTotal }
    val costTotal: Double get() = items.sumOf { it.menuItem.cost * it.quantity }

    fun discountAmount(): Double {
        val percentPart = subtotal * (discountPercent.coerceIn(0.0, 100.0) / 100.0)
        return (percentPart + discountFixed.coerceAtLeast(0.0)).coerceAtMost(subtotal)
    }

    fun taxAmount(defaultTaxPercent: Double): Double {
        val taxableSubtotal = max(0.0, subtotal - discountAmount())
        if (subtotal <= 0.0) return 0.0
        val ratio = taxableSubtotal / subtotal
        val rawTax = items.sumOf { item ->
            val rate = if (item.menuItem.taxRate > 0.0) item.menuItem.taxRate else defaultTaxPercent
            (item.lineTotal * ratio) * (rate / 100.0)
        }
        return (rawTax * 100.0).roundToInt() / 100.0
    }

    fun grandTotal(defaultTaxPercent: Double): Double {
        val total = max(0.0, subtotal - discountAmount()) + taxAmount(defaultTaxPercent)
        return (total * 100.0).roundToInt() / 100.0
    }
}

class PosViewModel(
    private val repository: PosRepository,
    private val currentUserId: String,
    private val currentUserName: String,
    private val currentUserEmail: String
) : ViewModel() {

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val profileState: StateFlow<UiState<RestaurantProfile?>> =
        repository.observeProfile(currentUserId).toUiState("restaurant profile")

    val categoriesState: StateFlow<UiState<List<MenuCategory>>> =
        repository.observeCategories(currentUserId).toUiState("categories")

    val menuItemsState: StateFlow<UiState<List<MenuItem>>> =
        repository.observeMenuItems(currentUserId).toUiState("menu items")

    val tablesState: StateFlow<UiState<List<RestaurantTable>>> =
        repository.observeTables(currentUserId).toUiState("tables")

    val ordersState: StateFlow<UiState<List<PosOrder>>> =
        repository.observeOrders(currentUserId).toUiState("orders")

    val paymentsState: StateFlow<UiState<List<PaymentRecord>>> =
        repository.observePayments(currentUserId).toUiState("payments")

    val inventoryState: StateFlow<UiState<List<InventoryItem>>> =
        repository.observeInventory(currentUserId).toUiState("inventory")

    val movementsState: StateFlow<UiState<List<InventoryMovement>>> =
        repository.observeInventoryMovements(currentUserId).toUiState("inventory history")

    val staffState: StateFlow<UiState<List<StaffMember>>> =
        repository.observeStaff(currentUserId).toUiState("staff")

    val shiftsState: StateFlow<UiState<List<WorkShift>>> =
        repository.observeShifts(currentUserId).toUiState("shifts")

    private val _cart = MutableStateFlow(CartState())
    val cart: StateFlow<CartState> = _cart.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _lastCompletedOrder = MutableStateFlow<PosOrder?>(null)
    val lastCompletedOrder: StateFlow<PosOrder?> = _lastCompletedOrder.asStateFlow()

    fun currentProfile(): RestaurantProfile? =
        (profileState.value as? UiState.Success)?.data

    fun activeRole(): StaffRole =
        StaffRole.fromRaw(currentProfile()?.activeRole ?: "OWNER")

    fun activeShift(): WorkShift? =
        (shiftsState.value as? UiState.Success)?.data?.firstOrNull { it.status == "OPEN" }

    fun showToast(message: String) {
        _toastMessage.value = message
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun clearLastCompletedOrder() {
        _lastCompletedOrder.value = null
    }

    // --- ONBOARDING & SETTINGS ---

    fun completeOnboarding(
        profile: RestaurantProfile,
        initialTableCount: Int,
        firstItemName: String,
        firstItemPrice: Double,
        firstItemCategory: String,
        loadStarterCatalog: Boolean,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val existing = currentProfile()
            val finalProfile = profile.copy(
                userId = currentUserId,
                ownerName = profile.ownerName.ifBlank { currentUserName.ifBlank { "Owner" } },
                ownerEmail = profile.ownerEmail.ifBlank { currentUserEmail },
                onboardingCompleted = true
            )
            val saveRes = repository.saveProfile(finalProfile, isCreate = existing == null)
            if (saveRes.isFailure) {
                _isBusy.value = false
                showToast(saveRes.exceptionOrNull()?.localizedMessage ?: "Failed to save restaurant profile")
                return@launch
            }

            if (loadStarterCatalog) {
                repository.seedStarterRestaurantData(
                    ownerName = finalProfile.ownerName,
                    ownerEmail = finalProfile.ownerEmail,
                    tableCount = initialTableCount,
                    taxRate = finalProfile.taxRatePercent
                )
            } else {
                // Create tables requested during onboarding
                val count = initialTableCount.coerceIn(1, 20)
                for (i in 1..count) {
                    val col = (i - 1) % 3
                    val row = (i - 1) / 3
                    repository.saveTable(
                        RestaurantTable(
                            tableNumber = "T$i",
                            capacity = 4L,
                            status = "AVAILABLE",
                            zone = "Main Hall",
                            floorX = (0.18 + col * 0.32).coerceIn(0.1, 0.9),
                            floorY = (0.20 + row * 0.25).coerceIn(0.1, 0.9)
                        )
                    )
                }
                // Create owner staff entry
                repository.saveStaffMember(
                    StaffMember(
                        name = finalProfile.ownerName,
                        email = finalProfile.ownerEmail,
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
            }

            // Create first menu item if provided by the user
            if (firstItemName.isNotBlank() && firstItemPrice > 0.0) {
                val catName = firstItemCategory.ifBlank { "Food" }
                val catId = repository.saveCategory(
                    MenuCategory(name = catName, colorKey = "coral", sortOrder = 0)
                ).getOrDefault("general")
                repository.saveMenuItem(
                    MenuItem(
                        name = firstItemName.trim(),
                        categoryId = catId,
                        categoryName = catName,
                        price = firstItemPrice,
                        cost = (firstItemPrice * 0.35),
                        taxRate = finalProfile.taxRatePercent,
                        available = true,
                        popular = true,
                        imageKey = "main"
                    )
                )
            }

            _isBusy.value = false
            showToast("Welcome to makeiteasy! ${finalProfile.restaurantName} is ready.")
            onComplete()
        }
    }

    fun updateProfileSettings(profile: RestaurantProfile) {
        viewModelScope.launch {
            val isCreate = currentProfile() == null
            val res = repository.saveProfile(profile, isCreate = isCreate)
            if (res.isSuccess) showToast("Settings saved")
            else showToast(res.exceptionOrNull()?.localizedMessage ?: "Failed to save settings")
        }
    }

    fun switchActiveRole(role: StaffRole) {
        viewModelScope.launch {
            val res = repository.updateActiveRole(role)
            if (res.isSuccess) showToast("Switched view to ${role.displayName}")
            else showToast("Could not switch role")
        }
    }

    fun loadStarterCatalogFromSettings() {
        viewModelScope.launch {
            _isBusy.value = true
            val p = currentProfile()
            val res = repository.seedStarterRestaurantData(
                ownerName = p?.ownerName ?: currentUserName,
                ownerEmail = p?.ownerEmail ?: currentUserEmail,
                tableCount = 6,
                taxRate = p?.taxRatePercent ?: 5.0
            )
            _isBusy.value = false
            if (res.isSuccess) showToast("Starter menu, tables & inventory added")
            else showToast("Failed to load starter catalog")
        }
    }

    // --- POS CART OPERATIONS ---

    fun addToCart(
        menuItem: MenuItem,
        selectedVariant: MenuOption? = null,
        selectedAddons: List<MenuOption> = emptyList(),
        notes: String = "",
        quantity: Int = 1
    ) {
        if (!menuItem.available) {
            showToast("${menuItem.name} is currently unavailable")
            return
        }
        val key = "${menuItem.id}|${selectedVariant?.name.orEmpty()}|${selectedAddons.joinToString(",") { it.name }}|${notes.trim()}"
        _cart.update { state ->
            val existing = state.items.find { it.cartKey == key }
            val updatedItems = if (existing != null) {
                state.items.map {
                    if (it.cartKey == key) it.copy(quantity = it.quantity + quantity) else it
                }
            } else {
                state.items + CartItem(
                    cartKey = key,
                    menuItem = menuItem,
                    quantity = quantity,
                    selectedVariant = selectedVariant,
                    selectedAddons = selectedAddons,
                    notes = notes.trim()
                )
            }
            state.copy(items = updatedItems)
        }
    }

    fun updateCartItemQty(cartKey: String, delta: Int) {
        _cart.update { state ->
            val updated = state.items.mapNotNull { item ->
                if (item.cartKey == cartKey) {
                    val newQty = item.quantity + delta
                    if (newQty <= 0) null else item.copy(quantity = newQty)
                } else item
            }
            state.copy(items = updated)
        }
    }

    fun removeCartItem(cartKey: String) {
        _cart.update { it.copy(items = it.items.filterNot { item -> item.cartKey == cartKey }) }
    }

    fun updateCartItemNotes(cartKey: String, notes: String) {
        _cart.update { state ->
            state.copy(
                items = state.items.map { if (it.cartKey == cartKey) it.copy(notes = notes.take(120)) else it }
            )
        }
    }

    fun setOrderType(type: OrderType) {
        _cart.update { state ->
            state.copy(
                orderType = type,
                selectedTableId = if (type == OrderType.DINE_IN) state.selectedTableId else "",
                selectedTableName = if (type == OrderType.DINE_IN) state.selectedTableName else ""
            )
        }
    }

    fun selectTableForCart(table: RestaurantTable) {
        _cart.update {
            it.copy(
                orderType = OrderType.DINE_IN,
                selectedTableId = table.id,
                selectedTableName = table.tableNumber
            )
        }
    }

    fun updateCustomerInfo(name: String, phone: String, address: String) {
        _cart.update {
            it.copy(customerName = name, customerPhone = phone, deliveryAddress = address)
        }
    }

    fun updateDiscount(percent: Double, fixed: Double) {
        _cart.update {
            it.copy(
                discountPercent = percent.coerceIn(0.0, 100.0),
                discountFixed = fixed.coerceAtLeast(0.0)
            )
        }
    }

    fun updateOrderNotes(notes: String) {
        _cart.update { it.copy(orderNotes = notes.take(300)) }
    }

    fun clearCart() {
        val defaultDiscount = currentProfile()?.defaultDiscountPercent ?: 0.0
        _cart.value = CartState(discountPercent = defaultDiscount)
    }

    fun loadExistingOrderIntoCart(order: PosOrder) {
        val allMenu = (menuItemsState.value as? UiState.Success)?.data.orEmpty()
        val cartItems = order.parsedLineItems().mapIndexed { idx, line ->
            val matched = allMenu.firstOrNull { it.id == line.menuItemId }
                ?: MenuItem(
                    id = line.menuItemId.ifBlank { "custom_$idx" },
                    name = line.name,
                    price = line.unitPrice,
                    cost = line.unitCost,
                    available = true
                )
            CartItem(
                cartKey = "${matched.id}|${line.variant}|${line.addons}|${line.notes}|$idx",
                menuItem = matched,
                quantity = line.quantity.toInt().coerceAtLeast(1),
                selectedVariant = if (line.variant.isNotBlank()) MenuOption(line.variant, 0.0) else null,
                notes = line.notes
            )
        }
        _cart.value = CartState(
            editingOrderId = order.id,
            editingOrderNumber = order.orderNumber,
            items = cartItems,
            orderType = OrderType.fromRaw(order.orderType),
            selectedTableId = order.tableId,
            selectedTableName = order.tableName,
            customerName = order.customerName,
            customerPhone = order.customerPhone,
            deliveryAddress = order.deliveryAddress,
            discountFixed = order.discountAmount,
            orderNotes = order.notes
        )
    }

    // --- CHECKOUT & ORDER PLACEMENT ---

    fun completeCheckout(
        payNow: Boolean,
        paymentMethod: PaymentMethod,
        cashReceived: Double,
        splitParts: List<SplitPaymentEntry> = emptyList(),
        onSuccess: (PosOrder) -> Unit
    ) {
        val state = _cart.value
        if (state.items.isEmpty()) {
            showToast("Add items to the cart before checkout")
            return
        }
        if (state.orderType == OrderType.DINE_IN && state.selectedTableId.isBlank()) {
            showToast("Please select a table for Dine-in order")
            return
        }
        if (state.orderType == OrderType.DELIVERY && (state.customerName.isBlank() || state.deliveryAddress.isBlank())) {
            showToast("Customer name and delivery address are required")
            return
        }

        val profile = currentProfile() ?: RestaurantProfile(
            ownerName = currentUserName.ifBlank { "Owner" },
            restaurantName = "makeiteasy"
        )
        val tax = state.taxAmount(profile.taxRatePercent)
        val discount = state.discountAmount()
        val total = state.grandTotal(profile.taxRatePercent)
        val orderNumber = state.editingOrderNumber ?: "${profile.orderPrefix}${profile.nextOrderNumber}"
        val nextNum = if (state.editingOrderId == null) profile.nextOrderNumber + 1L else profile.nextOrderNumber
        val staffName = profile.ownerName.ifBlank { currentUserName.ifBlank { "Staff" } }
        val shift = activeShift()

        val lineItemsMaps = state.items.map { it.toOrderLineItem().toMap() }
        val summary = state.items.joinToString(", ") { "${it.quantity}x ${it.menuItem.name}" }.take(500)

        val order = PosOrder(
            id = state.editingOrderId ?: "",
            userId = currentUserId,
            orderNumber = orderNumber,
            orderType = state.orderType.name,
            status = if (payNow) OrderStatus.COMPLETED.name else OrderStatus.PREPARING.name,
            paymentStatus = if (payNow) PaymentStatus.PAID.name else PaymentStatus.UNPAID.name,
            paymentMethod = if (payNow) paymentMethod.name else PaymentMethod.NONE.name,
            tableId = state.selectedTableId,
            tableName = state.selectedTableName,
            customerName = state.customerName,
            customerPhone = state.customerPhone,
            deliveryAddress = state.deliveryAddress,
            staffName = staffName,
            shiftId = shift?.id ?: "",
            itemsSummary = summary,
            lineItems = lineItemsMaps,
            subtotal = state.subtotal,
            taxAmount = tax,
            discountAmount = discount,
            totalAmount = total,
            costTotal = state.costTotal,
            notes = state.orderNotes
        )

        val paymentRecord = if (payNow) {
            val change = if (paymentMethod == PaymentMethod.CASH) max(0.0, cashReceived - total) else 0.0
            val splitSummary = if (paymentMethod == PaymentMethod.SPLIT && splitParts.isNotEmpty()) {
                splitParts.joinToString(" + ") { "${it.method.label}: ${formatCurrency(it.amount, profile.currencySymbol)}" }
            } else ""
            PaymentRecord(
                userId = currentUserId,
                orderNumber = orderNumber,
                amount = total,
                cashReceived = if (paymentMethod == PaymentMethod.CASH) cashReceived else 0.0,
                changeGiven = change,
                paymentMethod = paymentMethod.name,
                splitSummary = splitSummary,
                status = "PAID",
                staffName = staffName,
                shiftId = shift?.id ?: ""
            )
        } else null

        // Calculate inventory deductions if auto-deduct enabled and new order
        val deductions = mutableListOf<Triple<InventoryItem, Double, String>>()
        if (profile.autoDeductInventory && state.editingOrderId == null) {
            val invList = (inventoryState.value as? UiState.Success)?.data.orEmpty()
            val byId = invList.associateBy { it.id }
            val qtyByInvId = mutableMapOf<String, Double>()
            state.items.forEach { cartItem ->
                val invId = cartItem.menuItem.linkedInventoryId
                val perUnit = cartItem.menuItem.linkedInventoryQty
                if (invId.isNotBlank() && perUnit > 0.0) {
                    qtyByInvId[invId] = (qtyByInvId[invId] ?: 0.0) + (perUnit * cartItem.quantity)
                }
            }
            qtyByInvId.forEach { (invId, qty) ->
                byId[invId]?.let { inv -> deductions.add(Triple(inv, qty, staffName)) }
            }
        }

        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.placeOrderAndOptionalPayment(
                order = order,
                payment = paymentRecord,
                nextOrderNumber = nextNum,
                activeShift = shift,
                linkedInventoryDeductions = deductions
            )
            _isBusy.value = false
            res.onSuccess { savedOrder ->
                _lastCompletedOrder.value = savedOrder
                clearCart()
                showToast(if (payNow) "Payment recorded for ${savedOrder.orderNumber}" else "Order ${savedOrder.orderNumber} sent to kitchen")
                onSuccess(savedOrder)
            }.onFailure { err ->
                showToast(err.localizedMessage ?: "Failed to save order")
            }
        }
    }

    // --- ORDERS ACTIONS ---

    fun updateOrderStatus(order: PosOrder, status: OrderStatus) {
        viewModelScope.launch {
            val res = repository.updateOrderStatus(order, status)
            if (res.isSuccess) showToast("${order.orderNumber} marked ${status.label}")
            else showToast(res.exceptionOrNull()?.localizedMessage ?: "Status update failed")
        }
    }

    fun markOrderPaid(order: PosOrder, method: PaymentMethod, cashReceived: Double) {
        viewModelScope.launch {
            val staffName = currentProfile()?.ownerName ?: currentUserName
            val res = repository.markOrderPaid(order, method, cashReceived, staffName, activeShift())
            if (res.isSuccess) showToast("${order.orderNumber} paid via ${method.label}")
            else showToast(res.exceptionOrNull()?.localizedMessage ?: "Payment recording failed")
        }
    }

    fun recordRefund(payment: PaymentRecord, amount: Double, reason: String) {
        if (activeRole() == StaffRole.CASHIER) {
            showToast("Only Owner or Manager can authorize refunds")
            return
        }
        viewModelScope.launch {
            val res = repository.recordRefund(payment, amount, reason)
            if (res.isSuccess) showToast("Refund recorded for ${payment.orderNumber}")
            else showToast(res.exceptionOrNull()?.localizedMessage ?: "Refund failed")
        }
    }

    // --- MENU & CATEGORY CRUD ---

    fun saveCategory(category: MenuCategory) {
        viewModelScope.launch {
            val res = repository.saveCategory(category)
            if (res.isSuccess) showToast("Category saved")
            else showToast(res.exceptionOrNull()?.localizedMessage ?: "Failed to save category")
        }
    }

    fun deleteCategory(categoryId: String) {
        viewModelScope.launch {
            val res = repository.deleteCategory(categoryId)
            if (res.isSuccess) showToast("Category deleted")
            else showToast(res.exceptionOrNull()?.localizedMessage ?: "Failed to delete category")
        }
    }

    fun saveMenuItem(item: MenuItem) {
        viewModelScope.launch {
            val res = repository.saveMenuItem(item)
            if (res.isSuccess) showToast("${item.name} saved")
            else showToast(res.exceptionOrNull()?.localizedMessage ?: "Failed to save item")
        }
    }

    fun duplicateMenuItem(item: MenuItem) {
        saveMenuItem(
            item.copy(
                id = "",
                name = "${item.name} (Copy)".take(100),
                createdAt = null,
                updatedAt = null
            )
        )
    }

    fun toggleMenuItemAvailability(item: MenuItem) {
        viewModelScope.launch {
            val res = repository.toggleMenuItemAvailability(item.id, !item.available)
            if (res.isFailure) showToast("Failed to update availability")
        }
    }

    fun deleteMenuItem(itemId: String) {
        viewModelScope.launch {
            val res = repository.deleteMenuItem(itemId)
            if (res.isSuccess) showToast("Menu item deleted")
            else showToast(res.exceptionOrNull()?.localizedMessage ?: "Failed to delete item")
        }
    }

    // --- TABLES CRUD & OPERATIONS ---

    fun saveTable(table: RestaurantTable) {
        viewModelScope.launch {
            val res = repository.saveTable(table)
            if (res.isSuccess) showToast("Table ${table.tableNumber} saved")
            else showToast(res.exceptionOrNull()?.localizedMessage ?: "Failed to save table")
        }
    }

    fun deleteTable(tableId: String) {
        viewModelScope.launch {
            val res = repository.deleteTable(tableId)
            if (res.isSuccess) showToast("Table removed")
            else showToast("Failed to delete table")
        }
    }

    fun moveTableOrder(fromTable: RestaurantTable, toTable: RestaurantTable) {
        val orders = (ordersState.value as? UiState.Success)?.data.orEmpty()
        val order = orders.firstOrNull { it.id == fromTable.activeOrderId }
        viewModelScope.launch {
            val res = repository.moveTableOrder(fromTable, toTable, order)
            if (res.isSuccess) showToast("Order moved to ${toTable.tableNumber}")
            else showToast(res.exceptionOrNull()?.localizedMessage ?: "Could not move table order")
        }
    }

    fun combineTables(sourceTable: RestaurantTable, targetTable: RestaurantTable) {
        val orders = (ordersState.value as? UiState.Success)?.data.orEmpty()
        val sourceOrder = orders.firstOrNull { it.id == sourceTable.activeOrderId }
        val targetOrder = orders.firstOrNull { it.id == targetTable.activeOrderId }
        if (sourceOrder == null || targetOrder == null) {
            showToast("Both tables must have an active order to combine")
            return
        }
        viewModelScope.launch {
            val res = repository.combineTableOrders(sourceTable, targetTable, sourceOrder, targetOrder)
            if (res.isSuccess) showToast("Combined ${sourceTable.tableNumber} into ${targetTable.tableNumber}")
            else showToast(res.exceptionOrNull()?.localizedMessage ?: "Combine failed")
        }
    }

    // --- INVENTORY CRUD & STOCKTAKE ---

    fun saveInventoryItem(item: InventoryItem) {
        viewModelScope.launch {
            val res = repository.saveInventoryItem(item)
            if (res.isSuccess) showToast("${item.name} saved")
            else showToast(res.exceptionOrNull()?.localizedMessage ?: "Failed to save inventory item")
        }
    }

    fun adjustStock(item: InventoryItem, newQty: Double, movementType: String, reason: String) {
        viewModelScope.launch {
            val staff = currentProfile()?.ownerName ?: currentUserName
            val res = repository.adjustInventory(item, newQty, movementType, reason, staff)
            if (res.isSuccess) showToast("Updated ${item.name} stock")
            else showToast(res.exceptionOrNull()?.localizedMessage ?: "Stock update failed")
        }
    }

    fun commitStocktake(counts: Map<String, Double>, reason: String) {
        val items = (inventoryState.value as? UiState.Success)?.data.orEmpty()
        val staff = currentProfile()?.ownerName ?: currentUserName
        viewModelScope.launch {
            _isBusy.value = true
            var updated = 0
            counts.forEach { (id, countedQty) ->
                val item = items.firstOrNull { it.id == id }
                if (item != null && countedQty != item.quantity) {
                    val res = repository.adjustInventory(item, countedQty, "STOCKTAKE", reason.ifBlank { "Scheduled stocktake" }, staff)
                    if (res.isSuccess) updated++
                }
            }
            _isBusy.value = false
            showToast("Stocktake saved ($updated items adjusted)")
        }
    }

    fun deleteInventoryItem(itemId: String) {
        viewModelScope.launch {
            val res = repository.deleteInventoryItem(itemId)
            if (res.isSuccess) showToast("Inventory item deleted")
            else showToast("Delete failed")
        }
    }

    // --- STAFF & SHIFTS ---

    fun saveStaff(member: StaffMember) {
        viewModelScope.launch {
            val res = repository.saveStaffMember(member)
            if (res.isSuccess) showToast("${member.name} saved")
            else showToast(res.exceptionOrNull()?.localizedMessage ?: "Failed to save staff")
        }
    }

    fun deleteStaff(staffId: String) {
        viewModelScope.launch {
            val res = repository.deleteStaffMember(staffId)
            if (res.isSuccess) showToast("Staff member removed")
            else showToast("Delete failed")
        }
    }

    fun openShift(openingCash: Double, notes: String) {
        if (activeShift() != null) {
            showToast("A shift is already open")
            return
        }
        viewModelScope.launch {
            val staff = currentProfile()?.ownerName ?: currentUserName.ifBlank { "Cashier" }
            val res = repository.openShift(staff, openingCash, notes)
            if (res.isSuccess) showToast("Shift opened")
            else showToast(res.exceptionOrNull()?.localizedMessage ?: "Could not open shift")
        }
    }

    fun closeShift(shift: WorkShift, actualCash: Double, notes: String) {
        viewModelScope.launch {
            val res = repository.closeShift(shift, actualCash, notes)
            if (res.isSuccess) showToast("Shift closed & reconciled")
            else showToast(res.exceptionOrNull()?.localizedMessage ?: "Could not close shift")
        }
    }

    private companion object {
        const val TAG = "PosViewModel"
    }
}
