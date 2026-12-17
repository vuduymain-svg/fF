package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.ScreenColorMatcher
import com.example.model.TftTriggerRule
import com.example.model.TriggerType
import com.example.ui.theme.ArcaneGold
import com.example.ui.theme.CrimsonStop
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.HextechCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RulesScreen(
    rules: List<TftTriggerRule>,
    isVisionRunning: Boolean,
    onToggleRule: (String) -> Unit,
    onSaveRule: (TftTriggerRule) -> Unit,
    onDeleteRule: (String) -> Unit,
    onResetDefaults: () -> Unit,
    onPickFromScreen: (String?) -> Unit,
    onCreateNewRule: () -> TftTriggerRule,
    modifier: Modifier = Modifier
) {
    var editingRule by remember { mutableStateOf<TftTriggerRule?>(null) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Nhận diện & Chấm điểm trực tiếp",
                            style = MaterialTheme.typography.titleLarge,
                            color = HextechCyan
                        )
                        Text(
                            text = "Bố cục đã căn theo TFT Mobile: Cửa hàng ở trên cùng, Mua XP ở góc dưới trái, nút Mở Cửa hàng & Đổi lại ở góc dưới phải. Bạn có thể bấm 'Chấm điểm' để tinh chỉnh trực tiếp trên màn hình.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TftLayoutMiniMap(rules = rules)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { editingRule = onCreateNewRule() },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("add_rule_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = HextechCyan,
                                    contentColor = ObsidianBg
                                )
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Thêm điểm")
                            }
                            OutlinedButton(
                                onClick = onResetDefaults,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("reset_rules_button"),
                                border = BorderStroke(1.dp, ObsidianOutline)
                            ) {
                                Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Mặc định")
                            }
                        }
                    }
                }
            }

            items(rules, key = { it.id }) { rule ->
                TriggerRuleCard(
                    rule = rule,
                    isVisionRunning = isVisionRunning,
                    onToggle = { onToggleRule(rule.id) },
                    onEdit = { editingRule = rule },
                    onCalibrate = { onPickFromScreen(rule.id) }
                )
            }

            item {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    val currentEdit = editingRule
    if (currentEdit != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { editingRule = null },
            sheetState = sheetState,
            containerColor = ObsidianSurface
        ) {
            RuleEditorSheetContent(
                initialRule = currentEdit,
                isCustom = currentEdit.id.startsWith("custom_"),
                onSave = { updated ->
                    onSaveRule(updated)
                    editingRule = null
                },
                onDelete = {
                    onDeleteRule(currentEdit.id)
                    editingRule = null
                },
                onCancel = { editingRule = null }
            )
        }
    }
}

