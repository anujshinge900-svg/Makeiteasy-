package com.example

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.ui.components.NfcCardsBannerCard
import com.example.ui.components.NfcPromoDashboardCard
import com.example.ui.components.NfcWhatsAppLauncher
import com.example.ui.theme.MakeItEasyTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NfcCardsWhatsAppTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `whatsapp deep link url matches exact number and prefilled message`() {
        val expectedUrl =
            "https://wa.me/919137427970?text=Hi%2C%20I%27m%20interested%20in%20purchasing%20NFC%20cards%20for%20my%20restaurant%20through%20makeiteasy.%20Please%20share%20the%20pricing%20and%20details."

        assertEquals(expectedUrl, NfcWhatsAppLauncher.buildWhatsAppUrl())
        val uri = NfcWhatsAppLauncher.buildWhatsAppUri()
        assertEquals("https", uri.scheme)
        assertEquals("wa.me", uri.host)
        assertEquals("/919137427970", uri.path)
        assertEquals(
            "Hi, I'm interested in purchasing NFC cards for my restaurant through makeiteasy. Please share the pricing and details.",
            uri.getQueryParameter("text")
        )
    }

    @Test
    fun `openWhatsApp falls back to web browser link when WhatsApp packages are absent`() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()
        val attemptedIntents = mutableListOf<Intent>()
        val capturingContext = object : ContextWrapper(baseContext) {
            override fun startActivity(intent: Intent) {
                attemptedIntents.add(intent)
                if (intent.`package` != null) {
                    throw ActivityNotFoundException("Simulated missing package: ${intent.`package`}")
                }
            }
        }

        val launched = NfcWhatsAppLauncher.openWhatsApp(capturingContext)

        assertTrue(launched)
        assertEquals(3, attemptedIntents.size)
        assertEquals("com.whatsapp", attemptedIntents[0].`package`)
        assertEquals("com.whatsapp.w4b", attemptedIntents[1].`package`)
        assertNull(attemptedIntents[2].`package`)
        assertEquals(Intent.ACTION_VIEW, attemptedIntents[2].action)
        assertEquals(NfcWhatsAppLauncher.buildWhatsAppUri(), attemptedIntents[2].data)
    }

    @Test
    fun `home promo card displays required copy and handles Buy NFC Cards click`() {
        var homeClicks = 0

        composeTestRule.setContent {
            MakeItEasyTheme {
                NfcPromoDashboardCard(onBuyClick = { homeClicks++ })
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Make every interaction smarter.").assertIsDisplayed()
        composeTestRule.onNodeWithText("Get NFC cards for your restaurant and make connecting with your customers easier.").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_buy_nfc_cards_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, homeClicks)
    }

    @Test
    fun `more and settings NFC banner displays supporting text and handles click`() {
        var moreClicks = 0

        composeTestRule.setContent {
            MakeItEasyTheme {
                NfcCardsBannerCard(
                    buttonTestTag = "more_buy_nfc_cards_button",
                    onBuyClick = { moreClicks++ }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Upgrade your restaurant with smart NFC cards.").assertIsDisplayed()
        composeTestRule.onNodeWithTag("more_buy_nfc_cards_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, moreClicks)
    }
}
