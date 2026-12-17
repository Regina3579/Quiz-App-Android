package com.regina.quizisland.ui

import android.app.Application
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Rate and Share hand over to Google Play and the share sheet with the right details. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class StoreLinksTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()

    @Test fun rateOpensThisAppInThePlayStore() {
        StoreLinks.openStorePage(app)
        val sent = shadowOf(app).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, sent.action)
        assertEquals("market://details?id=com.regina.quizisland", sent.dataString)
        assertEquals("com.android.vending", sent.`package`)
    }

    @Test fun shareOpensTheShareSheetWithTheMessage() {
        StoreLinks.shareApp(app)
        val chooser = shadowOf(app).nextStartedActivity
        assertEquals(Intent.ACTION_CHOOSER, chooser.action)
        @Suppress("DEPRECATION")
        val send = chooser.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)!!
        assertEquals(Intent.ACTION_SEND, send.action)
        assertEquals("text/plain", send.type)
        val text = send.getStringExtra(Intent.EXTRA_TEXT)!!
        assertTrue(text.startsWith("Come and play Quiz Island"))
        assertTrue(text.endsWith("https://play.google.com/store/apps/details?id=com.regina.quizisland"))
    }
}
