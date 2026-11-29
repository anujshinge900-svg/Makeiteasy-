package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.RestaurantProfile
import com.example.ui.components.MakeItEasyLogoMark
import com.example.ui.components.MakeItEasyWordmark
import com.example.ui.theme.*
import com.example.viewmodel.PosViewModel

@Composable
fun OnboardingScreen(
    viewModel: PosViewModel,
    userDisplayName: String,
    userEmail: String,
    existingProfile: RestaurantProfile?,
    onFinished: () -> Unit
) {
    val isBusy by viewModel.isBusy.collectAsState()
    var step by remember { mutableIntStateOf(0) }
    val totalSteps = 6

    // Step 1: Restaurant identity & branding
    var ownerName by remember { mutableStateOf(existingProfile?.ownerName?.ifBlank { userDisplayName } ?: userDisplayName.ifBlank { "Owner" }) }
    var restaurantName by remember { mutableStateOf(existingProfile?.restaurantName ?: "") }
    var selectedLogoKey by remember { mutableStateOf(existingProfile?.logoKey ?: "coffee") }

    // Step 2: Type & Cuisine
    var restaurantType by remember { mutableStateOf(existingProfile?.restaurantType ?: "Cafe & Bistro") }
    var cuisine by remember { mutableStateOf(existingProfile?.cuisine ?: "Modern Kitchen") }

    // Step 3: Contact & Location
    var phone by remember { mutableStateOf(existingProfile?.phone ?: "") }
    var address by remember { mutableStateOf(existingProfile?.address ?: "") }

    // Step 4: Currency, Tax & Hours
    var currencySymbol by remember { mutableStateOf(existingProfile?.currencySymbol ?: "₹") }
    var taxName by remember { mutableStateOf(existingProfile?.taxName ?: "GST") }
    var taxRateText by remember { mutableStateOf((existingProfile?.taxRatePercent ?: 5.0).toString()) }
    var operatingDays by remember { mutableStateOf(existingProfile?.operatingDays ?: "Mon - Sun") }
    var operatingHours by remember { mutableStateOf(existingProfile?.operatingHours ?: "08:00 AM - 11:00 PM") }

    // Step 5: Tables & First Menu Item
    var tableCount by remember { mutableIntStateOf(6) }
    var firstItemName by remember { mutableStateOf("") }
    var firstItemPrice by remember { mutableStateOf("") }
    var firstItemCategory by remember { mutableStateOf("Food") }
    var loadStarterCatalog by remember { mutableStateOf(true) }

    val stepColors = listOf(WarmCream, SoftPink, SoftLavender, SoftPeach, SoftMint, SoftButter)
    val stepTitles = listOf(
        "Welcome to makeiteasy",
        "Your Restaurant Identity",
        "Type, Cuisine & Contact",
        "Currency, Tax & Hours",
        "Tables & First Dish",
        "Ready to Open Doors"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundCream)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 580.dp)
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            // Top bar with wordmark & step indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MakeItEasyWordmark(iconSize = 30.dp, fontSizeSp = 19)
                Surface(
                    shape = RoundedCornerShape(50),
                    color = DarkTeal
                ) {
                    Text(
                        text = "Step ${step + 1} of $totalSteps",
                        style = MaterialTheme.typography.labelMedium,
                        color = PureWhite,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Rounded Segmented Progress Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (i in 0 until totalSteps) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(7.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (i <= step) CoralPink else SubtleOutline)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Main Step Content Card
            AnimatedContent(
                targetState = step,
                modifier = Modifier.weight(1f),
                label = "onboarding_step"
            ) { currentStep ->
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(32.dp),
                    color = stepColors[currentStep]
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = stepTitles[currentStep],
                            style = MaterialTheme.typography.headlineMedium,
                            color = DarkCharcoal
                        )

                        when (currentStep) {
                            0 -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(176.dp)
                                        .clip(RoundedCornerShape(26.dp))
                                        .background(
                                            Brush.linearGradient(
                                                colors = listOf(NfcBlueDeep, CoralPink, NfcBlueGlow)
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Canvas(modifier = Modifier.matchParentSize()) {
                                        drawCircle(
                                            color = PureWhite.copy(alpha = 0.16f),
                                            radius = size.height * 0.72f,
                                            center = Offset(size.width * 0.90f, size.height * 0.10f)
                                        )
                                        drawCircle(
                                            color = MutedLavender.copy(alpha = 0.28f),
                                            radius = size.height * 0.52f,
                                            center = Offset(size.width * 0.10f, size.height * 0.95f)
                                        )
                                    }
                                    MakeItEasyLogoMark(size = 86.dp)
                                }
                                Text(
                                    text = "Let's configure your restaurant workspace in under a minute. Everything saves automatically to your cloud account.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = CharcoalMuted
                                )
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = PureWhite,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .background(SoftMint),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = DarkTeal)
                                        }
                                        Column {
                                            Text("Signed in as", style = MaterialTheme.typography.labelSmall, color = CharcoalMuted)
                                            Text(userDisplayName.ifBlank { "Restaurant Owner" }, style = MaterialTheme.typography.titleSmall, color = DarkCharcoal)
                                            if (userEmail.isNotBlank()) {
                                                Text(userEmail, style = MaterialTheme.typography.bodySmall, color = CharcoalMuted)
                                            }
                                        }
                                    }
                                }
                            }

                            1 -> {
                                Text(
                                    text = "Tell guests and staff who you are.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CharcoalMuted
                                )
                                OnboardingTextField(
                                    value = ownerName,
                                    onValueChange = { ownerName = it },
                                    label = "Owner / Manager Name",
                                    placeholder = "e.g. Aarav Mehta",
                                    tag = "onboarding_owner_name"
                                )
                                OnboardingTextField(
                                    value = restaurantName,
                                    onValueChange = { restaurantName = it },
                                    label = "Restaurant Name *",
                                    placeholder = "e.g. Solstice Bistro",
                                    tag = "onboarding_restaurant_name"
                                )
                                Text("Choose Restaurant Icon", style = MaterialTheme.typography.titleSmall, color = DarkCharcoal)
                                val icons = listOf(
                                    "coffee" to Icons.Rounded.LocalCafe,
                                    "dining" to Icons.Rounded.Restaurant,
                                    "bakery" to Icons.Rounded.BakeryDining,
                                    "pizza" to Icons.Rounded.LocalPizza,
                                    "ramen" to Icons.Rounded.RamenDining,
                                    "bar" to Icons.Rounded.LocalBar
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    icons.forEach { (key, vec) ->
                                        val sel = selectedLogoKey == key
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .background(if (sel) DarkTeal else PureWhite)
                                                .clickable { selectedLogoKey = key },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                vec,
                                                contentDescription = key,
                                                tint = if (sel) SoftYellow else DarkCharcoal
                                            )
                                        }
                                    }
                                }
                            }

                            2 -> {
                                Text("Restaurant Type", style = MaterialTheme.typography.titleSmall, color = DarkCharcoal)
                                val types = listOf("Cafe & Bistro", "Fine Dining", "Fast Casual", "Bakery", "Cloud Kitchen", "Bar & Lounge")
                                FlowChipPicker(
                                    options = types,
                                    selected = restaurantType,
                                    onSelect = { restaurantType = it }
                                )
                                OnboardingTextField(
                                    value = cuisine,
                                    onValueChange = { cuisine = it },
                                    label = "Cuisine Specialty",
                                    placeholder = "e.g. Modern European, Indian, Pan-Asian"
                                )
                                OnboardingTextField(
                                    value = phone,
                                    onValueChange = { phone = it },
                                    label = "Phone Number",
                                    placeholder = "+91 98765 43210",
                                    keyboardType = KeyboardType.Phone
                                )
                                OnboardingTextField(
                                    value = address,
                                    onValueChange = { address = it },
                                    label = "Restaurant Address",
                                    placeholder = "Street, neighborhood, city"
                                )
                            }

                            3 -> {
                                Text("Currency", style = MaterialTheme.typography.titleSmall, color = DarkCharcoal)
                                val currencies = listOf("₹", "$", "€", "£", "AED", "¥")
                                FlowChipPicker(
                                    options = currencies,
                                    selected = currencySymbol,
                                    onSelect = { currencySymbol = it }
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    OnboardingTextField(
                                        value = taxName,
                                        onValueChange = { taxName = it },
                                        label = "Tax Label",
                                        placeholder = "GST / VAT",
                                        modifier = Modifier.weight(1f)
                                    )
                                    OnboardingTextField(
                                        value = taxRateText,
                                        onValueChange = { taxRateText = it },
                                        label = "Tax %",
                                        placeholder = "5.0",
                                        keyboardType = KeyboardType.Decimal,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                OnboardingTextField(
                                    value = operatingDays,
                                    onValueChange = { operatingDays = it },
                                    label = "Operating Days",
                                    placeholder = "Mon - Sun"
                                )
                                OnboardingTextField(
                                    value = operatingHours,
                                    onValueChange = { operatingHours = it },
                                    label = "Operating Hours",
                                    placeholder = "08:00 AM - 11:00 PM"
                                )
                            }

                            4 -> {
                                Surface(
                                    shape = RoundedCornerShape(24.dp),
                                    color = PureWhite,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text("Dining Tables", style = MaterialTheme.typography.titleMedium, color = DarkCharcoal)
                                            Text("Auto-create T1 to T$tableCount", style = MaterialTheme.typography.bodySmall, color = CharcoalMuted)
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            FilledIconButton(
                                                onClick = { if (tableCount > 1) tableCount-- },
                                                colors = IconButtonDefaults.filledIconButtonColors(containerColor = SoftPink)
                                            ) {
                                                Icon(Icons.Rounded.Remove, contentDescription = "Decrease tables", tint = DarkCharcoal)
                                            }
                                            Text("$tableCount", style = MaterialTheme.typography.titleLarge, color = DarkCharcoal)
                                            FilledIconButton(
                                                onClick = { if (tableCount < 20) tableCount++ },
                                                colors = IconButtonDefaults.filledIconButtonColors(containerColor = DarkTeal)
                                            ) {
                                                Icon(Icons.Rounded.Add, contentDescription = "Increase tables", tint = PureWhite)
                                            }
                                        }
                                    }
                                }

                                Text("Add Your First Menu Item (Optional)", style = MaterialTheme.typography.titleSmall, color = DarkCharcoal)
                                OnboardingTextField(
                                    value = firstItemName,
                                    onValueChange = { firstItemName = it },
                                    label = "Dish Name",
                                    placeholder = "e.g. Signature Iced Latte"
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    OnboardingTextField(
                                        value = firstItemPrice,
                                        onValueChange = { firstItemPrice = it },
                                        label = "Price ($currencySymbol)",
                                        placeholder = "220",
                                        keyboardType = KeyboardType.Decimal,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OnboardingTextField(
                                        value = firstItemCategory,
                                        onValueChange = { firstItemCategory = it },
                                        label = "Category",
                                        placeholder = "Food / Drinks",
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = PureWhite,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Include Starter Catalog", style = MaterialTheme.typography.titleSmall, color = DarkCharcoal)
                                            Text("Pre-populate sample menu items, categories, and inventory to start taking orders immediately.", style = MaterialTheme.typography.bodySmall, color = CharcoalMuted)
                                        }
                                        Switch(
                                            checked = loadStarterCatalog,
                                            onCheckedChange = { loadStarterCatalog = it },
                                            colors = SwitchDefaults.colors(checkedTrackColor = DarkTeal)
                                        )
                                    }
                                }
                            }

                            5 -> {
                                Surface(
                                    shape = RoundedCornerShape(26.dp),
                                    color = PureWhite,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(18.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        SummaryRow("Restaurant", restaurantName.ifBlank { "My Restaurant" })
                                        SummaryRow("Owner", ownerName.ifBlank { "Owner" })
                                        SummaryRow("Type", "$restaurantType • $cuisine")
                                        SummaryRow("Currency & Tax", "$currencySymbol • $taxName (${taxRateText.toDoubleOrNull() ?: 5.0}%)")
                                        SummaryRow("Hours", "$operatingDays, $operatingHours")
                                        SummaryRow("Floor Setup", "$tableCount tables" + if (loadStarterCatalog) " + Starter Catalog" else "")
                                    }
                                }
                                Text(
                                    text = "You can edit any of these anytime in Settings.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CharcoalMuted
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Bottom Navigation Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (step > 0) {
                    FilledTonalButton(
                        onClick = { step-- },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = PureWhite,
                            contentColor = DarkCharcoal
                        ),
                        modifier = Modifier
                            .height(56.dp)
                            .testTag("onboarding_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Back")
                    }
                }
                Button(
                    onClick = {
                        if (step == 1 && restaurantName.isBlank()) {
                            viewModel.showToast("Please enter your restaurant name")
                            return@Button
                        }
                        if (step < totalSteps - 1) {
                            step++
                        } else {
                            val profile = RestaurantProfile(
                                ownerName = ownerName.ifBlank { userDisplayName.ifBlank { "Owner" } },
                                ownerEmail = userEmail,
                                restaurantName = restaurantName.ifBlank { "Solstice Kitchen" },
                                restaurantType = restaurantType,
                                cuisine = cuisine,
                                phone = phone,
                                address = address,
                                logoKey = selectedLogoKey,
                                currencySymbol = currencySymbol,
                                taxName = taxName.ifBlank { "Tax" },
                                taxRatePercent = taxRateText.toDoubleOrNull()?.coerceIn(0.0, 50.0) ?: 5.0,
                                operatingDays = operatingDays,
                                operatingHours = operatingHours,
                                onboardingCompleted = true
                            )
                            viewModel.completeOnboarding(
                                profile = profile,
                                initialTableCount = tableCount,
                                firstItemName = firstItemName,
                                firstItemPrice = firstItemPrice.toDoubleOrNull() ?: 0.0,
                                firstItemCategory = firstItemCategory,
                                loadStarterCatalog = loadStarterCatalog,
                                onComplete = onFinished
                            )
                        }
                    },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (step == totalSteps - 1) CoralPink else DarkTeal
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .testTag("onboarding_next_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), color = PureWhite, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Setting up...")
                    } else {
                        Text(
                            text = if (step == totalSteps - 1) "Launch makeiteasy" else "Continue",
                            style = MaterialTheme.typography.titleMedium,
                            color = PureWhite
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = if (step == totalSteps - 1) Icons.Rounded.RocketLaunch else Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = PureWhite
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    tag: String = "",
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(20.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = PureWhite,
            unfocusedContainerColor = PureWhite,
            focusedBorderColor = DarkTeal,
            unfocusedBorderColor = SubtleOutline
        ),
        modifier = modifier
            .fillMaxWidth()
            .then(if (tag.isNotBlank()) Modifier.testTag(tag) else Modifier)
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowChipPicker(
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { opt ->
            val isSel = selected == opt
            Surface(
                shape = RoundedCornerShape(50),
                color = if (isSel) DarkTeal else PureWhite,
                modifier = Modifier
                    .heightIn(min = 42.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable { onSelect(opt) }
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = opt,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isSel) PureWhite else DarkCharcoal
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = CharcoalMuted)
        Text(value, style = MaterialTheme.typography.titleSmall, color = DarkCharcoal)
    }
}
