package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AutomationSettings
import com.example.model.TftPresetMode
import com.example.model.VisionTelemetry
import com.example.ui.PermissionStatus
import com.example.ui.theme.ArcaneGold
import com.example.ui.theme.CrimsonStop
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.HextechCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant

@Composable
fun DashboardScreen(
    telemetry: VisionTelemetry,
    permissions: PermissionStatus,
    settings: AutomationSettings,
    hasTftInstalled: Boolean,
    onRequestStartVision: () -> Unit,
    onToggleBot: () -> Unit,
    onStopVision: () -> Unit,
    onLaunchTft: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onOpenAppDetails: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onSelectPresetMode: (TftPresetMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val allCoreReady = permissions.accessibilityEnabled && permissions.overlayEnabled

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                HeroControlCard(
                    telemetry = telemetry,
                    allCoreReady = allCoreReady,
                    hasTftInstalled = hasTftInstalled,
                    onRequestStartVision = onRequestStartVision,
                    onToggleBot = onToggleBot,
                    onStopVision = onStopVision,
                    onLaunchTft = onLaunchTft
                )
            }

            item {
                PermissionChecklistCard(
                    permissions = permissions,
                    onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                    onOpenOverlaySettings = onOpenOverlaySettings,
                    onOpenAppDetails = onOpenAppDetails,
                    onRequestNotificationPermission = onRequestNotificationPermission
                )
            }

            item {
                TelemetryMetricsRow(telemetry = telemetry)
            }

            item {
                PresetModeSection(
                    selectedMode = settings.presetMode,
                    onSelectMode = onSelectPresetMode
                )
            }

            item {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun HeroControlCard(
    telemetry: VisionTelemetry,
    allCoreReady: Boolean,
    hasTftInstalled: Boolean,
    onRequestStartVision: () -> Unit,
    onToggleBot: () -> Unit,
    onStopVision: () -> Unit,
    onLaunchTft: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(
            1.dp,
            if (telemetry.isBotActive) EmeraldActive.copy(alpha = 0.65f) else ObsidianOutline
        ),
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_tft_hero_banner_1797500054122),
                contentDescription = "Nền chiến thuật Hextech",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .clip(MaterialTheme.shapes.large),
                alpha = 0.38f
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                ObsidianBg.copy(alpha = 0.45f),
                                ObsidianSurface.copy(alpha = 0.94f)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "TFT AUTO VISION",
                            style = MaterialTheme.typography.labelLarge,
                            color = HextechCyan
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (telemetry.isVisionRunning) telemetry.currentPhaseLabel
                            else "Treo máy nhìn màn hình trực tiếp",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    StatusBadge(
                        isRunning = telemetry.isVisionRunning,
                        isBotActive = telemetry.isBotActive
                    )
                }

                Text(
                    text = if (telemetry.isVisionRunning) {
                        "Độ phân giải theo dõi: ${telemetry.screenWidthPx}×${telemetry.screenHeightPx} • " +
                            if (telemetry.isLandscapeDetected) "Đang ở màn hình ngang TFT" else "Hãy xoay ngang hoặc mở TFT"
                    } else {
                        "Kết hợp MediaProjection nhìn màn hình theo thời gian thực và Trợ năng tự chạm để tự nhận trận, mua XP và treo vé sự kiện."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!telemetry.isVisionRunning) {
                        Button(
                            onClick = onRequestStartVision,
                            enabled = allCoreReady,
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("start_vision_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HextechCyan,
                                contentColor = ObsidianBg,
                                disabledContainerColor = ObsidianSurfaceVariant,
                                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Visibility,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (allCoreReady) "Bắt đầu nhìn & Treo TFT" else "Cần cấp đủ 2 quyền dưới",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Button(
                            onClick = onToggleBot,
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("toggle_bot_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (telemetry.isBotActive) ArcaneGold else EmeraldActive,
                                contentColor = ObsidianBg
                            )
                        ) {
                            Icon(
                                imageVector = if (telemetry.isBotActive) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (telemetry.isBotActive) "Tạm dừng" else "Tiếp tục chạy")
                        }

                        OutlinedButton(
                            onClick = onStopVision,
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("stop_vision_button"),
                            border = BorderStroke(1.dp, CrimsonStop),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonStop)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Stop,
                                contentDescription = "Dừng hẳn",
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Dừng")
                        }
                    }
                }

                AnimatedVisibility(visible = hasTftInstalled || telemetry.isVisionRunning) {
                    FilledTonalButton(
                        onClick = onLaunchTft,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("launch_tft_button"),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = ObsidianSurfaceVariant,
                            contentColor = HextechCyan
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SportsEsports,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (hasTftInstalled) "Mở game Đấu Trường Chân Lý (TFT)"
                            else "Kiểm tra ứng dụng TFT trên máy"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusBadge(isRunning: Boolean, isBotActive: Boolean) {
    val (bg, fg, label) = when {
        isRunning && isBotActive -> Triple(EmeraldActive.copy(alpha = 0.18f), EmeraldActive, "ĐANG TREO")
        isRunning -> Triple(ArcaneGold.copy(alpha = 0.18f), ArcaneGold, "TẠM DỪNG")
        else -> Triple(ObsidianSurfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant, "CHỜ BẬT")
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(fg)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun PermissionChecklistCard(
    permissions: PermissionStatus,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onOpenAppDetails: () -> Unit,
    onRequestNotificationPermission: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, ObsidianOutline),
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Quyền hệ thống bắt buộc (APK cài riêng)",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            PermissionRow(
                icon = Icons.Filled.AccessibilityNew,
                title = "Dịch vụ Trợ năng (Tự động chạm)",
                subtitle = if (permissions.accessibilityEnabled) "Đã bật kết nối" else "Chạm để bật TFT Auto trong Trợ năng",
                granted = permissions.accessibilityEnabled,
                testTag = "permission_a11y_button",
                onClick = onOpenAccessibilitySettings
            )

            AnimatedVisibility(visible = !permissions.accessibilityEnabled) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = ArcaneGold.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, ArcaneGold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Bị mờ 'Cài đặt hạn chế' (Xiaomi / Android 13+)?",
                            style = MaterialTheme.typography.titleMedium,
                            color = ArcaneGold
                        )
                        Text(
                            text = "1. Bấm nút bên dưới để mở Thông tin ứng dụng TFT Auto.\n2. Bấm dấu 3 chấm (⋮) góc trên phải hoặc cuộn xuống cuối -> chọn 'Cho phép cài đặt bị hạn chế' và xác nhận mật khẩu.\n3. Quay lại đây mở Trợ năng để gạt bật TFT Auto.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        OutlinedButton(
                            onClick = onOpenAppDetails,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("open_app_details_button"),
                            border = BorderStroke(1.dp, ArcaneGold),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ArcaneGold)
                        ) {
                            Text("Mở Thông tin app (Gỡ cài đặt hạn chế)")
                        }
                    }
                }
            }

            PermissionRow(
                icon = Icons.Filled.Layers,
                title = "Hiển thị trên ứng dụng khác",
                subtitle = if (permissions.overlayEnabled) "Đã cho phép bảng nổi" else "Cần bật để hiện nút nổi & tâm chấm điểm",
                granted = permissions.overlayEnabled,
                testTag = "permission_overlay_button",
                onClick = onOpenOverlaySettings
            )

            PermissionRow(
                icon = Icons.Filled.NotificationsActive,
                title = "Thông báo duy trì chạy nền",
                subtitle = if (permissions.notificationsEnabled) "Đã sẵn sàng" else "Cho phép thông báo để không bị tắt service",
                granted = permissions.notificationsEnabled,
                testTag = "permission_notif_button",
                onClick = onRequestNotificationPermission
            )
        }
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.small,
        color = ObsidianSurfaceVariant,
        border = BorderStroke(
            1.dp,
            if (granted) EmeraldActive.copy(alpha = 0.4f) else ArcaneGold.copy(alpha = 0.35f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (granted) EmeraldActive else ArcaneGold,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = if (granted) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                contentDescription = if (granted) "Đã cấp" else "Chưa cấp",
                tint = if (granted) EmeraldActive else ArcaneGold,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun TelemetryMetricsRow(telemetry: VisionTelemetry) {
    val mins = telemetry.uptimeSeconds / 60
    val secs = telemetry.uptimeSeconds % 60
    val uptimeLabel = String.format("%02d:%02d", mins, secs)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        MetricMiniCard(
            label = "Trận đã treo",
            value = telemetry.matchesCompleted.toString(),
            accent = HextechCyan,
            modifier = Modifier.weight(1f)
        )
        MetricMiniCard(
            label = "Nhận trận",
            value = telemetry.acceptsClicked.toString(),
            accent = EmeraldActive,
            modifier = Modifier.weight(1f)
        )
        MetricMiniCard(
            label = "Lần chạm",
            value = telemetry.totalTaps.toString(),
            accent = ArcaneGold,
            modifier = Modifier.weight(1f)
        )
        MetricMiniCard(
            label = "Thời gian",
            value = uptimeLabel,
            accent = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun MetricMiniCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, ObsidianOutline),
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = accent,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PresetModeSection(
    selectedMode: TftPresetMode,
    onSelectMode: (TftPresetMode) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.TouchApp,
                contentDescription = null,
                tint = ArcaneGold,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "Kịch bản treo máy TFT",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        TftPresetMode.entries.forEach { mode ->
            val selected = mode == selectedMode
            Card(
                onClick = { onSelectMode(mode) },
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) HextechCyan else ObsidianOutline
                ),
                colors = CardDefaults.cardColors(
                    containerColor = if (selected) ObsidianSurfaceVariant else ObsidianSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("preset_${mode.name.lowercase()}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = mode.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (selected) HextechCyan else MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = mode.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Icon(
                        imageVector = if (selected) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                        contentDescription = if (selected) "Đang chọn" else "Chọn chế độ",
                        tint = if (selected) HextechCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}
