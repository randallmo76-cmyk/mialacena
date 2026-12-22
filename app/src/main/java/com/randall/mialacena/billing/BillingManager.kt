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
import kotlinx.coroutines.cancel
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
                    handlePurchases(
                        purchases = purchases.orEmpty(),
                        notifyIfEmpty = false,
                        isAuthoritativeSync = false
                    )
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _state.value = _state.value.copy(
                    isLoading = false,
                    statusMessage = "Compra cancelada."
                )
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                restorePurchases(showFeedback = true)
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
        if (!billingClient.isReady) {
            _state.value = _state.value.copy(
                statusMessage = "Conectando con Google Play. Intenta de nuevo en un segundo."
            )
            startConnectionAndSync()
            return
        }

        val details = proProductDetails
        if (details == null) {
            _state.value = _state.value.copy(
                statusMessage = "La compra Pro no está disponible todavía. Intenta más tarde."
            )
            scope.launch { queryProductDetails() }
            return
        }

        _state.value = _state.value.copy(isLoading = true, statusMessage = null)

        val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
            .build()

        val billingFlowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParams))
            .build()

        val launchResult = billingClient.launchBillingFlow(activity, billingFlowParams)
        if (launchResult.responseCode != BillingClient.BillingResponseCode.OK) {
            _state.value = _state.value.copy(
                isLoading = false,
                statusMessage = launchResult.debugMessage.ifBlank {
                    "No se pudo abrir la ventana de compra."
                }
            )
        }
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
                handlePurchases(
                    purchases = purchases,
                    notifyIfEmpty = showFeedback,
                    isAuthoritativeSync = true
                )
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
        notifyIfEmpty: Boolean = false,
        isAuthoritativeSync: Boolean = true
    ) {
        var unlocked = false
        var hasPending = false

        for (purchase in purchases) {
            val matchesPro = purchase.products.contains(productId)
            if (!matchesPro) continue

            when (purchase.purchaseState) {
                Purchase.PurchaseState.PURCHASED -> {
                    if (!purchase.isAcknowledged) {
                        acknowledgePurchase(purchase)
                    }
                    unlocked = true
                }
                Purchase.PurchaseState.PENDING -> {
                    hasPending = true
                }
                else -> Unit
            }
        }

        val finalProState = if (isAuthoritativeSync) {
            unlocked
        } else {
            unlocked || _state.value.isPro
        }

        saveProState(finalProState)
        _state.value = _state.value.copy(
            isPro = finalProState,
            isLoading = false,
            statusMessage = when {
                finalProState && notifyIfEmpty -> "Versión Pro restaurada y activa."
                hasPending -> "Tu pago está pendiente de confirmación en Google Play."
                finalProState -> null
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
        scope.cancel()
    }

    companion object {
        const val PRODUCT_ID_PRO = "mialacena_pro_unlock"
        private const val PREFS_NAME = "mialacena_billing_prefs"
        private const val KEY_IS_PRO = "is_pro_unlocked"
    }
}