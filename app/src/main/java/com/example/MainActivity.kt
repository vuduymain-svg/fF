package com.example

import android.Manifest
import android.app.Activity
import android.content.Context
import android.media.projection.MediaProjectionConfig
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.TftViewModel
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LogsSettingsScreen
import com.example.ui.screens.RulesScreen
import com.example.ui.theme.HextechCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.TftAutoTheme
import kotlinx.coroutines.launch

enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DASHBOARD("Tổng quan", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    RULES("Điểm chạm", Icons.Filled.TouchApp, Icons.Outlined.TouchApp),
    LOGS("Nhật ký", Icons.Filled.History, Icons.Outlined.History)
}

class MainActivity : ComponentActivity() {

    private val viewModel: TftViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TftAutoTheme {
                TftAutoApp(viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TftAutoApp(viewModel: TftViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val rules by viewModel.rules.collectAsStateWithLifecycle()
    val installedTftPkg by viewModel.installedTftPackage.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(MainTab.DASHBOARD) }

    // Refresh permissions whenever returning from Android System Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Back from secondary tabs returns to Dashboard
    BackHandler(enabled = currentTab != MainTab.DASHBOARD) {
        currentTab = MainTab.DASHBOARD
    }

    val mediaProjectionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            viewModel.startVisionService(result.resultCode, result.data!!)
            scope.launch {
                snackbarHostState.showSnackbar("Đã bật nhìn màn hình & hiện bảng điều khiển nổi!")
            }
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Bạn chưa cấp quyền chụp màn hình cho TFT Auto.")
            }
        }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshPermissions()
    }

    val requestScreenCapture = {
        val mpm = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        val captureIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            mpm.createScreenCaptureIntent(MediaProjectionConfig.createConfigForDefaultDisplay())
        } else {
            mpm.createScreenCaptureIntent()
        }
        mediaProjectionLauncher.launch(captureIntent)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = "TFT Auto • Treo Máy",
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = ObsidianBg,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    )
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(containerColor = ObsidianSurface) {
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = HextechCyan,
                                    selectedTextColor = HextechCyan,
                                    indicatorColor = ObsidianSurfaceVariant
                                )
                            )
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
                if (useNavRail) {
                    NavigationRail(containerColor = ObsidianSurface) {
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = HextechCyan,
                                    selectedTextColor = HextechCyan,
                                    indicatorColor = ObsidianSurfaceVariant
                                )
                            )
                        }
                    }
                }

                when (currentTab) {
                    MainTab.DASHBOARD -> DashboardScreen(
                        telemetry = telemetry,
                        permissions = permissions,
                        settings = settings,
                        hasTftInstalled = installedTftPkg != null,
                        onRequestStartVision = requestScreenCapture,
                        onToggleBot = { viewModel.toggleBotActive() },
                        onStopVision = { viewModel.stopVisionService() },
                        onLaunchTft = {
                            if (!viewModel.launchTftGame()) {
                                scope.launch {
                                    snackbarHostState.showSnackbar("Không tìm thấy app Đấu Trường Chân Lý (TFT) trên máy.")
                                }
                            }
                        },
                        onOpenAccessibilitySettings = {
                            context.startActivity(viewModel.buildAccessibilitySettingsIntent())
                        },
                        onOpenOverlaySettings = {
                            context.startActivity(viewModel.buildOverlaySettingsIntent())
                        },
                        onOpenAppDetails = {
                            context.startActivity(viewModel.buildAppDetailsSettingsIntent())
                        },
                        onRequestNotificationPermission = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        onSelectPresetMode = { mode -> viewModel.selectPresetMode(mode) }
                    )

                    MainTab.RULES -> RulesScreen(
                        rules = rules,
                        isVisionRunning = telemetry.isVisionRunning,
                        onToggleRule = { viewModel.toggleRuleEnabled(it) },
                        onSaveRule = { viewModel.upsertRule(it) },
                        onDeleteRule = { viewModel.deleteRule(it) },
                        onResetDefaults = { viewModel.resetDefaultRules() },
                        onPickFromScreen = { ruleId ->
                            if (!telemetry.isVisionRunning) {
                                scope.launch {
                                    snackbarHostState.showSnackbar("Hãy bấm 'Bắt đầu nhìn & Treo TFT' ở tab Tổng quan trước khi chấm điểm trên màn hình.")
                                }
                            } else {
                                viewModel.openCrosshairPicker(ruleId)
                                scope.launch {
                                    snackbarHostState.showSnackbar("Đã mở tâm ngắm nổi! Hãy chuyển sang game TFT, kéo tâm vào nút cần bấm rồi chọn 'Lưu điểm'.")
                                }
                            }
                        },
                        onCreateNewRule = { viewModel.createEmptyCustomRule() }
                    )

                    MainTab.LOGS -> LogsSettingsScreen(
                        settings = settings,
                        logs = telemetry.logs,
                        onUpdateSettings = { transform -> viewModel.updateSettings(transform) }
                    )
                }
            }
        }
    }
}
