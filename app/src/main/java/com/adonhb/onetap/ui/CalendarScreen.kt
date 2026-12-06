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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adonhb.onetap.data.CheckIn
import com.adonhb.onetap.data.SettingsStore
import com.adonhb.onetap.data.Status
import com.adonhb.onetap.domain.DayKind
import com.adonhb.onetap.domain.Rules
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun CalendarScreen(
    today: LocalDate,
    month: YearMonth,
    records: Map<LocalDate, CheckIn>,
    streak: Int,
    onMonthChange: (YearMonth) -> Unit,
    onDayClick: (LocalDate) -> Unit,
    onOpenSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = SettingsStore.habitName,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "${month.monthValue} 月 · 本月 ${Rules.okCount(month, records)} 次 OK",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (SettingsStore.showStreak) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = "连续 $streak 天",
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }
                TextButton(onClick = onOpenSettings) {
                    Text(text = "设置", fontSize = 12.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = { onMonthChange(month.minusMonths(1)) }) { Text("‹") }
            Text(text = "${month.year} 年 ${month.monthValue} 月", fontSize = 14.sp)
            TextButton(onClick = { onMonthChange(month.plusMonths(1)) }) { Text("›") }
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            listOf("一", "二", "三", "四", "五", "六", "日").forEach { label ->
                Text(
                    text = label,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        val offset = (month.atDay(1).dayOfWeek.value + 6) % 7
        val length = month.lengthOfMonth()
        val rows = (offset + length + 6) / 7

        for (row in 0 until rows) {
            Row(modifier = Modifier.fillMaxWidth()) {
                for (col in 0 until 7) {
                    val day = row * 7 + col - offset + 1
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .padding(2.dp)
                    ) {
                        if (day in 1..length) {
                            val date = month.atDay(day)
                            DayCell(
                                day = day,
                                kind = Rules.kindOf(date, today, records[date]),
                                onClick = { onDayClick(date) }
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendItem("OK", OkGreen, filled = true)
            LegendItem("PASS", PassRed, filled = true)
            LegendItem("未打卡", Color.Transparent, filled = false)
        }
    }
}

@Composable
private fun DayCell(day: Int, kind: DayKind, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(10.dp)
    val background = when (kind) {
        DayKind.OK -> OkGreen
        DayKind.PASS -> PassRed
        else -> Color.Transparent
    }
    val borderColor = when (kind) {
        DayKind.BLANK -> scheme.outlineVariant
        DayKind.TODAY_PENDING -> scheme.primary
        else -> Color.Transparent
    }
    val textColor = when (kind) {
        DayKind.OK, DayKind.PASS -> Color.White
        DayKind.REST, DayKind.FUTURE -> scheme.onSurface.copy(alpha = 0.3f)
        else -> scheme.onSurface
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(shape)
            .background(background)
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(text = day.toString(), fontSize = 13.sp, color = textColor)
    }
}

@Composable
private fun LegendItem(label: String, color: Color, filled: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .width(10.dp)
                .height(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
                .border(
                    width = 1.dp,
                    color = if (filled) Color.Transparent else MaterialTheme.colorScheme.outlineVariant,
                    shape = RoundedCornerShape(3.dp)
                )
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun DayDialog(
    date: LocalDate,
    editable: Boolean,
    hasRecord: Boolean,
    onChoose: (Status?) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "${date.monthValue} 月 ${date.dayOfMonth} 日", fontSize = 16.sp) },
        text = {
            Column {
                Text(
                    text = if (editable) "今天算做到了吗？" else "超出可修改范围",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                DialogAction("OK", OkGreen, editable) { onChoose(Status.OK) }
                DialogAction("PASS", PassRed, editable) { onChoose(Status.PASS) }
                DialogAction(
                    label = "清除",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    enabled = editable && hasRecord
                ) { onChoose(null) }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("关闭") }
        }
    )
}

@Composable
private fun DialogAction(
    label: String,
    color: Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            color = color,
            fontSize = 14.sp,
            textAlign = TextAlign.Start,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
