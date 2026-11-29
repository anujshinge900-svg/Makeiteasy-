package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.PosViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MenuScreen(
    viewModel: PosViewModel,
    onBack: () -> Unit
) {
    val profileUi by viewModel.profileState.collectAsStateWithLifecycle()
    val categoriesUi by viewModel.categoriesState.collectAsStateWithLifecycle()
    val menuItemsUi by viewModel.menuItemsState.collectAsStateWithLifecycle()
    val inventoryUi by viewModel.inventoryState.collectAsStateWithLifecycle()

    val profile = (profileUi as? UiState.Success)?.data
    val categories = (categoriesUi as? UiState.Success)?.data.orEmpty()
    val menuItems = (menuItemsUi as? UiState.Success)?.data.orEmpty()
    val inventory = (inventoryUi as? UiState.Success)?.data.orEmpty()
    val cur = profile?.currencySymbol ?: "₹"

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Items, 1 = Categories
    var searchQuery by remember { mutableStateOf("") }
    var selectedCatFilter by remember { mutableStateOf("ALL") }
    var sortBy by remember { mutableStateOf("NAME") } // NAME, PRICE_ASC, PRICE_DESC
    var editingItem by remember { mutableStateOf<MenuItem?>(null) }
    var showAddItemSheet by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<MenuCategory?>(null) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var showPreviewModal by remember { mutableStateOf(false) }

    val filteredItems = remember(menuItems, searchQuery, selectedCatFilter, sortBy) {
        val list = menuItems.filter { item ->
            val matchQ = searchQuery.isBlank() || item.name.contains(searchQuery, ignoreCase = true) || item.sku.contains(searchQuery, ignoreCase = true)
            val matchC = selectedCatFilter == "ALL" || item.categoryId == selectedCatFilter
            matchQ && matchC
        }
        when (sortBy) {
            "PRICE_ASC" -> list.sortedBy { it.price }
            "PRICE_DESC" -> list.sortedByDescending { it.price }
            else -> list.sortedBy { it.name.lowercase() }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundCream)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularIconBadge(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        backgroundColor = PureWhite,
                        onClick = onBack,
                        size = 42.dp
                    )
                    Column {
                        Text("Menu", style = MaterialTheme.typography.headlineSmall, color = DarkCharcoal)
                        Text("${menuItems.size} dishes • ${categories.size} categories", style = MaterialTheme.typography.bodySmall, color = CharcoalMuted)
                    }
                }
                FilledTonalButton(
                    onClick = { showPreviewModal = true },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = SoftLavender, contentColor = DarkCharcoal)
                ) {
                    Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Preview")
                }
            }

            // Tab Switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(WarmCream)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("Menu Items", "Categories").forEachIndexed { idx, label ->
                    val sel = selectedTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (sel) DarkTeal else androidx.compose.ui.graphics.Color.Transparent)
                            .clickable { selectedTab = idx },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, style = MaterialTheme.typography.labelLarge, color = if (sel) PureWhite else DarkCharcoal)
                    }
                }
            }

            if (selectedTab == 0) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search dishes or SKU...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = CharcoalMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = PureWhite,
                        unfocusedContainerColor = PureWhite,
                        focusedBorderColor = DarkTeal,
                        unfocusedBorderColor = SubtleOutline
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        PastelCategoryChip("All", selectedCatFilter == "ALL", WarmCream, DarkTeal, { selectedCatFilter = "ALL" })
                    }
                    items(categories, key = { it.id }) { cat ->
                        val (bg, accent) = pastelColorForKey(cat.colorKey)
                        PastelCategoryChip(cat.name, selectedCatFilter == cat.id, bg, accent, { selectedCatFilter = cat.id })
                    }
                    item {
                        FilterChip(
                            selected = sortBy != "NAME",
                            onClick = {
                                sortBy = when (sortBy) {
                                    "NAME" -> "PRICE_ASC"
                                    "PRICE_ASC" -> "PRICE_DESC"
                                    else -> "NAME"
                                }
                            },
                            label = {
                                Text(
                                    when (sortBy) {
                                        "PRICE_ASC" -> "Price ↑"
                                        "PRICE_DESC" -> "Price ↓"
                                        else -> "Sort: A-Z"
                                    }
                                )
                            }
                        )
                    }
                }

                if (filteredItems.isEmpty()) {
                    EmptyPastelCard(
                        icon = Icons.Rounded.RestaurantMenu,
                        title = "No menu items yet",
                        subtitle = "Tap + to add your first dish with variants, add-ons, and pricing.",
                        actionLabel = "Add Dish",
                        onAction = { showAddItemSheet = true }
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 140.dp)
                    ) {
                        items(filteredItems, key = { it.id }) { item ->
                            Surface(
                                shape = RoundedCornerShape(26.dp),
                                color = PureWhite,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    MenuPhotoBox(
                                        imageKey = item.imageKey,
                                        contentDescription = item.name,
                                        modifier = Modifier
                                            .size(78.dp)
                                            .clip(RoundedCornerShape(20.dp))
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(item.name, style = MaterialTheme.typography.titleMedium, color = DarkCharcoal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            "${item.categoryName} • ${formatCurrency(item.price, cur)} • ${item.prepTimeMinutes}m",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CharcoalMuted
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            IconButton(
                                                onClick = { editingItem = item },
                                                modifier = Modifier.size(34.dp).clip(CircleShape).background(SoftMint)
                                            ) {
                                                Icon(Icons.Rounded.Edit, contentDescription = "Edit ${item.name}", tint = DarkTeal, modifier = Modifier.size(16.dp))
                                            }
                                            IconButton(
                                                onClick = { viewModel.duplicateMenuItem(item) },
                                                modifier = Modifier.size(34.dp).clip(CircleShape).background(SoftLavender)
                                            ) {
                                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate ${item.name}", tint = DarkCharcoal, modifier = Modifier.size(16.dp))
                                            }
                                            IconButton(
                                                onClick = { viewModel.deleteMenuItem(item.id) },
                                                modifier = Modifier.size(34.dp).clip(CircleShape).background(SoftDanger)
                                            ) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete ${item.name}", tint = DangerRed, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Switch(
                                            checked = item.available,
                                            onCheckedChange = { viewModel.toggleMenuItemAvailability(item) },
                                            colors = SwitchDefaults.colors(checkedTrackColor = DarkTeal)
                                        )
                                        Text(
                                            if (item.available) "Live" else "Off",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (item.available) DeepTeal else DangerRed
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Categories Tab
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 140.dp)
                ) {
                    items(categories, key = { it.id }) { cat ->
                        val (bg, accent) = pastelColorForKey(cat.colorKey)
                        val count = menuItems.count { it.categoryId == cat.id }
                        Surface(shape = RoundedCornerShape(24.dp), color = bg, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Box(modifier = Modifier.size(16.dp).clip(CircleShape).background(accent))
                                    Column {
                                        Text(cat.name, style = MaterialTheme.typography.titleMedium, color = DarkCharcoal)
                                        Text("$count dishes • Order #${cat.sortOrder}", style = MaterialTheme.typography.bodySmall, color = CharcoalMuted)
                                    }
                                }
                                Row {
                                    IconButton(onClick = { editingCategory = cat }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit category", tint = DarkCharcoal)
                                    }
                                    IconButton(onClick = { viewModel.deleteCategory(cat.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete category", tint = DangerRed)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Floating Add Button
        FloatingActionButton(
            onClick = { if (selectedTab == 0) showAddItemSheet = true else showAddCategoryDialog = true },
            containerColor = CoralPink,
            contentColor = PureWhite,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 104.dp)
                .testTag("menu_fab_add")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = if (selectedTab == 0) "Add Menu Item" else "Add Category")
        }
    }

    // Add / Edit Menu Item Bottom Sheet
    if (showAddItemSheet || editingItem != null) {
        MenuItemEditorSheet(
            initial = editingItem,
            categories = categories,
            inventoryItems = inventory,
            defaultTax = profile?.taxRatePercent ?: 5.0,
            currencySymbol = cur,
            onDismiss = { showAddItemSheet = false; editingItem = null },
            onSave = { item ->
                viewModel.saveMenuItem(item)
                showAddItemSheet = false
                editingItem = null
            }
        )
    }

    // Add / Edit Category Dialog
    if (showAddCategoryDialog || editingCategory != null) {
        val initial = editingCategory
        var name by remember(initial) { mutableStateOf(initial?.name ?: "") }
        var colorKey by remember(initial) { mutableStateOf(initial?.colorKey ?: "coral") }
        var sortText by remember(initial) { mutableStateOf((initial?.sortOrder ?: (categories.size + 1L)).toString()) }

        AlertDialog(
            onDismissRequest = { showAddCategoryDialog = false; editingCategory = null },
            containerColor = WarmCream,
            shape = RoundedCornerShape(28.dp),
            title = { Text(if (initial == null) "New Category" else "Edit Category") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Category Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp)
                    )
                    OutlinedTextField(
                        value = sortText,
                        onValueChange = { sortText = it },
                        label = { Text("Display Order") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp)
                    )
                    Text("Color Badge", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("coral", "lavender", "orange", "yellow", "teal", "pink").forEach { k ->
                            val (_, accent) = pastelColorForKey(k)
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(accent)
                                    .clickable { colorKey = k },
                                contentAlignment = Alignment.Center
                            ) {
                                if (colorKey == k) Icon(Icons.Rounded.Check, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isBlank()) {
                            viewModel.showToast("Enter a category name")
                            return@Button
                        }
                        viewModel.saveCategory(
                            (initial ?: MenuCategory()).copy(
                                name = name.trim(),
                                colorKey = colorKey,
                                sortOrder = (sortText.toLongOrNull() ?: 1L).coerceIn(0L, 1000L)
                            )
                        )
                        showAddCategoryDialog = false
                        editingCategory = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DarkTeal)
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddCategoryDialog = false; editingCategory = null }) { Text("Cancel") }
            }
        )
    }

    // Guest Menu Preview Sheet
    if (showPreviewModal) {
        ModalBottomSheet(
            onDismissRequest = { showPreviewModal = false },
            containerColor = BackgroundCream,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("${profile?.restaurantName ?: "makeiteasy"} — Guest Menu", style = MaterialTheme.typography.headlineSmall, color = DarkCharcoal)
                menuItems.filter { it.available }.forEach { item ->
                    Surface(shape = RoundedCornerShape(22.dp), color = PureWhite, modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            MenuPhotoBox(item.imageKey, item.name, Modifier.size(60.dp).clip(RoundedCornerShape(16.dp)))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.name, style = MaterialTheme.typography.titleSmall, color = DarkCharcoal)
                                if (item.description.isNotBlank()) Text(item.description, style = MaterialTheme.typography.bodySmall, color = CharcoalMuted, maxLines = 2)
                            }
                            Text(formatCurrency(item.price, cur), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = DarkTeal)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MenuItemEditorSheet(
    initial: MenuItem?,
    categories: List<MenuCategory>,
    inventoryItems: List<InventoryItem>,
    defaultTax: Double,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (MenuItem) -> Unit
) {
    var name by remember(initial) { mutableStateOf(initial?.name ?: "") }
    var description by remember(initial) { mutableStateOf(initial?.description ?: "") }
    var selectedCatId by remember(initial) { mutableStateOf(initial?.categoryId ?: categories.firstOrNull()?.id ?: "general") }
    var selectedCatName by remember(initial) { mutableStateOf(initial?.categoryName ?: categories.firstOrNull()?.name ?: "Food") }
    var priceText by remember(initial) { mutableStateOf(if ((initial?.price ?: 0.0) > 0) initial!!.price.toString() else "") }
    var costText by remember(initial) { mutableStateOf(if ((initial?.cost ?: 0.0) > 0) initial!!.cost.toString() else "") }
    var sku by remember(initial) { mutableStateOf(initial?.sku ?: "") }
    var taxText by remember(initial) { mutableStateOf((initial?.taxRate ?: defaultTax).toString()) }
    var prepTimeText by remember(initial) { mutableStateOf((initial?.prepTimeMinutes ?: 10L).toString()) }
    var popular by remember(initial) { mutableStateOf(initial?.popular ?: false) }
    var available by remember(initial) { mutableStateOf(initial?.available ?: true) }
    var imageKey by remember(initial) { mutableStateOf(initial?.imageKey ?: "main") }
    var variantsText by remember(initial) { mutableStateOf(initial?.variants?.joinToString(", ") ?: "") }
    var addonsText by remember(initial) { mutableStateOf(initial?.addons?.joinToString(", ") ?: "") }
    var linkedInvId by remember(initial) { mutableStateOf(initial?.linkedInventoryId ?: "") }
    var linkedInvQtyText by remember(initial) { mutableStateOf(if ((initial?.linkedInventoryQty ?: 0.0) > 0) initial!!.linkedInventoryQty.toString() else "1") }

    // Zero-permission Android Photo Picker (Google Play compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            imageKey = uri.toString()
        }
    }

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(if (initial == null) "Add Menu Item" else "Edit ${initial.name}", style = MaterialTheme.typography.headlineSmall, color = DarkCharcoal)

            // Photo selector row (Bundled presets + Android Photo Picker)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MenuPhotoBox(imageKey, "Dish photo", Modifier.size(64.dp).clip(RoundedCornerShape(18.dp)))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("main" to "Food", "drink" to "Drink", "dessert" to "Dessert").forEach { (key, label) ->
                            FilterChip(
                                selected = imageKey == key,
                                onClick = { imageKey = key },
                                label = { Text(label) }
                            )
                        }
                    }
                    TextButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pick Photo from Device")
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Item Name *") },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description") },
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (categories.isNotEmpty()) {
                Text("Category", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categories, key = { it.id }) { cat ->
                        FilterChip(
                            selected = selectedCatId == cat.id,
                            onClick = { selectedCatId = cat.id; selectedCatName = cat.name },
                            label = { Text(cat.name) }
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text("Price ($currencySymbol) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = costText,
                    onValueChange = { costText = it },
                    label = { Text("Cost ($currencySymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = sku,
                    onValueChange = { sku = it },
                    label = { Text("SKU") },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = taxText,
                    onValueChange = { taxText = it },
                    label = { Text("Tax %") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.weight(0.8f)
                )
                OutlinedTextField(
                    value = prepTimeText,
                    onValueChange = { prepTimeText = it },
                    label = { Text("Prep (m)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.weight(0.8f)
                )
            }

            OutlinedTextField(
                value = variantsText,
                onValueChange = { variantsText = it },
                label = { Text("Variants (Name|Delta, comma-separated)") },
                placeholder = { Text("Regular|0, Large|60") },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = addonsText,
                onValueChange = { addonsText = it },
                label = { Text("Add-ons (Name|Price, comma-separated)") },
                placeholder = { Text("Extra Cheese|40, Fries|80") },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Optional linked inventory for auto-deduction
            if (inventoryItems.isNotEmpty()) {
                Text("Link Ingredient for Auto-Deduction (Optional)", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = linkedInvId.isBlank(),
                            onClick = { linkedInvId = "" },
                            label = { Text("None") }
                        )
                    }
                    items(inventoryItems, key = { it.id }) { inv ->
                        FilterChip(
                            selected = linkedInvId == inv.id,
                            onClick = { linkedInvId = inv.id },
                            label = { Text("${inv.name} (${inv.unit})") }
                        )
                    }
                }
                if (linkedInvId.isNotBlank()) {
                    OutlinedTextField(
                        value = linkedInvQtyText,
                        onValueChange = { linkedInvQtyText = it },
                        label = { Text("Deduct Qty per Dish") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = popular, onCheckedChange = { popular = it })
                    Text("Mark as Popular")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = available, onCheckedChange = { available = it })
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Available")
                }
            }

            Button(
                onClick = {
                    val parsedVariants = variantsText.split(",").map { it.trim() }.filter { it.isNotBlank() }.take(15)
                    val parsedAddons = addonsText.split(",").map { it.trim() }.filter { it.isNotBlank() }.take(15)
                    onSave(
                        (initial ?: MenuItem()).copy(
                            name = name.trim(),
                            description = description.trim(),
                            categoryId = selectedCatId,
                            categoryName = selectedCatName,
                            price = (priceText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                            cost = (costText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                            sku = sku.trim(),
                            taxRate = (taxText.toDoubleOrNull() ?: defaultTax).coerceIn(0.0, 50.0),
                            prepTimeMinutes = (prepTimeText.toLongOrNull() ?: 10L).coerceIn(0L, 240L),
                            available = available,
                            popular = popular,
                            imageKey = imageKey,
                            variants = parsedVariants,
                            addons = parsedAddons,
                            linkedInventoryId = linkedInvId,
                            linkedInventoryQty = if (linkedInvId.isNotBlank()) (linkedInvQtyText.toDoubleOrNull() ?: 1.0) else 0.0
                        )
                    )
                },
                enabled = name.isNotBlank() && (priceText.toDoubleOrNull() ?: -1.0) >= 0.0,
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CoralPink),
                modifier = Modifier.fillMaxWidth().height(54.dp)
            ) {
                Text("Save Menu Item", style = MaterialTheme.typography.titleMedium, color = PureWhite)
            }
        }
    }
}
