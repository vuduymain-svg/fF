package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.model.AutomationLogEntry
import com.example.model.AutomationSettings
import com.example.ui.theme.ArcaneGold
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.HextechCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import kotlin.math.roundToInt

@Composable
fun LogsSettingsScreen(
    settings: AutomationSettings,
    logs: List<AutomationLogEntry>,
    onUpdateSettings: ((AutomationSettings) -> AutomationSettings) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, ObsidianOutline),
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Tune, contentDescription = null, tint = HextechCyan)
                            Text(
                                text = "Tối ưu thao tác & Treo máy",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Column {
                            Text(
                                text = "Chu kỳ quét màn hình: ${settings.scanIntervalMs} ms",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Slider(
                                value = settings.scanIntervalMs.toFloat(),
                                onValueChange = { value ->
                                    val snapped = (value / 100f).roundToInt() * 100L
                                    onUpdateSettings { it.copy(scanIntervalMs = snapped) }
                                },
                                valueRange = 400f..2500f,
                                colors = SliderDefaults.colors(
                                    thumbColor = HextechCyan,
                                    activeTrackColor = HextechCyan
                                )
                            )
                        }

                        Column {
                            Text(
                                text = "Độ lệch chạm ngẫu nhiên: ±${settings.jitterDp} dp (tránh bấm trùng 1 pixel)",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Slider(
                                value = settings.jitterDp.toFloat(),
                                onValueChange = { value ->
                                    onUpdateSettings { it.copy(jitterDp = value.roundToInt()) }
                                },
                                valueRange = 0f..20f,
                                colors = SliderDefaults.colors(
                                    thumbColor = ArcaneGold,
                                    activeTrackColor = ArcaneGold
                                )
                            )
                        }

                        Column {
                            Text(
                                text = if (settings.autoStopMatches == 0) {
                                    "Tự dừng sau số trận: Không giới hạn"
                                } else {
                                    "Tự dừng sau số trận: ${settings.autoStopMatches} trận"
                                },
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Slider(
                                value = settings.autoStopMatches.toFloat(),
                                onValueChange = { value ->
                                    onUpdateSettings { it.copy(autoStopMatches = value.roundToInt()) }
                                },
                                valueRange = 0f..20f,
                                colors = SliderDefaults.colors(
                                    thumbColor = EmeraldActive,
                                    activeTrackColor = EmeraldActive
                                )
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Giữ màn hình luôn sáng",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Ngăn điện thoại tự khóa khi đang treo trận TFT.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = settings.keepScreenOn,
                                onCheckedChange = { checked ->
                                    onUpdateSettings { it.copy(keepScreenOn = checked) }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = ObsidianBg,
                                    checkedTrackColor = EmeraldActive
                                )
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.History,
                        contentDescription = null,
                        tint = ArcaneGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Nhật ký nhìn màn hình trực tiếp",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (logs.isEmpty()) {
                item {
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, ObsidianOutline),
                        colors = CardDefaults.cardColors(containerColor = ObsidianSurface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Bolt,
                                contentDescription = null,
                                tint = HextechCyan,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = "Chưa có hoạt động nào",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Khi bạn bật nhìn màn hình từ Tổng quan, mọi lần nhận diện nút và tự chạm sẽ được ghi lại tại đây.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(logs, key = { it.id }) { entry ->
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = if (entry.isAction) ObsidianSurfaceVariant else ObsidianSurface,
                        border = BorderStroke(
                            1.dp,
                            if (entry.isAction) HextechCyan.copy(alpha = 0.35f) else ObsidianOutline
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = entry.timestamp,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (entry.isAction) HextechCyan else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = entry.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}
