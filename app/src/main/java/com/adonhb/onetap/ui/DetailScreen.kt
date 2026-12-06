package com.adonhb.onetap.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import java.time.YearMonth

@Composable
fun DetailScreen(
    task: Task,
    today: LocalDate,
    now: LocalTime,
    onBack: () -> Unit,
    onChanged: () -> Unit,
    onDeleted: () -> Unit
) {
    val p = Palette
    var month by remember(task.id) { mutableStateOf(YearMonth.now()) }
    var selected by remember { mutableStateOf<LocalDate?>(null) }
    var showTaskSettings by remember { mutableStateOf(false) }

    val (okCount, passCount) = Rules.monthCount(task, month)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(Shape.pill)
                    .clickable { onBack() }
                    .padding(horizontal = 4.dp, vertical = 6.dp)
            ) {
                Text(text = "‹  任务", fontSize = 12.sp, color = p.ink2)
            }
            Spacer(Modifier.weight(1f))
            if (SettingsStore.showStreak) {
                StatusPill(text = "连续 ${Rules.streak(task, today)} 天", tone = PillTone.MUTED)
                Spacer(Modifier.width(8.dp))
            }
            Box(
                modifier = Modifier
                    .clip(Shape.pill)
                    .background(p.seg)
                    .clickable { showTaskSettings = true }
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(text = "设置", fontSize = 11.5.sp, color = p.ink2)
            }
        }

        Spacer(Modifier.height(14.dp))

        Text(
            text = task.name,
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
            color = p.ink,
            letterSpacing = (-0.3).sp
        )
        Text(
            text = buildString {
                append(formatTime(task.time))
                append(" · ")
                append("${month.monthValue} 月 ${okCount} 次 OK · ${passCount} 次 PASS")
            },
            fontSize = 11.sp,
            color = p.ink3,
            modifier = Modifier.padding(top = 5.dp)
        )

        Spacer(Modifier.height(14.dp))

        // 日历卡
        TapCard(padding = 13) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${month.year} 年 ${month.monthValue} 月",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = p.ink,
                    modifier = Modifier.weight(1f)
                )
                NavArrow("‹") { month = month.minusMonths(1) }
                NavArrow("›") { month = month.plusMonths(1) }
            }

            Spacer(Modifier.height(6.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("一", "二", "三", "四", "五", "六", "日").forEach { label ->
                    Text(
                        text = label,
                        fontSize = 9.5.sp,
                        textAlign = TextAlign.Center,
                        color = p.ink3,
                        modifier = Modifier.weight(1f).padding(vertical = 3.dp)
                    )
                }
            }

            val offset = (month.atDay(1).dayOfWeek.value + 6) % 7
            val length = month.lengthOfMonth()
            val rows = (offset + length + 6) / 7

            Spacer(Modifier.height(3.dp))

            for (row in 0 until rows) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    for (col in 0 until 7) {
                        val day = row * 7 + col - offset + 1
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                        ) {
                            if (day in 1..length) {
                                val date = month.atDay(day)
                                DayCell(
                                    day = day,
                                    kind = Rules.kindOf(task, date, today, now),
                                    isToday = date == today,
                                    onClick = { selected = date }
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendItem("OK", p.ok)
            LegendItem("PASS", p.pass)
            LegendItem("未打卡", Color.Transparent, outlined = true)
            LegendItem("不提醒", p.seg, outlined = true)
            LegendItem("未创建", p.seg.copy(alpha = 0.4f), outlined = true)
        }

        Spacer(Modifier.height(28.dp))
    }

    selected?.let { date ->
        DaySheet(
            task = task,
            date = date,
            today = today,
            onDismiss = { selected = null },
            onChoose = { status ->
                TaskStore.setRecord(task.id, date, status, source = 2)
                selected = null
                onChanged()
            }
        )
    }

    if (showTaskSettings) {
        TaskSettingsSheet(
            task = task,
            onDismiss = { showTaskSettings = false },
            onSaved = {
                showTaskSettings = false
                onChanged()
            },
            onDeleted = {
                showTaskSettings = false
                onDeleted()
            }
        )
    }
}

@Composable
private fun NavArrow(label: String, onClick: () -> Unit) {
    val p = Palette
    Box(
        modifier = Modifier
            .clip(Shape.cell)
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(text = label, fontSize = 14.sp, color = p.ink3)
    }
}

@Composable
private fun DayCell(day: Int, kind: DayKind, isToday: Boolean, onClick: () -> Unit) {
    val p = Palette
    val background = when (kind) {
        DayKind.OK -> p.ok
        DayKind.PASS -> p.pass
        else -> Color.Transparent
    }
    val border = when (kind) {
        DayKind.BLANK -> p.hair
        DayKind.TODAY_PENDING -> p.ink3.copy(alpha = 0.45f)
        else -> Color.Transparent
    }
    val textColor = when (kind) {
        DayKind.OK, DayKind.PASS -> Color.White
        DayKind.FUTURE -> p.ink3.copy(alpha = 0.38f)
        DayKind.REST -> p.ink3.copy(alpha = 0.55f)
        DayKind.BEFORE_CREATED -> p.ink3.copy(alpha = 0.22f)
        else -> p.ink
    }
    val clickable = kind != DayKind.BEFORE_CREATED && kind != DayKind.FUTURE

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(Shape.cell)
            .background(background)
            .border(
                width = if (isToday) 1.5.dp else 1.dp,
                color = if (isToday) p.ink.copy(alpha = 0.55f) else border,
                shape = Shape.cell
            )
            .clickable(enabled = clickable) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(text = day.toString(), fontSize = 12.5.sp, color = textColor)
        // 状态不能只靠颜色：右上角叠字母，色弱与 TalkBack 都靠它（PRD §6.2）
        if (kind == DayKind.OK || kind == DayKind.PASS) {
            Text(
                text = if (kind == DayKind.OK) "O" else "P",
                fontSize = 6.5.sp,
                color = Color.White.copy(alpha = 0.9f),
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 3.dp, end = 4.dp)
            )
        }
    }
}

