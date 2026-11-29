package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.PosViewModel
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: PosViewModel,
    onNavigate: (String) -> Unit
) {
    val profileUi by viewModel.profileState.collectAsStateWithLifecycle()
    val ordersUi by viewModel.ordersState.collectAsStateWithLifecycle()
    val tablesUi by viewModel.tablesState.collectAsStateWithLifecycle()
    val inventoryUi by viewModel.inventoryState.collectAsStateWithLifecycle()
    val shiftsUi by viewModel.shiftsState.collectAsStateWithLifecycle()

    val profile = (profileUi as? UiState.Success)?.data
    val orders = (ordersUi as? UiState.Success)?.data.orEmpty()
    val tables = (tablesUi as? UiState.Success)?.data.orEmpty()
    val inventory = (inventoryUi as? UiState.Success)?.data.orEmpty()
    val shifts = (shiftsUi as? UiState.Success)?.data.orEmpty()

    val cur = profile?.currencySymbol ?: "₹"
    val activeShift = shifts.firstOrNull { it.status == "OPEN" }
    val role = StaffRole.fromRaw(profile?.activeRole ?: "OWNER")

    // Today's metrics
    val startOfTodayMillis = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    val todayOrders = remember(orders, startOfTodayMillis) {
        orders.filter { (it.createdAt?.toDate()?.time ?: System.currentTimeMillis()) >= startOfTodayMillis }
    }
    val validTodayOrders = remember(todayOrders) {
        todayOrders.filter { it.status != "CANCELLED" }
    }
    val todaySales = remember(validTodayOrders) { validTodayOrders.sumOf { it.totalAmount } }
    val avgOrderValue = if (validTodayOrders.isNotEmpty()) todaySales / validTodayOrders.size else 0.0
    val occupiedTables = remember(tables) { tables.count { it.status == "OCCUPIED" } }
    val pendingOrders = remember(orders) { orders.count { it.status in listOf("ACTIVE", "PREPARING", "READY") } }
    val lowStockItems = remember(inventory) { inventory.filter { it.quantity <= it.minStock } }

    // Top-selling items across all non-cancelled orders
    val topItems = remember(orders) {
        orders.filter { it.status != "CANCELLED" }
            .flatMap { it.parsedLineItems() }
            .groupBy { it.name }
            .map { (name, list) ->
                Triple(name, list.sumOf { it.quantity }, list.sumOf { it.lineTotal })
            }
            .sortedByDescending { it.second }
            .take(4)
    }

    // Revenue trend buckets (last 6 orders or hourly buckets for today)
    val revenuePoints = remember(validTodayOrders, orders) {
        val source = if (validTodayOrders.size >= 2) validTodayOrders else orders.filter { it.status != "CANCELLED" }.take(6)
        if (source.isEmpty()) emptyList()
        else source.reversed().takeLast(6).mapIndexed { idx, o ->
            val label = o.orderNumber.takeLast(4).ifBlank { "#${idx + 1}" }
            label to o.totalAmount
        }
    }

    var showNotifications by remember { mutableStateOf(false) }

    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundCream),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MakeItEasyLogoMark(size = 28.dp)
                        Text(
                            text = "makeiteasy",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = DarkTeal
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = SoftLavender
                        ) {
                            Text(
                                text = role.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = DarkCharcoal,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "$greeting,",
                        style = MaterialTheme.typography.headlineMedium,
                        color = DarkCharcoal
                    )
                    Text(
                        text = profile?.restaurantName?.ifBlank { "Here's your restaurant overview" }
                            ?: "Here's your restaurant overview",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CharcoalMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box {
                        CircularIconBadge(
                            icon = Icons.Rounded.NotificationsNone,
                            contentDescription = "Notifications",
                            backgroundColor = PureWhite,
                            iconTint = DarkCharcoal,
                            size = 44.dp,
                            onClick = { showNotifications = true },
                            modifier = Modifier.testTag("home_notifications_button")
                        )
                        if (lowStockItems.isNotEmpty() || pendingOrders > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = (-4).dp, y = 4.dp)
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(CoralPink)
                            )
                        }
                    }
                    CircularIconBadge(
                        icon = Icons.Rounded.Person,
                        contentDescription = "Settings & Profile",
                        backgroundColor = SoftPink,
                        iconTint = CoralPink,
                        size = 44.dp,
                        onClick = { onNavigate(Routes.SETTINGS) },
                        modifier = Modifier.testTag("home_profile_button")
                    )
                }
            }
        }

        // Current Shift Indicator Pill
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .clickable { onNavigate(Routes.SHIFTS) }
                    .testTag("home_shift_banner"),
                shape = RoundedCornerShape(22.dp),
                color = if (activeShift != null) SoftMint else SoftPeach
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(if (activeShift != null) DeepTeal else WarmOrange)
                        )
                        Column {
                            Text(
                                text = if (activeShift != null) "Shift Active • ${activeShift.staffName}" else "No Active Shift",
                                style = MaterialTheme.typography.titleSmall,
                                color = DarkCharcoal
                            )
                            Text(
                                text = if (activeShift != null) {
                                    "Started ${formatShortTime(activeShift.createdAt)} • Expected Cash ${formatCurrency(activeShift.expectedCash, cur)}"
                                } else "Tap to open register & track cash drawer",
                                style = MaterialTheme.typography.bodySmall,
                                color = CharcoalMuted
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "Manage shift",
                        tint = DarkCharcoal
                    )
                }
            }
        }

        // Large Colorful Main Hero Card — Today's Sales
        item {
            val heroShape = RoundedCornerShape(32.dp)
            val heroGradient = remember {
                Brush.linearGradient(
                    colors = listOf(NfcBlueDeep, CoralPink, NfcBlueGlow)
                )
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = 14.dp,
                        shape = heroShape,
                        ambientColor = NfcBluePrimary.copy(alpha = 0.30f),
                        spotColor = NfcBlueDeep.copy(alpha = 0.34f)
                    )
                    .clip(heroShape)
                    .clickable { onNavigate(Routes.INSIGHTS) }
                    .testTag("home_hero_sales_card"),
                shape = heroShape,
                color = Color.Transparent
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(heroGradient)
                ) {
                    // Glossy sky & periwinkle decorative curves echoing the app icon
                    Canvas(modifier = Modifier.matchParentSize()) {
                        drawCircle(
                            color = SoftYellow.copy(alpha = 0.32f),
                            radius = size.height * 0.65f,
                            center = Offset(size.width * 0.94f, size.height * 0.08f)
                        )
                        drawCircle(
                            color = MutedLavender.copy(alpha = 0.28f),
                            radius = size.height * 0.48f,
                            center = Offset(size.width * 0.80f, size.height * 0.98f)
                        )
                        drawCircle(
                            color = PureWhite.copy(alpha = 0.14f),
                            radius = size.height * 0.36f,
                            center = Offset(size.width * 0.06f, size.height * 0.86f)
                        )
                    }

                    Column(
                        modifier = Modifier.padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = PureWhite.copy(alpha = 0.24f)
                            ) {
                                Text(
                                    text = "Today's Sales",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = PureWhite,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(PureWhite.copy(alpha = 0.24f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.TrendingUp,
                                    contentDescription = null,
                                    tint = PureWhite
                                )
                            }
                        }

                        Text(
                            text = formatCurrency(todaySales, cur),
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 40.sp
                            ),
                            color = PureWhite
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HeroPillStat(
                                label = "Orders",
                                value = "${validTodayOrders.size}",
                                modifier = Modifier.weight(1f)
                            )
                            HeroPillStat(
                                label = "Avg Order",
                                value = formatCurrency(avgOrderValue, cur),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // 2x2 Pastel Metric Cards Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PastelMetricCard(
                        title = "Orders Today",
                        value = "${validTodayOrders.size}",
                        subtitle = "${orders.size} total logged",
                        icon = Icons.Rounded.ReceiptLong,
                        containerColor = SoftButter,
                        iconTint = NfcBluePrimary,
                        onClick = { onNavigate(Routes.ORDERS) },
                        modifier = Modifier.weight(1f)
                    )
                    PastelMetricCard(
                        title = "Active Tables",
                        value = "$occupiedTables/${tables.size}",
                        subtitle = "${tables.count { it.status == "AVAILABLE" }} available",
                        icon = Icons.Rounded.TableRestaurant,
                        containerColor = SoftLavender,
                        iconTint = MutedLavender,
                        onClick = { onNavigate(Routes.TABLES) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PastelMetricCard(
                        title = "Pending",
                        value = "$pendingOrders",
                        subtitle = "In kitchen queue",
                        icon = Icons.Rounded.Restaurant,
                        containerColor = SoftPeach,
                        iconTint = DarkTeal,
                        onClick = { onNavigate(Routes.ORDERS) },
                        modifier = Modifier.weight(1f)
                    )
                    PastelMetricCard(
                        title = "All-Time Sales",
                        value = formatCurrency(orders.filter { it.status != "CANCELLED" }.sumOf { it.totalAmount }, cur),
                        subtitle = "Cloud synced",
                        icon = Icons.Rounded.Payments,
                        containerColor = SoftMint,
                        iconTint = DeepTeal,
                        onClick = { onNavigate(Routes.PAYMENTS) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Quick Actions
        item {
            SectionHeader(title = "Quick Actions")
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    icon = Icons.Rounded.AddShoppingCart,
                    label = "New Order",
                    bg = CoralPink,
                    contentColor = PureWhite,
                    onClick = { onNavigate(Routes.POS) },
                    modifier = Modifier.weight(1f).testTag("quick_action_pos")
                )
                QuickActionTile(
                    icon = Icons.Rounded.Receipt,
                    label = "Orders",
                    bg = WarmCream,
                    contentColor = DarkCharcoal,
                    onClick = { onNavigate(Routes.ORDERS) },
                    modifier = Modifier.weight(1f).testTag("quick_action_orders")
                )
                QuickActionTile(
                    icon = Icons.Rounded.RestaurantMenu,
                    label = "Add Dish",
                    bg = SoftPink,
                    contentColor = DarkCharcoal,
                    onClick = { onNavigate(Routes.MENU) },
                    modifier = Modifier.weight(1f).testTag("quick_action_menu")
                )
                QuickActionTile(
                    icon = Icons.Rounded.Inventory2,
                    label = "Inventory",
                    bg = SoftMint,
                    contentColor = DarkCharcoal,
                    onClick = { onNavigate(Routes.INVENTORY) },
                    modifier = Modifier.weight(1f).testTag("quick_action_inventory")
                )
            }
        }

        // Smart NFC Cards Promotional Card
        item {
            NfcPromoDashboardCard()
        }

        // Revenue Progress Chart Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(30.dp),
                color = WarmCream
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeader(
                        title = "Revenue Progress",
                        actionLabel = "Insights",
                        onActionClick = { onNavigate(Routes.INSIGHTS) }
                    )
                    CurvedRevenueChart(
                        points = revenuePoints,
                        lineColor = DeepTeal,
                        fillColor = DeepTeal.copy(alpha = 0.22f)
                    )
                }
            }
        }

        // Low Stock Alerts
        if (lowStockItems.isNotEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    color = SoftPink
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionHeader(
                            title = "Low Stock Alerts (${lowStockItems.size})",
                            actionLabel = "Restock",
                            onActionClick = { onNavigate(Routes.INVENTORY) }
                        )
                        lowStockItems.take(3).forEach { inv ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(PureWhite)
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(if (inv.quantity <= 0) SoftDanger else SoftPeach),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.WarningAmber,
                                            contentDescription = null,
                                            tint = if (inv.quantity <= 0) DangerRed else WarmOrange,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Column {
                                        Text(inv.name, style = MaterialTheme.typography.titleSmall, color = DarkCharcoal)
                                        Text("Min ${inv.minStock} ${inv.unit}", style = MaterialTheme.typography.bodySmall, color = CharcoalMuted)
                                    }
                                }
                                Text(
                                    text = "${inv.quantity} ${inv.unit}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (inv.quantity <= 0) DangerRed else CoralPinkDark
                                )
                            }
                        }
                    }
                }
            }
        }

        // Top-Selling Items
        if (topItems.isNotEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    color = PureWhite
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionHeader(
                            title = "Top-Selling Items",
                            actionLabel = "Menu",
                            onActionClick = { onNavigate(Routes.MENU) }
                        )
                        topItems.forEachIndexed { idx, (name, qty, revenue) ->
                            val badgeColors = listOf(SoftPink, SoftButter, SoftLavender, SoftMint)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(badgeColors[idx % badgeColors.size]),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("#${idx + 1}", style = MaterialTheme.typography.labelLarge, color = DarkCharcoal)
                                    }
                                    Column {
                                        Text(name, style = MaterialTheme.typography.titleSmall, color = DarkCharcoal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("$qty sold", style = MaterialTheme.typography.bodySmall, color = CharcoalMuted)
                                    }
                                }
                                Text(formatCurrency(revenue, cur), style = MaterialTheme.typography.titleSmall, color = DarkTeal)
                            }
                        }
                    }
                }
            }
        }

        // Recent Orders
        item {
            SectionHeader(
                title = "Recent Orders",
                actionLabel = "View All",
                onActionClick = { onNavigate(Routes.ORDERS) }
            )
        }

        if (orders.isEmpty()) {
            item {
                EmptyPastelCard(
                    icon = Icons.Rounded.PointOfSale,
                    title = "No orders placed yet",
                    subtitle = "Start taking dine-in, takeaway, or delivery orders from the POS cashier.",
                    actionLabel = "Open POS",
                    onAction = { onNavigate(Routes.POS) }
                )
            }
        } else {
            items(orders.take(5), key = { it.id }) { order ->
                val status = OrderStatus.fromRaw(order.status)
                val (badgeBg, badgeText) = orderStatusColors(status)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .clickable { onNavigate(Routes.ORDERS) },
                    shape = RoundedCornerShape(24.dp),
                    color = PureWhite
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(order.orderNumber, style = MaterialTheme.typography.titleMedium, color = DarkCharcoal)
                                Surface(shape = RoundedCornerShape(50), color = badgeBg) {
                                    Text(
                                        status.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = badgeText,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(
                                text = order.itemsSummary.ifBlank { "Order items" },
                                style = MaterialTheme.typography.bodySmall,
                                color = CharcoalMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${OrderType.fromRaw(order.orderType).label}" +
                                    (if (order.tableName.isNotBlank()) " • ${order.tableName}" else "") +
                                    " • ${formatShortTime(order.createdAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = CharcoalMuted
                            )
                        }
                        Text(
                            text = formatCurrency(order.totalAmount, cur),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = DarkTeal
                        )
                    }
                }
            }
        }
    }

    if (showNotifications) {
        ModalBottomSheet(
            onDismissRequest = { showNotifications = false },
            containerColor = BackgroundCream,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Restaurant Alerts", style = MaterialTheme.typography.headlineSmall, color = DarkCharcoal)
                if (pendingOrders > 0) {
                    AlertSheetRow(
                        icon = Icons.Rounded.ReceiptLong,
                        title = "$pendingOrders active kitchen orders",
                        subtitle = "Tap Orders to update preparation status.",
                        bg = SoftPeach,
                        onClick = { showNotifications = false; onNavigate(Routes.ORDERS) }
                    )
                }
                if (lowStockItems.isNotEmpty()) {
                    AlertSheetRow(
                        icon = Icons.Rounded.Inventory2,
                        title = "${lowStockItems.size} items low or out of stock",
                        subtitle = lowStockItems.take(3).joinToString(", ") { it.name },
                        bg = SoftPink,
                        onClick = { showNotifications = false; onNavigate(Routes.INVENTORY) }
                    )
                }
                if (activeShift == null) {
                    AlertSheetRow(
                        icon = Icons.Rounded.Schedule,
                        title = "Shift register not open",
                        subtitle = "Open a shift to track cash drawer reconciliation.",
                        bg = SoftButter,
                        onClick = { showNotifications = false; onNavigate(Routes.SHIFTS) }
                    )
                }
                if (pendingOrders == 0 && lowStockItems.isEmpty() && activeShift != null) {
                    EmptyPastelCard(
                        icon = Icons.Rounded.CheckCircleOutline,
                        title = "All caught up!",
                        subtitle = "No urgent kitchen or inventory alerts right now.",
                        containerColor = SoftMint
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroPillStat(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = PureWhite.copy(alpha = 0.22f)
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = PureWhite.copy(alpha = 0.85f))
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = PureWhite)
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    bg: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        color = bg
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(if (bg == CoralPink) PureWhite.copy(alpha = 0.25f) else PureWhite),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = contentColor, modifier = Modifier.size(20.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AlertSheetRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    bg: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = bg
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircularIconBadge(icon = icon, contentDescription = null, backgroundColor = PureWhite, size = 40.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = DarkCharcoal)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = CharcoalMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = DarkCharcoal)
        }
    }
}
