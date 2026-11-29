package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.PosViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TablesScreen(
    viewModel: PosViewModel,
    onBack: () -> Unit,
    onOpenPosForTable: (RestaurantTable) -> Unit,
    onOpenOrders: () -> Unit
) {
    val profileUi by viewModel.profileState.collectAsStateWithLifecycle()
    val tablesUi by viewModel.tablesState.collectAsStateWithLifecycle()
    val ordersUi by viewModel.ordersState.collectAsStateWithLifecycle()

    val profile = (profileUi as? UiState.Success)?.data
    val tables = (tablesUi as? UiState.Success)?.data.orEmpty()
    val orders = (ordersUi as? UiState.Success)?.data.orEmpty()
    val cur = profile?.currencySymbol ?: "₹"

    var isFloorView by remember { mutableStateOf(false) }
    var selectedTable by remember { mutableStateOf<RestaurantTable?>(null) }
    var editingTable by remember { mutableStateOf<RestaurantTable?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var moveFromTable by remember { mutableStateOf<RestaurantTable?>(null) }
    var combineSourceTable by remember { mutableStateOf<RestaurantTable?>(null) }
    var splitBillTable by remember { mutableStateOf<RestaurantTable?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundCream)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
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
                    Text("Tables", style = MaterialTheme.typography.headlineSmall, color = DarkCharcoal)
                    Text(
                        "${tables.count { it.status == "AVAILABLE" }} free • ${tables.count { it.status == "OCCUPIED" }} occupied",
                        style = MaterialTheme.typography.bodySmall,
                        color = CharcoalMuted
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalIconButton(
                    onClick = { isFloorView = !isFloorView },
                    colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = WarmCream),
                    modifier = Modifier.testTag("tables_toggle_view_button")
                ) {
                    Icon(
                        imageVector = if (isFloorView) Icons.Rounded.GridView else Icons.Rounded.Map,
                        contentDescription = "Toggle Grid/Floor view",
                        tint = DarkTeal
                    )
                }
                FilledIconButton(
                    onClick = { showAddDialog = true },
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = CoralPink),
                    modifier = Modifier.testTag("tables_add_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add Table", tint = PureWhite)
                }
            }
        }

        // Status Color Legend
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TableStatus.entries.forEach { st ->
                val (bg, _, _) = tableStatusColors(st)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(bg)
                    )
                    Text(st.label, style = MaterialTheme.typography.labelSmall, color = CharcoalMuted)
                }
            }
        }

        if (tables.isEmpty()) {
            EmptyPastelCard(
                icon = Icons.Rounded.TableRestaurant,
                title = "No dining tables yet",
                subtitle = "Add your dining room and patio tables to manage guests, orders, and bills.",
                actionLabel = "Add First Table",
                onAction = { showAddDialog = true }
            )
        } else if (isFloorView) {
            // Interactive Floor Layout Canvas View
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(bottom = 100.dp),
                shape = RoundedCornerShape(30.dp),
                color = PureWhite
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    val maxW = maxWidth
                    val maxH = maxHeight
                    Text(
                        text = "Floor Map • Tap any table to manage",
                        style = MaterialTheme.typography.labelMedium,
                        color = CharcoalMuted,
                        modifier = Modifier.align(Alignment.TopStart)
                    )
                    tables.forEachIndexed { idx, table ->
                        val status = TableStatus.fromRaw(table.status)
                        val (bg, _, textColor) = tableStatusColors(status)
                        val xFraction = table.floorX.toFloat().coerceIn(0.08f, 0.78f)
                        val yFraction = table.floorY.toFloat().coerceIn(0.12f, 0.80f)
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = bg,
                            shadowElevation = 3.dp,
                            modifier = Modifier
                                .offset(x = maxW * xFraction - 16.dp, y = maxH * yFraction)
                                .size(width = 86.dp, height = 74.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .clickable { selectedTable = table }
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(table.tableNumber, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = textColor)
                                Text(
                                    if (table.activeOrderTotal > 0) formatCurrency(table.activeOrderTotal, cur) else "${table.capacity} seats",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = textColor.copy(alpha = 0.9f)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Grid View
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 152.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 120.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(tables, key = { it.id }) { table ->
                    val status = TableStatus.fromRaw(table.status)
                    val (bg, badgeColor, textColor) = tableStatusColors(status)
                    val activeOrder = orders.firstOrNull { it.id == table.activeOrderId }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(28.dp))
                            .clickable { selectedTable = table }
                            .testTag("table_card_${table.tableNumber}"),
                        shape = RoundedCornerShape(28.dp),
                        color = bg
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = table.tableNumber,
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = textColor
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (status == TableStatus.AVAILABLE) SoftMint else PureWhite.copy(alpha = 0.25f)
                                ) {
                                    Text(
                                        text = status.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = badgeColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${table.guestCount}/${table.capacity} guests • ${table.zone}",
                                style = MaterialTheme.typography.bodySmall,
                                color = textColor.copy(alpha = 0.8f)
                            )
                            if (table.activeOrderTotal > 0.0) {
                                Text(
                                    text = formatCurrency(table.activeOrderTotal, cur),
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = textColor
                                )
                            } else {
                                Text(
                                    text = "Tap to seat or order",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = textColor.copy(alpha = 0.65f)
                                )
                            }
                            if (activeOrder != null) {
                                Text(
                                    text = "${activeOrder.orderNumber} • ${formatShortTime(activeOrder.createdAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = textColor.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Table Actions Sheet
    selectedTable?.let { tbl ->
        val live = tables.firstOrNull { it.id == tbl.id } ?: tbl
        val activeOrder = orders.firstOrNull { it.id == live.activeOrderId }
        ModalBottomSheet(
            onDismissRequest = { selectedTable = null },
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
                    Column {
                        Text("Table ${live.tableNumber}", style = MaterialTheme.typography.headlineSmall, color = DarkCharcoal)
                        Text("${live.zone} • Capacity ${live.capacity} guests", style = MaterialTheme.typography.bodySmall, color = CharcoalMuted)
                    }
                    Row {
                        IconButton(onClick = { editingTable = live; selectedTable = null }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit table", tint = DarkTeal)
                        }
                        IconButton(onClick = { viewModel.deleteTable(live.id); selectedTable = null }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete table", tint = DangerRed)
                        }
                    }
                }

                // Quick Status Changer
                Text("Update Status", style = MaterialTheme.typography.titleSmall, color = DarkCharcoal)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    TableStatus.entries.forEach { st ->
                        val isSel = live.status == st.name
                        FilterChip(
                            selected = isSel,
                            onClick = {
                                viewModel.saveTable(
                                    live.copy(
                                        status = st.name,
                                        guestCount = if (st == TableStatus.AVAILABLE || st == TableStatus.CLEANING) 0L else live.guestCount.coerceAtLeast(1L),
                                        activeOrderId = if (st == TableStatus.AVAILABLE) "" else live.activeOrderId,
                                        activeOrderTotal = if (st == TableStatus.AVAILABLE) 0.0 else live.activeOrderTotal
                                    )
                                )
                            },
                            label = { Text(st.label, maxLines = 1) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Primary Table Actions
                Button(
                    onClick = {
                        if (activeOrder != null) {
                            viewModel.loadExistingOrderIntoCart(activeOrder)
                        } else {
                            viewModel.clearCart()
                            viewModel.selectTableForCart(live)
                        }
                        selectedTable = null
                        onOpenPosForTable(live)
                    },
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CoralPink),
                    modifier = Modifier.fillMaxWidth().height(54.dp)
                ) {
                    Icon(Icons.Rounded.PointOfSale, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (activeOrder != null) "Open Table Order in POS" else "Create Order for ${live.tableNumber}")
                }

                if (live.activeOrderId.isNotBlank() && live.activeOrderTotal > 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { moveFromTable = live; selectedTable = null },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(containerColor = SoftLavender, contentColor = DarkCharcoal)
                        ) { Text("Move Order") }

                        FilledTonalButton(
                            onClick = { combineSourceTable = live; selectedTable = null },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(containerColor = SoftPeach, contentColor = DarkCharcoal)
                        ) { Text("Combine") }

                        FilledTonalButton(
                            onClick = { splitBillTable = live; selectedTable = null },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(containerColor = SoftMint, contentColor = DarkTeal)
                        ) { Text("Split Bill") }
                    }
                }
            }
        }
    }

    // Move Order Dialog
    moveFromTable?.let { src ->
        val availableTables = tables.filter { it.id != src.id && it.status == "AVAILABLE" }
        AlertDialog(
            onDismissRequest = { moveFromTable = null },
            containerColor = WarmCream,
            shape = RoundedCornerShape(28.dp),
            title = { Text("Move ${src.tableNumber} Order") },
            text = {
                if (availableTables.isEmpty()) {
                    Text("No available tables right now.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Select destination table:")
                        availableTables.forEach { dest ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = PureWhite,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        viewModel.moveTableOrder(src, dest)
                                        moveFromTable = null
                                    }
                            ) {
                                Text(
                                    "${dest.tableNumber} (${dest.capacity} seats • ${dest.zone})",
                                    modifier = Modifier.padding(14.dp),
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { moveFromTable = null }) { Text("Close") } }
        )
    }

    // Combine Tables Dialog
    combineSourceTable?.let { src ->
        val occupiedTargets = tables.filter { it.id != src.id && it.activeOrderId.isNotBlank() }
        AlertDialog(
            onDismissRequest = { combineSourceTable = null },
            containerColor = WarmCream,
            shape = RoundedCornerShape(28.dp),
            title = { Text("Combine ${src.tableNumber} Into...") },
            text = {
                if (occupiedTargets.isEmpty()) {
                    Text("No other occupied tables with active orders to combine.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        occupiedTargets.forEach { dest ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = PureWhite,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        viewModel.combineTables(src, dest)
                                        combineSourceTable = null
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(dest.tableNumber, style = MaterialTheme.typography.titleSmall)
                                    Text(formatCurrency(dest.activeOrderTotal, cur), style = MaterialTheme.typography.titleSmall, color = DarkTeal)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { combineSourceTable = null }) { Text("Close") } }
        )
    }

    // Split Bill Dialog
    splitBillTable?.let { tbl ->
        var splitWays by remember { mutableIntStateOf(2) }
        val perPerson = tbl.activeOrderTotal / splitWays.coerceAtLeast(1)
        AlertDialog(
            onDismissRequest = { splitBillTable = null },
            containerColor = WarmCream,
            shape = RoundedCornerShape(28.dp),
            title = { Text("Split Bill • ${tbl.tableNumber}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text("Total Bill: ${formatCurrency(tbl.activeOrderTotal, cur)}", style = MaterialTheme.typography.titleMedium)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        FilledIconButton(onClick = { if (splitWays > 2) splitWays-- }) { Icon(Icons.Rounded.Remove, contentDescription = "Fewer") }
                        Text("$splitWays guests", style = MaterialTheme.typography.titleMedium)
                        FilledIconButton(onClick = { if (splitWays < 20) splitWays++ }) { Icon(Icons.Rounded.Add, contentDescription = "More") }
                    }
                    Surface(shape = RoundedCornerShape(20.dp), color = SoftMint, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Per Guest Share", style = MaterialTheme.typography.labelMedium, color = CharcoalMuted)
                            Text(formatCurrency(perPerson, cur), style = MaterialTheme.typography.headlineMedium, color = DarkTeal)
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { splitBillTable = null; onOpenOrders() }, colors = ButtonDefaults.buttonColors(containerColor = DarkTeal)) {
                    Text("Go to Order")
                }
            },
            dismissButton = { TextButton(onClick = { splitBillTable = null }) { Text("Done") } }
        )
    }

    // Add / Edit Table Dialog
    if (showAddDialog || editingTable != null) {
        val initial = editingTable
        var number by remember(initial) { mutableStateOf(initial?.tableNumber ?: "T${tables.size + 1}") }
        var capacityText by remember(initial) { mutableStateOf((initial?.capacity ?: 4L).toString()) }
        var zone by remember(initial) { mutableStateOf(initial?.zone ?: "Main Hall") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false; editingTable = null },
            containerColor = WarmCream,
            shape = RoundedCornerShape(28.dp),
            title = { Text(if (initial == null) "Add Table" else "Edit ${initial.tableNumber}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = number,
                        onValueChange = { number = it },
                        label = { Text("Table Number / Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp)
                    )
                    OutlinedTextField(
                        value = capacityText,
                        onValueChange = { capacityText = it },
                        label = { Text("Seating Capacity") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp)
                    )
                    OutlinedTextField(
                        value = zone,
                        onValueChange = { zone = it },
                        label = { Text("Zone (e.g. Main Hall, Patio)") },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val idx = tables.size
                        val col = idx % 3
                        val row = idx / 3
                        val tableToSave = (initial ?: RestaurantTable(
                            floorX = (0.18 + col * 0.30).coerceIn(0.1, 0.8),
                            floorY = (0.18 + row * 0.24).coerceIn(0.1, 0.8)
                        )).copy(
                            tableNumber = number.trim().ifBlank { "T${tables.size + 1}" },
                            capacity = (capacityText.toLongOrNull() ?: 4L).coerceIn(1L, 50L),
                            zone = zone.trim().ifBlank { "Main Hall" }
                        )
                        viewModel.saveTable(tableToSave)
                        showAddDialog = false
                        editingTable = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralPink)
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false; editingTable = null }) { Text("Cancel") }
            }
        )
    }
}
