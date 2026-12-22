package com.randall.mialacena

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.randall.mialacena.billing.BillingManager
import com.randall.mialacena.ui.theme.MiAlacenaTheme
import data.local.AlacenaDatabase
import ui.navigation.AppNavigation

class MainActivity : ComponentActivity() {

    private lateinit var billingManager: BillingManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val database = AlacenaDatabase.getDatabase(this)
        billingManager = BillingManager(this)
        billingManager.startConnectionAndSync()

        enableEdgeToEdge()
        setContent {
            MiAlacenaTheme {
                val billingState by billingManager.state.collectAsState()
                AppNavigation(
                    database = database,
                    billingState = billingState,
                    onBuyPro = { billingManager.launchPurchase(this) },
                    onRestorePro = { billingManager.restorePurchases(showFeedback = true) },
                    onClearBillingMessage = { billingManager.clearStatusMessage() }
                )
            }
        }
    }

    override fun onDestroy() {
        billingManager.endConnection()
        super.onDestroy()
    }
}