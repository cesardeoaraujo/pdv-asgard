package com.example.pdvasgard.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.pdvasgard.ui.components.AsgardBottomBar
import com.example.pdvasgard.ui.components.AsgardNavItem
import com.example.pdvasgard.viewmodel.ComandaViewModel
import com.example.pdvasgard.viewmodel.DayViewModel
import com.example.pdvasgard.viewmodel.OperatorViewModel
import com.example.pdvasgard.viewmodel.ProductViewModel

sealed class Screen(val title: String, val icon: ImageVector) {
    object Comandas : Screen("Comandas", Icons.Default.Groups)
    object Day : Screen("Dia", Icons.Default.DateRange)
    object Products : Screen("Produtos", Icons.Default.Inventory)
    object Config : Screen("Config", Icons.Default.Settings)
}

@Composable
fun MainScreen(
    productViewModel: ProductViewModel,
    comandaViewModel: ComandaViewModel,
    operatorViewModel: OperatorViewModel,
    dayViewModel: DayViewModel
) {
    var currentScreen by remember { mutableStateOf<Screen>(Screen.Comandas) }
    val items = listOf(Screen.Comandas, Screen.Day, Screen.Products, Screen.Config)

    // Com tela de ponta a ponta (edge-to-edge), o teclado não redimensiona a tela sozinho.
    // imePadding() faz o conteúdo subir acima do teclado, para o campo em edição continuar visível.
    // As telas cuidam da barra de status (topo); a barra inferior cuida da barra de navegação.
    Scaffold(
        modifier = Modifier.imePadding(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            AsgardBottomBar(
                items = items.map { AsgardNavItem(it.title, it.icon) },
                selectedIndex = items.indexOf(currentScreen),
                onSelect = { currentScreen = items[it] }
            )
        }
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            color = MaterialTheme.colorScheme.background
        ) {
            when (currentScreen) {
                is Screen.Comandas -> ComandasScreen(
                    viewModel = comandaViewModel,
                    operatorViewModel = operatorViewModel
                )
                is Screen.Day -> DayScreen(viewModel = dayViewModel)
                is Screen.Products -> ProductsScreen(viewModel = productViewModel)
                is Screen.Config -> ConfigScreen(viewModel = operatorViewModel)
            }
        }
    }
}
