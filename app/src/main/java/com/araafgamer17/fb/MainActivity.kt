package com.araafgamer17.fb

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.araafgamer17.fb.data.AppFilesStorage
import com.araafgamer17.fb.data.ThemeMode
import com.araafgamer17.fb.ui.FbBrowserScreen
import com.araafgamer17.fb.ui.FbPlusEvent
import com.araafgamer17.fb.ui.FbPlusViewModel
import com.araafgamer17.fb.ui.SettingsScreen
import com.araafgamer17.fb.ui.theme.FbPlusTheme
import com.araafgamer17.fb.webview.rememberRetainedFbWebView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object FbPlusRoutes {
    const val ROUTE_FEED = "feed"
    const val ROUTE_SETTINGS = "settings"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Ensure /storage/emulated/0/Android/data/com.araafgamer17.fb/files/ exists on first launch
        lifecycleScope.launch(Dispatchers.IO) {
            AppFilesStorage.ensureInitialized(applicationContext)
        }

        setContent {
            FbPlusApp()
        }
    }
}

@Composable
fun FbPlusApp(viewModel: FbPlusViewModel = viewModel()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val webUiState by viewModel.webUiState.collectAsStateWithLifecycle()
    val longPressTarget by viewModel.longPressTarget.collectAsStateWithLifecycle()

    val systemDark = isSystemInDarkTheme()
    val isDarkTheme = when (settings.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    FbPlusTheme(
        themeMode = settings.themeMode,
        dynamicColor = settings.dynamicColor,
    ) {
        val context = LocalContext.current
        val navController = rememberNavController()
        val snackbarHostState = remember { SnackbarHostState() }

        val (retainedWebView, scrollBridge) = rememberRetainedFbWebView(
            context = context,
            initialSettings = settings,
            isDarkTheme = isDarkTheme,
            viewModel = viewModel,
        )

        LaunchedEffect(viewModel) {
            viewModel.events.collect { event ->
                if (event is FbPlusEvent.ShowMessage) {
                    snackbarHostState.showSnackbar(context.getString(event.textResId))
                }
            }
        }

        NavHost(
            navController = navController,
            startDestination = FbPlusRoutes.ROUTE_FEED,
        ) {
            composable(FbPlusRoutes.ROUTE_FEED) {
                FbBrowserScreen(
                    webView = retainedWebView,
                    scrollBridge = scrollBridge,
                    settings = settings,
                    webUiState = webUiState,
                    longPressTarget = longPressTarget,
                    snackbarHostState = snackbarHostState,
                    viewModel = viewModel,
                    onOpenSettings = {
                        navController.navigate(FbPlusRoutes.ROUTE_SETTINGS) {
                            launchSingleTop = true
                        }
                    },
                )
            }
            composable(FbPlusRoutes.ROUTE_SETTINGS) {
                SettingsScreen(
                    settings = settings,
                    snackbarHostState = snackbarHostState,
                    viewModel = viewModel,
                    onNavigateBack = { navController.popBackStack() },
                )
            }
        }
    }
}
