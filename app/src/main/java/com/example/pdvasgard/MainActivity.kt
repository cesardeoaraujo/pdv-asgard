package com.example.pdvasgard

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pdvasgard.ui.MainScreen
import com.example.pdvasgard.ui.theme.PDVAsgardTheme
import com.example.pdvasgard.viewmodel.ComandaViewModel
import com.example.pdvasgard.viewmodel.DayViewModel
import com.example.pdvasgard.viewmodel.OperatorViewModel
import com.example.pdvasgard.viewmodel.ProductViewModel

class  MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PDVAsgardTheme {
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
