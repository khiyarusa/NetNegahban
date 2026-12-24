package com.netnegahban.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.netnegahban.app.ui.NetNegahbanApp
import com.netnegahban.app.ui.theme.NetNegahbanTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NetNegahbanTheme {
                NetNegahbanApp()
            }
        }
    }
}
