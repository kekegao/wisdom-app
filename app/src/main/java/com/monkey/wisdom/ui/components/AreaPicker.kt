package com.monkey.wisdom.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.monkey.wisdom.core.util.AreaDataLoader
import com.monkey.wisdom.ui.theme.BgCard
import com.monkey.wisdom.ui.theme.BgPage
import com.monkey.wisdom.ui.theme.BorderLight
import com.monkey.wisdom.ui.theme.TextPrimary
import com.monkey.wisdom.ui.theme.TextSecondary

/**
 * 省市区三级联动选择器。
 *
 * UI 由一行三个可点击下拉框组成，点击后弹出居中对话框，
 * 按「省 → 市 → 区」顺序选择，顶部 Tab 可随时切换层级。
 * 选择结果使用标准行政区全称：例如「江苏省」「南京市」「浦口区」。
 *
 * @param province 当前省份完整名
 * @param city 当前城市完整名
 * @param area 当前区县完整名
 * @param onChange 选择完成后的回调，回传 (province, city, area)
 */
@Composable
fun AreaSelector(
    province: String,
    city: String,
    area: String,
    onChange: (province: String, city: String, area: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showDialog by remember { mutableStateOf(false) }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AreaInput(
                label = "省份",
                value = province,
                placeholder = "请选择",
                modifier = Modifier.weight(1f),
                onClick = { showDialog = true },
            )
            AreaInput(
                label = "城市",
                value = city,
                placeholder = "请选择",
                modifier = Modifier.weight(1f),
                onClick = { showDialog = true },
            )
            AreaInput(
                label = "区县",
                value = area,
                placeholder = "请选择",
                modifier = Modifier.weight(1f),
                onClick = { showDialog = true },
            )
        }
    }

    if (showDialog) {
        AreaPickerDialog(
            initialProvince = province,
            initialCity = city,
            initialArea = area,
            onDismiss = { showDialog = false },
            onConfirm = { p, c, a ->
                onChange(p, c, a)
                showDialog = false
            },
            loadProvinces = { AreaDataLoader.provinces(context) },
            loadCities = { prov -> AreaDataLoader.cities(context, prov) },
            loadAreas = { prov, cty -> AreaDataLoader.areas(context, prov, cty) },
        )
    }
}

