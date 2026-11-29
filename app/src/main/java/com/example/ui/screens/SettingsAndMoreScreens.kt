package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auth.signOutUser
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.PosViewModel

// --- MORE HUB SCREEN ---

@Composable
fun MoreHubScreen(
    viewModel: PosViewModel,
    onNavigate: (String) -> Unit
) {
    val profileUi by viewModel.profileState.collectAsStateWithLifecycle()
    val tablesUi by viewModel.tablesState.collectAsStateWithLifecycle()
    val menuUi by viewModel.menuItemsState.collectAsStateWithLifecycle()
    val invUi by viewModel.inventoryState.collectAsStateWithLifecycle()
    val payUi by viewModel.paymentsState.collectAsStateWithLifecycle()
    val staffUi by viewModel.staffState.collectAsStateWithLifecycle()
    val shiftsUi by viewModel.shiftsState.collectAsStateWithLifecycle()

    val profile = (profileUi as? UiState.Success)?.data
    val tables = (tablesUi as? UiState.Success)?.data.orEmpty()
    val menu = (menuUi as? UiState.Success)?.data.orEmpty()
    val inv = (invUi as? UiState.Success)?.data.orEmpty()
    val pays = (payUi as? UiState.Success)?.data.orEmpty()
    val staff = (staffUi as? UiState.Success)?.data.orEmpty()
    val openShift = (shiftsUi as? UiState.Success)?.data?.firstOrNull { it.status == "OPEN" }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(BackgroundCream),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("More Modules", style = MaterialTheme.typography.headlineMedium, color = DarkCharcoal)
                    Text(profile?.restaurantName?.ifBlank { "makeiteasy workspace" } ?: "makeiteasy workspace", style = MaterialTheme.typography.bodySmall, color = CharcoalMuted)
                }
                MakeItEasyLogoMark(size = 40.dp)
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    MoreBentoTile(
                        title = "Tables",
                        subtitle = "${tables.size} configured",
                        icon = Icons.Rounded.TableRestaurant,
                        bg = SoftPink,
                        iconTint = CoralPink,
                        onClick = { onNavigate(Routes.TABLES) },
                        modifier = Modifier.weight(1f).testTag("more_tables")
                    )
                    MoreBentoTile(
                        title = "Menu",
                        subtitle = "${menu.size} dishes",
                        icon = Icons.Rounded.RestaurantMenu,
                        bg = SoftButter,
                        iconTint = NfcBluePrimary,
                        onClick = { onNavigate(Routes.MENU) },
                        modifier = Modifier.weight(1f).testTag("more_menu")
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    MoreBentoTile(
                        title = "Inventory",
                        subtitle = "${inv.count { it.quantity <= it.minStock }} low alerts",
                        icon = Icons.Rounded.Inventory2,
                        bg = SoftMint,
                        iconTint = DarkTeal,
                        onClick = { onNavigate(Routes.INVENTORY) },
                        modifier = Modifier.weight(1f).testTag("more_inventory")
                    )
                    MoreBentoTile(
                        title = "Payments",
                        subtitle = "${pays.size} records",
                        icon = Icons.Rounded.Payments,
                        bg = SoftLavender,
                        iconTint = MutedLavender,
                        onClick = { onNavigate(Routes.PAYMENTS) },
                        modifier = Modifier.weight(1f).testTag("more_payments")
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    MoreBentoTile(
                        title = "Staff",
                        subtitle = "${staff.size} members",
                        icon = Icons.Rounded.Badge,
                        bg = SoftPeach,
                        iconTint = DarkTeal,
                        onClick = { onNavigate(Routes.STAFF) },
                        modifier = Modifier.weight(1f).testTag("more_staff")
                    )
                    MoreBentoTile(
                        title = "Shifts",
                        subtitle = if (openShift != null) "Shift Open" else "Closed",
                        icon = Icons.Rounded.Schedule,
                        bg = WarmCream,
                        iconTint = DeepTeal,
                        onClick = { onNavigate(Routes.SHIFTS) },
                        modifier = Modifier.weight(1f).testTag("more_shifts")
                    )
                }
            }
        }

        item {
            NfcCardsBannerCard(buttonTestTag = "more_buy_nfc_cards_button")
        }

        item {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = DarkTeal,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .clickable { onNavigate(Routes.SETTINGS) }
                    .testTag("more_settings")
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(46.dp).clip(CircleShape).background(PureWhite.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = null, tint = SoftYellow)
                        }
                        Column {
                            Text("Settings & Printers", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                            Text("Restaurant info, taxes, receipts, account & sign out", style = MaterialTheme.typography.bodySmall, color = PureWhite.copy(alpha = 0.8f))
                        }
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = PureWhite)
                }
            }
        }
    }
}

