package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.*
import com.example.ui.theme.*
import kotlin.math.max

// --- ROUTE CONSTANTS ---

object Routes {
    const val HOME = "home"
    const val ORDERS = "orders"
    const val POS = "pos"
    const val INSIGHTS = "insights"
    const val MORE = "more"
    const val TABLES = "tables"
    const val MENU = "menu"
    const val INVENTORY = "inventory"
    const val PAYMENTS = "payments"
    const val STAFF = "staff"
    const val SHIFTS = "shifts"
    const val SETTINGS = "settings"
}

// --- MAKEITEASY BRAND LOGO MARK & WORDMARK ---

@Composable
fun MakeItEasyLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    containerColor: Color = PureWhite
) {
    val squircleShape = RoundedCornerShape(size * 0.28f)
    Box(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = (size.value * 0.14f).coerceIn(2f, 8f).dp,
                shape = squircleShape,
                ambientColor = NfcBluePrimary.copy(alpha = 0.28f),
                spotColor = NfcBlueDeep.copy(alpha = 0.28f)
            )
            .clip(squircleShape)
            .background(containerColor)
            .border(0.75.dp, NfcSilverBorder.copy(alpha = 0.85f), squircleShape),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_makeiteasy_app_icon),
            contentDescription = "makeiteasy logo",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun MakeItEasyWordmark(
    modifier: Modifier = Modifier,
    iconSize: Dp = 32.dp,
    textColor: Color = DarkCharcoal,
    fontSizeSp: Int = 20
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        MakeItEasyLogoMark(size = iconSize)
        Text(
            text = "makeiteasy",
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = FigtreeFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = fontSizeSp.sp,
                letterSpacing = (-0.6).sp
            ),
            color = textColor
        )
    }
}

// --- COLOR HELPERS ---

fun pastelColorForKey(key: String): Pair<Color, Color> = when (key.lowercase()) {
    "coral" -> SoftPink to CoralPink
    "lavender" -> SoftLavender to MutedLavender
    "orange" -> SoftPeach to WarmOrange
    "yellow" -> SoftButter to NfcBlueGlow
    "teal" -> SoftMint to DeepTeal
    "pink" -> SoftPink to CoralPinkDark
    else -> WarmCream to DarkTeal
}

fun tableStatusColors(status: TableStatus): Triple<Color, Color, Color> = when (status) {
    TableStatus.AVAILABLE -> Triple(PureWhite, DeepTeal, DarkCharcoal)
    TableStatus.OCCUPIED -> Triple(CoralPink, PureWhite, PureWhite)
    TableStatus.RESERVED -> Triple(MutedLavender, PureWhite, PureWhite)
    TableStatus.CLEANING -> Triple(DarkTeal, SoftYellow, PureWhite)
}

fun orderStatusColors(status: OrderStatus): Pair<Color, Color> = when (status) {
    OrderStatus.ACTIVE -> SoftLavender to NfcBlueDeep
    OrderStatus.PREPARING -> SoftButter to DeepTeal
    OrderStatus.READY -> SoftMint to SuccessGreen
    OrderStatus.COMPLETED -> SoftPink to DarkTeal
    OrderStatus.CANCELLED -> SoftDanger to DangerRed
}

