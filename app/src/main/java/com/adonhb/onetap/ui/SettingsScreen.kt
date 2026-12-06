package com.adonhb.onetap.ui

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import com.adonhb.onetap.data.SettingsStore
import com.adonhb.onetap.data.Task
import com.adonhb.onetap.data.TaskStore
import com.adonhb.onetap.domain.HolidayTable
import com.adonhb.onetap.notify.Reminders
import java.time.LocalDate

/**
 * 全局设置：只放跨任务的东西（PRD FR-10 / D11）。
 * 任务的提醒时间与三个排除开关在任务详情页里，不在这里。
 */
@Composable
fun SettingsScreen(
    tasks: List<Task>,
    themeMode: String,
    onThemeModeChange: (String) -> Unit,
    onBack: () -> Unit,
    onChanged: () -> Unit
) {
    val p = Palette
    val context = LocalContext.current
    var confirmClear by remember { mutableStateOf(false) }
    var refresh by remember { mutableStateOf(0) }

    val notificationsOn = remember(refresh) {
        runCatching { NotificationManagerCompat.from(context).areNotificationsEnabled() }
            .getOrDefault(true)
    }
    val exactAlarmOn = remember(refresh) {
        runCatching {
            val manager = context.getSystemService(AlarmManager::class.java)
            Build.VERSION.SDK_INT < 31 || manager?.canScheduleExactAlarms() == true
        }.getOrDefault(true)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .clip(Shape.pill)
                .clickable { onBack() }
                .padding(horizontal = 4.dp, vertical = 6.dp)
        ) {
            Text(text = "‹  返回", fontSize = 12.sp, color = p.ink2)
        }

        Spacer(Modifier.height(10.dp))
        Text(
            text = "设置",
            fontSize = 26.sp,
            fontWeight = FontWeight.SemiBold,
            color = p.ink,
            letterSpacing = (-0.5).sp
        )
        Spacer(Modifier.height(18.dp))

        SectionTitle("启动")
        TapCard(padding = 16) {
            Text(text = "启动时进入", fontSize = 13.5.sp, color = p.ink)
            Text(
                text = "默认进任务列表。也可以固定进某一个任务。",
                fontSize = 10.5.sp,
                color = p.ink3,
                modifier = Modifier.padding(top = 3.dp)
            )
            Spacer(Modifier.height(10.dp))

            ChoiceRow("任务列表", SettingsStore.autoOpenTaskId == null) {
                SettingsStore.autoOpenTaskId = null
                refresh++
            }
            tasks.forEach { task ->
                ChoiceRow(task.name, SettingsStore.autoOpenTaskId == task.id) {
                    SettingsStore.autoOpenTaskId = task.id
                    refresh++
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        SectionTitle("显示")
        TapCard(padding = 16) {
            SwitchRow(
                title = "显示连续天数",
                subtitle = "关闭后列表、详情、统计里的连续数字一并隐藏",
                checked = SettingsStore.showStreak,
                onChange = { SettingsStore.showStreak = it; refresh++ }
            )
            Spacer(Modifier.height(6.dp))
            Text(text = "主题", fontSize = 13.5.sp, color = p.ink)
            Spacer(Modifier.height(8.dp))
            Segmented(
                options = listOf("system" to "跟随系统", "light" to "浅色", "dark" to "深色"),
                selected = themeMode,
                onSelect = {
                    SettingsStore.theme = it
                    onThemeModeChange(it)
                    refresh++
                }
            )
        }

        Spacer(Modifier.height(18.dp))

        SectionTitle("通知")
        TapCard(padding = 16) {
            StatusLine(
                label = "通知权限",
                value = if (notificationsOn) "已开启" else "未开启",
                ok = notificationsOn
            ) {
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            }
            StatusLine(
                label = "精确闹钟",
                value = if (exactAlarmOn) "已允许" else "未允许，提醒可能延迟",
                ok = exactAlarmOn
            ) {
                if (Build.VERSION.SDK_INT >= 31) {
                    runCatching {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                Uri.parse("package:${context.packageName}")
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(Shape.pill)
                    .background(p.seg)
                    .clickable {
                        TaskStore.all().firstOrNull()?.let {
                            Reminders.showReminder(context, it, LocalDate.now())
                        }
                    }
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "发送一条测试通知", fontSize = 12.sp, color = p.ink2)
            }
        }

        Spacer(Modifier.height(18.dp))

        SectionTitle("记录")
        TapCard(padding = 16) {
            Text(text = "补打卡窗口", fontSize = 13.5.sp, color = p.ink)
            Text(
                text = "只能改最近这么多天的格子，今天始终可改。",
                fontSize = 10.5.sp,
                color = p.ink3,
                modifier = Modifier.padding(top = 3.dp)
            )
            Spacer(Modifier.height(8.dp))
            Segmented(
                options = listOf("0" to "关闭", "3" to "3 天", "7" to "7 天", "30" to "30 天"),
                selected = SettingsStore.editWindowDays.toString(),
                onSelect = { SettingsStore.editWindowDays = it.toInt(); refresh++ }
            )

            Spacer(Modifier.height(14.dp))

            if (!confirmClear) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(Shape.pill)
                        .background(p.seg)
                        .clickable { confirmClear = true }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "清空全部任务与记录", fontSize = 12.sp, color = p.pass)
                }
            } else {
                Text(
                    text = "将删除所有任务及其全部记录，不可恢复。",
                    fontSize = 11.sp,
                    color = p.ink3
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(Shape.pill)
                            .background(p.seg)
                            .clickable { confirmClear = false }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "取消", fontSize = 12.sp, color = p.ink2)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(Shape.pill)
                            .background(p.pass)
                            .clickable {
                                TaskStore.all().forEach { Reminders.cancelTask(context, it.id) }
                                TaskStore.clearAll()
                                SettingsStore.autoOpenTaskId = null
                                confirmClear = false
                                onChanged()
                                onBack()
                            }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "确认清空", fontSize = 12.sp, color = Color.White)
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        SectionTitle("关于")
        TapCard(padding = 16) {
            InfoLine("版本", versionName(context))
            InfoLine("数据", "只存本机，不联网，无任何统计 SDK")
            InfoLine(
                "节假日数据",
                if (HolidayTable.isEmpty) "待补充（当前按周末判断）" else "已内置"
            )
        }

        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun SectionTitle(text: String) {
    val p = Palette
    Text(
        text = text,
        fontSize = 10.sp,
        fontWeight = FontWeight.Medium,
        color = p.ink3,
        letterSpacing = 1.2.sp,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
    )
}

@Composable
private fun ChoiceRow(label: String, selected: Boolean, onClick: () -> Unit) {
    val p = Palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(Shape.cell)
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 12.5.sp,
            color = if (selected) p.ink else p.ink2,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
            modifier = Modifier.weight(1f),
            maxLines = 1
        )
        if (selected) {
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .height(6.dp)
                    .clip(Shape.pill)
                    .background(p.ok)
            )
        }
    }
}

@Composable
private fun StatusLine(label: String, value: String, ok: Boolean, onClick: () -> Unit) {
    val p = Palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(Shape.cell)
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, fontSize = 12.5.sp, color = p.ink2, modifier = Modifier.weight(1f))
        StatusPill(text = value, tone = if (ok) PillTone.OK else PillTone.PASS)
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    val p = Palette
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, fontSize = 12.sp, color = p.ink2, modifier = Modifier.weight(1f))
        Text(text = value, fontSize = 11.sp, color = p.ink3)
    }
}

private fun versionName(context: Context): String = runCatching {
    context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "—"
}.getOrDefault("—")
