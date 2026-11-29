package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
fun PaymentsScreen(
    viewModel: PosViewModel,
    onBack: () -> Unit
) {
    val profileUi by viewModel.profileState.collectAsStateWithLifecycle()
    val paymentsUi by viewModel.paymentsState.collectAsStateWithLifecycle()
    val ordersUi by viewModel.ordersState.collectAsStateWithLifecycle()

    val profile = (profileUi as? UiState.Success)?.data
    val payments = (paymentsUi as? UiState.Success)?.data.orEmpty()
    val orders = (ordersUi as? UiState.Success)?.data.orEmpty()
    val cur = profile?.currencySymbol ?: "₹"

    var searchQuery by remember { mutableStateOf("") }
    var methodFilter by remember { mutableStateOf("ALL") }
    var selectedPayment by remember { mutableStateOf<PaymentRecord?>(null) }
    var refundTarget by remember { mutableStateOf<PaymentRecord?>(null) }
    var receiptOrder by remember { mutableStateOf<PosOrder?>(null) }

    val totalAmt = remember(payments) { payments.sumOf { it.amount } }
    val cashAmt = remember(payments) { payments.filter { it.paymentMethod == "CASH" }.sumOf { it.amount } }
    val upiAmt = remember(payments) { payments.filter { it.paymentMethod == "UPI" }.sumOf { it.amount } }
    val cardAmt = remember(payments) { payments.filter { it.paymentMethod == "CARD" }.sumOf { it.amount } }
    val refundAmt = remember(payments) { payments.sumOf { it.refundedAmount } }

    val filtered = remember(payments, searchQuery, methodFilter) {
        payments.filter { p ->
            val matchQ = searchQuery.isBlank() || p.orderNumber.contains(searchQuery, ignoreCase = true) ||
                p.staffName.contains(searchQuery, ignoreCase = true) || p.id.contains(searchQuery, ignoreCase = true)
            val matchM = methodFilter == "ALL" || p.paymentMethod == methodFilter || (methodFilter == "REFUNDED" && p.refundedAmount > 0.0)
            matchQ && matchM
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundCream)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CircularIconBadge(Icons.AutoMirrored.Rounded.ArrowBack, "Back", PureWhite, onClick = onBack, size = 42.dp)
            Column {
                Text("Payments", style = MaterialTheme.typography.headlineSmall, color = DarkCharcoal)
                Text("${payments.size} ledger transactions", style = MaterialTheme.typography.bodySmall, color = CharcoalMuted)
            }
        }

        // Stats Row
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                PastelMetricCard("Total", formatCurrency(totalAmt, cur), "${payments.size} txns", Icons.Rounded.AccountBalanceWallet, SoftMint, iconTint = DarkTeal, modifier = Modifier.width(156.dp))
            }
            item {
                PastelMetricCard("Cash", formatCurrency(cashAmt, cur), "Drawer", Icons.Rounded.Payments, SoftButter, iconTint = Color(0xFFB37D00), modifier = Modifier.width(142.dp))
            }
            item {
                PastelMetricCard("UPI", formatCurrency(upiAmt, cur), "Digital", Icons.Rounded.QrCode2, SoftLavender, iconTint = Color(0xFF5A52C7), modifier = Modifier.width(142.dp))
            }
            item {
                PastelMetricCard("Card", formatCurrency(cardAmt, cur), "Terminal", Icons.Rounded.CreditCard, SoftPeach, iconTint = Color(0xFFC26408), modifier = Modifier.width(142.dp))
            }
            item {
                PastelMetricCard("Refunds", formatCurrency(refundAmt, cur), "Returned", Icons.Rounded.Undo, SoftPink, iconTint = CoralPinkDark, modifier = Modifier.width(142.dp))
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search order #, payment ID, staff...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = CharcoalMuted) },
            singleLine = true,
            shape = RoundedCornerShape(24.dp),
            colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = PureWhite, unfocusedContainerColor = PureWhite),
            modifier = Modifier.fillMaxWidth()
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("ALL" to "All", "CASH" to "Cash", "UPI" to "UPI", "CARD" to "Card", "SPLIT" to "Split", "REFUNDED" to "Refunds").forEach { (k, lbl) ->
                item { PastelCategoryChip(lbl, methodFilter == k, WarmCream, DarkTeal, { methodFilter = k }) }
            }
        }

        if (filtered.isEmpty()) {
            EmptyPastelCard(
                icon = Icons.Rounded.Payments,
                title = "No payment records yet",
                subtitle = "Completed POS checkouts will automatically log here."
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 120.dp)
            ) {
                items(filtered, key = { it.id }) { pay ->
                    val status = PaymentStatus.fromRaw(pay.status)
                    val badgeBg = when (status) {
                        PaymentStatus.PAID -> SoftMint
                        PaymentStatus.REFUNDED, PaymentStatus.PARTIAL_REFUND -> SoftPink
                        else -> SoftButter
                    }
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = PureWhite,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .clickable { selectedPayment = pay }
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(pay.orderNumber, style = MaterialTheme.typography.titleMedium, color = DarkCharcoal)
                                    Surface(shape = RoundedCornerShape(50), color = badgeBg) {
                                        Text(status.label, style = MaterialTheme.typography.labelSmall, color = DarkCharcoal, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                                    }
                                }
                                Text(
                                    "${PaymentMethod.fromRaw(pay.paymentMethod).label} • ${pay.staffName.ifBlank { "Staff" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CharcoalMuted
                                )
                                Text(formatTimestamp(pay.createdAt), style = MaterialTheme.typography.labelSmall, color = CharcoalMuted)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    formatCurrency(pay.amount, cur),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = DarkTeal
                                )
                                if (pay.refundedAmount > 0.0) {
                                    Text(
                                        "-${formatCurrency(pay.refundedAmount, cur)} refunded",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DangerRed
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Payment Detail Sheet
    selectedPayment?.let { pay ->
        val live = payments.firstOrNull { it.id == pay.id } ?: pay
        val linkedOrder = orders.firstOrNull { it.id == live.orderId }
        ModalBottomSheet(
            onDismissRequest = { selectedPayment = null },
            containerColor = BackgroundCream,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Payment Details", style = MaterialTheme.typography.headlineSmall, color = DarkCharcoal)
                Surface(shape = RoundedCornerShape(24.dp), color = PureWhite, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PayDetailRow("Payment ID", live.id.take(12).uppercase())
                        PayDetailRow("Order #", live.orderNumber)
                        PayDetailRow("Amount", formatCurrency(live.amount, cur))
                        PayDetailRow("Method", PaymentMethod.fromRaw(live.paymentMethod).label)
                        if (live.splitSummary.isNotBlank()) PayDetailRow("Split", live.splitSummary)
                        if (live.cashReceived > 0) PayDetailRow("Cash Received", formatCurrency(live.cashReceived, cur))
                        if (live.changeGiven > 0) PayDetailRow("Change Returned", formatCurrency(live.changeGiven, cur))
                        PayDetailRow("Status", PaymentStatus.fromRaw(live.status).label)
                        if (live.refundedAmount > 0) PayDetailRow("Refunded", formatCurrency(live.refundedAmount, cur))
                        if (live.refundReason.isNotBlank()) PayDetailRow("Refund Note", live.refundReason)
                        PayDetailRow("Recorded By", live.staffName)
                        PayDetailRow("Timestamp", formatTimestamp(live.createdAt))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    if (linkedOrder != null) {
                        FilledTonalButton(
                            onClick = { selectedPayment = null; receiptOrder = linkedOrder },
                            modifier = Modifier.weight(1f).height(50.dp),
                            shape = RoundedCornerShape(22.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(containerColor = SoftMint, contentColor = DarkTeal)
                        ) { Text("View Receipt") }
                    }
                    if (live.status != "REFUNDED") {
                        Button(
                            onClick = { refundTarget = live; selectedPayment = null },
                            modifier = Modifier.weight(1f).height(50.dp),
                            shape = RoundedCornerShape(22.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CoralPink)
                        ) { Text("Record Refund") }
                    }
                }
            }
        }
    }

    // Refund Dialog
    refundTarget?.let { pay ->
        val remaining = (pay.amount - pay.refundedAmount).coerceAtLeast(0.0)
        var amtText by remember { mutableStateOf(remaining.toString()) }
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { refundTarget = null },
            containerColor = WarmCream,
            shape = RoundedCornerShape(28.dp),
            title = { Text("Refund ${pay.orderNumber}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Remaining refundable: ${formatCurrency(remaining, cur)}")
                    OutlinedTextField(
                        value = amtText,
                        onValueChange = { amtText = it },
                        label = { Text("Amount ($cur)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp)
                    )
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Reason") },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = (amtText.toDoubleOrNull() ?: 0.0).coerceIn(0.01, remaining)
                        viewModel.recordRefund(pay, amt, reason.ifBlank { "Manual refund" })
                        refundTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralPink)
                ) { Text("Save Refund") }
            },
            dismissButton = { TextButton(onClick = { refundTarget = null }) { Text("Cancel") } }
        )
    }

    receiptOrder?.let { ord ->
        ReceiptPreviewDialog(order = ord, profile = profile, onDismiss = { receiptOrder = null })
    }
}

@Composable
private fun PayDetailRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = CharcoalMuted)
        Text(value, style = MaterialTheme.typography.titleSmall, color = DarkCharcoal)
    }
}
