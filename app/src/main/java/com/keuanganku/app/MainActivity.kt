package com.keuanganku.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import com.keuanganku.app.navigation.KeuangankuNavHost
import com.keuanganku.app.ui.theme.KeuangankuTheme

@Composable
fun KeuangankuApp(container: AppContainer) {
    KeuangankuTheme {
        KeuangankuNavHost(container = container)
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = (application as KeuangankuApplication).container
        setContent {
            KeuangankuApp(container = appContainer)
        }
    }
}
