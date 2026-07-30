package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.DownloadItem
import com.example.ui.screens.*
import com.example.ui.theme.FirstAppTheme
import com.example.ui.viewmodel.*

sealed class NavTab(val route: String, val title: String, val selectedIcon: ImageVector, val unselectedIcon: ImageVector) {
    object Home : NavTab("home", "Home", Icons.Filled.Home, Icons.Outlined.Home)
    object Download : NavTab("download", "Analyze", Icons.Filled.TravelExplore, Icons.Outlined.TravelExplore)
    object Queue : NavTab("queue", "Queue", Icons.Filled.Download, Icons.Outlined.Download)
    object Files : NavTab("files", "Files", Icons.Filled.Folder, Icons.Outlined.Folder)
    object Settings : NavTab("settings", "Settings", Icons.Filled.Settings, Icons.Outlined.Settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val settingsViewModel: SettingsViewModel = viewModel()
            val themeMode by settingsViewModel.themeMode.collectAsState()

            val isDark = when (themeMode) {
                AppThemeMode.DARK -> true
                AppThemeMode.LIGHT -> false
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            FirstAppTheme(darkTheme = isDark) {
                MainAppContainer(settingsViewModel = settingsViewModel)
            }
        }
    }
}

@Composable
fun MainAppContainer(settingsViewModel: SettingsViewModel) {
    val homeViewModel: HomeViewModel = viewModel()
    val downloadViewModel: DownloadViewModel = viewModel()
    val fileManagerViewModel: FileManagerViewModel = viewModel()
    val playerViewModel: PlayerViewModel = viewModel()

    var currentTab by remember { mutableStateOf<NavTab>(NavTab.Home) }
    var activePlayerMedia by remember { mutableStateOf<DownloadItem?>(null) }
    var passUrlToAnalyze by remember { mutableStateOf<String?>(null) }

    val tabs = listOf(
        NavTab.Home,
        NavTab.Download,
        NavTab.Queue,
        NavTab.Files,
        NavTab.Settings
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar(
                windowInsets = WindowInsets.navigationBars
            ) {
                tabs.forEach { tab ->
                    val selected = currentTab.route == tab.route
                    NavigationBarItem(
                        selected = selected,
                        onClick = { currentTab = tab },
                        icon = {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.title
                            )
                        },
                        label = { Text(tab.title) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                NavTab.Home -> {
                    HomeScreen(
                        viewModel = homeViewModel,
                        onNavigateToAnalyze = { url ->
                            passUrlToAnalyze = url
                            currentTab = NavTab.Download
                        },
                        onNavigateToQueue = { currentTab = NavTab.Queue },
                        onNavigateToSettings = { currentTab = NavTab.Settings },
                        onPlayMedia = { item -> activePlayerMedia = item }
                    )
                }
                NavTab.Download -> {
                    DownloadScreen(
                        viewModel = downloadViewModel,
                        initialUrl = passUrlToAnalyze,
                        onDownloadStarted = {
                            passUrlToAnalyze = null
                            currentTab = NavTab.Queue
                        }
                    )
                }
                NavTab.Queue -> {
                    QueueScreen(
                        viewModel = homeViewModel,
                        onPlayMedia = { item -> activePlayerMedia = item }
                    )
                }
                NavTab.Files -> {
                    FileManagerScreen(
                        viewModel = fileManagerViewModel,
                        onPlayMedia = { item -> activePlayerMedia = item }
                    )
                }
                NavTab.Settings -> {
                    SettingsScreen(viewModel = settingsViewModel)
                }
            }

            // Media Player Overlay Dialog
            activePlayerMedia?.let { media ->
                MediaPlayerDialog(
                    item = media,
                    viewModel = playerViewModel,
                    onDismiss = { activePlayerMedia = null }
                )
            }
        }
    }
}
