package com.stockflow.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.stockflow.app.ui.screens.BulkEntryScreen
import com.stockflow.app.ui.screens.InventoryScreen
import com.stockflow.app.ui.screens.ItemEditScreen
import com.stockflow.app.ui.screens.ScanScreen
import com.stockflow.app.viewmodel.StockViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { StockFlowApp() }
    }
}

@Composable
fun StockFlowApp() {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
    ) {
        Surface {
            val navController = rememberNavController()
            val viewModel: StockViewModel = viewModel()

            NavHost(navController = navController, startDestination = "inventory") {
                composable("inventory") {
                    InventoryScreen(
                        viewModel = viewModel,
                        onAdd = { navController.navigate("item/0") },
                        onOpen = { id -> navController.navigate("item/$id") },
                        onScan = { navController.navigate("scan") },
                        onBulk = { navController.navigate("bulk") }
                    )
                }
                composable(
                    route = "item/{itemId}",
                    arguments = listOf(navArgument("itemId") { type = NavType.LongType })
                ) { entry ->
                    ItemEditScreen(
                        viewModel = viewModel,
                        itemId = entry.arguments?.getLong("itemId") ?: 0L,
                        onDone = { navController.popBackStack() }
                    )
                }
                composable("scan") {
                    ScanScreen(
                        viewModel = viewModel,
                        onScanned = {
                            navController.navigate("bulk") { popUpTo("inventory") }
                        },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable("bulk") {
                    BulkEntryScreen(
                        viewModel = viewModel,
                        onDone = { navController.popBackStack("inventory", inclusive = false) },
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}
