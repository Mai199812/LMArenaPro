package com.nh.lmarenapro.navigation

import android.app.Activity
import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nh.lmarenapro.model.LogLevel
import com.nh.lmarenapro.model.LogSource
import com.nh.lmarenapro.model.NavDestination
import com.nh.lmarenapro.ui.components.FloatingMiniConsole
import com.nh.lmarenapro.ui.components.LMArenaBottomBar
import com.nh.lmarenapro.ui.components.LMArenaNavRail
import com.nh.lmarenapro.ui.screens.ConsoleScreen
import com.nh.lmarenapro.ui.screens.LibraryScreen
import com.nh.lmarenapro.ui.screens.SettingsScreen
import com.nh.lmarenapro.ui.screens.WebViewScreen
import com.nh.lmarenapro.ui.theme.LMArenaTheme
import com.nh.lmarenapro.viewmodel.MainViewModel

@Composable
fun LMArenaApp(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val colors = LMArenaTheme.colors
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val allImages by viewModel.images.collectAsStateWithLifecycle()
    val filteredImages by viewModel.filteredImages.collectAsStateWithLifecycle()
    val dateFilter by viewModel.dateFilter.collectAsStateWithLifecycle()
    val originFilter by viewModel.originFilter.collectAsStateWithLifecycle()
    val imageSearchQuery by viewModel.imageSearchQuery.collectAsStateWithLifecycle()
    val consoleLogs by viewModel.consoleLogs.collectAsStateWithLifecycle()
    val filteredConsoleLogs by viewModel.filteredConsoleLogs.collectAsStateWithLifecycle()
    val consoleFilter by viewModel.consoleFilter.collectAsStateWithLifecycle()
    val customScripts by viewModel.customScripts.collectAsStateWithLifecycle()
    val webState by viewModel.webState.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(NavDestination.WEBVIEW) }
    val snackbarHostState = remember { SnackbarHostState() }

    val view = LocalView.current
    LaunchedEffect(settings.fullscreenMode, settings.isDarkTheme) {
        val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !settings.isDarkTheme
        controller.isAppearanceLightNavigationBars = !settings.isDarkTheme
        if (settings.fullscreenMode) {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.statusBars())
        } else {
            controller.show(WindowInsetsCompat.Type.statusBars())
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.snackbarMessages.collect { msg ->
            snackbarHostState.showSnackbar(
                message = msg,
                duration = SnackbarDuration.Short
            )
        }
    }

    // Pressing Back on secondary tabs returns smoothly to WebView
    BackHandler(enabled = currentTab != NavDestination.WEBVIEW) {
        currentTab = NavDestination.WEBVIEW
    }

    val config = LocalConfiguration.current
    val useSideRail = config.orientation == Configuration.ORIENTATION_LANDSCAPE &&
        config.screenWidthDp >= 560
    val hideNavChrome = settings.fullscreenMode && currentTab == NavDestination.WEBVIEW
    val errorCount = consoleLogs.count { it.level == LogLevel.ERROR || it.source == LogSource.ERROR }

    val mainContent: @Composable (Modifier) -> Unit = { contentModifier ->
        Box(
            modifier = contentModifier
                .background(colors.background)
        ) {
            // Keep WebView mounted so switching tabs never loses active AI chats
            WebViewScreen(
                isSelectedTab = currentTab == NavDestination.WEBVIEW,
                settings = settings,
                webState = webState,
                customScripts = customScripts,
                recentLogs = consoleLogs,
                viewModel = viewModel,
                modifier = Modifier.fillMaxSize()
            )

            androidx.compose.animation.AnimatedVisibility(
                visible = currentTab == NavDestination.LIBRARY,
                enter = fadeIn() + slideInHorizontally { it / 10 },
                exit = fadeOut() + slideOutHorizontally { it / 10 },
                modifier = Modifier.fillMaxSize()
            ) {
                LibraryScreen(
                    allImages = allImages,
                    filteredImages = filteredImages,
                    dateFilter = dateFilter,
                    originFilter = originFilter,
                    searchQuery = imageSearchQuery,
                    viewModel = viewModel,
                    modifier = Modifier.fillMaxSize()
                )
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = currentTab == NavDestination.CONSOLE,
                enter = fadeIn() + slideInHorizontally { it / 10 },
                exit = fadeOut() + slideOutHorizontally { it / 10 },
                modifier = Modifier.fillMaxSize()
            ) {
                ConsoleScreen(
                    allLogs = consoleLogs,
                    filteredLogs = filteredConsoleLogs,
                    filter = consoleFilter,
                    settings = settings,
                    viewModel = viewModel,
                    modifier = Modifier.fillMaxSize()
                )
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = currentTab == NavDestination.SETTINGS,
                enter = fadeIn() + slideInHorizontally { it / 10 },
                exit = fadeOut() + slideOutHorizontally { it / 10 },
                modifier = Modifier.fillMaxSize()
            ) {
                SettingsScreen(
                    settings = settings,
                    customScripts = customScripts,
                    imageCount = allImages.size,
                    viewModel = viewModel,
                    onNavigateToWebView = { currentTab = NavDestination.WEBVIEW },
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Non-invasive minimizable floating console
            if (currentTab != NavDestination.CONSOLE) {
                FloatingMiniConsole(
                    visible = settings.miniConsoleVisible,
                    expanded = settings.miniConsoleExpanded,
                    logs = consoleLogs,
                    onSetExpanded = { viewModel.setMiniConsoleExpanded(it) },
                    onHide = { viewModel.setMiniConsoleVisible(false) },
                    onClear = { viewModel.clearConsoleLogs() },
                    onOpenFullConsole = {
                        viewModel.setMiniConsoleExpanded(false)
                        currentTab = NavDestination.CONSOLE
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                )
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(14.dp),
                    containerColor = colors.surfaceElevated,
                    contentColor = colors.textPrimary,
                    actionColor = colors.accent
                )
            }
        }
    }

    if (useSideRail) {
        Row(
            modifier = modifier
                .fillMaxSize()
                .background(colors.background)
        ) {
            if (!hideNavChrome) {
                LMArenaNavRail(
                    current = currentTab,
                    imageCount = allImages.size,
                    errorCount = errorCount,
                    onSelect = { currentTab = it }
                )
            }
            mainContent(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(colors.background)
        ) {
            mainContent(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )
            if (!hideNavChrome) {
                LMArenaBottomBar(
                    current = currentTab,
                    imageCount = allImages.size,
                    errorCount = errorCount,
                    onSelect = { currentTab = it }
                )
            }
        }
    }
}
