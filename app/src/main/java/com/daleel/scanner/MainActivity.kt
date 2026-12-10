package com.daleel.scanner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.daleel.scanner.domain.ProductKind
import com.daleel.scanner.ui.ai.AiPhotoScreen
import com.daleel.scanner.ui.history.HistoryScreen
import com.daleel.scanner.ui.label.LabelScanScreen
import com.daleel.scanner.ui.result.ResultScreen
import com.daleel.scanner.ui.result.ResultViewModel
import com.daleel.scanner.ui.scan.ScanScreen
import com.daleel.scanner.ui.settings.SettingsScreen
import com.daleel.scanner.ui.theme.DaleelColors
import com.daleel.scanner.ui.theme.DaleelTheme

private object Routes {
    const val SCAN = "scan"
    const val HISTORY = "history"
    const val RESULT = "result/{kind}/{barcode}"
    const val LABEL = "label/{kind}/{barcode}"
    const val AI = "ai/{kind}/{barcode}"
    const val SETTINGS = "settings"
    fun ai(kind: ProductKind, barcode: String) = "ai/${kind.name}/$barcode"
    fun result(kind: ProductKind, barcode: String) = "result/${kind.name}/$barcode"
    fun label(kind: ProductKind, barcode: String) = "label/${kind.name}/$barcode"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as DaleelApp

        setContent {
            DaleelTheme {
                val nav = rememberNavController()
                val backStack by nav.currentBackStackEntryAsState()
                val route = backStack?.destination?.route
                val history by app.history.entries.collectAsStateWithLifecycle()
                val geminiKey by app.settings.geminiKey.collectAsStateWithLifecycle()

                fun openTab(target: String) = nav.navigate(target) {
                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }

                Scaffold(
                    containerColor = DaleelColors.Ground,
                    bottomBar = {
                        if (route == Routes.SCAN || route == Routes.HISTORY || route == Routes.SETTINGS) {
                            NavigationBar(containerColor = Color.White) {
                                val colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = DaleelColors.Green,
                                    selectedTextColor = DaleelColors.Green,
                                    indicatorColor = Color(0xFFE3F3EA),
                                )
                                NavigationBarItem(
                                    selected = route == Routes.SCAN,
                                    onClick = { openTab(Routes.SCAN) },
                                    icon = { Icon(Icons.Outlined.QrCodeScanner, null) },
                                    label = { Text(stringResource(R.string.tab_scan)) },
                                    colors = colors,
                                )
                                NavigationBarItem(
                                    selected = route == Routes.HISTORY,
                                    onClick = { openTab(Routes.HISTORY) },
                                    icon = { Icon(Icons.Outlined.History, null) },
                                    label = { Text(stringResource(R.string.tab_history)) },
                                    colors = colors,
                                )
                                NavigationBarItem(
                                    selected = route == Routes.SETTINGS,
                                    onClick = { openTab(Routes.SETTINGS) },
                                    icon = { Icon(Icons.Outlined.Settings, null) },
                                    label = { Text(stringResource(R.string.tab_settings)) },
                                    colors = colors,
                                )
                            }
                        }
                    },
                ) { padding ->
                    NavHost(
                        navController = nav,
                        startDestination = Routes.SCAN,
                        // Screens draw behind the status bar themselves; only keep clear of the bottom bar.
                        modifier = Modifier.fillMaxSize().padding(bottom = padding.calculateBottomPadding()),
                    ) {
                        composable(Routes.SCAN) {
                            ScanScreen(
                                lastScanned = history.firstOrNull(),
                                onBarcode = { code, kind -> nav.navigate(Routes.result(kind, code)) },
                                onOpenEntry = { nav.navigate(Routes.result(it.kind, it.barcode)) },
                                onAiPhoto = { kind -> nav.navigate(Routes.ai(kind, "new")) },
                            )
                        }
                        composable(Routes.SETTINGS) {
                            SettingsScreen(
                                geminiKey = geminiKey,
                                onSaveKey = { app.settings.setGeminiKey(it) },
                                onTestKey = { app.gemini.checkKey(it) },
                            )
                        }
                        composable(
                            Routes.AI,
                            arguments = listOf(
                                navArgument("kind") { type = NavType.StringType },
                                navArgument("barcode") { type = NavType.StringType },
                            ),
                        ) { entry ->
                            val kind = runCatching { ProductKind.valueOf(entry.arguments?.getString("kind").orEmpty()) }
                                .getOrDefault(ProductKind.FOOD)
                            val given = entry.arguments?.getString("barcode").orEmpty()
                            // From the Scan screen there is no barcode, so the product gets its own id.
                            val barcode = remember(given) {
                                if (given == "new" || given.isEmpty()) ResultViewModel.AI_PREFIX + System.currentTimeMillis() else given
                            }
                            AiPhotoScreen(
                                kind = kind,
                                barcode = barcode,
                                apiKey = geminiKey,
                                gemini = app.gemini,
                                onBack = { nav.popBackStack() },
                                onOpenSettings = { openTab(Routes.SETTINGS) },
                                onDone = { product ->
                                    app.localProducts.save(product)
                                    nav.navigate(Routes.result(product.kind, product.barcode)) {
                                        // From Scan: replace this screen. From "not found": replace that result too.
                                        if (given == "new") popUpTo(Routes.AI) { inclusive = true } else popUpTo(Routes.RESULT) { inclusive = true }
                                    }
                                },
                            )
                        }
                        composable(Routes.HISTORY) {
                            HistoryScreen(history) { nav.navigate(Routes.result(it.kind, it.barcode)) }
                        }
                        composable(
                            Routes.RESULT,
                            arguments = listOf(
                                navArgument("kind") { type = NavType.StringType },
                                navArgument("barcode") { type = NavType.StringType },
                            ),
                        ) { entry ->
                            val barcode = entry.arguments?.getString("barcode").orEmpty()
                            val kind = runCatching { ProductKind.valueOf(entry.arguments?.getString("kind").orEmpty()) }
                                .getOrDefault(ProductKind.FOOD)
                            val arabic = LocalConfiguration.current.locales[0].language == "ar"
                            val vm: ResultViewModel = viewModel(
                                factory = ResultViewModel.factory(app.repository, app.history, app.localProducts, barcode, kind, arabic),
                            )
                            ResultScreen(
                                vm,
                                barcode,
                                onBack = { nav.popBackStack() },
                                onPhotographLabel = { nav.navigate(Routes.label(kind, barcode)) },
                                onAiPhoto = { nav.navigate(Routes.ai(kind, barcode)) },
                            )
                        }
                        composable(
                            Routes.LABEL,
                            arguments = listOf(
                                navArgument("kind") { type = NavType.StringType },
                                navArgument("barcode") { type = NavType.StringType },
                            ),
                        ) { entry ->
                            val barcode = entry.arguments?.getString("barcode").orEmpty()
                            val kind = runCatching { ProductKind.valueOf(entry.arguments?.getString("kind").orEmpty()) }
                                .getOrDefault(ProductKind.FOOD)
                            LabelScanScreen(
                                barcode = barcode,
                                kind = kind,
                                onBack = { nav.popBackStack() },
                                onDone = { product ->
                                    app.localProducts.save(product)
                                    // Replace "not found" and this screen with a fresh result for the saved product.
                                    nav.navigate(Routes.result(product.kind, barcode)) {
                                        popUpTo(Routes.RESULT) { inclusive = true }
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
