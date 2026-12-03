package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.VideoSettings
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.VideoSettings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.ui.screens.CompressScreen
import com.example.ui.screens.DocumentScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ImageScreen
import com.example.ui.screens.VideoScreen
import com.example.ui.theme.AksataBorder
import com.example.ui.theme.AksataInk
import com.example.ui.theme.AksataInkMuted
import com.example.ui.theme.AksataRed
import com.example.ui.theme.AksataRoseContainer
import com.example.ui.theme.AksataWhite
import kotlinx.serialization.Serializable

@Serializable object HomeRoute
@Serializable object DocumentRoute
@Serializable object ImageRoute
@Serializable object CompressRoute
@Serializable object VideoRoute
@Serializable object HistoryRoute

private data class NavTab(
    val route: Any,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val mainTabs = listOf(
    NavTab(HomeRoute, "Beranda", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    NavTab(DocumentRoute, "Dokumen", Icons.Filled.Description, Icons.Outlined.Description, "nav_document"),
    NavTab(ImageRoute, "Gambar", Icons.Filled.Image, Icons.Outlined.Image, "nav_image"),
    NavTab(CompressRoute, "Kompres", Icons.Filled.FolderZip, Icons.Outlined.FolderZip, "nav_compress"),
    NavTab(VideoRoute, "Video", Icons.Filled.VideoSettings, Icons.Outlined.VideoSettings, "nav_video")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AksataApp(
    viewModel: AksataViewModel = viewModel()
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val docState by viewModel.docState.collectAsStateWithLifecycle()
    val imageState by viewModel.imageState.collectAsStateWithLifecycle()
    val compressState by viewModel.compressState.collectAsStateWithLifecycle()
    val videoState by viewModel.videoState.collectAsStateWithLifecycle()
    val historyItems by viewModel.historyItems.collectAsStateWithLifecycle()

    val isHistoryScreen = currentDestination?.hasRoute(HistoryRoute::class) == true
    val isHomeScreen = currentDestination?.hasRoute(HomeRoute::class) != false &&
        currentDestination?.hasRoute(DocumentRoute::class) != true &&
        currentDestination?.hasRoute(ImageRoute::class) != true &&
        currentDestination?.hasRoute(CompressRoute::class) != true &&
        currentDestination?.hasRoute(VideoRoute::class) != true &&
        !isHistoryScreen

    val screenTitle = when {
        currentDestination?.hasRoute(DocumentRoute::class) == true -> "Konversi Dokumen"
        currentDestination?.hasRoute(ImageRoute::class) == true -> "Konversi Gambar"
        currentDestination?.hasRoute(CompressRoute::class) == true -> "Kompresi File"
        currentDestination?.hasRoute(VideoRoute::class) == true -> "Video & Metadata"
        isHistoryScreen -> "Riwayat Lokal"
        else -> "Aksata Tools"
    }

    fun navigateToTab(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(AksataWhite)
    ) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = AksataWhite,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AksataWhite)
                        .windowInsetsPadding(WindowInsets.statusBars)
                ) {
                    TopAppBar(
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (isHomeScreen) {
                                    Image(
                                        painter = painterResource(id = R.drawable.aksata_gear_logo_1796290242573),
                                        contentDescription = "Logo Aksata Tools",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                }
                                Text(
                                    text = screenTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = AksataInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        navigationIcon = {
                            if (isHistoryScreen) {
                                IconButton(
                                    onClick = { navController.popBackStack() },
                                    modifier = Modifier.testTag("topbar_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Kembali",
                                        tint = AksataInk
                                    )
                                }
                            }
                        },
                        actions = {
                            if (!isHistoryScreen) {
                                IconButton(
                                    onClick = { navController.navigate(HistoryRoute) },
                                    modifier = Modifier.testTag("topbar_history_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.History,
                                        contentDescription = "Riwayat Lokal",
                                        tint = AksataRed
                                    )
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = AksataWhite,
                            titleContentColor = AksataInk
                        )
                    )
                    HorizontalDivider(thickness = 1.dp, color = AksataBorder)
                }
            },
            bottomBar = {
                if (!useNavigationRail && !isHistoryScreen) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(AksataWhite)
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        HorizontalDivider(thickness = 1.dp, color = AksataBorder)
                        NavigationBar(
                            containerColor = AksataWhite,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets(0, 0, 0, 0)
                        ) {
                            mainTabs.forEach { tab ->
                                val selected = currentDestination?.hasRoute(tab.route::class) == true
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = AksataRed,
                                        selectedTextColor = AksataRed,
                                        indicatorColor = AksataRoseContainer,
                                        unselectedIconColor = AksataInkMuted,
                                        unselectedTextColor = AksataInkMuted
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail && !isHistoryScreen) {
                    NavigationRail(
                        containerColor = AksataWhite,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        Spacer(modifier = Modifier.weight(0.1f))
                        mainTabs.forEach { tab ->
                            val selected = currentDestination?.hasRoute(tab.route::class) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = AksataRed,
                                    selectedTextColor = AksataRed,
                                    indicatorColor = AksataRoseContainer,
                                    unselectedIconColor = AksataInkMuted,
                                    unselectedTextColor = AksataInkMuted
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                    VerticalDivider(thickness = 1.dp, color = AksataBorder)
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = HomeRoute,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable<HomeRoute> {
                            HomeScreen(
                                recentHistory = historyItems,
                                onOpenDocument = { navigateToTab(DocumentRoute) },
                                onOpenImage = { navigateToTab(ImageRoute) },
                                onOpenCompress = { navigateToTab(CompressRoute) },
                                onOpenVideo = { navigateToTab(VideoRoute) },
                                onOpenHistory = { navController.navigate(HistoryRoute) }
                            )
                        }
                        composable<DocumentRoute> {
                            DocumentScreen(
                                state = docState,
                                onFilesPicked = viewModel::setDocumentFiles,
                                onSelectTarget = viewModel::selectDocumentTarget,
                                onClearFiles = viewModel::clearDocumentSelection,
                                onConvert = viewModel::convertDocument
                            )
                        }
                        composable<ImageRoute> {
                            ImageScreen(
                                state = imageState,
                                onImagesPicked = viewModel::setImageFiles,
                                onUpdateConfig = viewModel::updateImageConfig,
                                onClearFiles = viewModel::clearImageSelection,
                                onConvert = viewModel::convertImages
                            )
                        }
                        composable<CompressRoute> {
                            CompressScreen(
                                state = compressState,
                                onModeChange = viewModel::setCompressMode,
                                onFilesPicked = viewModel::setCompressFiles,
                                onUpdateSettings = viewModel::updateCompressSettings,
                                onRunCompression = viewModel::runCompression
                            )
                        }
                        composable<VideoRoute> {
                            VideoScreen(
                                state = videoState,
                                onVideoPicked = viewModel::setVideoFile,
                                onUpdateOptions = viewModel::updateVideoOptions,
                                onUpdateMetadata = viewModel::updateEditableVideoMetadata,
                                onProcessVideo = viewModel::processVideo,
                                onCancelProcessing = viewModel::cancelVideoProcessing
                            )
                        }
                        composable<HistoryRoute> {
                            HistoryScreen(
                                items = historyItems,
                                onDeleteItem = viewModel::deleteHistoryItem,
                                onClearAll = viewModel::clearAllHistory
                            )
                        }
                    }
                }
            }
        }
    }
}