@Composable
private fun DaySheet(
    task: Task,
    date: LocalDate,
    today: LocalDate,
    onDismiss: () -> Unit,
    onChoose: (Status?) -> Unit
) {
    val p = Palette
    val window = SettingsStore.editWindowDays
    val editable = !date.isAfter(today) && !date.isBefore(task.createdAt) &&
        (date == today || (window > 0 && date.isAfter(today.minusDays(window.toLong()))))
    val record = task.record(date)

    OneTapSheet(onDismiss = onDismiss) {
        SheetTitle(
            text = "${date.monthValue} 月 ${date.dayOfMonth} 日 · ${weekLabel(date)}",
            subtitle = when {
                !editable -> "超出可修改范围（仅可改近 $window 天，或补打卡已关闭）"
                record == null -> "今天算做到了吗？"
                record.status == Status.OK -> "当前记为 OK"
                else -> "当前记为 PASS"
            }
        )

        SheetAction("OK", p.ok, editable) { onChoose(Status.OK) }
        SheetAction("PASS", p.pass, editable) { onChoose(Status.PASS) }
        SheetAction("清除", p.ink3, editable && record != null) { onChoose(null) }
    }
}

@Composable
private fun SheetAction(
    label: String,
    color: Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val p = Palette
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(Shape.row)
            .background(p.seg.copy(alpha = if (enabled) 1f else 0.4f))
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 16.dp, vertical = 13.dp)
    ) {
        Text(
            text = label,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium,
            color = if (enabled) color else color.copy(alpha = 0.4f)
        )
    }
}

/** 任务自己的设置：名称、时间、三个开关，都在这里（PRD D11）。 */
@Composable
private fun TaskSettingsSheet(
    task: Task,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
    onDeleted: () -> Unit
) {
    val p = Palette
    val context = LocalContext.current
    var name by remember(task.id) { mutableStateOf(task.name) }
    var timeText by remember(task.id) { mutableStateOf(formatTime(task.time)) }
    var exclude by remember(task.id) { mutableStateOf(task.excludeHoliday) }
    var skipWeekend by remember(task.id) { mutableStateOf(task.skipWeekend) }
    var skipHoliday by remember(task.id) { mutableStateOf(task.skipHoliday) }
    var confirmDelete by remember { mutableStateOf(false) }

    OneTapSheet(onDismiss = onDismiss) {
        SheetTitle(text = "任务设置", subtitle = "这个任务的时间与规则只对它自己生效。")

        OutlinedTextField(
            value = name,
            onValueChange = { if (it.length <= 24) name = it },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = timeText,
            onValueChange = { if (it.length <= 5) timeText = it },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(10.dp))

        SwitchRow(
            title = "排除节假日",
            subtitle = if (exclude) "打开后可单独选择跳过周末 / 法定节假日" else "关闭 = 每天都提醒，忽略周末与法定节假日",
            checked = exclude,
            onChange = { exclude = it }
        )
        SwitchRow(
            title = "跳过周末",
            checked = skipWeekend,
            enabled = exclude,
            onChange = { skipWeekend = it }
        )
        SwitchRow(
            title = "跳过法定节假日",
            subtitle = "调休上班日始终照常提醒",
            checked = skipHoliday,
            enabled = exclude,
            onChange = { skipHoliday = it }
        )

        Text(
            text = ruleSummary(exclude, skipWeekend, skipHoliday),
            fontSize = 10.5.sp,
            color = p.ink3,
            modifier = Modifier.padding(top = 6.dp)
        )

        Spacer(Modifier.height(16.dp))

        val saveEnabled = name.isNotBlank()
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(Shape.pill)
                .background(if (saveEnabled) p.ink else p.seg)
                .clickable(enabled = saveEnabled) {
                    val updated = task.copy(
                        name = name.trim(),
                        time = parseTime(timeText) ?: task.time,
                        excludeHoliday = exclude,
                        skipWeekend = skipWeekend,
                        skipHoliday = skipHoliday
                    )
                    TaskStore.update(updated)
                    Reminders.cancelTask(context, task.id)
                    Reminders.scheduleTask(context, updated)
                    onSaved()
                }
                .padding(vertical = 13.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "保存",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = if (saveEnabled) p.bg else p.ink3
            )
        }

        Spacer(Modifier.height(14.dp))

        if (!confirmDelete) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(Shape.pill)
                    .clickable { confirmDelete = true }
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "删除这个任务", fontSize = 12.sp, color = p.pass)
            }
        } else {
            Text(
                text = "将同时删除该任务的 ${task.records.size} 条记录，不可恢复。",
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
                        .clickable { confirmDelete = false }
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
                            Reminders.cancelTask(context, task.id)
                            TaskStore.delete(task.id)
                            onDeleted()
                        }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "确认删除", fontSize = 12.sp, color = Color.White)
                }
            }
        }
    }
}

private fun ruleSummary(exclude: Boolean, skipWeekend: Boolean, skipHoliday: Boolean): String {
    if (!exclude) return "当前：每天都提醒（含周末与法定节假日）"
    val parts = buildList {
        if (skipWeekend) add("周六日")
        if (skipHoliday) add("法定节假日")
    }
    return if (parts.isEmpty()) "当前：每天都提醒（主开关已打开但未勾选跳过项）"
    else "当前：${parts.joinToString("与")}不提醒，调休上班日正常提醒"
}
