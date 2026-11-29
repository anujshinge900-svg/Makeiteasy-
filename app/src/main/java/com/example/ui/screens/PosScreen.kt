package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.CartState
import com.example.viewmodel.PosViewModel
import kotlin.math.max

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PosScreen(
    viewModel: PosViewModel,
    isWideScreen: Boolean,
    onNavigate: (String) -> Unit
) {
    val profileUi by viewModel.profileState.collectAsStateWithLifecycle()
    val categoriesUi by viewModel.categoriesState.collectAsStateWithLifecycle()
    val menuItemsUi by viewModel.menuItemsState.collectAsStateWithLifecycle()
    val tablesUi by viewModel.tablesState.collectAsStateWithLifecycle()
    val cart by viewModel.cart.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val completedOrder by viewModel.lastCompletedOrder.collectAsStateWithLifecycle()

    val profile = (profileUi as? UiState.Success)?.data
    val categories = (categoriesUi as? UiState.Success)?.data.orEmpty()
    val menuItems = (menuItemsUi as? UiState.Success)?.data.orEmpty()
    val tables = (tablesUi as? UiState.Success)?.data.orEmpty()
    val cur = profile?.currencySymbol ?: "₹"
    val defaultTax = profile?.taxRatePercent ?: 5.0

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryKey by remember { mutableStateOf("ALL") }
    var customizingItem by remember { mutableStateOf<MenuItem?>(null) }
    var showCartSheet by remember { mutableStateOf(false) }
    var showCheckoutSheet by remember { mutableStateOf(false) }
    var receiptOrder by remember { mutableStateOf<PosOrder?>(null) }

    val filteredItems = remember(menuItems, searchQuery, selectedCategoryKey) {
        menuItems.filter { item ->
            val matchesQuery = searchQuery.isBlank() ||
                item.name.contains(searchQuery, ignoreCase = true) ||
                item.categoryName.contains(searchQuery, ignoreCase = true) ||
                item.sku.contains(searchQuery, ignoreCase = true)
            val matchesCategory = when (selectedCategoryKey) {
                "ALL" -> true
                "POPULAR" -> item.popular
                else -> item.categoryId == selectedCategoryKey || item.categoryName.equals(selectedCategoryKey, ignoreCase = true)
            }
            matchesQuery && matchesCategory
        }
    }

    val cartQtyByItemId = remember(cart.items) {
        cart.items.groupBy { it.menuItem.id }.mapValues { (_, list) -> list.sumOf { it.quantity } }
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundCream)
    ) {
        // Main POS Catalog Pane
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Compact Top Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile?.restaurantName?.ifBlank { "makeiteasy POS" } ?: "makeiteasy POS",
                            style = MaterialTheme.typography.headlineSmall,
                            color = DarkCharcoal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (cart.editingOrderNumber != null) {
                            Text(
                                text = "Editing ${cart.editingOrderNumber}",
                                style = MaterialTheme.typography.labelMedium,
                                color = CoralPink
                            )
                        }
                    }
                    if (cart.items.isNotEmpty()) {
                        TextButton(onClick = { viewModel.clearCart() }) {
                            Text("Clear", color = DangerRed)
                        }
                    }
                }

                // Order Type Segmented Pill Selector
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(WarmCream)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    OrderType.entries.forEach { type ->
                        val selected = cart.orderType == type
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (selected) DarkTeal else Color.Transparent)
                                .clickable { viewModel.setOrderType(type) }
                                .testTag("pos_order_type_${type.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = type.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) PureWhite else DarkCharcoal
                            )
                        }
                    }
                }

                // Search Menu Field
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search dishes, drinks, SKU...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = CharcoalMuted) },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = PureWhite,
                        unfocusedContainerColor = PureWhite,
                        focusedBorderColor = DarkTeal,
                        unfocusedBorderColor = SubtleOutline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pos_search_input")
                )

                // Horizontal Pastel Category Chips
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        PastelCategoryChip(
                            label = "All",
                            selected = selectedCategoryKey == "ALL",
                            pastelBg = WarmCream,
                            accentColor = DarkTeal,
                            onClick = { selectedCategoryKey = "ALL" }
                        )
                    }
                    item {
                        PastelCategoryChip(
                            label = "Popular",
                            selected = selectedCategoryKey == "POPULAR",
                            pastelBg = SoftButter,
                            accentColor = WarmOrange,
                            onClick = { selectedCategoryKey = "POPULAR" }
                        )
                    }
                    items(categories, key = { it.id }) { cat ->
                        val (bg, accent) = pastelColorForKey(cat.colorKey)
                        PastelCategoryChip(
                            label = cat.name,
                            selected = selectedCategoryKey == cat.id,
                            pastelBg = bg,
                            accentColor = accent,
                            onClick = { selectedCategoryKey = cat.id }
                        )
                    }
                }

                // Menu Grid
                if (filteredItems.isEmpty()) {
                    EmptyPastelCard(
                        icon = Icons.Rounded.RestaurantMenu,
                        title = if (menuItems.isEmpty()) "Your menu is empty" else "No matching dishes",
                        subtitle = if (menuItems.isEmpty()) "Add dishes in Menu Management to start ringing up orders." else "Try another search or category.",
                        actionLabel = if (menuItems.isEmpty()) "Open Menu" else null,
                        onAction = if (menuItems.isEmpty()) ({ onNavigate(Routes.MENU) }) else null
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 156.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = if (isWideScreen) 24.dp else 186.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(filteredItems, key = { it.id }) { item ->
                            val qtyInCart = cartQtyByItemId[item.id] ?: 0
                            PosMenuCard(
                                item = item,
                                qtyInCart = qtyInCart,
                                currencySymbol = cur,
                                onQuickAdd = {
                                    if (item.variants.isNotEmpty() || item.addons.isNotEmpty()) {
                                        customizingItem = item
                                    } else {
                                        viewModel.addToCart(item)
                                    }
                                },
                                onCustomize = { customizingItem = item }
                            )
                        }
                    }
                }
            }

            // Sticky Mobile Cart Bar (above FloatingBottomNavBar)
            if (!isWideScreen && cart.items.isNotEmpty()) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(start = 16.dp, end = 16.dp, bottom = 92.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .clickable { showCartSheet = true }
                        .testTag("pos_sticky_cart_bar"),
                    shape = RoundedCornerShape(28.dp),
                    color = DarkTeal,
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(SoftYellow),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "${cart.itemCount}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = DarkCharcoal
                                )
                            }
                            Column {
                                Text(
                                    text = formatCurrency(cart.grandTotal(defaultTax), cur),
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = PureWhite
                                )
                                Text(
                                    text = cart.orderType.label + if (cart.selectedTableName.isNotBlank()) " • ${cart.selectedTableName}" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PureWhite.copy(alpha = 0.8f)
                                )
                            }
                        }
                        Button(
                            onClick = { showCheckoutSheet = true },
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CoralPink),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("pos_quick_checkout_button")
                        ) {
                            Text("Checkout", style = MaterialTheme.typography.labelLarge, color = PureWhite)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.Rounded.ArrowForward, contentDescription = null, tint = PureWhite, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // Persistent Cart Panel on Tablet / Desktop
        if (isWideScreen) {
            Surface(
                modifier = Modifier
                    .width(360.dp)
                    .fillMaxHeight()
                    .padding(top = 10.dp, end = 14.dp, bottom = 14.dp),
                shape = RoundedCornerShape(30.dp),
                color = PureWhite
            ) {
                CartPanelContent(
                    cart = cart,
                    tables = tables,
                    currencySymbol = cur,
                    defaultTaxPercent = defaultTax,
                    viewModel = viewModel,
                    onProceedCheckout = { showCheckoutSheet = true }
                )
            }
        }
    }

    // Item Customization Sheet (Variants, Add-ons, Quantity, Notes)
    customizingItem?.let { item ->
        ItemCustomizeSheet(
            item = item,
            currencySymbol = cur,
            onDismiss = { customizingItem = null },
            onConfirm = { variant, addons, notes, qty ->
                viewModel.addToCart(item, variant, addons, notes, qty)
                customizingItem = null
            }
        )
    }

    // Mobile Cart Bottom Sheet
    if (showCartSheet && !isWideScreen) {
        ModalBottomSheet(
            onDismissRequest = { showCartSheet = false },
            containerColor = BackgroundCream,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
        ) {
            CartPanelContent(
                cart = cart,
                tables = tables,
                currencySymbol = cur,
                defaultTaxPercent = defaultTax,
                viewModel = viewModel,
                onProceedCheckout = {
                    showCartSheet = false
                    showCheckoutSheet = true
                },
                modifier = Modifier.heightIn(max = 640.dp)
            )
        }
    }

    // Checkout Sheet
    if (showCheckoutSheet) {
        CheckoutBottomSheet(
            cart = cart,
            tables = tables,
            profile = profile,
            isBusy = isBusy,
            viewModel = viewModel,
            onDismiss = { showCheckoutSheet = false },
            onCheckoutComplete = {
                showCheckoutSheet = false
            }
        )
    }

    // Payment / Order Success Modal
    completedOrder?.let { saved ->
        AlertDialog(
            onDismissRequest = { viewModel.clearLastCompletedOrder() },
            containerColor = WarmCream,
            shape = RoundedCornerShape(32.dp),
            icon = {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(SoftMint),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = DeepTeal, modifier = Modifier.size(38.dp))
                }
            },
            title = {
                Text(
                    text = if (saved.paymentStatus == "PAID") "Payment Recorded!" else "Order Sent!",
                    style = MaterialTheme.typography.headlineSmall,
                    color = DarkCharcoal,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = saved.orderNumber,
                        style = MaterialTheme.typography.titleMedium,
                        color = DarkTeal
                    )
                    Text(
                        text = formatCurrency(saved.totalAmount, cur),
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = DarkCharcoal
                    )
                    Text(
                        text = "${OrderType.fromRaw(saved.orderType).label}" +
                            (if (saved.tableName.isNotBlank()) " • ${saved.tableName}" else "") +
                            " • ${PaymentMethod.fromRaw(saved.paymentMethod).label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = CharcoalMuted
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val toShow = saved
                        viewModel.clearLastCompletedOrder()
                        receiptOrder = toShow
                    },
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DarkTeal)
                ) {
                    Icon(Icons.Rounded.Receipt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Receipt")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.clearLastCompletedOrder() }) {
                    Text("New Order", color = CoralPink)
                }
            }
        )
    }

    receiptOrder?.let { ord ->
        ReceiptPreviewDialog(
            order = ord,
            profile = profile,
            onDismiss = { receiptOrder = null }
        )
    }
}

