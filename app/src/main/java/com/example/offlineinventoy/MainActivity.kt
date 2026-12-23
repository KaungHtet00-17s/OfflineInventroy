package com.example.offlineinventoy

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.offlineinventoy.ui.InventoryAppShell
import com.example.offlineinventoy.ui.theme.OfflineInventoyTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OfflineInventoyTheme {
                InventoryAppShell()
            }
        }
    }
}
