package com.randall.mialacena

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.randall.mialacena.ui.theme.MiAlacenaTheme
import data.local.AlacenaDatabase
import ui.navigation.AppNavigation

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val database = AlacenaDatabase.getDatabase(this)

        enableEdgeToEdge()
        setContent {
            MiAlacenaTheme {
                AppNavigation()
            }
        }
    }
}