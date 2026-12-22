package com.randall.mialacena.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

data class BillingUiState(
    val isPro: Boolean = false,
    val priceText: String = "Desbloquear Pro",
    val isLoading: Boolean = false,
    val statusMessage: String? = null
)

class BillingManager(
    private val context: Context,
    private val productId: String = PRODUCT_ID_PRO
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(
        BillingUiState(isPro = prefs.getBoolean(KEY_IS_PRO, false))
    )
    val state: StateFlow<BillingUiState> = _state.asStateFlow()

    private var proProductDetails: ProductDetails? = null

    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                scope.launch {
                    handlePurchases(purchases.orEmpty())
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _state.value = _state.value.copy(
                    isLoading = false,
                    statusMessage = "Compra cancelada."
                )
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                scope.launch {
                    restorePurchases(showFeedback = true)
                }
            }
            else -> {
                _state.value = _state.value.copy(
                    isLoading = false,
                    statusMessage = billingResult.debugMessage.ifBlank {
                        "No se pudo completar la compra."
                    }
                )
            }
        }
    }

    private val billingClient: BillingClient = BillingClient.newBuilder(context)
        .setListener(purchasesUpdatedListener)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build()
        )
        .build()

    fun startConnectionAndSync() {
        _state.value = _state.value.copy(isLoading = true, statusMessage = null)
        if (billingClient.isReady) {
            scope.launch {
                queryProductDetails()
                restorePurchases(showFeedback = false)
            }
            return
        }

        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    scope.launch {
                        queryProductDetails()
                        restorePurchases(showFeedback = false)
                    }
                } else {
                    _state.value = _state.value.copy(
                        isLoading = false,
                        statusMessage = "Google Play no disponible en este momento."
                    )
                }
            }

            override fun onBillingServiceDisconnected() {
                _state.value = _state.value.copy(isLoading = false)
            }
        })
    }

    private suspend fun queryProductDetails() {
        val productList = listOf(
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(productId)
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        )
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        val (result, productDetailsList) = suspendCancellableCoroutine { cont ->
            billingClient.queryProductDetailsAsync(params) { billingResult, detailsResult ->
                cont.resume(billingResult to detailsResult.productDetailsList)
            }
        }

        if (result.responseCode == BillingClient.BillingResponseCode.OK) {
            val details = productDetailsList.firstOrNull()
            proProductDetails = details
            val formattedPrice = details?.oneTimePurchaseOfferDetails?.formattedPrice
            if (!formattedPrice.isNullOrBlank()) {
                _state.value = _state.value.copy(priceText = "Pro · $formattedPrice")
            }
        }
    }

    fun launchPurchase(activity: Activity) {
        val details = proProductDetails
        if (!billingClient.isReady || details == null) {
            _state.value = _state.value.copy(
                statusMessage = "Conectando con Google Play. Intenta de nuevo en un segundo."
            )
            startConnectionAndSync()
            return
        }

        _state.value = _state.value.copy(isLoading = true, statusMessage = null)

        val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
            .build()

        val billingFlowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParams))
            .build()

        billingClient.launchBillingFlow(activity, billingFlowParams)
    }

    fun restorePurchases(showFeedback: Boolean = true) {
        scope.launch {
            if (!billingClient.isReady) {
                startConnectionAndSync()
                return@launch
            }

            _state.value = _state.value.copy(isLoading = true)
            val params = QueryPurchasesParams.newBuilder()
                .setProductType(BillingClient.ProductType.INAPP)
                .build()

            val (result, purchases) = suspendCancellableCoroutine { cont ->
                billingClient.queryPurchasesAsync(params) { billingResult, purchaseList ->
                    cont.resume(billingResult to purchaseList)
                }
            }

            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                handlePurchases(purchases, notifyIfEmpty = showFeedback)
            } else {
                _state.value = _state.value.copy(
                    isLoading = false,
                    statusMessage = if (showFeedback) "No se pudieron restaurar las compras." else null
                )
            }
        }
    }

    private suspend fun handlePurchases(
        purchases: List<Purchase>,
        notifyIfEmpty: Boolean = false
    ) {
        var unlocked = false

        for (purchase in purchases) {
            val matchesPro = purchase.products.contains(productId)
            val isValidState = purchase.purchaseState == Purchase.PurchaseState.PURCHASED

            if (matchesPro && isValidState) {
                if (!purchase.isAcknowledged) {
                    acknowledgePurchase(purchase)
                }
                unlocked = true
            }
        }

        saveProState(unlocked)
        _state.value = _state.value.copy(
            isPro = unlocked,
            isLoading = false,
            statusMessage = when {
                unlocked && notifyIfEmpty -> "Versión Pro restaurada y activa."
                unlocked -> null
                notifyIfEmpty -> "No se encontraron compras Pro en esta cuenta."
                else -> _state.value.statusMessage
            }
        )
    }

    private suspend fun acknowledgePurchase(purchase: Purchase) {
        val params = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()

        suspendCancellableCoroutine<BillingResult> { cont ->
            billingClient.acknowledgePurchase(params) { result ->
                cont.resume(result)
            }
        }
    }

    private fun saveProState(isPro: Boolean) {
        prefs.edit().putBoolean(KEY_IS_PRO, isPro).apply()
    }

    fun clearStatusMessage() {
        _state.value = _state.value.copy(statusMessage = null)
    }

    fun endConnection() {
        billingClient.endConnection()
    }

    companion object {
        const val PRODUCT_ID_PRO = "mialacena_pro_unlock"
        private const val PREFS_NAME = "mialacena_billing_prefs"
        private const val KEY_IS_PRO = "is_pro_unlocked"
    }
}