@Composable
private fun TriggerRuleCard(
    rule: TftTriggerRule,
    isVisionRunning: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onCalibrate: () -> Unit
) {
    val hex = ScreenColorMatcher.toHexString(rule.targetColorInt)
    Card(
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(
            1.dp,
            if (rule.enabled) ObsidianOutline else ObsidianSurfaceVariant
        ),
        colors = CardDefaults.cardColors(
            containerColor = if (rule.enabled) ObsidianSurface else ObsidianSurface.copy(alpha = 0.6f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(rule.targetColorInt))
                        .border(1.5.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = rule.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            color = if (rule.type == TriggerType.COLOR_MATCH) {
                                HextechCyan.copy(alpha = 0.14f)
                            } else {
                                ArcaneGold.copy(alpha = 0.14f)
                            },
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = rule.phaseTag,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (rule.type == TriggerType.COLOR_MATCH) HextechCyan else ArcaneGold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = rule.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = rule.enabled,
                    onCheckedChange = { onToggle() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = ObsidianBg,
                        checkedTrackColor = EmeraldActive
                    )
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${rule.type.label} • (${(rule.xNorm * 100).roundToInt()}%, ${(rule.yNorm * 100).roundToInt()}%) • $hex • ${rule.cooldownSec}s",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = onCalibrate,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Colorize,
                            contentDescription = "Chấm lại điểm trên game",
                            tint = if (isVisionRunning) HextechCyan else ArcaneGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Chấm điểm",
                            color = if (isVisionRunning) HextechCyan else ArcaneGold
                        )
                    }
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Chỉnh sửa chi tiết",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RuleEditorSheetContent(
    initialRule: TftTriggerRule,
    isCustom: Boolean,
    onSave: (TftTriggerRule) -> Unit,
    onDelete: () -> Unit,
    onCancel: () -> Unit
) {
    var name by remember { mutableStateOf(initialRule.name) }
    var type by remember { mutableStateOf(initialRule.type) }
    var xNorm by remember { mutableFloatStateOf(initialRule.xNorm) }
    var yNorm by remember { mutableFloatStateOf(initialRule.yNorm) }
    var tolerance by remember { mutableIntStateOf(initialRule.colorTolerance) }
    var cooldown by remember { mutableIntStateOf(initialRule.cooldownSec) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Chỉnh sửa điểm chạm",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface
        )

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Tên hành động") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TriggerType.entries.forEach { t ->
                FilterChip(
                    selected = type == t,
                    onClick = { type = t },
                    label = { Text(t.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = HextechCyan.copy(alpha = 0.2f),
                        selectedLabelColor = HextechCyan
                    ),
                    modifier = Modifier.height(48.dp)
                )
            }
        }

        Column {
            Text(
                text = "Vị trí ngang X: ${(xNorm * 100).roundToInt()}%",
                style = MaterialTheme.typography.bodyMedium
            )
            Slider(
                value = xNorm,
                onValueChange = { xNorm = it },
                valueRange = 0.02f..0.98f,
                colors = SliderDefaults.colors(thumbColor = HextechCyan, activeTrackColor = HextechCyan)
            )
        }

        Column {
            Text(
                text = "Vị trí dọc Y: ${(yNorm * 100).roundToInt()}%",
                style = MaterialTheme.typography.bodyMedium
            )
            Slider(
                value = yNorm,
                onValueChange = { yNorm = it },
                valueRange = 0.02f..0.98f,
                colors = SliderDefaults.colors(thumbColor = HextechCyan, activeTrackColor = HextechCyan)
            )
        }

        if (type == TriggerType.COLOR_MATCH) {
            Column {
                Text(
                    text = "Độ lệch màu cho phép: $tolerance (càng lớn càng dễ khớp)",
                    style = MaterialTheme.typography.bodyMedium
                )
                Slider(
                    value = tolerance.toFloat(),
                    onValueChange = { tolerance = it.roundToInt() },
                    valueRange = 15f..100f,
                    colors = SliderDefaults.colors(thumbColor = ArcaneGold, activeTrackColor = ArcaneGold)
                )
            }
        }

        Column {
            Text(
                text = "Thời gian chờ lặp lại (Cooldown): ${cooldown}s",
                style = MaterialTheme.typography.bodyMedium
            )
            Slider(
                value = cooldown.toFloat(),
                onValueChange = { cooldown = it.roundToInt() },
                valueRange = 2f..45f,
                colors = SliderDefaults.colors(thumbColor = EmeraldActive, activeTrackColor = EmeraldActive)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isCustom) {
                OutlinedButton(
                    onClick = onDelete,
                    modifier = Modifier.height(48.dp),
                    border = BorderStroke(1.dp, CrimsonStop),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonStop)
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = "Xóa", modifier = Modifier.size(18.dp))
                }
            }
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Text("Hủy")
            }
            Button(
                onClick = {
                    onSave(
                        initialRule.copy(
                            name = name.ifBlank { initialRule.name },
                            type = type,
                            xNorm = xNorm,
                            yNorm = yNorm,
                            colorTolerance = tolerance,
                            cooldownSec = cooldown
                        )
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = HextechCyan,
                    contentColor = ObsidianBg
                )
            ) {
                Text("Lưu thay đổi")
            }
        }
    }
}

@Composable
private fun TftLayoutMiniMap(rules: List<TftTriggerRule>) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(2.15f)
            .clip(RoundedCornerShape(12.dp))
            .background(ObsidianBg)
            .border(1.dp, ObsidianOutline, RoundedCornerShape(12.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Top 5-card TFT Mobile Shop bar outline
            drawRoundRect(
                color = ArcaneGold.copy(alpha = 0.25f),
                topLeft = Offset(w * 0.29f, h * 0.03f),
                size = Size(w * 0.69f, h * 0.30f),
                cornerRadius = CornerRadius(6f, 6f),
                style = Stroke(width = 2f)
            )

            // Center arena hex hint
            drawRoundRect(
                color = HextechCyan.copy(alpha = 0.14f),
                topLeft = Offset(w * 0.22f, h * 0.36f),
                size = Size(w * 0.56f, h * 0.48f),
                cornerRadius = CornerRadius(10f, 10f),
                style = Stroke(width = 1.5f)
            )

            // Bottom-left Mua XP circle
            drawCircle(
                color = HextechCyan.copy(alpha = 0.28f),
                radius = h * 0.10f,
                center = Offset(w * 0.09f, h * 0.87f),
                style = Stroke(width = 2f)
            )

            // Bottom-right Shop/Gold & Reroll circles
            drawCircle(
                color = ArcaneGold.copy(alpha = 0.28f),
                radius = h * 0.09f,
                center = Offset(w * 0.94f, h * 0.88f),
                style = Stroke(width = 2f)
            )
            drawCircle(
                color = ArcaneGold.copy(alpha = 0.20f),
                radius = h * 0.08f,
                center = Offset(w * 0.94f, h * 0.69f),
                style = Stroke(width = 1.5f)
            )

            // Active rule trigger dots
            rules.filter { it.enabled }.forEach { rule ->
                val center = Offset(w * rule.xNorm, h * rule.yNorm)
                val dotColor = if (rule.type == TriggerType.COLOR_MATCH) HextechCyan else ArcaneGold
                drawCircle(
                    color = dotColor.copy(alpha = 0.28f),
                    radius = 14f,
                    center = center
                )
                drawCircle(
                    color = dotColor,
                    radius = 6f,
                    center = center
                )
            }
        }

        Text(
            text = "Bản đồ màn ngang TFT Mobile",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
        )
    }
}

