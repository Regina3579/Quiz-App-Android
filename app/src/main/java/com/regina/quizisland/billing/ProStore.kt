package com.regina.quizisland.billing

import android.app.Activity
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.BillingClient.ProductType
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.regina.quizisland.data.GameProgress
import java.text.NumberFormat
import java.util.Currency

/**
 * Quiz Island Pro through Google Play Billing: one subscription
 * (`quiz_island_pro`) with two base plans, `monthly` and `yearly`.
 *
 * Pro is switched on only by an active, purchased subscription that Play
 * reports — never by a button. `queryPurchasesAsync` on launch and on
 * "Restore Purchases" re-checks it; a lapsed subscription locks Pro again.
 */
class ProStore(context: Context, private val progress: GameProgress) {

    enum class Plan(val basePlanId: String, val title: String, val period: String, val placeholderPrice: String) {
        Monthly("monthly", "Monthly", "/ month", "₹99"),
        Yearly("yearly", "Yearly", "/ year", "₹599"),
    }

    private data class Offer(val token: String, val formattedPrice: String, val micros: Long, val currency: String)

    var loading by mutableStateOf(true); private set
    var working by mutableStateOf(false); private set
    var selected by mutableStateOf(Plan.Yearly)
    var notice by mutableStateOf<String?>(null)

    private var details: ProductDetails? = null
    private var offers by mutableStateOf<Map<Plan, Offer>>(emptyMap())
    private var restoring = false

    val canPurchase: Boolean get() = offers.isNotEmpty()

    private val client: BillingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener { result, purchases -> onPurchasesUpdated(result, purchases) }
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    fun start() {
        if (client.isReady) {
            refresh()
            return
        }
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingResponseCode.OK) refresh()
                else {
                    loading = false
                }
            }

            override fun onBillingServiceDisconnected() = Unit
        })
    }

    /** Loads the products and re-checks the subscription. Safe to call often. */
    fun refresh() {
        if (!client.isReady) { start(); return }
        loadProducts()
        checkEntitlement()
    }

    fun price(plan: Plan): String = offers[plan]?.formattedPrice ?: plan.placeholderPrice

    /** "That's only {per month}" and "Save {n}%", worked out from the real prices. */
    val yearlyBreakdown: Pair<String, Int>
        get() {
            val year = offers[Plan.Yearly] ?: return "₹50" to 50
            val perMonth = format(year.micros / 12, year.currency)
            val month = offers[Plan.Monthly]
            if (month == null || month.micros <= 0) return perMonth to 0
            val full = month.micros * 12.0
            return perMonth to ((full - year.micros) / full * 100).toInt()
        }

    private fun format(micros: Long, currency: String): String =
        runCatching {
            NumberFormat.getCurrencyInstance().apply { this.currency = Currency.getInstance(currency) }
                .format(micros / 1_000_000.0)
        }.getOrDefault("")

    private fun loadProducts() {
        loading = true
        val params = QueryProductDetailsParams.newBuilder().setProductList(
            listOf(
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(PRODUCT_ID)
                    .setProductType(ProductType.SUBS)
                    .build()
            )
        ).build()
        client.queryProductDetailsAsync(params) { result, found ->
            loading = false
            if (result.responseCode != BillingResponseCode.OK) {
                notice = "Could not reach Google Play. Please try again."
                return@queryProductDetailsAsync
            }
            val product = found.productDetailsList.firstOrNull { it.productId == PRODUCT_ID }
            details = product
            offers = Plan.entries.mapNotNull { plan ->
                val offer = product?.subscriptionOfferDetails
                    ?.firstOrNull { it.basePlanId == plan.basePlanId && it.offerId == null }
                    ?: return@mapNotNull null
                val phase = offer.pricingPhases.pricingPhaseList.lastOrNull() ?: return@mapNotNull null
                plan to Offer(offer.offerToken, phase.formattedPrice, phase.priceAmountMicros, phase.priceCurrencyCode)
            }.toMap()
            if (offers.isEmpty()) notice = NOT_SET_UP
        }
    }

    private fun checkEntitlement() {
        val params = QueryPurchasesParams.newBuilder().setProductType(ProductType.SUBS).build()
        client.queryPurchasesAsync(params) { result, purchases ->
            val wasRestoring = restoring
            restoring = false
            working = false
            if (result.responseCode != BillingResponseCode.OK) {
                if (wasRestoring) notice = "Could not restore purchases just now."
                return@queryPurchasesAsync
            }
            val active = purchases.filter { PRODUCT_ID in it.products && it.purchaseState == Purchase.PurchaseState.PURCHASED }
            active.forEach(::acknowledge)
            progress.setPro(active.isNotEmpty())
            if (wasRestoring) {
                notice = if (active.isNotEmpty()) "Your Pro subscription is back."
                else "No previous purchase was found on this account."
            }
        }
    }

    fun buy(activity: Activity) {
        val product = details
        val offer = offers[selected]
        if (product == null || offer == null) {
            notice = NOT_SET_UP
            return
        }
        working = true
        val flow = BillingFlowParams.newBuilder().setProductDetailsParamsList(
            listOf(
                BillingFlowParams.ProductDetailsParams.newBuilder()
                    .setProductDetails(product)
                    .setOfferToken(offer.token)
                    .build()
            )
        ).build()
        val result = client.launchBillingFlow(activity, flow)
        if (result.responseCode != BillingResponseCode.OK) {
            working = false
            notice = "That purchase could not be completed."
        }
    }

    fun restore() {
        working = true
        restoring = true
        if (!client.isReady) {
            start()
            return
        }
        checkEntitlement()
    }

    private fun onPurchasesUpdated(result: BillingResult, purchases: List<Purchase>?) {
        working = false
        when (result.responseCode) {
            BillingResponseCode.OK -> purchases.orEmpty().filter { PRODUCT_ID in it.products }.forEach { p ->
                when (p.purchaseState) {
                    Purchase.PurchaseState.PURCHASED -> {
                        acknowledge(p)
                        progress.setPro(true)
                    }
                    Purchase.PurchaseState.PENDING ->
                        notice = "Waiting for approval. Pro will start once it is approved."
                    else -> Unit
                }
            }
            BillingResponseCode.USER_CANCELED -> Unit
            BillingResponseCode.ITEM_ALREADY_OWNED -> checkEntitlement()
            else -> notice = "That purchase could not be completed."
        }
    }

    private fun acknowledge(p: Purchase) {
        if (p.isAcknowledged) return
        client.acknowledgePurchase(
            AcknowledgePurchaseParams.newBuilder().setPurchaseToken(p.purchaseToken).build()
        ) { }
    }

    companion object {
        const val PRODUCT_ID = "quiz_island_pro"
        private const val NOT_SET_UP = "Subscriptions are not set up on this build yet."
    }
}