@Composable
private fun PosMenuCard(
    item: MenuItem,
    qtyInCart: Int,
    currencySymbol: String,
    onQuickAdd: () -> Unit,
    onCustomize: () -> Unit
) {
    val cardBg = if (item.available) PureWhite else SoftDanger.copy(alpha = 0.45f)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .clickable(enabled = item.available) { onQuickAdd() }
            .testTag("pos_menu_card_${item.id}"),
        shape = RoundedCornerShape(26.dp),
        color = cardBg
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
            ) {
                MenuPhotoBox(
                    imageKey = item.imageKey,
                    contentDescription = item.name,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                )
                if (item.popular) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = SoftYellow,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    ) {
                        Text(
                            "Popular",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = DarkCharcoal,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                if (qtyInCart > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(DarkTeal),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "$qtyInCart",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = PureWhite
                        )
                    }
                }
                if (!item.available) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(DarkCharcoal.copy(alpha = 0.55f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Sold Out", style = MaterialTheme.typography.labelLarge, color = PureWhite)
                    }
                }
            }

            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = DarkCharcoal,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    minLines = 2
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatCurrency(item.price, currencySymbol),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = DarkTeal
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (item.available) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(WarmCream)
                                    .clickable { onCustomize() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Tune, contentDescription = "Customize ${item.name}", tint = DarkCharcoal, modifier = Modifier.size(16.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(CoralPink)
                                    .clickable { onQuickAdd() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Add ${item.name}", tint = PureWhite, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ItemCustomizeSheet(
    item: MenuItem,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onConfirm: (MenuOption?, List<MenuOption>, String, Int) -> Unit
) {
    val variants = remember(item) { item.parsedVariants() }
    val addons = remember(item) { item.parsedAddons() }
    var selectedVariant by remember { mutableStateOf(variants.firstOrNull()) }
    var selectedAddons by remember { mutableStateOf(setOf<MenuOption>()) }
    var notes by remember { mutableStateOf("") }
    var qty by remember { mutableIntStateOf(1) }

    val unitTotal = item.price + (selectedVariant?.priceDelta ?: 0.0) + selectedAddons.sumOf { it.priceDelta }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = BackgroundCream,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                MenuPhotoBox(
                    imageKey = item.imageKey,
                    contentDescription = item.name,
                    modifier = Modifier
                        .size(68.dp)
                        .clip(RoundedCornerShape(20.dp))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.name, style = MaterialTheme.typography.titleLarge, color = DarkCharcoal)
                    if (item.description.isNotBlank()) {
                        Text(item.description, style = MaterialTheme.typography.bodySmall, color = CharcoalMuted, maxLines = 2)
                    }
                }
            }

            if (variants.isNotEmpty()) {
                Text("Select Variant", style = MaterialTheme.typography.titleSmall, color = DarkCharcoal)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    variants.forEach { v ->
                        val isSel = selectedVariant == v
                        FilterChip(
                            selected = isSel,
                            onClick = { selectedVariant = v },
                            label = {
                                Text(
                                    if (v.priceDelta > 0) "${v.name} (+${formatCurrency(v.priceDelta, currencySymbol)})" else v.name
                                )
                            },
                            shape = RoundedCornerShape(50),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DarkTeal,
                                selectedLabelColor = PureWhite
                            )
                        )
                    }
                }
            }

            if (addons.isNotEmpty()) {
                Text("Add-ons", style = MaterialTheme.typography.titleSmall, color = DarkCharcoal)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    addons.forEach { addon ->
                        val checked = addon in selectedAddons
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (checked) SoftMint else PureWhite,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .clickable {
                                    selectedAddons = if (checked) selectedAddons - addon else selectedAddons + addon
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = {
                                            selectedAddons = if (checked) selectedAddons - addon else selectedAddons + addon
                                        }
                                    )
                                    Text(addon.name, style = MaterialTheme.typography.bodyMedium, color = DarkCharcoal)
                                }
                                Text(
                                    "+${formatCurrency(addon.priceDelta, currencySymbol)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = DarkTeal
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Kitchen Note (Optional)") },
                placeholder = { Text("e.g. No onions, extra spicy, oat milk...") },
                shape = RoundedCornerShape(20.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = PureWhite,
                    unfocusedContainerColor = PureWhite
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FilledIconButton(
                        onClick = { if (qty > 1) qty-- },
                        colors = IconButtonDefaults.filledIconButtonColors(containerColor = SoftPink)
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Decrease quantity", tint = DarkCharcoal)
                    }
                    Text("$qty", style = MaterialTheme.typography.titleLarge, color = DarkCharcoal)
                    FilledIconButton(
                        onClick = { qty++ },
                        colors = IconButtonDefaults.filledIconButtonColors(containerColor = DarkTeal)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Increase quantity", tint = PureWhite)
                    }
                }
                Button(
                    onClick = { onConfirm(selectedVariant, selectedAddons.toList(), notes, qty) },
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CoralPink),
                    modifier = Modifier.height(52.dp)
                ) {
                    Text(
                        "Add • ${formatCurrency(unitTotal * qty, currencySymbol)}",
                        style = MaterialTheme.typography.titleSmall,
                        color = PureWhite
                    )
                }
            }
        }
    }
}

