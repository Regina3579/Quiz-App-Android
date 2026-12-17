package com.regina.quizisland.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri

/**
 * "Rate Quiz Island" and "Share Quiz Island" from Settings. Both hand over to
 * another app (Google Play, or the app the player picks in the share sheet),
 * so the game itself still needs no internet permission and sends no data.
 */
object StoreLinks {
    fun webUrl(packageName: String) = "https://play.google.com/store/apps/details?id=$packageName"

    fun shareMessage(packageName: String) =
        "Come and play Quiz Island with me! 🏝️ Explore 10 magical islands and answer 1,000 fun trivia " +
            "questions about animals, space, dinosaurs, science and more. Free, no ads, works offline:\n" +
            webUrl(packageName)

    /**
     * Opens the app's page in the Play Store app, where the player can rate it.
     * Google asks apps not to start the in-app review card from a button, and to
     * send people to the Play Store instead, which is what this does.
     */
    fun openStorePage(context: Context) {
        val pkg = context.packageName
        val market = Intent(Intent.ACTION_VIEW, "market://details?id=$pkg".toUri())
            .setPackage("com.android.vending")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val web = Intent(Intent.ACTION_VIEW, webUrl(pkg).toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(market)
        } catch (_: ActivityNotFoundException) {
            try { context.startActivity(web) } catch (_: ActivityNotFoundException) { }
        }
    }

    /** Opens Android's share sheet with a ready-made message and the Play link. */
    fun shareApp(context: Context) {
        val send = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_SUBJECT, "Quiz Island: Adventure & Fun")
            .putExtra(Intent.EXTRA_TEXT, shareMessage(context.packageName))
        val chooser = Intent.createChooser(send, "Share Quiz Island").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try { context.startActivity(chooser) } catch (_: ActivityNotFoundException) { }
    }
}
