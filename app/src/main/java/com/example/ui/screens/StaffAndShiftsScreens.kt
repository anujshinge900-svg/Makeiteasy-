package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.PosViewModel

// --- STAFF MANAGEMENT SCREEN ---

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StaffScreen(
    viewModel: PosViewModel,
    onBack: () -> Unit
) {
    val profileUi by viewModel.profileState.collectAsStateWithLifecycle()
    val staffUi by viewModel.staffState.collectAsStateWithLifecycle()

    val profile = (profileUi as? UiState.Success)?.data
    val staffList = (staffUi as? UiState.Success)?.data.orEmpty()
    val activeRole = StaffRole.fromRaw(profile?.activeRole ?: "OWNER")

    var showEditor by remember { mutableStateOf(false) }
    var editingMember by remember { mutableStateOf<StaffMember?>(null) }

    Box(modifier = Modifier.fillMaxSize().background(BackgroundCream)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CircularIconBadge(Icons.AutoMirrored.Rounded.ArrowBack, "Back", PureWhite, onClick = onBack, size = 42.dp)
                Column {
                    Text("Staff & Roles", style = MaterialTheme.typography.headlineSmall, color = DarkCharcoal)
                    Text("${staffList.count { it.active }} active team members", style = MaterialTheme.typography.bodySmall, color = CharcoalMuted)
                }
            }

            // Active Session Role Switcher (Owner / Manager / Cashier)
            Surface(shape = RoundedCornerShape(26.dp), color = SoftLavender, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Active Terminal Role", style = MaterialTheme.typography.titleSmall, color = DarkCharcoal)
                    Text("Switch active permission level on this POS device.", style = MaterialTheme.typography.bodySmall, color = CharcoalMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        StaffRole.entries.forEach { role ->
                            val sel = activeRole == role
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (sel) DarkTeal else PureWhite,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { viewModel.switchActiveRole(role) }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(role.displayName, style = MaterialTheme.typography.labelLarge, color = if (sel) PureWhite else DarkCharcoal)
                                }
                            }
                        }
                    }
                }
            }

            if (staffList.isEmpty()) {
                EmptyPastelCard(
                    icon = Icons.Rounded.Groups,
                    title = "No staff added yet",
                    subtitle = "Add managers and cashiers with custom role permissions.",
                    actionLabel = "Add Team Member",
                    onAction = { showEditor = true }
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 140.dp)
                ) {
                    items(staffList, key = { it.id }) { member ->
                        val role = StaffRole.fromRaw(member.role)
                        val avatarBg = when (role) {
                            StaffRole.OWNER -> SoftPink
                            StaffRole.MANAGER -> SoftButter
                            StaffRole.CASHIER -> SoftMint
                        }
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = if (member.active) PureWhite else SubtleOutline.copy(alpha = 0.5f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(26.dp))
                                .clickable { editingMember = member }
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier.size(50.dp).clip(CircleShape).background(avatarBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = member.name.take(2).uppercase(),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = DarkCharcoal
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(member.name, style = MaterialTheme.typography.titleMedium, color = DarkCharcoal)
                                        Surface(shape = RoundedCornerShape(50), color = avatarBg) {
                                            Text(role.displayName, style = MaterialTheme.typography.labelSmall, color = DarkCharcoal, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                                        }
                                    }
                                    Text(
                                        "${member.shiftLabel.ifBlank { "Flexible shift" }} • ${if (member.active) "Active" else "Disabled"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CharcoalMuted
                                    )
                                }
                                Switch(
                                    checked = member.active,
                                    onCheckedChange = { viewModel.saveStaff(member.copy(active = it)) },
                                    colors = SwitchDefaults.colors(checkedTrackColor = DarkTeal)
                                )
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showEditor = true },
            containerColor = CoralPink,
            contentColor = PureWhite,
            shape = CircleShape,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = 104.dp)
        ) {
            Icon(Icons.Rounded.PersonAdd, contentDescription = "Add staff member")
        }
    }

    if (showEditor || editingMember != null) {
        val initial = editingMember
        var name by remember(initial) { mutableStateOf(initial?.name ?: "") }
        var email by remember(initial) { mutableStateOf(initial?.email ?: "") }
        var phone by remember(initial) { mutableStateOf(initial?.phone ?: "") }
        var shiftLabel by remember(initial) { mutableStateOf(initial?.shiftLabel ?: "Morning 8AM-4PM") }
        var role by remember(initial) { mutableStateOf(StaffRole.fromRaw(initial?.role ?: "CASHIER")) }
        var canOrders by remember(initial) { mutableStateOf(initial?.canManageOrders ?: true) }
        var canMenu by remember(initial) { mutableStateOf(initial?.canManageMenu ?: false) }
        var canInventory by remember(initial) { mutableStateOf(initial?.canManageInventory ?: false) }
        var canInsights by remember(initial) { mutableStateOf(initial?.canViewInsights ?: false) }
        var canRefunds by remember(initial) { mutableStateOf(initial?.canProcessRefunds ?: false) }
        var canStaff by remember(initial) { mutableStateOf(initial?.canManageStaff ?: false) }

        ModalBottomSheet(
            onDismissRequest = { showEditor = false; editingMember = null },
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
                    Text(if (initial == null) "Add Team Member" else "Edit ${initial.name}", style = MaterialTheme.typography.headlineSmall)
                    if (initial != null) {
                        IconButton(onClick = { viewModel.deleteStaff(initial.id); editingMember = null }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = DangerRed)
                        }
                    }
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name *") }, singleLine = true, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, singleLine = true, shape = RoundedCornerShape(18.dp), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = shiftLabel, onValueChange = { shiftLabel = it }, label = { Text("Shift") }, singleLine = true, shape = RoundedCornerShape(18.dp), modifier = Modifier.weight(1f))
                }

                Text("Role Preset", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StaffRole.entries.forEach { r ->
                        FilterChip(
                            selected = role == r,
                            onClick = {
                                role = r
                                when (r) {
                                    StaffRole.OWNER -> {
                                        canOrders = true; canMenu = true; canInventory = true; canInsights = true; canRefunds = true; canStaff = true
                                    }
                                    StaffRole.MANAGER -> {
                                        canOrders = true; canMenu = true; canInventory = true; canInsights = true; canRefunds = true; canStaff = false
                                    }
                                    StaffRole.CASHIER -> {
                                        canOrders = true; canMenu = false; canInventory = false; canInsights = false; canRefunds = false; canStaff = false
                                    }
                                }
                            },
                            label = { Text(r.displayName) }
                        )
                    }
                }

                Text("Permissions", style = MaterialTheme.typography.titleSmall)
                Surface(shape = RoundedCornerShape(22.dp), color = PureWhite, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        PermissionToggleRow("POS & Orders", canOrders) { canOrders = it }
                        PermissionToggleRow("Menu Management", canMenu) { canMenu = it }
                        PermissionToggleRow("Inventory Control", canInventory) { canInventory = it }
                        PermissionToggleRow("Insights & Analytics", canInsights) { canInsights = it }
                        PermissionToggleRow("Process Refunds", canRefunds) { canRefunds = it }
                        PermissionToggleRow("Manage Staff", canStaff) { canStaff = it }
                    }
                }

                Button(
                    onClick = {
                        viewModel.saveStaff(
                            (initial ?: StaffMember()).copy(
                                name = name.trim(),
                                email = email.trim(),
                                phone = phone.trim(),
                                shiftLabel = shiftLabel.trim(),
                                role = role.name,
                                canManageOrders = canOrders,
                                canManageMenu = canMenu,
                                canManageInventory = canInventory,
                                canViewInsights = canInsights,
                                canProcessRefunds = canRefunds,
                                canManageStaff = canStaff
                            )
                        )
                        showEditor = false
                        editingMember = null
                    },
                    enabled = name.isNotBlank(),
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CoralPink),
                    modifier = Modifier.fillMaxWidth().height(54.dp)
                ) { Text("Save Staff Member") }
            }
        }
    }
}

