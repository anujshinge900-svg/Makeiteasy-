package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.PosViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun InsightsScreen(
    viewModel: PosViewModel
) {
    val profileUi by viewModel.profileState.collectAsStateWithLifecycle()
    val ordersUi by viewModel.ordersState.collectAsStateWithLifecycle()
    val paymentsUi by viewModel.paymentsState.collectAsStateWithLifecycle()
    val menuItemsUi by viewModel.menuItemsState.collectAsStateWithLifecycle()

    val profile = (profileUi as? UiState.Success)?.data
    val allOrders = (ordersUi as? UiState.Success)?.data.orEmpty()
    val allPayments = (paymentsUi as? UiState.Success)?.data.orEmpty()
    val menuItems = (menuItemsUi as? UiState.Success)?.data.orEmpty()
    val cur = profile?.currencySymbol ?: "₹"

    var selectedRange by remember { mutableStateOf("30D") } // TODAY, YESTERDAY, 7D, 30D, MONTH, ALL
    val rangeLabels = listOf(
        "TODAY" to "Today",
        "YESTERDAY" to "Yesterday",
        "7D" to "Last 7 Days",
        "30D" to "Last 30 Days",
        "MONTH" to "This Month",
        "ALL" to "All Time"
    )

    val (startMillis, endMillis) = remember(selectedRange) {
        val now = Calendar.getInstance()
        val end = now.timeInMillis
        val startCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        when (selectedRange) {
            "TODAY" -> startCal.timeInMillis to end
            "YESTERDAY" -> {
                val endYest = startCal.timeInMillis - 1L
                startCal.add(Calendar.DAY_OF_YEAR, -1)
                startCal.timeInMillis to endYest
            }
            "7D" -> {
                startCal.add(Calendar.DAY_OF_YEAR, -6)
                startCal.timeInMillis to end
            }
            "30D" -> {
                startCal.add(Calendar.DAY_OF_YEAR, -29)
                startCal.timeInMillis to end
            }
            "MONTH" -> {
                startCal.set(Calendar.DAY_OF_MONTH, 1)
                startCal.timeInMillis to end
            }
            else -> 0L to Long.MAX_VALUE
        }
    }

    val filteredOrders = remember(allOrders, startMillis, endMillis) {
        allOrders.filter { o ->
            val t = o.createdAt?.toDate()?.time ?: System.currentTimeMillis()
            o.status != "CANCELLED" && t in startMillis..endMillis
        }
    }
    val filteredPayments = remember(allPayments, startMillis, endMillis) {
        allPayments.filter { p ->
            val t = p.createdAt?.toDate()?.time ?: System.currentTimeMillis()
            t in startMillis..endMillis
        }
    }

    val grossRevenue = remember(filteredOrders) { filteredOrders.sumOf { it.subtotal + it.taxAmount } }
    val discounts = remember(filteredOrders) { filteredOrders.sumOf { it.discountAmount } }
    val refunds = remember(filteredPayments) { filteredPayments.sumOf { it.refundedAmount } }
    val netRevenue = remember(filteredOrders, refunds) { (filteredOrders.sumOf { it.totalAmount } - refunds).coerceAtLeast(0.0) }
    val totalCost = remember(filteredOrders) { filteredOrders.sumOf { it.costTotal } }
    val estProfit = (netRevenue - totalCost).coerceAtLeast(0.0)
    val avgOrder = if (filteredOrders.isNotEmpty()) netRevenue / filteredOrders.size else 0.0

    // Sales & Orders over time buckets
    val dateFmt = remember { SimpleDateFormat("dd MMM", Locale.getDefault()) }
    val salesOverTime = remember(filteredOrders) {
        if (filteredOrders.isEmpty()) emptyList()
        else filteredOrders
            .groupBy { dateFmt.format(it.createdAt?.toDate() ?: java.util.Date()) }
            .entries
            .take(6)
            .map { (day, list) -> day to list.sumOf { it.totalAmount } }
            .reversed()
    }
    val ordersOverTime = remember(filteredOrders) {
        if (filteredOrders.isEmpty()) emptyList()
        else filteredOrders
            .groupBy { dateFmt.format(it.createdAt?.toDate() ?: java.util.Date()) }
            .entries
            .take(6)
            .map { (day, list) -> day to list.size.toDouble() }
            .reversed()
    }

    // Sales by category
    val itemCategoryById = remember(menuItems) { menuItems.associate { it.id to it.categoryName } }
    val salesByCategory = remember(filteredOrders, itemCategoryById) {
        filteredOrders
            .flatMap { it.parsedLineItems() }
            .groupBy { itemCategoryById[it.menuItemId] ?: "Other" }
            .map { (cat, lines) -> cat to lines.sumOf { it.lineTotal } }
            .sortedByDescending { it.second }
    }

    // Payment method breakdown
    val paymentBreakdown = remember(filteredPayments) {
        filteredPayments
            .groupBy { PaymentMethod.fromRaw(it.paymentMethod).label }
            .map { (method, list) -> method to list.sumOf { it.amount } }
            .sortedByDescending { it.second }
    }

    // Top & Slow selling items
    val itemSales = remember(filteredOrders) {
        filteredOrders
            .flatMap { it.parsedLineItems() }
            .groupBy { it.name }
            .map { (name, lines) -> Triple(name, lines.sumOf { it.quantity }, lines.sumOf { it.lineTotal }) }
            .sortedByDescending { it.second }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundCream),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text("Insights & Analytics", style = MaterialTheme.typography.headlineMedium, color = DarkCharcoal)
                Text("Live calculations from your cloud orders & payments", style = MaterialTheme.typography.bodySmall, color = CharcoalMuted)
            }
        }

        // Date Range Filter Pills
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(rangeLabels) { (key, label) ->
                    PastelCategoryChip(
                        label = label,
                        selected = selectedRange == key,
                        pastelBg = WarmCream,
                        accentColor = MutedLavender,
                        onClick = { selectedRange = key }
                    )
                }
            }
        }

        // Hero Net Revenue & Profit Card
        item {
            Surface(
                shape = RoundedCornerShape(30.dp),
                color = DarkTeal,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Net Revenue", style = MaterialTheme.typography.labelLarge, color = SoftYellow)
                    Text(
                        formatCurrency(netRevenue, cur),
                        style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = PureWhite
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Surface(shape = RoundedCornerShape(18.dp), color = PureWhite.copy(alpha = 0.14f), modifier = Modifier.weight(1f)) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("Gross Sales", style = MaterialTheme.typography.labelSmall, color = PureWhite.copy(alpha = 0.78f))
                                Text(formatCurrency(grossRevenue, cur), style = MaterialTheme.typography.titleMedium, color = PureWhite)
                            }
                        }
                        Surface(shape = RoundedCornerShape(18.dp), color = PureWhite.copy(alpha = 0.14f), modifier = Modifier.weight(1f)) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("Est. Profit", style = MaterialTheme.typography.labelSmall, color = PureWhite.copy(alpha = 0.78f))
                                Text(formatCurrency(estProfit, cur), style = MaterialTheme.typography.titleMedium, color = SoftYellow)
                            }
                        }
                    }
                }
            }
        }

        // 2x2 Pastel KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    PastelMetricCard(
                        title = "Orders",
                        value = "${filteredOrders.size}",
                        subtitle = "Completed & active",
                        icon = Icons.Rounded.ReceiptLong,
                        containerColor = SoftPink,
                        iconTint = CoralPink,
                        modifier = Modifier.weight(1f)
                    )
                    PastelMetricCard(
                        title = "Avg Order",
                        value = formatCurrency(avgOrder, cur),
                        subtitle = "Per ticket",
                        icon = Icons.Rounded.TrendingUp,
                        containerColor = SoftButter,
                        iconTint = Color(0xFFB37D00),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    PastelMetricCard(
                        title = "Discounts",
                        value = formatCurrency(discounts, cur),
                        subtitle = "Promos given",
                        icon = Icons.Rounded.LocalOffer,
                        containerColor = SoftLavender,
                        iconTint = Color(0xFF5A52C7),
                        modifier = Modifier.weight(1f)
                    )
                    PastelMetricCard(
                        title = "Refunds",
                        value = formatCurrency(refunds, cur),
                        subtitle = "Recorded returns",
                        icon = Icons.Rounded.Undo,
                        containerColor = SoftPeach,
                        iconTint = Color(0xFFC26408),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Sales Over Time Curved Chart
        item {
            Surface(shape = RoundedCornerShape(28.dp), color = WarmCream, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Sales Over Time", style = MaterialTheme.typography.titleLarge, color = DarkCharcoal)
                    CurvedRevenueChart(points = salesOverTime, lineColor = CoralPink, fillColor = CoralPink.copy(alpha = 0.24f))
                }
            }
        }

        // Orders Over Time Rounded Bar Chart
        item {
            Surface(shape = RoundedCornerShape(28.dp), color = PureWhite, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Orders Volume", style = MaterialTheme.typography.titleLarge, color = DarkCharcoal)
                    RoundedBarChart(bars = ordersOverTime)
                }
            }
        }

        // Sales by Category
        item {
            Surface(shape = RoundedCornerShape(28.dp), color = SoftMint.copy(alpha = 0.55f), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Sales by Category", style = MaterialTheme.typography.titleLarge, color = DarkCharcoal)
                    if (salesByCategory.isEmpty()) {
                        Text("Place orders to see category breakdown.", style = MaterialTheme.typography.bodyMedium, color = CharcoalMuted)
                    } else {
                        val maxCat = salesByCategory.maxOf { it.second }.coerceAtLeast(1.0)
                        val barColors = listOf(CoralPink, MutedLavender, WarmOrange, DeepTeal, SoftYellow)
                        salesByCategory.forEachIndexed { idx, (cat, amount) ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(cat, style = MaterialTheme.typography.titleSmall, color = DarkCharcoal)
                                    Text(formatCurrency(amount, cur), style = MaterialTheme.typography.titleSmall, color = DarkTeal)
                                }
                                LinearProgressIndicator(
                                    progress = { (amount / maxCat).toFloat().coerceIn(0.05f, 1f) },
                                    color = barColors[idx % barColors.size],
                                    trackColor = PureWhite,
                                    modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50))
                                )
                            }
                        }
                    }
                }
            }
        }

        // Payment Method Breakdown
        item {
            Surface(shape = RoundedCornerShape(28.dp), color = SoftLavender.copy(alpha = 0.6f), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Payment Breakdown", style = MaterialTheme.typography.titleLarge, color = DarkCharcoal)
                    if (paymentBreakdown.isEmpty()) {
                        Text("No recorded payments in this period.", style = MaterialTheme.typography.bodyMedium, color = CharcoalMuted)
                    } else {
                        val totalPay = paymentBreakdown.sumOf { it.second }.coerceAtLeast(1.0)
                        val colors = listOf(DarkTeal, CoralPink, WarmOrange, MutedLavender, SoftYellow)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(16.dp)
                                .clip(RoundedCornerShape(50))
                        ) {
                            paymentBreakdown.forEachIndexed { idx, (_, amt) ->
                                val w = (amt / totalPay).toFloat().coerceAtLeast(0.05f)
                                Box(modifier = Modifier.weight(w).fillMaxHeight().background(colors[idx % colors.size]))
                            }
                        }
                        paymentBreakdown.forEachIndexed { idx, (method, amt) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(colors[idx % colors.size]))
                                    Text(method, style = MaterialTheme.typography.bodyMedium, color = DarkCharcoal)
                                }
                                Text(
                                    "${formatCurrency(amt, cur)} (${((amt / totalPay) * 100).toInt()}%)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = DarkCharcoal
                                )
                            }
                        }
                    }
                }
            }
        }

        // Top & Slow-Selling Items
        if (itemSales.isNotEmpty()) {
            item {
                Surface(shape = RoundedCornerShape(28.dp), color = PureWhite, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Top-Selling Dishes", style = MaterialTheme.typography.titleLarge, color = DarkCharcoal)
                        itemSales.take(5).forEach { (name, qty, rev) ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("$name ($qty sold)", style = MaterialTheme.typography.bodyMedium, color = DarkCharcoal)
                                Text(formatCurrency(rev, cur), style = MaterialTheme.typography.titleSmall, color = DeepTeal)
                            }
                        }
                        if (itemSales.size > 3) {
                            HorizontalDivider(color = SubtleOutline, modifier = Modifier.padding(vertical = 4.dp))
                            Text("Slowest-Moving Items", style = MaterialTheme.typography.titleMedium, color = CharcoalMuted)
                            itemSales.takeLast(3).reversed().forEach { (name, qty, rev) ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("$name ($qty sold)", style = MaterialTheme.typography.bodySmall, color = CharcoalMuted)
                                    Text(formatCurrency(rev, cur), style = MaterialTheme.typography.labelMedium, color = CharcoalMuted)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
