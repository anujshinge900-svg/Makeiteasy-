package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
fun OrdersScreen(
    viewModel: PosViewModel,
    onEditOrderInPos: () -> Unit
) {
    val profileUi by viewModel.profileState.collectAsStateWithLifecycle()
    val ordersUi by viewModel.ordersState.collectAsStateWithLifecycle()
    val paymentsUi by viewModel.paymentsState.collectAsStateWithLifecycle()

    val profile = (profileUi as? UiState.Success)?.data
    val orders = (ordersUi as? UiState.Success)?.data.orEmpty()
    val payments = (paymentsUi as? UiState.Success)?.data.orEmpty()
    val cur = profile?.currencySymbol ?: "₹"

    var selectedStatus by remember { mutableStateOf("ALL") }
    var selectedType by remember { mutableStateOf("ALL") }
    var searchQuery by remember { mutableStateOf("") }
    var detailOrder by remember { mutableStateOf<PosOrder?>(null) }
    var receiptOrder by remember { mutableStateOf<PosOrder?>(null) }
    var payDialogOrder by remember { mutableStateOf<PosOrder?>(null) }
    var refundDialogOrder by remember { mutableStateOf<PosOrder?>(null) }
    var cancelConfirmOrder by remember { mutableStateOf<PosOrder?>(null) }

    val filteredOrders = remember(orders, selectedStatus, selectedType, searchQuery) {
        orders.filter { o ->
            val matchStatus = selectedStatus == "ALL" || o.status.equals(selectedStatus, ignoreCase = true)
            val matchType = selectedType == "ALL" || o.orderType.equals(selectedType, ignoreCase = true)
            val matchQuery = searchQuery.isBlank() ||
                o.orderNumber.contains(searchQuery, ignoreCase = true) ||
                o.tableName.contains(searchQuery, ignoreCase = true) ||
                o.customerName.contains(searchQuery, ignoreCase = true) ||
                o.itemsSummary.contains(searchQuery, ignoreCase = true)
            matchStatus && matchType && matchQuery
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundCream)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Orders", style = MaterialTheme.typography.headlineMedium, color = DarkCharcoal)
                Text("${filteredOrders.size} orders shown", style = MaterialTheme.typography.bodySmall, color = CharcoalMuted)
            }
            Button(
                onClick = {
                    viewModel.clearCart()
                    onEditOrderInPos()
                },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = CoralPink),
                modifier = Modifier.testTag("orders_new_order_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("New Order")
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search order #, table, guest, item...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = CharcoalMuted) },
            singleLine = true,
            shape = RoundedCornerShape(24.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = PureWhite,
                unfocusedContainerColor = PureWhite,
                focusedBorderColor = DarkTeal,
                unfocusedBorderColor = SubtleOutline
            ),
            modifier = Modifier.fillMaxWidth().testTag("orders_search_input")
        )

        // Status filter chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val statuses = listOf("ALL" to "All") + OrderStatus.entries.map { it.name to it.label }
            items(statuses) { (key, label) ->
                PastelCategoryChip(
                    label = label,
                    selected = selectedStatus == key,
                    pastelBg = WarmCream,
                    accentColor = CoralPink,
                    onClick = { selectedStatus = key }
                )
            }
        }

        // Order Type filter chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val types = listOf("ALL" to "All Types") + OrderType.entries.map { it.name to it.label }
            items(types) { (key, label) ->
                FilterChip(
                    selected = selectedType == key,
                    onClick = { selectedType = key },
                    label = { Text(label) },
                    shape = RoundedCornerShape(50),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SoftMint,
                        selectedLabelColor = DarkTeal
                    )
                )
            }
        }

        if (filteredOrders.isEmpty()) {
            EmptyPastelCard(
                icon = Icons.Rounded.ReceiptLong,
                title = "No orders found",
                subtitle = "Create an order in POS or adjust your status/type filters.",
                actionLabel = "Go to POS",
                onAction = onEditOrderInPos
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 120.dp)
            ) {
                items(filteredOrders, key = { it.id }) { order ->
                    val status = OrderStatus.fromRaw(order.status)
                    val (badgeBg, badgeText) = orderStatusColors(status)
                    val cardBg = when (status) {
                        OrderStatus.ACTIVE -> SoftLavender.copy(alpha = 0.55f)
                        OrderStatus.PREPARING -> SoftPeach.copy(alpha = 0.6f)
                        OrderStatus.READY -> SoftMint.copy(alpha = 0.65f)
                        OrderStatus.COMPLETED -> PureWhite
                        OrderStatus.CANCELLED -> SoftDanger.copy(alpha = 0.45f)
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(26.dp))
                            .clickable { detailOrder = order }
                            .testTag("order_card_${order.orderNumber}"),
                        shape = RoundedCornerShape(26.dp),
                        color = cardBg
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(order.orderNumber, style = MaterialTheme.typography.titleLarge, color = DarkCharcoal)
                                    Surface(shape = RoundedCornerShape(50), color = badgeBg) {
                                        Text(
                                            status.label,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = badgeText,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Text(
                                    formatCurrency(order.totalAmount, cur),
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = DarkTeal
                                )
                            }

                            Text(
                                text = order.itemsSummary.ifBlank { "Order items" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = DarkCharcoal.copy(alpha = 0.85f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = buildString {
                                        append(OrderType.fromRaw(order.orderType).label)
                                        if (order.tableName.isNotBlank()) append(" • ${order.tableName}")
                                        if (order.customerName.isNotBlank()) append(" • ${order.customerName}")
                                        append(" • ${formatShortTime(order.createdAt)}")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CharcoalMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (order.paymentStatus == "PAID") SoftMint else SoftButter
                                ) {
                                    Text(
                                        text = PaymentStatus.fromRaw(order.paymentStatus).label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DarkCharcoal,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Order Detail Bottom Sheet
    detailOrder?.let { selected ->
        val liveOrder = orders.firstOrNull { it.id == selected.id } ?: selected
        val status = OrderStatus.fromRaw(liveOrder.status)
        val linkedPayment = payments.firstOrNull { it.orderId == liveOrder.id }

        ModalBottomSheet(
            onDismissRequest = { detailOrder = null },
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
                        Text(liveOrder.orderNumber, style = MaterialTheme.typography.headlineSmall, color = DarkCharcoal)
                        Text(
                            "${OrderType.fromRaw(liveOrder.orderType).label}" +
                                (if (liveOrder.tableName.isNotBlank()) " • ${liveOrder.tableName}" else "") +
                                " • ${formatTimestamp(liveOrder.createdAt)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = CharcoalMuted
                        )
                    }
                    Surface(shape = RoundedCornerShape(50), color = orderStatusColors(status).first) {
                        Text(
                            status.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = orderStatusColors(status).second,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                // Items Card
                Surface(shape = RoundedCornerShape(24.dp), color = PureWhite, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Items", style = MaterialTheme.typography.titleSmall, color = DarkCharcoal)
                        liveOrder.parsedLineItems().forEach { line ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${line.quantity}x ${line.name}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = DarkCharcoal)
                                    if (line.variant.isNotBlank() || line.addons.isNotBlank()) {
                                        Text(
                                            listOf(line.variant, line.addons).filter { it.isNotBlank() }.joinToString(" • "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CharcoalMuted
                                        )
                                    }
                                    if (line.notes.isNotBlank()) {
                                        Text("Note: ${line.notes}", style = MaterialTheme.typography.labelSmall, color = DeepTeal)
                                    }
                                }
                                Text(formatCurrency(line.lineTotal, cur), style = MaterialTheme.typography.titleSmall, color = DarkCharcoal)
                            }
                        }
                        HorizontalDivider(color = SubtleOutline)
                        OrderDetailTotalRow("Subtotal", formatCurrency(liveOrder.subtotal, cur))
                        if (liveOrder.discountAmount > 0) OrderDetailTotalRow("Discount", "-${formatCurrency(liveOrder.discountAmount, cur)}")
                        OrderDetailTotalRow("Tax", formatCurrency(liveOrder.taxAmount, cur))
                        OrderDetailTotalRow("Total", formatCurrency(liveOrder.totalAmount, cur), bold = true)
                        OrderDetailTotalRow(
                            "Payment",
                            "${PaymentStatus.fromRaw(liveOrder.paymentStatus).label} (${PaymentMethod.fromRaw(liveOrder.paymentMethod).label})"
                        )
                        if (liveOrder.staffName.isNotBlank()) OrderDetailTotalRow("Staff", liveOrder.staffName)
                    }
                }

                // Kitchen Status Progression Buttons (only when not terminal)
                if (status != OrderStatus.CANCELLED && status != OrderStatus.COMPLETED) {
                    Text("Update Kitchen Status", style = MaterialTheme.typography.titleSmall, color = DarkCharcoal)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(OrderStatus.PREPARING, OrderStatus.READY, OrderStatus.COMPLETED).forEach { nextStatus ->
                            FilledTonalButton(
                                onClick = { viewModel.updateOrderStatus(liveOrder, nextStatus) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(18.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = if (status == nextStatus) DarkTeal else WarmCream,
                                    contentColor = if (status == nextStatus) PureWhite else DarkCharcoal
                                ),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp)
                            ) {
                                Text(nextStatus.label, maxLines = 1, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }

                // Primary Actions Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (liveOrder.paymentStatus == "UNPAID" && status != OrderStatus.CANCELLED) {
                        Button(
                            onClick = { payDialogOrder = liveOrder },
                            modifier = Modifier.weight(1f).height(50.dp),
                            shape = RoundedCornerShape(22.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CoralPink)
                        ) {
                            Text("Mark Paid")
                        }
                    }
                    if (status != OrderStatus.COMPLETED && status != OrderStatus.CANCELLED) {
                        FilledTonalButton(
                            onClick = {
                                viewModel.loadExistingOrderIntoCart(liveOrder)
                                detailOrder = null
                                onEditOrderInPos()
                            },
                            modifier = Modifier.weight(1f).height(50.dp),
                            shape = RoundedCornerShape(22.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(containerColor = SoftLavender, contentColor = DarkCharcoal)
                        ) {
                            Text("Edit / Add Items")
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            detailOrder = null
                            receiptOrder = liveOrder
                        },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(22.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(containerColor = SoftMint, contentColor = DarkTeal)
                    ) {
                        Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Receipt")
                    }
                    if (linkedPayment != null && linkedPayment.status != "REFUNDED") {
                        FilledTonalButton(
                            onClick = { refundDialogOrder = liveOrder },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(22.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(containerColor = SoftPeach, contentColor = DarkCharcoal)
                        ) {
                            Text("Refund")
                        }
                    }
                    if (status != OrderStatus.COMPLETED && status != OrderStatus.CANCELLED) {
                        FilledTonalButton(
                            onClick = { cancelConfirmOrder = liveOrder },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(22.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(containerColor = SoftDanger, contentColor = DangerRed)
                        ) {
                            Text("Cancel")
                        }
                    }
                }
            }
        }
    }

    // Mark Paid Dialog
    payDialogOrder?.let { ord ->
        var chosenMethod by remember { mutableStateOf(PaymentMethod.CASH) }
        var cashText by remember { mutableStateOf(ord.totalAmount.toString()) }
        AlertDialog(
            onDismissRequest = { payDialogOrder = null },
            containerColor = WarmCream,
            shape = RoundedCornerShape(28.dp),
            title = { Text("Mark ${ord.orderNumber} Paid") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Total Due: ${formatCurrency(ord.totalAmount, cur)}", style = MaterialTheme.typography.titleMedium, color = DarkTeal)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(PaymentMethod.CASH, PaymentMethod.UPI, PaymentMethod.CARD).forEach { m ->
                            FilterChip(
                                selected = chosenMethod == m,
                                onClick = { chosenMethod = m },
                                label = { Text(m.label) }
                            )
                        }
                    }
                    if (chosenMethod == PaymentMethod.CASH) {
                        OutlinedTextField(
                            value = cashText,
                            onValueChange = { cashText = it },
                            label = { Text("Cash Received ($cur)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(18.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.markOrderPaid(ord, chosenMethod, cashText.toDoubleOrNull() ?: ord.totalAmount)
                        payDialogOrder = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DarkTeal)
                ) { Text("Confirm Paid") }
            },
            dismissButton = {
                TextButton(onClick = { payDialogOrder = null }) { Text("Cancel") }
            }
        )
    }

    // Refund Dialog
    refundDialogOrder?.let { ord ->
        val payment = payments.firstOrNull { it.orderId == ord.id }
        if (payment != null) {
            val remaining = (payment.amount - payment.refundedAmount).coerceAtLeast(0.0)
            var amountText by remember { mutableStateOf(remaining.toString()) }
            var reason by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { refundDialogOrder = null },
                containerColor = WarmCream,
                shape = RoundedCornerShape(28.dp),
                title = { Text("Record Refund") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Refundable balance: ${formatCurrency(remaining, cur)}", style = MaterialTheme.typography.bodyMedium)
                        OutlinedTextField(
                            value = amountText,
                            onValueChange = { amountText = it },
                            label = { Text("Refund Amount ($cur)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(18.dp)
                        )
                        OutlinedTextField(
                            value = reason,
                            onValueChange = { reason = it },
                            label = { Text("Reason") },
                            placeholder = { Text("e.g. Wrong dish, guest cancelled") },
                            shape = RoundedCornerShape(18.dp)
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val amt = (amountText.toDoubleOrNull() ?: 0.0).coerceIn(0.01, remaining)
                            viewModel.recordRefund(payment, amt, reason.ifBlank { "Authorized refund" })
                            refundDialogOrder = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CoralPink)
                    ) { Text("Record Refund") }
                },
                dismissButton = {
                    TextButton(onClick = { refundDialogOrder = null }) { Text("Close") }
                }
            )
        }
    }

    // Cancel Confirmation
    cancelConfirmOrder?.let { ord ->
        AlertDialog(
            onDismissRequest = { cancelConfirmOrder = null },
            containerColor = WarmCream,
            shape = RoundedCornerShape(28.dp),
            title = { Text("Cancel ${ord.orderNumber}?") },
            text = { Text("Cancelling an order is permanent and frees its linked table.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateOrderStatus(ord, OrderStatus.CANCELLED)
                        cancelConfirmOrder = null
                        detailOrder = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                ) { Text("Cancel Order") }
            },
            dismissButton = {
                TextButton(onClick = { cancelConfirmOrder = null }) { Text("Keep") }
            }
        )
    }

    receiptOrder?.let { ord ->
        ReceiptPreviewDialog(order = ord, profile = profile, onDismiss = { receiptOrder = null })
    }
}

@Composable
private fun OrderDetailTotalRow(label: String, value: String, bold: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium, color = if (bold) DarkCharcoal else CharcoalMuted)
        Text(value, style = if (bold) MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold) else MaterialTheme.typography.bodyMedium, color = if (bold) DarkTeal else DarkCharcoal)
    }
}