@Composable
private fun PermissionToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = DarkCharcoal)
        Checkbox(checked = checked, onCheckedChange = onChange)
    }
}

// --- SHIFT MANAGEMENT SCREEN ---

@Composable
fun ShiftsScreen(
    viewModel: PosViewModel,
    onBack: () -> Unit
) {
    val profileUi by viewModel.profileState.collectAsStateWithLifecycle()
    val shiftsUi by viewModel.shiftsState.collectAsStateWithLifecycle()

    val profile = (profileUi as? UiState.Success)?.data
    val shifts = (shiftsUi as? UiState.Success)?.data.orEmpty()
    val cur = profile?.currencySymbol ?: "₹"

    val openShift = shifts.firstOrNull { it.status == "OPEN" }
    val pastShifts = shifts.filter { it.status == "CLOSED" }

    var showOpenDialog by remember { mutableStateOf(false) }
    var showCloseDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(BackgroundCream),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CircularIconBadge(Icons.AutoMirrored.Rounded.ArrowBack, "Back", PureWhite, onClick = onBack, size = 42.dp)
                Column {
                    Text("Shifts & Cash Drawer", style = MaterialTheme.typography.headlineSmall, color = DarkCharcoal)
                    Text("Register reconciliation & shift reports", style = MaterialTheme.typography.bodySmall, color = CharcoalMuted)
                }
            }
        }

        // Current Active Shift Card
        item {
            if (openShift != null) {
                Surface(shape = RoundedCornerShape(30.dp), color = DarkTeal, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Surface(shape = RoundedCornerShape(50), color = SoftYellow) {
                                Text("ACTIVE SHIFT", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = DarkCharcoal, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                            }
                            Text("Started ${formatShortTime(openShift.createdAt)}", style = MaterialTheme.typography.labelMedium, color = PureWhite.copy(alpha = 0.85f))
                        }
                        Text(openShift.staffName, style = MaterialTheme.typography.headlineSmall, color = PureWhite)
                        Text(
                            formatCurrency(openShift.totalSales, cur),
                            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = PureWhite
                        )
                        Text("${openShift.totalOrders} orders recorded this shift", style = MaterialTheme.typography.bodySmall, color = PureWhite.copy(alpha = 0.85f))

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            ShiftStatChip("Opening", formatCurrency(openShift.openingCash, cur), Modifier.weight(1f))
                            ShiftStatChip("Cash Sales", formatCurrency(openShift.cashSales, cur), Modifier.weight(1f))
                            ShiftStatChip("Expected", formatCurrency(openShift.expectedCash, cur), Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            ShiftStatChip("UPI", formatCurrency(openShift.upiSales, cur), Modifier.weight(1f))
                            ShiftStatChip("Card", formatCurrency(openShift.cardSales, cur), Modifier.weight(1f))
                        }

                        Button(
                            onClick = { showCloseDialog = true },
                            shape = RoundedCornerShape(22.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CoralPink),
                            modifier = Modifier.fillMaxWidth().height(52.dp)
                        ) {
                            Icon(Icons.Rounded.LockClock, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Close Shift & Reconcile Cash", color = PureWhite)
                        }
                    }
                }
            } else {
                EmptyPastelCard(
                    icon = Icons.Rounded.Schedule,
                    title = "No open shift right now",
                    subtitle = "Open a shift with your starting cash drawer float to track expected cash and end-of-day discrepancy.",
                    actionLabel = "Open Shift",
                    onAction = { showOpenDialog = true },
                    containerColor = SoftButter
                )
            }
        }

        item {
            SectionHeader(title = "Past Shift Reports (${pastShifts.size})")
        }

        if (pastShifts.isEmpty()) {
            item {
                Text("Closed shift reconciliation reports will appear here.", style = MaterialTheme.typography.bodyMedium, color = CharcoalMuted)
            }
        } else {
            items(pastShifts, key = { it.id }) { sh ->
                val discColor = when {
                    sh.discrepancy == 0.0 -> DeepTeal
                    sh.discrepancy > 0.0 -> Color(0xFF218C74)
                    else -> DangerRed
                }
                Surface(shape = RoundedCornerShape(24.dp), color = PureWhite, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text(sh.staffName, style = MaterialTheme.typography.titleMedium, color = DarkCharcoal)
                                Text(formatTimestamp(sh.createdAt), style = MaterialTheme.typography.labelSmall, color = CharcoalMuted)
                            }
                            Text(
                                formatCurrency(sh.totalSales, cur),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = DarkTeal
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Expected: ${formatCurrency(sh.expectedCash, cur)}", style = MaterialTheme.typography.bodySmall, color = CharcoalMuted)
                            Text("Actual: ${formatCurrency(sh.actualCash, cur)}", style = MaterialTheme.typography.bodySmall, color = CharcoalMuted)
                        }
                        Surface(shape = RoundedCornerShape(14.dp), color = WarmCream, modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Cash Discrepancy", style = MaterialTheme.typography.labelMedium, color = DarkCharcoal)
                                Text(
                                    text = if (sh.discrepancy == 0.0) "Balanced (${formatCurrency(0.0, cur)})" else formatCurrency(sh.discrepancy, cur),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = discColor
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Open Shift Dialog
    if (showOpenDialog) {
        var openingCashText by remember { mutableStateOf("2000") }
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showOpenDialog = false },
            containerColor = WarmCream,
            shape = RoundedCornerShape(28.dp),
            title = { Text("Open New Shift") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = openingCashText,
                        onValueChange = { openingCashText = it },
                        label = { Text("Opening Cash Float ($cur)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp)
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Shift Notes (Optional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.openShift(openingCashText.toDoubleOrNull() ?: 0.0, notes)
                        showOpenDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DarkTeal)
                ) { Text("Start Shift") }
            },
            dismissButton = { TextButton(onClick = { showOpenDialog = false }) { Text("Cancel") } }
        )
    }

    // Close Shift Reconciliation Dialog
    if (showCloseDialog && openShift != null) {
        var actualCashText by remember { mutableStateOf(openShift.expectedCash.toString()) }
        var notes by remember { mutableStateOf(openShift.notes) }
        val actual = actualCashText.toDoubleOrNull() ?: 0.0
        val discrepancy = actual - openShift.expectedCash

        AlertDialog(
            onDismissRequest = { showCloseDialog = false },
            containerColor = WarmCream,
            shape = RoundedCornerShape(28.dp),
            title = { Text("Close Shift & Reconcile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Expected Cash in Drawer: ${formatCurrency(openShift.expectedCash, cur)}", style = MaterialTheme.typography.titleSmall, color = DarkTeal)
                    OutlinedTextField(
                        value = actualCashText,
                        onValueChange = { actualCashText = it },
                        label = { Text("Actual Counted Cash ($cur)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp)
                    )
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (discrepancy < 0) SoftDanger else SoftMint,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Discrepancy", style = MaterialTheme.typography.labelMedium)
                            Text(
                                formatCurrency(discrepancy, cur),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (discrepancy < 0) DangerRed else DarkTeal
                            )
                        }
                    }
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Closing Notes") },
                        shape = RoundedCornerShape(18.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.closeShift(openShift, actual, notes)
                        showCloseDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralPink)
                ) { Text("Close & Save Report") }
            },
            dismissButton = { TextButton(onClick = { showCloseDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ShiftStatChip(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(16.dp), color = PureWhite.copy(alpha = 0.16f)) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = PureWhite.copy(alpha = 0.8f))
            Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureWhite)
        }
    }
}
