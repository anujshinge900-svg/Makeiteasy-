package com.example.ui.components

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Contactless
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.*

object NfcWhatsAppLauncher {
    const val WHATSAPP_PHONE_E164_DIGITS = "919137427970"
    const val WHATSAPP_BASE_URL = "https://wa.me/$WHATSAPP_PHONE_E164_DIGITS"
    const val PREFILLED_MESSAGE =
        "Hi, I'm interested in purchasing NFC cards for my restaurant through makeiteasy. Please share the pricing and details."

    private const val PACKAGE_WHATSAPP = "com.whatsapp"
    private const val PACKAGE_WHATSAPP_BUSINESS = "com.whatsapp.w4b"

    fun buildWhatsAppUrl(): String {
        val encodedMessage = Uri.encode(PREFILLED_MESSAGE).replace("'", "%27")
        return "$WHATSAPP_BASE_URL?text=$encodedMessage"
    }

    fun buildWhatsAppUri(): Uri = Uri.parse(buildWhatsAppUrl())

    fun createIntent(packageName: String? = null, addNewTaskFlag: Boolean = false): Intent {
        return Intent(Intent.ACTION_VIEW, buildWhatsAppUri()).apply {
            if (packageName != null) {
                setPackage(packageName)
            }
            if (addNewTaskFlag) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }

    /**
     * Opens WhatsApp directly with the prefilled NFC cards message for +91 9137427970.
     * Falls back to WhatsApp Business and then to the device web browser (wa.me web link)
     * if WhatsApp is not installed.
     */
    fun openWhatsApp(context: Context): Boolean {
        val needsNewTask = context !is Activity
        val candidatePackages = listOf(PACKAGE_WHATSAPP, PACKAGE_WHATSAPP_BUSINESS, null)

        for (pkg in candidatePackages) {
            val intent = createIntent(packageName = pkg, addNewTaskFlag = needsNewTask)
            try {
                context.startActivity(intent)
                return true
            } catch (_: ActivityNotFoundException) {
                // Try the next candidate (WhatsApp Business or default web browser)
            }
        }

        Toast.makeText(
            context,
            context.getString(R.string.nfc_whatsapp_error),
            Toast.LENGTH_SHORT
        ).show()
        return false
    }
}

/**
 * Prominent iOS-inspired blue & silver pill button for "Buy NFC Cards".
 */
@Composable
fun BuyNfcCardsButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    buttonText: String = stringResource(R.string.nfc_buy_cards_button)
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "buy_nfc_button_scale"
    )

    val pillShape = RoundedCornerShape(50)
    val blueGradient = remember {
        Brush.horizontalGradient(
            colors = listOf(NfcBlueGlow, NfcBluePrimary, NfcBlueDeep)
        )
    }

    Box(
        modifier = modifier
            .scale(pressScale)
            .heightIn(min = 52.dp)
            .shadow(
                elevation = if (isPressed) 4.dp else 10.dp,
                shape = pillShape,
                ambientColor = NfcBluePrimary.copy(alpha = 0.28f),
                spotColor = NfcBlueDeep.copy(alpha = 0.34f)
            )
            .clip(pillShape)
            .background(blueGradient)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = PureWhite.copy(alpha = 0.28f)),
                role = Role.Button,
                onClick = onClick
            )
            .semantics { contentDescription = buttonText }
            .padding(horizontal = 22.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(PureWhite.copy(alpha = 0.20f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Contactless,
                    contentDescription = null,
                    tint = PureWhite,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = buttonText,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.1.sp
                ),
                color = PureWhite
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = PureWhite.copy(alpha = 0.90f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

/**
 * Premium silver-and-blue NFC promotional card for the Home Dashboard.
 */
@Composable
fun NfcPromoDashboardCard(
    modifier: Modifier = Modifier,
    onBuyClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val handleBuyClick = remember(context, onBuyClick) {
        {
            onBuyClick?.invoke() ?: run {
                NfcWhatsAppLauncher.openWhatsApp(context)
                Unit
            }
        }
    }

    val cardShape = RoundedCornerShape(30.dp)
    val silverGradient = remember {
        Brush.linearGradient(
            colors = listOf(PureWhite, NfcSilverSurface, NfcSilverTint)
        )
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 10.dp,
                shape = cardShape,
                ambientColor = NfcBluePrimary.copy(alpha = 0.14f),
                spotColor = NfcBluePrimary.copy(alpha = 0.16f)
            )
            .testTag("home_nfc_promo_card"),
        shape = cardShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, NfcSilverBorder)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(silverGradient)
        ) {
            // Subtle contactless wave rings in the top-right corner
            Canvas(modifier = Modifier.matchParentSize()) {
                val origin = Offset(size.width * 0.92f, size.height * 0.18f)
                listOf(42.dp, 72.dp, 102.dp).forEachIndexed { idx, radiusDp ->
                    drawCircle(
                        color = NfcBluePrimary.copy(alpha = 0.08f - idx * 0.02f),
                        radius = radiusDp.toPx(),
                        center = origin,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = NfcBluePrimary.copy(alpha = 0.11f),
                        border = BorderStroke(1.dp, NfcBluePrimary.copy(alpha = 0.18f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Contactless,
                                contentDescription = null,
                                tint = NfcBluePrimary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = stringResource(R.string.nfc_badge_label),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = NfcBlueDeep
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .shadow(
                                elevation = 6.dp,
                                shape = CircleShape,
                                ambientColor = NfcBluePrimary.copy(alpha = 0.25f),
                                spotColor = NfcBluePrimary.copy(alpha = 0.28f)
                            )
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(listOf(NfcBlueGlow, NfcBlueDeep))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Contactless,
                            contentDescription = "NFC Contactless",
                            tint = PureWhite,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.nfc_promo_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = DarkCharcoal
                    )
                    Text(
                        text = stringResource(R.string.nfc_promo_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = NfcSlateText
                    )
                }

                BuyNfcCardsButton(
                    onClick = handleBuyClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_buy_nfc_cards_button")
                )

                Text(
                    text = stringResource(R.string.nfc_supporting_text),
                    style = MaterialTheme.typography.labelSmall,
                    color = NfcSlateText.copy(alpha = 0.82f)
                )
            }
        }
    }
}

/**
 * Compact premium blue & silver card for the More Hub and Settings screens.
 */
@Composable
fun NfcCardsBannerCard(
    buttonTestTag: String,
    modifier: Modifier = Modifier,
    onBuyClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val handleBuyClick = remember(context, onBuyClick) {
        {
            onBuyClick?.invoke() ?: run {
                NfcWhatsAppLauncher.openWhatsApp(context)
                Unit
            }
        }
    }

    val cardShape = RoundedCornerShape(28.dp)
    val silverGradient = remember {
        Brush.linearGradient(
            colors = listOf(PureWhite, NfcSilverSurface, NfcSilverTint)
        )
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 8.dp,
                shape = cardShape,
                ambientColor = NfcBluePrimary.copy(alpha = 0.14f),
                spotColor = NfcBluePrimary.copy(alpha = 0.16f)
            ),
        shape = cardShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, NfcSilverBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(silverGradient)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .shadow(
                            elevation = 6.dp,
                            shape = CircleShape,
                            ambientColor = NfcBluePrimary.copy(alpha = 0.24f),
                            spotColor = NfcBluePrimary.copy(alpha = 0.28f)
                        )
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(NfcBlueGlow, NfcBlueDeep))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Contactless,
                        contentDescription = "Smart NFC Cards",
                        tint = PureWhite,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.nfc_buy_cards_button),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = DarkCharcoal
                    )
                    Text(
                        text = stringResource(R.string.nfc_supporting_text),
                        style = MaterialTheme.typography.bodySmall,
                        color = NfcSlateText
                    )
                }
            }

            BuyNfcCardsButton(
                onClick = handleBuyClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(buttonTestTag)
            )
        }
    }
}
