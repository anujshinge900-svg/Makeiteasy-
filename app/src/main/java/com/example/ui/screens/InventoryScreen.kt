package com.example.ui.screens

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.PosViewModel
import kotlin.math.max

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryScreen(
    viewModel: PosViewModel,
    onBack: () -> Unit
) {
    val profileUi by viewModel.profileState.collectAsStateWithLifecycle()
    val inventoryUi by viewModel.inventoryState.collectAsStateWithLifecycle()
    val movementsUi by viewModel.movementsState.collectAsStateWithLifecycle()

    val profile = (profileUi as? UiState.Success)?.data
    val items = (inventoryUi as? UiState.Success)?.data.orEmpty()
    val movements = (movementsUi as? UiState.Success)?.data.orEmpty()
    val cur = profile?.currencySymbol ?: "₹"

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Stock, 1 = History
    var filterMode by remember { mutableStateOf("ALL") } // ALL, LOW, OUT
    var searchQuery by remember { mutableStateOf("") }
    var showAddSheet by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<InventoryItem?>(null) }
    var adjustingItem by remember { mutableStateOf<InventoryItem?>(null) }
    var showStocktakeSheet by remember { mutableStateOf(false) }

    val lowCount = remember(items) { items.count { it.quantity > 0.0 && it.quantity <= it.minStock } }
    val outCount = remember(items) { items.count { it.quantity <= 0.0 } }
    val stockValue = remember(items) { items.sumOf { it.quantity * it.unitCost } }

    val filtered = remember(items, filterMode, searchQuery) {
        items.filter { inv ->
            val matchQ = searchQuery.isBlank() || inv.name.contains(searchQuery, ignoreCase = true) ||
                inv.category.contains(searchQuery, ignoreCase = true) || inv.supplier.contains(searchQuery, ignoreCase = true)
            val matchF = when (filterMode) {
                "LOW" -> inv.quantity > 0.0 && inv.quantity <= inv.minStock
                "OUT" -> inv.quantity <= 0.0
                else -> true
            }
            matchQ && matchF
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
                    CircularIconBadge(Icons.AutoMirrored.Rounded.ArrowBack, "Back", PureWhite, onClick = onBack, size = 42.dp)
                    Column {
                        Text("Inventory", style = MaterialTheme.typography.headlineSmall, color = DarkCharcoal)
                        Text("${items.size} tracked supplies", style = MaterialTheme.typography.bodySmall, color = CharcoalMuted)
                    }
                }
                Button(
                    onClick = { showStocktakeSheet = true },
                    enabled = items.isNotEmpty(),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = DarkTeal),
                    modifier = Modifier.testTag("inventory_stocktake_button")
                ) {
                    Icon(Icons.Rounded.FactCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Stocktake")
                }
            }

            // Metrics Strip
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                PastelMetricCard(
                    title = "Total Value",
                    value = formatCurrency(stockValue, cur),
                    subtitle = "${items.size} SKUs",
                    icon = Icons.Rounded.Inventory2,
                    containerColor = SoftMint,
                    iconTint = DarkTeal,
                    modifier = Modifier.weight(1.2f)
                )
                PastelMetricCard(
                    title = "Alerts",
                    value = "${lowCount + outCount}",
                    subtitle = "$lowCount low • $outCount out",
                    icon = Icons.Rounded.WarningAmber,
                    containerColor = if (outCount > 0) SoftPink else SoftButter,
                    iconTint = if (outCount > 0) DangerRed else WarmOrange,
                    modifier = Modifier.weight(1f)
                )
            }

            // Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(WarmCream)
                    .padding(4.dp)
            ) {
                listOf("Stock Items", "History (${movements.size})").forEachIndexed { idx, label ->
                    val sel = selectedTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (sel) DarkTeal else Color.Transparent)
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
                    placeholder = { Text("Search ingredient, category, supplier...") },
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
                    listOf("ALL" to "All (${items.size})", "LOW" to "Low ($lowCount)", "OUT" to "Out ($outCount)").forEach { (key, label) ->
                        item {
                            PastelCategoryChip(label, filterMode == key, WarmCream, CoralPink, { filterMode = key })
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    EmptyPastelCard(
                        icon = Icons.Rounded.Inventory2,
                        title = "No inventory items",
                        subtitle = "Add ingredients and supplies to track stock levels, alerts, and auto-deduction.",
                        actionLabel = "Add Stock Item",
                        onAction = { showAddSheet = true }
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 140.dp)
                    ) {
                        items(filtered, key = { it.id }) { inv ->
                            val statusColor = when (inv.stockStatus) {
                                "OUT" -> DangerRed
                                "LOW" -> WarmOrange
                                else -> DeepTeal
                            }
                            val cardBg = when (inv.stockStatus) {
                                "OUT" -> SoftDanger.copy(alpha = 0.55f)
                                "LOW" -> SoftPeach.copy(alpha = 0.65f)
                                else -> PureWhite
                            }
                            val progress = if (inv.minStock > 0.0) (inv.quantity / (inv.minStock * 2.5)).toFloat().coerceIn(0f, 1f) else 1f

                            Surface(
                                shape = RoundedCornerShape(26.dp),
                                color = cardBg,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(inv.name, style = MaterialTheme.typography.titleMedium, color = DarkCharcoal)
                                            Text(
                                                "${inv.category}" + if (inv.supplier.isNotBlank()) " • ${inv.supplier}" else "",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = CharcoalMuted
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                "${inv.quantity} ${inv.unit}",
                                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                                color = statusColor
                                            )
                                            Text(
                                                "${formatCurrency(inv.unitCost, cur)}/${inv.unit}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = CharcoalMuted
                                            )
                                        }
                                    }

                                    // Rounded Stock-Level Bar
                                    LinearProgressIndicator(
                                        progress = { progress },
                                        color = statusColor,
                                        trackColor = PureWhite.copy(alpha = 0.8f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(50))
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "Min: ${inv.minStock} ${inv.unit}" + if (inv.expiryDate.isNotBlank()) " • Exp: ${inv.expiryDate}" else "",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CharcoalMuted
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            IconButton(
                                                onClick = { viewModel.adjustStock(inv, max(0.0, inv.quantity - 1.0), "REDUCE", "Quick reduce") },
                                                modifier = Modifier.size(34.dp).clip(CircleShape).background(SoftPink)
                                            ) { Icon(Icons.Rounded.Remove, contentDescription = "Reduce stock", tint = DarkCharcoal, modifier = Modifier.size(16.dp)) }
                                            IconButton(
                                                onClick = { viewModel.adjustStock(inv, inv.quantity + 1.0, "ADD", "Quick restock") },
                                                modifier = Modifier.size(34.dp).clip(CircleShape).background(DarkTeal)
                                            ) { Icon(Icons.Rounded.Add, contentDescription = "Add stock", tint = PureWhite, modifier = Modifier.size(16.dp)) }
                                            IconButton(
                                                onClick = { adjustingItem = inv },
                                                modifier = Modifier.size(34.dp).clip(CircleShape).background(SoftLavender)
                                            ) { Icon(Icons.Rounded.Tune, contentDescription = "Adjust stock", tint = DarkCharcoal, modifier = Modifier.size(16.dp)) }
                                            IconButton(
                                                onClick = { editingItem = inv },
                                                modifier = Modifier.size(34.dp).clip(CircleShape).background(WarmCream)
                                            ) { Icon(Icons.Rounded.Edit, contentDescription = "Edit item", tint = DarkCharcoal, modifier = Modifier.size(16.dp)) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Movements History
                if (movements.isEmpty()) {
                    EmptyPastelCard(
                        icon = Icons.Rounded.History,
                        title = "No stock movements yet",
                        subtitle = "Restocks, adjustments, stocktakes, and order deductions appear here."
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 140.dp)
                    ) {
                        items(movements, key = { it.id }) { mv ->
                            val isPos = mv.delta >= 0
                            Surface(shape = RoundedCornerShape(22.dp), color = PureWhite, modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(mv.itemName, style = MaterialTheme.typography.titleSmall, color = DarkCharcoal)
                                        Text(
                                            "${mv.movementType} • ${mv.reason.ifBlank { "Adjustment" }}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CharcoalMuted
                                        )
                                        Text(formatTimestamp(mv.createdAt), style = MaterialTheme.typography.labelSmall, color = CharcoalMuted)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = if (isPos) "+${mv.delta}" else "${mv.delta}",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (isPos) DeepTeal else CoralPinkDark
                                        )
                                        Text("Now: ${mv.resultingQty}", style = MaterialTheme.typography.labelSmall, color = CharcoalMuted)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddSheet = true },
            containerColor = CoralPink,
            contentColor = PureWhite,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 104.dp)
                .testTag("inventory_fab_add")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Add inventory item")
        }
    }

    // Add / Edit Inventory Item Sheet
    if (showAddSheet || editingItem != null) {
        val initial = editingItem
        var name by remember(initial) { mutableStateOf(initial?.name ?: "") }
        var category by remember(initial) { mutableStateOf(initial?.category ?: "Kitchen") }
        var sku by remember(initial) { mutableStateOf(initial?.sku ?: "") }
        var qtyText by remember(initial) { mutableStateOf((initial?.quantity ?: 10.0).toString()) }
        var unit by remember(initial) { mutableStateOf(initial?.unit ?: "kg") }
        var costText by remember(initial) { mutableStateOf((initial?.unitCost ?: 0.0).toString()) }
        var supplier by remember(initial) { mutableStateOf(initial?.supplier ?: "") }
        var minStockText by remember(initial) { mutableStateOf((initial?.minStock ?: 5.0).toString()) }
        var expiry by remember(initial) { mutableStateOf(initial?.expiryDate ?: "") }

        ModalBottomSheet(
            onDismissRequest = { showAddSheet = false; editingItem = null },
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
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (initial == null) "Add Inventory Item" else "Edit ${initial.name}", style = MaterialTheme.typography.headlineSmall)
                    if (initial != null) {
                        IconButton(onClick = { viewModel.deleteInventoryItem(initial.id); editingItem = null }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = DangerRed)
                        }
                    }
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Item Name *") }, singleLine = true, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true, shape = RoundedCornerShape(18.dp), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = sku, onValueChange = { sku = it }, label = { Text("SKU") }, singleLine = true, shape = RoundedCornerShape(18.dp), modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = qtyText, onValueChange = { qtyText = it }, label = { Text("Quantity") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, shape = RoundedCornerShape(18.dp), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("Unit (kg, L, pcs)") }, singleLine = true, shape = RoundedCornerShape(18.dp), modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = costText, onValueChange = { costText = it }, label = { Text("Unit Cost ($cur)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, shape = RoundedCornerShape(18.dp), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = minStockText, onValueChange = { minStockText = it }, label = { Text("Min Alert") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, shape = RoundedCornerShape(18.dp), modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = supplier, onValueChange = { supplier = it }, label = { Text("Supplier") }, singleLine = true, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = expiry, onValueChange = { expiry = it }, label = { Text("Expiry Date (Optional, YYYY-MM-DD)") }, singleLine = true, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth())

                Button(
                    onClick = {
                        viewModel.saveInventoryItem(
                            (initial ?: InventoryItem()).copy(
                                name = name.trim(),
                                category = category.trim().ifBlank { "General" },
                                sku = sku.trim(),
                                quantity = (qtyText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                                unit = unit.trim().ifBlank { "pcs" },
                                unitCost = (costText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                                supplier = supplier.trim(),
                                minStock = (minStockText.toDoubleOrNull() ?: 5.0).coerceAtLeast(0.0),
                                expiryDate = expiry.trim()
                            )
                        )
                        showAddSheet = false
                        editingItem = null
                    },
                    enabled = name.isNotBlank(),
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CoralPink),
                    modifier = Modifier.fillMaxWidth().height(54.dp)
                ) { Text("Save Stock Item") }
            }
        }
    }

    // Precision Stock Adjustment Dialog
    adjustingItem?.let { inv ->
        var targetQtyText by remember(inv) { mutableStateOf(inv.quantity.toString()) }
        var reason by remember { mutableStateOf("") }
        var moveType by remember { mutableStateOf("ADJUSTMENT") }
        AlertDialog(
            onDismissRequest = { adjustingItem = null },
            containerColor = WarmCream,
            shape = RoundedCornerShape(28.dp),
            title = { Text("Adjust ${inv.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Current: ${inv.quantity} ${inv.unit}", style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("ADD" to "Restock", "REDUCE" to "Waste/Use", "ADJUSTMENT" to "Set Exact").forEach { (k, lbl) ->
                            FilterChip(selected = moveType == k, onClick = { moveType = k }, label = { Text(lbl) })
                        }
                    }
                    OutlinedTextField(
                        value = targetQtyText,
                        onValueChange = { targetQtyText = it },
                        label = { Text(if (moveType == "ADJUSTMENT") "New Total (${inv.unit})" else "Amount (${inv.unit})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp)
                    )
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Reason") },
                        placeholder = { Text("e.g. Supplier delivery, spoilage") },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val v = targetQtyText.toDoubleOrNull() ?: 0.0
                        val newTotal = when (moveType) {
                            "ADD" -> inv.quantity + v
                            "REDUCE" -> max(0.0, inv.quantity - v)
                            else -> max(0.0, v)
                        }
                        viewModel.adjustStock(inv, newTotal, moveType, reason.ifBlank { moveType })
                        adjustingItem = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DarkTeal)
                ) { Text("Update Stock") }
            },
            dismissButton = { TextButton(onClick = { adjustingItem = null }) { Text("Cancel") } }
        )
    }

    // Guided Stocktake Workflow Sheet
    if (showStocktakeSheet) {
        val countedMap = remember(items) {
            mutableStateMapOf<String, String>().apply {
                items.forEach { put(it.id, it.quantity.toString()) }
            }
        }
        var stocktakeReason by remember { mutableStateOf("Weekly physical count") }

        ModalBottomSheet(
            onDismissRequest = { showStocktakeSheet = false },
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
                Text("Stocktake Count & Variance", style = MaterialTheme.typography.headlineSmall, color = DarkCharcoal)
                Text("Enter physical counted quantities below. Variances are automatically logged.", style = MaterialTheme.typography.bodySmall, color = CharcoalMuted)

                items.forEach { inv ->
                    val raw = countedMap[inv.id] ?: inv.quantity.toString()
                    val counted = raw.toDoubleOrNull() ?: inv.quantity
                    val variance = counted - inv.quantity
                    Surface(shape = RoundedCornerShape(22.dp), color = PureWhite, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(inv.name, style = MaterialTheme.typography.titleSmall, color = DarkCharcoal)
                                Text("System: ${inv.quantity} ${inv.unit}", style = MaterialTheme.typography.labelSmall, color = CharcoalMuted)
                                if (variance != 0.0) {
                                    Text(
                                        text = "Variance: ${if (variance > 0) "+$variance" else "$variance"} ${inv.unit}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (variance > 0) DeepTeal else CoralPinkDark
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = raw,
                                onValueChange = { countedMap[inv.id] = it },
                                label = { Text("Count") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.width(108.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = stocktakeReason,
                    onValueChange = { stocktakeReason = it },
                    label = { Text("Stocktake Reason / Notes") },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        val finalCounts = countedMap.mapValues { (id, txt) ->
                            val fallback = items.firstOrNull { it.id == id }?.quantity ?: 0.0
                            (txt.toDoubleOrNull() ?: fallback).coerceAtLeast(0.0)
                        }
                        viewModel.commitStocktake(finalCounts, stocktakeReason)
                        showStocktakeSheet = false
                    },
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DarkTeal),
                    modifier = Modifier.fillMaxWidth().height(54.dp)
                ) {
                    Text("Confirm & Save Stocktake", color = PureWhite)
                }
            }
        }
    }
}