@Composable
fun MenuPhotoBox(
    imageKey: String,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val bundledRes = when (imageKey.lowercase()) {
        "main" -> R.drawable.img_food_main_1795943151136
        "drink" -> R.drawable.img_food_drink_1795943152100
        "dessert" -> R.drawable.img_food_dessert_1795943151515
        "hero" -> R.drawable.img_dashboard_hero_1795943149976
        else -> null
    }
    if (bundledRes != null) {
        Image(
            painter = painterResource(id = bundledRes),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else if (imageKey.startsWith("content://") || imageKey.startsWith("http")) {
        AsyncImage(
            model = imageKey,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            error = painterResource(id = R.drawable.img_food_main_1795943151136),
            placeholder = painterResource(id = R.drawable.img_food_main_1795943151136),
            modifier = modifier
        )
    } else {
        Image(
            painter = painterResource(id = R.drawable.img_food_main_1795943151136),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    }
}

// --- REUSABLE PASTEL CARDS & BADGES ---

@Composable
fun CircularIconBadge(
    icon: ImageVector,
    contentDescription: String?,
    backgroundColor: Color,
    iconTint: Color = DarkCharcoal,
    size: Dp = 44.dp,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val clickModifier = if (onClick != null) {
        modifier
            .size(size.coerceAtLeast(48.dp))
            .clip(CircleShape)
            .clickable(onClick = onClick)
    } else {
        modifier.size(size)
    }
    Box(
        modifier = clickModifier,
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(backgroundColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(size * 0.5f)
            )
        }
    }
}

@Composable
fun PastelMetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    containerColor: Color,
    badgeColor: Color = PureWhite.copy(alpha = 0.85f),
    iconTint: Color = DarkCharcoal,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val cardModifier = if (onClick != null) {
        modifier
            .clip(RoundedCornerShape(26.dp))
            .clickable(onClick = onClick)
    } else {
        modifier.clip(RoundedCornerShape(26.dp))
    }
    Surface(
        modifier = cardModifier,
        shape = RoundedCornerShape(26.dp),
        color = containerColor,
        border = androidx.compose.foundation.BorderStroke(1.dp, SubtleOutline.copy(alpha = 0.72f)),
        shadowElevation = 2.dp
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
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = DarkCharcoal.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(badgeColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = DarkCharcoal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = DarkCharcoal.copy(alpha = 0.65f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun PastelCategoryChip(
    label: String,
    selected: Boolean,
    pastelBg: Color,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg by animateColorAsState(
        targetValue = if (selected) DarkTeal else pastelBg,
        label = "chip_bg"
    )
    val content by animateColorAsState(
        targetValue = if (selected) PureWhite else DarkCharcoal,
        label = "chip_content"
    )
    Surface(
        modifier = modifier
            .heightIn(min = 42.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = bg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (selected) SoftYellow else accentColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = content,
                maxLines = 1
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = DarkCharcoal
        )
        if (actionLabel != null && onActionClick != null) {
            TextButton(
                onClick = onActionClick,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = DeepTeal
                )
            }
        }
    }
}

@Composable
fun EmptyPastelCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    containerColor: Color = WarmCream,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = containerColor
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CircularIconBadge(
                icon = icon,
                contentDescription = null,
                backgroundColor = PureWhite,
                iconTint = CoralPink,
                size = 56.dp
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = DarkCharcoal,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = CharcoalMuted,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = CoralPink),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(actionLabel, color = PureWhite, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

// --- FLOATING DARK ROUNDED BOTTOM NAVIGATION & ADAPTIVE NAV RAIL ---

data class NavTabItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val isPrimaryPos: Boolean = false
)

val PrimaryNavTabs = listOf(
    NavTabItem(Routes.HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    NavTabItem(Routes.ORDERS, "Orders", Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong),
    NavTabItem(Routes.POS, "POS", Icons.Rounded.PointOfSale, Icons.Rounded.PointOfSale, isPrimaryPos = true),
    NavTabItem(Routes.INSIGHTS, "Insights", Icons.Rounded.AutoGraph, Icons.Outlined.AutoGraph),
    NavTabItem(Routes.MORE, "More", Icons.Rounded.GridView, Icons.Outlined.GridView)
)

@Composable
fun FloatingBottomNavBar(
    currentRoute: String,
    cartItemCount: Int,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isMoreGroup = currentRoute in listOf(
        Routes.MORE, Routes.TABLES, Routes.MENU, Routes.INVENTORY,
        Routes.PAYMENTS, Routes.STAFF, Routes.SHIFTS, Routes.SETTINGS
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .shadow(elevation = 14.dp, shape = RoundedCornerShape(32.dp), ambientColor = DarkCharcoal.copy(alpha = 0.25f)),
            shape = RoundedCornerShape(32.dp),
            color = DarkCharcoal
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PrimaryNavTabs.forEach { tab ->
                    val selected = if (tab.route == Routes.MORE) isMoreGroup else currentRoute == tab.route
                    if (tab.isPrimaryPos) {
                        Box(
                            modifier = Modifier
                                .testTag("nav_${tab.route}")
                                .height(52.dp)
                                .shadow(
                                    elevation = 6.dp,
                                    shape = RoundedCornerShape(24.dp),
                                    ambientColor = NfcBluePrimary.copy(alpha = 0.35f),
                                    spotColor = NfcBlueDeep.copy(alpha = 0.40f)
                                )
                                .clip(RoundedCornerShape(24.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        if (selected) listOf(NfcBlueGlow, CoralPink, CoralPinkDark)
                                        else listOf(NfcBlueGlow.copy(alpha = 0.92f), CoralPink.copy(alpha = 0.94f))
                                    )
                                )
                                .clickable { onNavigate(tab.route) }
                                .padding(horizontal = 18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = tab.selectedIcon,
                                    contentDescription = tab.label,
                                    tint = PureWhite,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = if (cartItemCount > 0) "POS ($cartItemCount)" else "POS",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = PureWhite
                                )
                            }
                        }
                    } else {
                        val pillBg by animateColorAsState(
                            targetValue = if (selected) DarkTeal else Color.Transparent,
                            label = "nav_pill"
                        )
                        val iconTint by animateColorAsState(
                            targetValue = if (selected) SoftYellow else PureWhite.copy(alpha = 0.68f),
                            label = "nav_tint"
                        )
                        Column(
                            modifier = Modifier
                                .testTag("nav_${tab.route}")
                                .defaultMinSize(minWidth = 56.dp, minHeight = 48.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(pillBg)
                                .clickable { onNavigate(tab.route) }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label,
                                tint = iconTint,
                                modifier = Modifier.size(21.dp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) PureWhite else PureWhite.copy(alpha = 0.65f),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdaptiveSideNavRail(
    currentRoute: String,
    cartItemCount: Int,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val allRailItems = listOf(
        Triple(Routes.HOME, "Home", Icons.Rounded.Home),
        Triple(Routes.POS, if (cartItemCount > 0) "POS ($cartItemCount)" else "POS", Icons.Rounded.PointOfSale),
        Triple(Routes.ORDERS, "Orders", Icons.Rounded.ReceiptLong),
        Triple(Routes.TABLES, "Tables", Icons.Rounded.TableRestaurant),
        Triple(Routes.MENU, "Menu", Icons.Rounded.RestaurantMenu),
        Triple(Routes.INVENTORY, "Stock", Icons.Rounded.Inventory2),
        Triple(Routes.INSIGHTS, "Insights", Icons.Rounded.AutoGraph),
        Triple(Routes.PAYMENTS, "Payments", Icons.Rounded.Payments),
        Triple(Routes.STAFF, "Staff", Icons.Rounded.Badge),
        Triple(Routes.SHIFTS, "Shifts", Icons.Rounded.Schedule),
        Triple(Routes.SETTINGS, "Settings", Icons.Rounded.Settings)
    )
    Surface(
        modifier = modifier
            .fillMaxHeight()
            .width(92.dp)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        shape = RoundedCornerShape(30.dp),
        color = DarkCharcoal
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MakeItEasyLogoMark(size = 42.dp, containerColor = PureWhite)
            Spacer(modifier = Modifier.height(6.dp))
            allRailItems.forEach { (route, label, icon) ->
                val selected = currentRoute == route
                val bg = when {
                    route == Routes.POS -> CoralPink
                    selected -> DarkTeal
                    else -> Color.Transparent
                }
                Column(
                    modifier = Modifier
                        .testTag("rail_$route")
                        .width(68.dp)
                        .defaultMinSize(minHeight = 52.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(bg)
                        .clickable { onNavigate(route) }
                        .padding(vertical = 6.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = if (selected || route == Routes.POS) PureWhite else PureWhite.copy(alpha = 0.65f),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = if (selected || route == Routes.POS) PureWhite else PureWhite.copy(alpha = 0.65f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

// --- CUSTOM PASTEL CHARTS (CURVED SPLINE & ROUNDED BARS) ---

@Composable
fun CurvedRevenueChart(
    points: List<Pair<String, Double>>,
    lineColor: Color = CoralPink,
    fillColor: Color = CoralPink.copy(alpha = 0.22f),
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (points.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("No sales data yet for this period", style = MaterialTheme.typography.bodyMedium, color = CharcoalMuted)
            }
            return
        }
        val maxVal = max(1.0, points.maxOf { it.second })
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .padding(horizontal = 8.dp, vertical = 10.dp)
        ) {
            val w = size.width
            val h = size.height
            val stepX = if (points.size > 1) w / (points.size - 1) else w

            // Subtle cream horizontal guide lines
            for (i in 0..2) {
                val y = h * (i / 2f)
                drawLine(
                    color = SubtleOutline.copy(alpha = 0.7f),
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            val coords = points.mapIndexed { idx, (_, value) ->
                val x = if (points.size == 1) w / 2f else idx * stepX
                val y = h - ((value / maxVal).toFloat() * (h * 0.85f)) - h * 0.06f
                Offset(x, y)
            }

            if (coords.size >= 2) {
                val linePath = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    for (i in 0 until coords.size - 1) {
                        val p0 = coords[i]
                        val p1 = coords[i + 1]
                        val midX = (p0.x + p1.x) / 2f
                        cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                    }
                }
                val fillPath = Path().apply {
                    addPath(linePath)
                    lineTo(coords.last().x, h)
                    lineTo(coords.first().x, h)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(fillColor, Color.Transparent)
                    )
                )
                drawPath(
                    path = linePath,
                    color = lineColor,
                    style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            coords.forEach { pt ->
                drawCircle(color = PureWhite, radius = 6.dp.toPx(), center = pt)
                drawCircle(color = lineColor, radius = 4.dp.toPx(), center = pt)
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.forEach { (label, _) ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = CharcoalMuted,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun RoundedBarChart(
    bars: List<Pair<String, Double>>,
    barColors: List<Color> = listOf(CoralPink, NfcBlueGlow, MutedLavender, DarkTeal, DeepTeal),
    modifier: Modifier = Modifier
) {
    if (bars.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(140.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("No orders recorded yet", style = MaterialTheme.typography.bodyMedium, color = CharcoalMuted)
        }
        return
    }
    val maxVal = max(1.0, bars.maxOf { it.second })
    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .padding(horizontal = 6.dp, vertical = 8.dp)
        ) {
            val slotW = size.width / bars.size
            val barW = (slotW * 0.56f).coerceAtMost(36.dp.toPx())
            bars.forEachIndexed { index, (_, value) ->
                val barH = ((value / maxVal).toFloat() * size.height * 0.9f).coerceAtLeast(8.dp.toPx())
                val left = index * slotW + (slotW - barW) / 2f
                val top = size.height - barH
                drawRoundRect(
                    color = barColors[index % barColors.size],
                    topLeft = Offset(left, top),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            bars.forEach { (label, _) ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = CharcoalMuted,
                    maxLines = 1
                )
            }
        }
    }
}

// --- RECEIPT PREVIEW, ANDROID SYSTEM PRINT (PDF/PRINTER), AND SHARE ---

fun buildReceiptPlainText(order: PosOrder, profile: RestaurantProfile?): String {
    val cur = profile?.currencySymbol ?: "₹"
    val restName = profile?.restaurantName?.ifBlank { "makeiteasy Restaurant" } ?: "makeiteasy Restaurant"
    val sb = StringBuilder()
    sb.appendLine("================================")
    sb.appendLine("          makeiteasy            ")
    sb.appendLine(restName)
    if (!profile?.address.isNullOrBlank()) sb.appendLine(profile!!.address)
    if (!profile?.phone.isNullOrBlank()) sb.appendLine("Tel: ${profile!!.phone}")
    sb.appendLine("--------------------------------")
    sb.appendLine("Order: ${order.orderNumber}")
    sb.appendLine("Date:  ${formatTimestamp(order.createdAt)}")
    sb.appendLine("Type:  ${OrderType.fromRaw(order.orderType).label}" + if (order.tableName.isNotBlank()) " • ${order.tableName}" else "")
    if (order.customerName.isNotBlank()) sb.appendLine("Guest: ${order.customerName}")
    if (order.staffName.isNotBlank()) sb.appendLine("Staff: ${order.staffName}")
    sb.appendLine("--------------------------------")
    order.parsedLineItems().forEach { line ->
        sb.appendLine("${line.quantity}x ${line.name}   ${formatCurrency(line.lineTotal, cur)}")
        if (line.variant.isNotBlank()) sb.appendLine("   Variant: ${line.variant}")
        if (line.addons.isNotBlank()) sb.appendLine("   Add-ons: ${line.addons}")
        if (line.notes.isNotBlank()) sb.appendLine("   Note: ${line.notes}")
    }
    sb.appendLine("--------------------------------")
    sb.appendLine("Subtotal:   ${formatCurrency(order.subtotal, cur)}")
    if (order.discountAmount > 0) sb.appendLine("Discount:  -${formatCurrency(order.discountAmount, cur)}")
    sb.appendLine("${profile?.taxName ?: "Tax"}:        ${formatCurrency(order.taxAmount, cur)}")
    sb.appendLine("TOTAL:      ${formatCurrency(order.totalAmount, cur)}")
    sb.appendLine("Payment:    ${PaymentMethod.fromRaw(order.paymentMethod).label} (${PaymentStatus.fromRaw(order.paymentStatus).label})")
    sb.appendLine("--------------------------------")
    sb.appendLine(profile?.receiptFooter ?: "Thank you for dining with us!")
    sb.appendLine("================================")
    return sb.toString()
}

fun printReceiptWithAndroidPrintManager(
    context: Context,
    order: PosOrder,
    profile: RestaurantProfile?
) {
    val cur = profile?.currencySymbol ?: "₹"
    val restName = profile?.restaurantName?.ifBlank { "makeiteasy Restaurant" } ?: "makeiteasy Restaurant"
    val paperWidthPx = if (profile?.printerPaperWidth == "58mm") "220px" else "300px"
    val rowsHtml = order.parsedLineItems().joinToString("") { line ->
        val extra = listOfNotNull(
            line.variant.takeIf { it.isNotBlank() },
            line.addons.takeIf { it.isNotBlank() },
            line.notes.takeIf { it.isNotBlank() }?.let { "Note: $it" }
        ).joinToString(" • ")
        """
        <tr>
          <td style="padding:4px 0;">
            <b>${line.quantity}x ${line.name}</b>
            ${if (extra.isNotBlank()) "<div style='font-size:11px;color:#555;'>$extra</div>" else ""}
          </td>
          <td style="text-align:right;vertical-align:top;padding:4px 0;">${formatCurrency(line.lineTotal, cur)}</td>
        </tr>
        """.trimIndent()
    }
    val html = """
        <!DOCTYPE html>
        <html>
        <body style="font-family:sans-serif;max-width:$paperWidthPx;margin:0 auto;color:#222;padding:12px;">
          <div style="text-align:center;">
            <div style="font-size:13px;font-weight:700;color:#1D63ED;letter-spacing:0.5px;">makeiteasy</div>
            <h2 style="margin:4px 0;">$restName</h2>
            <div style="font-size:12px;color:#555;">${profile?.address.orEmpty()}</div>
            <div style="font-size:12px;color:#555;">${profile?.phone.orEmpty()}</div>
          </div>
          <hr style="border:none;border-top:1px dashed #999;margin:10px 0;"/>
          <div style="font-size:12px;">
            <div><b>Order:</b> ${order.orderNumber}</div>
            <div><b>Date:</b> ${formatTimestamp(order.createdAt)}</div>
            <div><b>Type:</b> ${OrderType.fromRaw(order.orderType).label} ${if (order.tableName.isNotBlank()) "(${order.tableName})" else ""}</div>
            ${if (order.customerName.isNotBlank()) "<div><b>Customer:</b> ${order.customerName}</div>" else ""}
            <div><b>Staff:</b> ${order.staffName}</div>
          </div>
          <hr style="border:none;border-top:1px dashed #999;margin:10px 0;"/>
          <table style="width:100%;font-size:13px;border-collapse:collapse;">$rowsHtml</table>
          <hr style="border:none;border-top:1px dashed #999;margin:10px 0;"/>
          <table style="width:100%;font-size:13px;">
            <tr><td>Subtotal</td><td style="text-align:right;">${formatCurrency(order.subtotal, cur)}</td></tr>
            ${if (order.discountAmount > 0) "<tr><td>Discount</td><td style='text-align:right;'>-${formatCurrency(order.discountAmount, cur)}</td></tr>" else ""}
            <tr><td>${profile?.taxName ?: "Tax"} (${profile?.taxRatePercent ?: 5.0}%)</td><td style="text-align:right;">${formatCurrency(order.taxAmount, cur)}</td></tr>
            <tr style="font-size:16px;font-weight:bold;"><td>Total</td><td style="text-align:right;">${formatCurrency(order.totalAmount, cur)}</td></tr>
          </table>
          <div style="font-size:12px;margin-top:8px;">Payment: ${PaymentMethod.fromRaw(order.paymentMethod).label} (${PaymentStatus.fromRaw(order.paymentStatus).label})</div>
          <p style="text-align:center;font-size:11px;color:#666;margin-top:16px;">${profile?.receiptFooter ?: "Thank you! Powered by makeiteasy"}</p>
        </body>
        </html>
    """.trimIndent()

    val webView = WebView(context)
    webView.webViewClient = object : WebViewClient() {
        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = false
        override fun onPageFinished(view: WebView?, url: String?) {
            val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
            val adapter = webView.createPrintDocumentAdapter("makeiteasy_${order.orderNumber}")
            printManager.print(
                "Receipt_${order.orderNumber}",
                adapter,
                PrintAttributes.Builder().build()
            )
        }
    }
    webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
}

fun shareReceiptText(context: Context, order: PosOrder, profile: RestaurantProfile?) {
    val text = buildReceiptPlainText(order, profile)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Receipt ${order.orderNumber} - ${profile?.restaurantName ?: "makeiteasy"}")
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "Share Receipt"))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptPreviewDialog(
    order: PosOrder,
    profile: RestaurantProfile?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val cur = profile?.currencySymbol ?: "₹"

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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Receipt Preview", style = MaterialTheme.typography.headlineSmall, color = DarkCharcoal)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close receipt")
                }
            }

            // Styled paper receipt card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                color = PureWhite,
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        MakeItEasyWordmark(iconSize = 26.dp, fontSizeSp = 16)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = profile?.restaurantName?.ifBlank { "makeiteasy Kitchen" } ?: "makeiteasy Kitchen",
                            style = MaterialTheme.typography.titleLarge,
                            color = DarkCharcoal
                        )
                        if (!profile?.address.isNullOrBlank()) {
                            Text(profile!!.address, style = MaterialTheme.typography.bodySmall, color = CharcoalMuted, textAlign = TextAlign.Center)
                        }
                        if (!profile?.phone.isNullOrBlank()) {
                            Text(profile!!.phone, style = MaterialTheme.typography.bodySmall, color = CharcoalMuted)
                        }
                    }

                    HorizontalDivider(color = SubtleOutline, modifier = Modifier.padding(vertical = 6.dp))

                    ReceiptMetaRow("Order #", order.orderNumber)
                    ReceiptMetaRow("Date", formatTimestamp(order.createdAt))
                    ReceiptMetaRow(
                        "Type",
                        OrderType.fromRaw(order.orderType).label + if (order.tableName.isNotBlank()) " • ${order.tableName}" else ""
                    )
                    if (order.customerName.isNotBlank()) ReceiptMetaRow("Customer", order.customerName)
                    if (order.staffName.isNotBlank()) ReceiptMetaRow("Staff", order.staffName)

                    HorizontalDivider(color = SubtleOutline, modifier = Modifier.padding(vertical = 6.dp))

                    order.parsedLineItems().forEach { line ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${line.quantity}x ${line.name}",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = DarkCharcoal
                                )
                                if (line.variant.isNotBlank() || line.addons.isNotBlank()) {
                                    Text(
                                        listOf(line.variant, line.addons).filter { it.isNotBlank() }.joinToString(" • "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CharcoalMuted
                                    )
                                }
                                if (line.notes.isNotBlank()) {
                                    Text("Note: ${line.notes}", style = MaterialTheme.typography.bodySmall, color = DeepTeal)
                                }
                            }
                            Text(
                                formatCurrency(line.lineTotal, cur),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = DarkCharcoal
                            )
                        }
                    }

                    HorizontalDivider(color = SubtleOutline, modifier = Modifier.padding(vertical = 6.dp))

                    ReceiptMetaRow("Subtotal", formatCurrency(order.subtotal, cur))
                    if (order.discountAmount > 0.0) {
                        ReceiptMetaRow("Discount", "-${formatCurrency(order.discountAmount, cur)}")
                    }
                    ReceiptMetaRow(profile?.taxName?.ifBlank { "Tax" } ?: "Tax", formatCurrency(order.taxAmount, cur))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Total", style = MaterialTheme.typography.titleLarge, color = DarkCharcoal)
                        Text(
                            formatCurrency(order.totalAmount, cur),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = DarkTeal
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = WarmCream,
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Payment", style = MaterialTheme.typography.labelMedium, color = CharcoalMuted)
                            Text(
                                "${PaymentMethod.fromRaw(order.paymentMethod).label} • ${PaymentStatus.fromRaw(order.paymentStatus).label}",
                                style = MaterialTheme.typography.labelLarge,
                                color = DarkTeal
                            )
                        }
                    }

                    Text(
                        text = profile?.receiptFooter?.ifBlank { "Thank you for visiting! Powered by makeiteasy" }
                            ?: "Thank you for visiting! Powered by makeiteasy",
                        style = MaterialTheme.typography.bodySmall,
                        color = CharcoalMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = { printReceiptWithAndroidPrintManager(context, order, profile) },
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("print_receipt_button"),
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DarkTeal)
                ) {
                    Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Print / PDF")
                }
                FilledTonalButton(
                    onClick = { shareReceiptText(context, order, profile) },
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("share_receipt_button"),
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = SoftPink,
                        contentColor = DarkCharcoal
                    )
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Share")
                }
            }
        }
    }
}

@Composable
private fun ReceiptMetaRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = CharcoalMuted)
        Text(value, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium), color = DarkCharcoal)
    }
}
