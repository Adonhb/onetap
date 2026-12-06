package com.adonhb.onetap.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adonhb.onetap.data.SettingsStore
import com.adonhb.onetap.data.Task
import com.adonhb.onetap.domain.Rules
import com.adonhb.onetap.domain.Stat
import java.time.LocalDate
import java.time.LocalTime

private data class Scope(val value: String, val label: String)

private val scopes = listOf(
    Scope("month", "本月"),
    Scope("year", "本年"),
    Scope("all", "全部")
)

/**
 * 统计：每个任务独立一张卡，不做任何跨任务合计（PRD D13）。
 * 只给次数，不给完成率、不给环比、不给趋势（D12 / D14）。
 */
@Composable
fun StatsScreen(
    today: LocalDate,
    now: LocalTime,
    tasks: List<Task>,
    onOpenTask: (String) -> Unit
) {
    val p = Palette
    var scope by remember { mutableStateOf("month") }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(16.dp))
        Text(
            text = "统计",
            fontSize = 28.sp,
            fontWeight = FontWeight.SemiBold,
            color = p.ink,
            letterSpacing = (-0.5).sp
        )
        Text(
            text = if (tasks.isEmpty()) "还没有任务" else "每个任务独立统计",
            fontSize = 11.5.sp,
            color = p.ink3,
            modifier = Modifier.padding(top = 5.dp)
        )

        Spacer(Modifier.height(16.dp))

        Segmented(
            options = scopes.map { it.value to it.label },
            selected = scope,
            onSelect = { scope = it }
        )

        Spacer(Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            if (tasks.isEmpty()) {
                item {
                    Text(
                        text = "回任务页新建一个，这里才有数字。",
                        fontSize = 12.sp,
                        color = p.ink3,
                        modifier = Modifier.padding(top = 24.dp)
                    )
                }
            }
            items(tasks.size) { index ->
                val task = tasks[index]
                TaskStatCard(
                    task = task,
                    scope = scope,
                    today = today,
                    now = now,
                    onClick = { onOpenTask(task.id) }
                )
            }
            item { Spacer(Modifier.height(6.dp)) }
        }
    }
}

@Composable
private fun TaskStatCard(
    task: Task,
    scope: String,
    today: LocalDate,
    now: LocalTime,
    onClick: () -> Unit
) {
    val p = Palette
    val from = when (scope) {
        "month" -> today.withDayOfMonth(1)
        "year" -> today.withDayOfYear(1)
        else -> LocalDate.of(2000, 1, 1)
    }
    val stat = Rules.stat(task, from, today, today, now)

    TapCard(modifier = Modifier.clickable { onClick() }, padding = 16) {
        Text(
            text = task.name,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = p.ink,
            maxLines = 1
        )

        if (stat == null) {
            Text(
                text = "${shortDate(task.createdAt)} 创建 · 该范围内尚未创建",
                fontSize = 11.sp,
                color = p.ink3,
                modifier = Modifier.padding(top = 6.dp)
            )
        } else if (stat.days == 0) {
            Text(
                text = "${shortDate(task.createdAt)} 创建 · 该范围内还没有提醒日",
                fontSize = 11.sp,
                color = p.ink3,
                modifier = Modifier.padding(top = 6.dp)
            )
        } else {
            Text(
                text = "${formatTime(task.time)} · 提醒日 ${stat.days} 天",
                fontSize = 10.5.sp,
                color = p.ink3,
                modifier = Modifier.padding(top = 4.dp)
            )

            Row(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                BigNumber(stat, BigKind.OK)
                BigNumber(stat, BigKind.PASS)
                BigNumber(stat, BigKind.BLANK)
            }

            Spacer(Modifier.height(12.dp))
            DistributionBar(ok = stat.ok, pass = stat.pass, blank = stat.blank)

            Text(
                text = buildString {
                    append(rangeText(stat.from, stat.to))
                    if (SettingsStore.showStreak && stat.longest > 0) {
                        append(" · 最长连续 ${stat.longest} 天")
                    }
                },
                fontSize = 10.sp,
                color = p.ink3,
                modifier = Modifier.padding(top = 9.dp)
            )
        }
    }
}

private enum class BigKind { OK, PASS, BLANK }

/** 必须挂在 RowScope 上：`Modifier.weight` 只在 Row/Column 作用域内可用。 */
@Composable
private fun RowScope.BigNumber(stat: Stat, kind: BigKind) {
    val p = Palette
    val (value, label, color) = when (kind) {
        BigKind.OK -> Triple(stat.ok, "OK", p.ok)
        BigKind.PASS -> Triple(stat.pass, "PASS", p.pass)
        BigKind.BLANK -> Triple(stat.blank, "未打卡", p.ink3)
    }
    Column(
        modifier = Modifier.weight(1f),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value.toString(),
            fontSize = 23.sp,
            fontWeight = FontWeight.SemiBold,
            color = color,
            textAlign = TextAlign.Center,
            letterSpacing = (-0.5).sp
        )
        Text(
            text = label,
            fontSize = 9.5.sp,
            color = p.ink3,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

/** 跨年必须带年份，否则会把 26 天读成全年（PRD D15）。 */
private fun rangeText(from: LocalDate, to: LocalDate): String =
    if (from.year != to.year) {
        "${from.year}/${shortDate(from)} – ${to.year}/${shortDate(to)}"
    } else {
        "${shortDate(from)} – ${shortDate(to)}"
    }

private fun shortDate(date: LocalDate): String =
    "${date.monthValue}/%02d".format(date.dayOfMonth)