@Composable
private fun CartPanelContent(
    cart: CartState,
    tables: List<RestaurantTable>,
    currencySymbol: String,
    defaultTaxPercent: Double,
    viewModel: PosViewModel,
    onProceedCheckout: () -> Unit,
    modifier: Modifier = Modifier
) {
    var discountPercentText by remember(cart.discountPercent) {
        mutableStateOf(if (cart.discountPercent > 0) cart.discountPercent.toString() else "")
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Current Cart (${cart.itemCount})", style = MaterialTheme.typography.titleLarge, color = DarkCharcoal)
            if (cart.items.isNotEmpty()) {
                TextButton(onClick = { viewModel.clearCart() }) {
                    Text("Clear", color = DangerRed)
                }
            }
        }

        // Order type contextual controls
        when (cart.orderType) {
            OrderType.DINE_IN -> {
                Text("Select Table *", style = MaterialTheme.typography.labelLarge, color = DarkCharcoal)
                if (tables.isEmpty()) {
                    Text("No tables configured yet. Add tables in Tables screen.", style = MaterialTheme.typography.bodySmall, color = DangerRed)
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(tables, key = { it.id }) { table ->
                            val selected = cart.selectedTableId == table.id
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (selected) DarkTeal else WarmCream,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { viewModel.selectTableForCart(table) }
                            ) {
                                Text(
                                    text = "${table.tableNumber} (${TableStatus.fromRaw(table.status).label.take(4)})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) PureWhite else DarkCharcoal,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
            OrderType.TAKEAWAY -> {
                OutlinedTextField(
                    value = cart.customerName,
                    onValueChange = { viewModel.updateCustomerInfo(it, cart.customerPhone, cart.deliveryAddress) },
                    label = { Text("Customer Name (Optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            OrderType.DELIVERY -> {
                OutlinedTextField(
                    value = cart.customerName,
                    onValueChange = { viewModel.updateCustomerInfo(it, cart.customerPhone, cart.deliveryAddress) },
                    label = { Text("Customer Name *") },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = cart.customerPhone,
                    onValueChange = { viewModel.updateCustomerInfo(cart.customerName, it, cart.deliveryAddress) },
                    label = { Text("Phone Number") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = cart.deliveryAddress,
                    onValueChange = { viewModel.updateCustomerInfo(cart.customerName, cart.customerPhone, it) },
                    label = { Text("Delivery Address *") },
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (cart.items.isEmpty()) {
            EmptyPastelCard(
                icon = Icons.Rounded.ShoppingBag,
                title = "Cart is empty",
                subtitle = "Tap any menu item to add it to this order.",
                containerColor = WarmCream
            )
        } else {
            cart.items.forEach { item ->
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = WarmCream,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.menuItem.name, style = MaterialTheme.typography.titleSmall, color = DarkCharcoal)
                            if (item.selectedVariant != null || item.selectedAddons.isNotEmpty()) {
                                Text(
                                    listOfNotNull(
                                        item.selectedVariant?.name,
                                        item.selectedAddons.takeIf { it.isNotEmpty() }?.joinToString(", ") { it.name }
                                    ).joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CharcoalMuted
                                )
                            }
                            if (item.notes.isNotBlank()) {
                                Text("Note: ${item.notes}", style = MaterialTheme.typography.labelSmall, color = DeepTeal)
                            }
                            Text(
                                formatCurrency(item.lineTotal, currencySymbol),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = DarkTeal
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            IconButton(
                                onClick = { viewModel.updateCartItemQty(item.cartKey, -1) },
                                modifier = Modifier.size(34.dp).clip(CircleShape).background(SoftPink)
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Decrease", tint = DarkCharcoal, modifier = Modifier.size(16.dp))
                            }
                            Text("${item.quantity}", style = MaterialTheme.typography.titleSmall, color = DarkCharcoal)
                            IconButton(
                                onClick = { viewModel.updateCartItemQty(item.cartKey, 1) },
                                modifier = Modifier.size(34.dp).clip(CircleShape).background(DarkTeal)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Increase", tint = PureWhite, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            // Discount % input
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = discountPercentText,
                    onValueChange = {
                        discountPercentText = it
                        viewModel.updateDiscount(it.toDoubleOrNull() ?: 0.0, cart.discountFixed)
                    },
                    label = { Text("Discount %") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = cart.orderNotes,
                    onValueChange = { viewModel.updateOrderNotes(it) },
                    label = { Text("Order Note") },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.weight(1.4f)
                )
            }

            // Totals Card
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = SoftMint,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TotalLine("Subtotal", formatCurrency(cart.subtotal, currencySymbol))
                    if (cart.discountAmount() > 0) {
                        TotalLine("Discount", "-${formatCurrency(cart.discountAmount(), currencySymbol)}", valueColor = CoralPinkDark)
                    }
                    TotalLine("Tax", formatCurrency(cart.taxAmount(defaultTaxPercent), currencySymbol))
                    HorizontalDivider(color = DeepTeal.copy(alpha = 0.25f), modifier = Modifier.padding(vertical = 4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Grand Total", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = DarkCharcoal)
                        Text(
                            formatCurrency(cart.grandTotal(defaultTaxPercent), currencySymbol),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = DarkTeal
                        )
                    }
                }
            }

            Button(
                onClick = onProceedCheckout,
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CoralPink),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("cart_proceed_checkout_button")
            ) {
                Text("Proceed to Checkout", style = MaterialTheme.typography.titleMedium, color = PureWhite)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CheckoutBottomSheet(
    cart: CartState,
    tables: List<RestaurantTable>,
    profile: RestaurantProfile?,
    isBusy: Boolean,
    viewModel: PosViewModel,
    onDismiss: () -> Unit,
    onCheckoutComplete: () -> Unit
) {
    val cur = profile?.currencySymbol ?: "₹"
    val taxPct = profile?.taxRatePercent ?: 5.0
    val grandTotal = cart.grandTotal(taxPct)

    var selectedMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var cashReceivedText by remember { mutableStateOf(grandTotal.toString()) }
    var splitCashText by remember { mutableStateOf((grandTotal / 2.0).toString()) }
    var splitDigitalMethod by remember { mutableStateOf(PaymentMethod.UPI) }

    val cashReceived = cashReceivedText.toDoubleOrNull() ?: 0.0
    val changeDue = max(0.0, cashReceived - grandTotal)
    val splitCash = (splitCashText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, grandTotal)
    val splitSecond = max(0.0, grandTotal - splitCash)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = BackgroundCream,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Checkout", style = MaterialTheme.typography.headlineSmall, color = DarkCharcoal)
                Text(
                    formatCurrency(grandTotal, cur),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = CoralPink
                )
            }

            // Confirm table if dine-in and none selected
            if (cart.orderType == OrderType.DINE_IN && cart.selectedTableId.isBlank() && tables.isNotEmpty()) {
                Text("Pick a Table", style = MaterialTheme.typography.titleSmall, color = DangerRed)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(tables, key = { it.id }) { table ->
                        FilterChip(
                            selected = cart.selectedTableId == table.id,
                            onClick = { viewModel.selectTableForCart(table) },
                            label = { Text(table.tableNumber) }
                        )
                    }
                }
            }

            // Summary Pill
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = WarmCream,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TotalLine("Order Type", cart.orderType.label + if (cart.selectedTableName.isNotBlank()) " • ${cart.selectedTableName}" else "")
                    TotalLine("Items", "${cart.itemCount} items")
                    TotalLine("Subtotal", formatCurrency(cart.subtotal, cur))
                    if (cart.discountAmount() > 0) TotalLine("Discount", "-${formatCurrency(cart.discountAmount(), cur)}", CoralPinkDark)
                    TotalLine(profile?.taxName?.ifBlank { "Tax" } ?: "Tax", formatCurrency(cart.taxAmount(taxPct), cur))
                    HorizontalDivider(color = SubtleOutline, modifier = Modifier.padding(vertical = 4.dp))
                    TotalLine("Total Due", formatCurrency(grandTotal, cur), DarkTeal)
                }
            }

            Text("Payment Method", style = MaterialTheme.typography.titleSmall, color = DarkCharcoal)
            val methods = listOf(PaymentMethod.CASH, PaymentMethod.UPI, PaymentMethod.CARD, PaymentMethod.SPLIT, PaymentMethod.OTHER)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(methods) { method ->
                    val sel = selectedMethod == method
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (sel) DarkTeal else PureWhite,
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { selectedMethod = method }
                            .testTag("checkout_method_${method.name.lowercase()}")
                    ) {
                        Text(
                            text = method.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (sel) PureWhite else DarkCharcoal,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                }
            }

            when (selectedMethod) {
                PaymentMethod.CASH -> {
                    OutlinedTextField(
                        value = cashReceivedText,
                        onValueChange = { cashReceivedText = it },
                        label = { Text("Cash Received ($cur)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(20.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = PureWhite, unfocusedContainerColor = PureWhite),
                        modifier = Modifier.fillMaxWidth().testTag("checkout_cash_received_input")
                    )
                    Surface(shape = RoundedCornerShape(20.dp), color = SoftMint, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Change to Return", style = MaterialTheme.typography.titleSmall, color = DarkCharcoal)
                            Text(
                                formatCurrency(changeDue, cur),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = DarkTeal
                            )
                        }
                    }
                }
                PaymentMethod.UPI, PaymentMethod.CARD -> {
                    Surface(shape = RoundedCornerShape(20.dp), color = SoftLavender, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Info, contentDescription = null, tint = DarkCharcoal)
                            Text(
                                text = "Records ${selectedMethod.label} payment (${formatCurrency(grandTotal, cur)}) in your POS ledger after you confirm payment on your external terminal/QR.",
                                style = MaterialTheme.typography.bodySmall,
                                color = DarkCharcoal
                            )
                        }
                    }
                }
                PaymentMethod.SPLIT -> {
                    OutlinedTextField(
                        value = splitCashText,
                        onValueChange = { splitCashText = it },
                        label = { Text("Cash Portion ($cur)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(20.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = PureWhite, unfocusedContainerColor = PureWhite),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(PaymentMethod.UPI, PaymentMethod.CARD).forEach { m ->
                            FilterChip(
                                selected = splitDigitalMethod == m,
                                onClick = { splitDigitalMethod = m },
                                label = { Text("${m.label}: ${formatCurrency(splitSecond, cur)}") }
                            )
                        }
                    }
                }
                else -> Unit
            }

            // Action Buttons: Record Payment OR Send to Kitchen Unpaid (for Dine-In tabs)
            Button(
                onClick = {
                    val splitEntries = if (selectedMethod == PaymentMethod.SPLIT) {
                        listOf(
                            SplitPaymentEntry(PaymentMethod.CASH, splitCash),
                            SplitPaymentEntry(splitDigitalMethod, splitSecond)
                        )
                    } else emptyList()
                    viewModel.completeCheckout(
                        payNow = true,
                        paymentMethod = selectedMethod,
                        cashReceived = if (selectedMethod == PaymentMethod.CASH) cashReceived else 0.0,
                        splitParts = splitEntries,
                        onSuccess = { onCheckoutComplete() }
                    )
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CoralPink),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("checkout_confirm_pay_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), color = PureWhite, strokeWidth = 2.dp)
                } else {
                    Text("Record Payment • ${formatCurrency(grandTotal, cur)}", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                }
            }

            OutlinedButton(
                onClick = {
                    viewModel.completeCheckout(
                        payNow = false,
                        paymentMethod = PaymentMethod.NONE,
                        cashReceived = 0.0,
                        onSuccess = { onCheckoutComplete() }
                    )
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("checkout_send_kitchen_button")
            ) {
                Text("Send to Kitchen (Pay Later)", style = MaterialTheme.typography.labelLarge, color = DarkTeal)
            }
        }
    }
}

@Composable
private fun TotalLine(label: String, value: String, valueColor: Color = DarkCharcoal) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = CharcoalMuted)
        Text(value, style = MaterialTheme.typography.titleSmall, color = valueColor)
    }
}
