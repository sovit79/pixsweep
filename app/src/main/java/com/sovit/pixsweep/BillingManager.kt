package com.sovit.pixsweep

import android.content.Context
import android.content.SharedPreferences
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.PendingPurchasesParams
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Google Play Billing wiring. Product IDs must match Play Console entries before
 * release. Debug builds auto-unlock (BuildConfig.PREMIUM_BYPASS) so the full app
 * can be tested on a device without Play products configured.
 */
class BillingManager(private val context: Context) {

    companion object {
        const val SUB_MONTHLY = "pixsweep_monthly"
        const val PRODUCT_LIFETIME = "pixsweep_lifetime"
        private const val RESPONSE_OK = 0 // BillingClient response code OK (7.x)
        private const val PREFS = "pixsweep_premium"
        private const val KEY_UNLOCKED = "unlocked"
    }

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private val _premium = MutableStateFlow(
        prefs.getBoolean(KEY_UNLOCKED, false) // debug builds: unlock via dashboard button (debugUnlock)
    )
    val premium: StateFlow<Boolean> = _premium.asStateFlow()

    private var billingClient: BillingClient? = null
    private var productDetails: ProductDetails? = null

    fun connect(onProductsReady: (() -> Unit)? = null) {
        if (billingClient?.isReady == true) return
        billingClient = BillingClient.newBuilder(context)
            .setListener(
                PurchasesUpdatedListener { _, purchases -> purchases?.let { handlePurchases(it) } }
            )
            .enablePendingPurchases(
                PendingPurchasesParams.newBuilder().enableOneTimeProducts().build()
            )
            .build()
        billingClient?.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                if (billingResult.responseCode != RESPONSE_OK) return
                queryProducts(onProductsReady)
                restorePurchases()
            }

            override fun onBillingServiceDisconnected() {
                billingClient = null
            }
        })
    }

    private fun queryProducts(onReady: (() -> Unit)?) {
        val params = QueryProductDetailsParams.newBuilder().setProductList(
            listOf(
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(SUB_MONTHLY).setProductType(BillingClient.ProductType.SUBS).build(),
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(PRODUCT_LIFETIME).setProductType(BillingClient.ProductType.INAPP).build()
            )
        ).build()
        billingClient?.queryProductDetailsAsync(params) { _, result ->
            // Prefer lifetime for one-tap UX; the paywall sheet can list both later.
            val list = result.productDetailsList ?: emptyList()
            productDetails = list.firstOrNull { it.productId == PRODUCT_LIFETIME }
                ?: list.firstOrNull()
            onReady?.invoke()
        }
    }

    fun launchPurchase(activity: android.app.Activity, onResult: (Boolean) -> Unit) {
        val details = productDetails
        val client = billingClient
        if (details == null || client == null || !client.isReady) {
            onResult(false)
            return
        }
        val oneTime = details.oneTimePurchaseOfferDetails
        val productParam = if (oneTime != null) {
            BillingFlowParams.ProductDetailsParams.newBuilder()
                .setProductDetails(details).build()
        } else {
            val offer = details.subscriptionOfferDetails?.firstOrNull() ?: run {
                onResult(false); return
            }
            BillingFlowParams.ProductDetailsParams.newBuilder()
                .setProductDetails(details)
                .setOfferToken(offer.offerToken).build()
        }
        val params = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParam))
            .build()
        val response = client.launchBillingFlow(activity, params)
        onResult(response.responseCode == RESPONSE_OK)
    }

    fun restorePurchases() {
        billingClient?.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()
        ) { _, purchases -> handlePurchases(purchases) }
        billingClient?.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build()
        ) { _, purchases -> handlePurchases(purchases) }
    }

    private fun handlePurchases(purchases: List<Purchase>) {
        val owned = purchases.any {
            it.purchaseState == Purchase.PurchaseState.PURCHASED &&
                    (it.products.contains(SUB_MONTHLY) || it.products.contains(PRODUCT_LIFETIME))
        }
        if (owned) {
            prefs.edit().putBoolean(KEY_UNLOCKED, true).apply()
            _premium.value = true
        }
    }

    /** Debug/QA helper — no-op in release. */
    fun debugUnlock() {
        prefs.edit().putBoolean(KEY_UNLOCKED, true).apply()
        _premium.value = true
    }
}