@Composable
private fun MoreBentoTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    bg: Color,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(132.dp)
            .clip(RoundedCornerShape(28.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(28.dp),
        color = bg,
        border = androidx.compose.foundation.BorderStroke(1.dp, SubtleOutline.copy(alpha = 0.72f)),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier.size(44.dp).clip(CircleShape).background(PureWhite),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = iconTint, modifier = Modifier.size(22.dp))
            }
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = DarkCharcoal)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = CharcoalMuted)
            }
        }
    }
}

// --- SETTINGS SCREEN ---

@Composable
fun SettingsScreen(
    viewModel: PosViewModel,
    onBack: () -> Unit,
    onReopenOnboarding: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val profileUi by viewModel.profileState.collectAsStateWithLifecycle()
    val profile = (profileUi as? UiState.Success)?.data ?: RestaurantProfile()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    var restaurantName by remember(profile.restaurantName) { mutableStateOf(profile.restaurantName) }
    var ownerName by remember(profile.ownerName) { mutableStateOf(profile.ownerName) }
    var phone by remember(profile.phone) { mutableStateOf(profile.phone) }
    var address by remember(profile.address) { mutableStateOf(profile.address) }
    var currency by remember(profile.currencySymbol) { mutableStateOf(profile.currencySymbol) }
    var taxName by remember(profile.taxName) { mutableStateOf(profile.taxName) }
    var taxRateText by remember(profile.taxRatePercent) { mutableStateOf(profile.taxRatePercent.toString()) }
    var defaultDiscountText by remember(profile.defaultDiscountPercent) { mutableStateOf(profile.defaultDiscountPercent.toString()) }
    var operatingDays by remember(profile.operatingDays) { mutableStateOf(profile.operatingDays) }
    var operatingHours by remember(profile.operatingHours) { mutableStateOf(profile.operatingHours) }
    var orderPrefix by remember(profile.orderPrefix) { mutableStateOf(profile.orderPrefix) }
    var receiptFooter by remember(profile.receiptFooter) { mutableStateOf(profile.receiptFooter) }
    var printerType by remember(profile.printerType) { mutableStateOf(profile.printerType) }
    var paperWidth by remember(profile.printerPaperWidth) { mutableStateOf(profile.printerPaperWidth) }
    var notifyOrders by remember(profile.notifyOrders) { mutableStateOf(profile.notifyOrders) }
    var notifyPayments by remember(profile.notifyPayments) { mutableStateOf(profile.notifyPayments) }
    var notifyInventory by remember(profile.notifyInventory) { mutableStateOf(profile.notifyInventory) }
    var autoDeduct by remember(profile.autoDeductInventory) { mutableStateOf(profile.autoDeductInventory) }

    var showSignOutConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(BackgroundCream),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularIconBadge(Icons.AutoMirrored.Rounded.ArrowBack, "Back", PureWhite, onClick = onBack, size = 42.dp)
                    Column {
                        Text("Settings", style = MaterialTheme.typography.headlineSmall, color = DarkCharcoal)
                        Text("makeiteasy configuration", style = MaterialTheme.typography.bodySmall, color = CharcoalMuted)
                    }
                }
                Button(
                    onClick = {
                        viewModel.updateProfileSettings(
                            profile.copy(
                                restaurantName = restaurantName.trim().ifBlank { "My Restaurant" },
                                ownerName = ownerName.trim().ifBlank { "Owner" },
                                phone = phone.trim(),
                                address = address.trim(),
                                currencySymbol = currency.trim().ifBlank { "₹" },
                                taxName = taxName.trim().ifBlank { "Tax" },
                                taxRatePercent = (taxRateText.toDoubleOrNull() ?: 5.0).coerceIn(0.0, 50.0),
                                defaultDiscountPercent = (defaultDiscountText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0),
                                operatingDays = operatingDays.trim(),
                                operatingHours = operatingHours.trim(),
                                orderPrefix = orderPrefix.trim().ifBlank { "ORD-" },
                                receiptFooter = receiptFooter.trim(),
                                printerType = printerType,
                                printerPaperWidth = paperWidth,
                                notifyOrders = notifyOrders,
                                notifyPayments = notifyPayments,
                                notifyInventory = notifyInventory,
                                autoDeductInventory = autoDeduct
                            )
                        )
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = CoralPink),
                    modifier = Modifier.testTag("settings_save_button")
                ) { Text("Save") }
            }
        }

        // Restaurant Profile Section
        item {
            SettingsSectionCard(title = "Restaurant Profile", icon = Icons.Rounded.Storefront, badgeBg = SoftPink) {
                SettingsField("Restaurant Name", restaurantName) { restaurantName = it }
                SettingsField("Owner Name", ownerName) { ownerName = it }
                SettingsField("Phone", phone, KeyboardType.Phone) { phone = it }
                SettingsField("Address", address) { address = it }
            }
        }

        // Business & Tax Section
        item {
            SettingsSectionCard(title = "Business, Tax & Orders", icon = Icons.Rounded.ReceiptLong, badgeBg = SoftButter) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsField("Currency", currency, modifier = Modifier.weight(0.8f)) { currency = it }
                    SettingsField("Tax Name", taxName, modifier = Modifier.weight(1f)) { taxName = it }
                    SettingsField("Tax %", taxRateText, KeyboardType.Decimal, modifier = Modifier.weight(0.8f)) { taxRateText = it }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsField("Order Prefix", orderPrefix, modifier = Modifier.weight(1f)) { orderPrefix = it }
                    SettingsField("Default Disc %", defaultDiscountText, KeyboardType.Decimal, modifier = Modifier.weight(1f)) { defaultDiscountText = it }
                }
                SettingsField("Receipt Footer", receiptFooter) { receiptFooter = it }
                SettingsSwitchRow("Auto-deduct linked inventory on checkout", autoDeduct) { autoDeduct = it }
            }
        }

        // Operating Hours
        item {
            SettingsSectionCard(title = "Operating Hours", icon = Icons.Rounded.AccessTime, badgeBg = SoftLavender) {
                SettingsField("Operating Days", operatingDays) { operatingDays = it }
                SettingsField("Daily Hours", operatingHours) { operatingHours = it }
            }
        }

        // Printer & Receipt Formatting
        item {
            SettingsSectionCard(title = "Receipt & Printer", icon = Icons.Rounded.Print, badgeBg = SoftMint) {
                Text("Printer Channel", style = MaterialTheme.typography.labelLarge, color = DarkCharcoal)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("SYSTEM" to "Android Print", "BLUETOOTH" to "Bluetooth", "NETWORK" to "Network").forEach { (k, lbl) ->
                        FilterChip(selected = printerType == k, onClick = { printerType = k }, label = { Text(lbl) })
                    }
                }
                if (printerType != "SYSTEM") {
                    Text(
                        text = "Tip: Android System Print works out-of-the-box with PDF export and installed wireless/Bluetooth printer services.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CharcoalMuted
                    )
                }
                Text("Paper Width", style = MaterialTheme.typography.labelLarge, color = DarkCharcoal)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("58mm", "80mm").forEach { w ->
                        FilterChip(selected = paperWidth == w, onClick = { paperWidth = w }, label = { Text(w) })
                    }
                }
                FilledTonalButton(
                    onClick = {
                        val testOrder = PosOrder(
                            orderNumber = "${orderPrefix}TEST",
                            orderType = "DINE_IN",
                            tableName = "T1",
                            staffName = ownerName.ifBlank { "Owner" },
                            subtotal = 250.0,
                            taxAmount = 12.5,
                            totalAmount = 262.5,
                            paymentMethod = "CASH",
                            paymentStatus = "PAID",
                            lineItems = listOf(
                                OrderLineItem(name = "Test Print Item", quantity = 1, unitPrice = 250.0, lineTotal = 250.0).toMap()
                            )
                        )
                        printReceiptWithAndroidPrintManager(context, testOrder, profile.copy(printerPaperWidth = paperWidth))
                    },
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = SoftMint, contentColor = DarkTeal),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Run Test Print / Save Sample PDF")
                }
            }
        }

        // Notifications
        item {
            SettingsSectionCard(title = "Notifications", icon = Icons.Rounded.NotificationsActive, badgeBg = SoftPeach) {
                SettingsSwitchRow("New & updated kitchen orders", notifyOrders) { notifyOrders = it }
                SettingsSwitchRow("Payment & refund confirmations", notifyPayments) { notifyPayments = it }
                SettingsSwitchRow("Low & out-of-stock alerts", notifyInventory) { notifyInventory = it }
            }
        }

        // Smart NFC Cards
        item {
            NfcCardsBannerCard(buttonTestTag = "settings_buy_nfc_cards_button")
        }

        // Workspace Tools & Account Security
        item {
            SettingsSectionCard(title = "Account & Workspace", icon = Icons.Rounded.Security, badgeBg = WarmCream) {
                Text("Signed in: ${profile.ownerEmail.ifBlank { "Google Account" }}", style = MaterialTheme.typography.bodyMedium, color = CharcoalMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onReopenOnboarding,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.weight(1f)
                    ) { Text("Setup Wizard") }
                    OutlinedButton(
                        onClick = { viewModel.loadStarterCatalogFromSettings() },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.weight(1f)
                    ) { Text("Add Starter Items") }
                }
                Button(
                    onClick = { showSignOutConfirm = true },
                    shape = RoundedCornerShape(22.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SoftDanger, contentColor = DangerRed),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("settings_sign_out_button")
                ) {
                    Icon(Icons.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign Out", style = MaterialTheme.typography.titleSmall)
                }
            }
        }
    }

    if (showSignOutConfirm) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirm = false },
            containerColor = WarmCream,
            shape = RoundedCornerShape(28.dp),
            title = { Text("Sign out of makeiteasy?") },
            text = { Text("Your restaurant data stays safely synced in your cloud account.") },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutConfirm = false
                        signOutUser(credentialManager, scope)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                ) { Text("Sign Out") }
            },
            dismissButton = { TextButton(onClick = { showSignOutConfirm = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: ImageVector,
    badgeBg: Color,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(shape = RoundedCornerShape(28.dp), color = PureWhite, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CircularIconBadge(icon = icon, contentDescription = null, backgroundColor = badgeBg, size = 38.dp)
                Text(title, style = MaterialTheme.typography.titleMedium, color = DarkCharcoal)
            }
            content()
        }
    }
}

@Composable
private fun SettingsField(
    label: String,
    value: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    modifier: Modifier = Modifier.fillMaxWidth(),
    onChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(18.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = DarkTeal,
            unfocusedBorderColor = SubtleOutline
        ),
        modifier = modifier
    )
}

@Composable
private fun SettingsSwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = DarkCharcoal, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = DarkTeal)
        )
    }
}
