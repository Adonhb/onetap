package com.adonhb.onetap.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adonhb.onetap.data.SettingsStore
import com.adonhb.onetap.domain.HolidayTable

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    var habit by remember { mutableStateOf(SettingsStore.habitName) }
    var hour by remember { mutableStateOf(SettingsStore.remindHour) }
    var minute by remember { mutableStateOf(SettingsStore.remindMinute) }
    var exclude by remember { mutableStateOf(SettingsStore.excludeHolidayEnabled) }
    var skipWeekend by remember { mutableStateOf(SettingsStore.skipWeekend) }
    var skipHoliday by remember { mutableStateOf(SettingsStore.skipStatutoryHoliday) }
    var showStreak by remember { mutableStateOf(SettingsStore.showStreak) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹ 返回") }
        }
        Text(
            text = "设置",
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        SectionTitle("打卡")
        OutlinedTextField(
            value = habit,
            onValueChange = {
                habit = it
                SettingsStore.habitName = it
            },
            label = { Text("这一件事的名字") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("提醒时间", fontSize = 14.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = {
                    hour = (hour + 23) % 24
                    SettingsStore.remindHour = hour
                }) { Text("−") }
                Text(text = String.format("%02d:%02d", hour, minute), fontSize = 15.sp)
                TextButton(onClick = {
                    hour = (hour + 1) % 24
                    SettingsStore.remindHour = hour
                }) { Text("+") }
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

        SectionTitle("提醒规则")
        SwitchRow(
            title = "排除节假日",
            subtitle = "关闭后每天都提醒",
            checked = exclude,
            onChange = {
                exclude = it
                SettingsStore.excludeHolidayEnabled = it
            }
        )
        SwitchRow(
            title = "跳过周末",
            subtitle = "周六、周日不提醒",
            checked = skipWeekend,
            enabled = exclude,
            onChange = {
                skipWeekend = it
                SettingsStore.skipWeekend = it
            }
        )
        SwitchRow(
            title = "跳过法定节假日",
            subtitle = "调休上班日仍然提醒",
            checked = skipHoliday,
            enabled = exclude,
            onChange = {
                skipHoliday = it
                SettingsStore.skipStatutoryHoliday = it
            }
        )
        Text(
            text = effectiveRuleText(exclude, skipWeekend, skipHoliday),
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )
        if (HolidayTable.isEmpty) {
            Text(
                text = "节假日数据待补充，当前仅按周末判断。",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

        SectionTitle("显示")
        SwitchRow(
            title = "显示连续天数",
            subtitle = "只在日历顶部显示数字，不推送",
            checked = showStreak,
            onChange = {
                showStreak = it
                SettingsStore.showStreak = it
            }
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

        SectionTitle("数据")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("补打卡窗口", fontSize = 14.sp, modifier = Modifier.weight(1f))
            Text(text = "${SettingsStore.editWindowDays} 天", fontSize = 13.sp)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "数据只存在本机，没有任何上传。",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "v0.1.0",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp, bottom = 24.dp)
        )
    }
}

private fun effectiveRuleText(exclude: Boolean, skipWeekend: Boolean, skipHoliday: Boolean): String {
    if (!exclude) return "当前：每天都提醒"
    val parts = mutableListOf<String>()
    if (skipWeekend) parts.add("周末")
    if (skipHoliday) parts.add("法定节假日")
    return if (parts.isEmpty()) "当前：每天都提醒（未排除任何日期）"
    else "当前：${parts.joinToString("、")}不提醒，调休上班日正常提醒"
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 8.dp)
    )
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, fontSize = 14.sp)
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onChange, enabled = enabled)
    }
}
