package com.example.pdvasgard

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pdvasgard.ui.MainScreen
import com.example.pdvasgard.ui.theme.AsgardTheme
import com.example.pdvasgard.viewmodel.ComandaViewModel
import com.example.pdvasgard.viewmodel.DayViewModel
import com.example.pdvasgard.viewmodel.OperatorViewModel
import com.example.pdvasgard.viewmodel.ProductViewModel

class  MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        // Tema escuro: ícones claros nas barras do sistema, barras transparentes (edge-to-edge)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            AsgardTheme {
                val productViewModel: ProductViewModel = viewModel()
                val comandaViewModel: ComandaViewModel = viewModel()
                val operatorViewModel: OperatorViewModel = viewModel()
                val dayViewModel: DayViewModel = viewModel()
                MainScreen(
                    productViewModel = productViewModel,
                    comandaViewModel = comandaViewModel,
                    operatorViewModel = operatorViewModel,
                    dayViewModel = dayViewModel
                )
            }
        }
    }
}