@Composable
private fun AreaInput(
    label: String,
    value: String,
    placeholder: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = label, color = TextSecondary, fontSize = 13.sp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .clip(RoundedCornerShape(10.dp))
                .border(1.dp, BorderLight, RoundedCornerShape(10.dp))
                .background(BgCard)
                .clickable(onClick = onClick)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = value.ifBlank { placeholder },
                color = if (value.isBlank()) TextSecondary.copy(alpha = 0.6f) else TextPrimary,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

private enum class PickerLevel { PROVINCE, CITY, AREA }

@Composable
private fun AreaPickerDialog(
    initialProvince: String,
    initialCity: String,
    initialArea: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String) -> Unit,
    loadProvinces: () -> List<String>,
    loadCities: (String) -> List<String>,
    loadAreas: (String, String) -> List<String>,
) {
    val provinces = remember { loadProvinces() }

    var selectedProvince by remember { mutableStateOf(initialProvince) }
    var selectedCity by remember { mutableStateOf(initialCity) }
    var selectedArea by remember { mutableStateOf(initialArea) }
    var currentLevel by remember { mutableStateOf(PickerLevel.PROVINCE) }

    // 初始化：未选中时默认选第一个省，并进入省列表
    LaunchedEffect(provinces) {
        if (selectedProvince.isBlank() && provinces.isNotEmpty()) {
            selectedProvince = provinces.first()
            currentLevel = PickerLevel.PROVINCE
        }
    }

    val cities = remember(selectedProvince) {
        if (selectedProvince.isBlank()) emptyList() else loadCities(selectedProvince)
    }
    val areas = remember(selectedProvince, selectedCity) {
        if (selectedProvince.isBlank() || selectedCity.isBlank()) {
            emptyList()
        } else {
            loadAreas(selectedProvince, selectedCity)
        }
    }

    // 省市变化后重置下级，并自动进入下一级
    LaunchedEffect(selectedProvince) {
        if (selectedProvince.isNotBlank()) {
            val newCities = loadCities(selectedProvince)
            if (newCities.isEmpty()) {
                selectedCity = ""
                selectedArea = ""
            } else if (newCities.none { it == selectedCity }) {
                selectedCity = newCities.first()
            }
        }
    }
    LaunchedEffect(selectedCity) {
        if (selectedProvince.isNotBlank() && selectedCity.isNotBlank()) {
            val newAreas = loadAreas(selectedProvince, selectedCity)
            if (newAreas.isEmpty()) {
                selectedArea = ""
            } else if (newAreas.none { it == selectedArea }) {
                selectedArea = newAreas.first()
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "选择地址",
                    color = TextPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                TextButton(onClick = onDismiss) {
                    Text(text = "关闭", color = TextSecondary, fontSize = 14.sp)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 320.dp, max = 460.dp),
            ) {
                // 顶部 Tab：省 / 市 / 区，可点击切换层级
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LevelTab(
                        text = selectedProvince.ifBlank { "省份" },
                        selected = currentLevel == PickerLevel.PROVINCE,
                        enabled = selectedProvince.isNotBlank() || currentLevel == PickerLevel.PROVINCE,
                        onClick = { currentLevel = PickerLevel.PROVINCE },
                        modifier = Modifier.weight(1f),
                    )
                    LevelTab(
                        text = selectedCity.ifBlank { "城市" },
                        selected = currentLevel == PickerLevel.CITY,
                        enabled = selectedProvince.isNotBlank(),
                        onClick = { if (selectedProvince.isNotBlank()) currentLevel = PickerLevel.CITY },
                        modifier = Modifier.weight(1f),
                    )
                    LevelTab(
                        text = selectedArea.ifBlank { "区县" },
                        selected = currentLevel == PickerLevel.AREA,
                        enabled = selectedProvince.isNotBlank() && selectedCity.isNotBlank(),
                        onClick = {
                            if (selectedProvince.isNotBlank() && selectedCity.isNotBlank()) {
                                currentLevel = PickerLevel.AREA
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = BorderLight)
                Spacer(modifier = Modifier.height(8.dp))

                // 当前层级列表
                val items: List<String>
                val selectedItem: String
                when (currentLevel) {
                    PickerLevel.PROVINCE -> {
                        items = provinces
                        selectedItem = selectedProvince
                    }
                    PickerLevel.CITY -> {
                        items = cities
                        selectedItem = selectedCity
                    }
                    PickerLevel.AREA -> {
                        items = areas
                        selectedItem = selectedArea
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    items(items, key = { it }) { item ->
                        val isSelected = item == selectedItem
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f) else Color.Transparent
                                )
                                .clickable {
                                    when (currentLevel) {
                                        PickerLevel.PROVINCE -> {
                                            selectedProvince = item
                                            currentLevel = PickerLevel.CITY
                                        }
                                        PickerLevel.CITY -> {
                                            selectedCity = item
                                            currentLevel = PickerLevel.AREA
                                        }
                                        PickerLevel.AREA -> {
                                            selectedArea = item
                                        }
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 13.dp),
                        ) {
                            Text(
                                text = item,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (selectedProvince.isNotBlank() && selectedCity.isNotBlank() && selectedArea.isNotBlank()) {
                        onConfirm(selectedProvince, selectedCity, selectedArea)
                    }
                },
                enabled = selectedProvince.isNotBlank() && selectedCity.isNotBlank() && selectedArea.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                ),
            ) {
                Text(text = "确定", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        },
    )
}

@Composable
private fun LevelTab(
    text: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val background = when {
        selected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
        enabled -> BgPage
        else -> Color.Transparent
    }
    val borderColor = when {
        selected -> MaterialTheme.colorScheme.primary
        enabled -> BorderLight
        else -> Color.Transparent
    }
    val textColor = when {
        selected -> MaterialTheme.colorScheme.primary
        enabled -> TextPrimary
        else -> TextSecondary.copy(alpha = 0.5f)
    }

    Box(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(8.dp))
            .border(1.dp, borderColor, RoundedCornerShape(8.dp))
            .background(background)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
    }
}
