package com.adonhb.onetap.ui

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adonhb.onetap.data.SettingsStore
import com.adonhb.onetap.data.Status
import com.adonhb.onetap.data.Task
import com.adonhb.onetap.data.TaskStore
import com.adonhb.onetap.domain.DayKind
import com.adonhb.onetap.domain.Rules
import com.adonhb.onetap.notify.Reminders
import java.time.LocalDate
import java.time.LocalTime

@Composable
fun TaskListScreen(
    today: LocalDate,
    now: LocalTime,
    tasks: List<Task>,
    onOpenTask: (String) -> Unit,
    onNewTask: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val p = Palette
    var showNew by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "今天",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = p.ink,
                    letterSpacing = (-0.5).sp
                )
                Text(
                    text = buildString {
                        append("${today.monthValue} 月 ${today.dayOfMonth} 日 · ")
                        append(weekLabel(today))
                        if (tasks.isNotEmpty()) append(" · ${tasks.size} 个任务")
                    },
                    fontSize = 11.5.sp,
                    color = p.ink3,
                    modifier = Modifier.padding(top = 5.dp)
                )
            }
            Box(
                modifier = Modifier
                    .clip(Shape.pill)
                    .background(p.seg)
                    .clickable { onOpenSettings() }
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(text = "设置", fontSize = 11.5.sp, color = p.ink2)
            }
        }

        Spacer(Modifier.height(16.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            if (tasks.isEmpty()) {
                item {
                    Column(modifier = Modifier.fillMaxWidth().padding(top = 48.dp)) {
                        Text(text = "还没有任务", fontSize = 14.sp, color = p.ink, fontWeight = FontWeight.Medium)
                        Text(
                            text = "最多 5 个。只留几件真在乎的事。",
                            fontSize = 11.5.sp,
                            color = p.ink3,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }
            }

            items(tasks.size) { index ->
                val task = tasks[index]
                TaskRow(task = task, today = today, now = now, onClick = { onOpenTask(task.id) })
            }

            item {
                Spacer(Modifier.height(2.dp))
                if (TaskStore.canAdd()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(Shape.row)
                            .clickable { showNew = true }
                            .padding(vertical = 15.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "＋  新建任务", fontSize = 12.sp, color = p.ink3)
                    }
                } else {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 15.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "已达 ${TaskStore.MAX_TASKS} 个任务上限",
                            fontSize = 12.sp,
                            color = p.ink3.copy(alpha = 0.55f)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    if (showNew) {
        NewTaskSheet(
            onDismiss = { showNew = false },
            onCreated = {
                showNew = false
                onNewTask()
            }
        )
    }
}

@Composable
private fun TaskRow(task: Task, today: LocalDate, now: LocalTime, onClick: () -> Unit) {
    val p = Palette
    val kind = Rules.kindOf(task, today, today, now)
    val (label, tone) = when (kind) {
        DayKind.OK -> "OK" to PillTone.OK
        DayKind.PASS -> "PASS" to PillTone.PASS
        DayKind.TODAY_PENDING -> "待提醒" to PillTone.PLAIN
        DayKind.REST -> "今天不提醒" to PillTone.PLAIN
        DayKind.BEFORE_CREATED -> "今天不提醒" to PillTone.PLAIN
        else -> "未打卡" to PillTone.MUTED
    }

    TapCard(modifier = Modifier.clickable { onClick() }, padding = 15) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = task.name,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = p.ink,
                modifier = Modifier.weight(1f),
                maxLines = 1
            )
            StatusPill(text = label, tone = tone)
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = buildString {
                    append(formatTime(task.time))
                    if (SettingsStore.showStreak) append(" · 连续 ${Rules.streak(task, today)} 天")
                },
                fontSize = 10.5.sp,
                color = p.ink3,
                modifier = Modifier.weight(1f),
                maxLines = 1
            )
            LastSevenDots(task = task, today = today)
        }
    }
}

/** 最近 7 天：从左到右是 7 天前到今天。非提醒日不画点。 */
@Composable
private fun LastSevenDots(task: Task, today: LocalDate) {
    val p = Palette
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        for (offset in 6 downTo 0) {
            val date = today.minusDays(offset.toLong())
            val record = task.record(date)
            val color = when {
                record?.status == Status.OK -> p.ok
                record?.status == Status.PASS -> p.pass
                !Rules.isRemindDay(task, date) -> p.seg
                else -> p.ink3.copy(alpha = 0.35f)
            }
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(color)
            )
        }
    }
}

@Composable
private fun NewTaskSheet(onDismiss: () -> Unit, onCreated: () -> Unit) {
    val p = Palette
    val context = LocalContext.current
    var name by remember { mutableStateOf("") }
    var timeText by remember { mutableStateOf("21:00") }

    OneTapSheet(onDismiss = onDismiss) {
        SheetTitle(
            text = "新建任务",
            subtitle = "最多 ${TaskStore.MAX_TASKS} 个。提醒时间与排除规则建好后可在任务里改。"
        )

        OutlinedTextField(
            value = name,
            onValueChange = { if (it.length <= 24) name = it },
            singleLine = true,
            placeholder = { Text("例如：跑步 30 分钟", fontSize = 13.sp, color = p.ink3) },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = timeText,
            onValueChange = { if (it.length <= 5) timeText = it },
            singleLine = true,
            placeholder = { Text("21:00", fontSize = 13.sp, color = p.ink3) },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(16.dp))

        val enabled = name.isNotBlank() && TaskStore.canAdd()
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(Shape.pill)
                .background(if (enabled) p.ink else p.seg)
                .clickable(enabled = enabled) {
                    val time = parseTime(timeText) ?: LocalTime.of(21, 0)
                    val task = TaskStore.add(name, time)
                    if (task != null) {
                        Reminders.scheduleTask(context, task)
                        onCreated()
                    }
                }
                .padding(vertical = 13.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "创建",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = if (enabled) p.bg else p.ink3
            )
        }
    }
}

fun parseTime(text: String): LocalTime? = runCatching {
    val parts = text.trim().split(":")
    LocalTime.of(parts[0].toInt().coerceIn(0, 23), parts[1].toInt().coerceIn(0, 59))
}.getOrNull()

fun formatTime(time: LocalTime): String = "%02d:%02d".format(time.hour, time.minute)

fun weekLabel(date: LocalDate): String = when (date.dayOfWeek.value) {
    1 -> "周一"
    2 -> "周二"
    3 -> "周三"
    4 -> "周四"
    5 -> "周五"
    6 -> "周六"
    else -> "周日"
}
