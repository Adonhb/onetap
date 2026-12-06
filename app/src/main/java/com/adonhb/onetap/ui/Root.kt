package com.adonhb.onetap.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adonhb.onetap.data.SettingsStore
import com.adonhb.onetap.data.TaskStore
import java.time.LocalDate
import java.time.LocalTime

sealed interface Dest {
    data object List : Dest
    data object Stats : Dest
    data class Detail(val taskId: String) : Dest
    data object Settings : Dest
}

@Composable
fun Root(openTaskId: String? = null) {
    var themeMode by remember { mutableStateOf(SettingsStore.theme) }

    OneTapTheme(themeMode) {
        val p = Palette
        val startId = openTaskId ?: SettingsStore.autoOpenTaskId
        var dest by remember {
            mutableStateOf<Dest>(
                if (startId != null && TaskStore.find(startId) != null) Dest.Detail(startId)
                else Dest.List
            )
        }
        // 任何写操作后自增，触发任务列表与统计重新读取
        var refresh by remember { mutableStateOf(0) }
        val bump: () -> Unit = { refresh++ }

        val today = LocalDate.now()
        val now = LocalTime.now()
        val tasks = remember(refresh) { TaskStore.all() }

        Column(modifier = Modifier.fillMaxSize().background(p.bg)) {
            Box(modifier = Modifier.weight(1f)) {
                when (val current = dest) {
                    Dest.List -> TaskListScreen(
                        today = today,
                        now = now,
                        tasks = tasks,
                        onOpenTask = { dest = Dest.Detail(it) },
                        onNewTask = { refresh++ },
                        onOpenSettings = { dest = Dest.Settings }
                    )

                    Dest.Stats -> StatsScreen(
                        today = today,
                        now = now,
                        tasks = tasks,
                        onOpenTask = { dest = Dest.Detail(it) }
                    )

                    is Dest.Detail -> {
                        val task = tasks.firstOrNull { it.id == current.taskId }
                        if (task == null) {
                            LaunchedEffect(current.taskId) { dest = Dest.List }
                        } else {
                            DetailScreen(
                                task = task,
                                today = today,
                                now = now,
                                onBack = { dest = Dest.List },
                                onChanged = bump,
                                onDeleted = { dest = Dest.List }
                            )
                        }
                    }

                    Dest.Settings -> SettingsScreen(
                        tasks = tasks,
                        themeMode = themeMode,
                        onThemeModeChange = { themeMode = it },
                        onBack = { dest = Dest.List },
                        onChanged = bump
                    )
                }
            }

            if (dest == Dest.List || dest == Dest.Stats) {
                BottomTabs(
                    current = if (dest == Dest.List) "list" else "stats",
                    onSelect = { if (it == "list") dest = Dest.List else dest = Dest.Stats }
                )
            }
        }
    }
}

@Composable
private fun BottomTabs(current: String, onSelect: (String) -> Unit) {
    val p = Palette
    Column(modifier = Modifier.fillMaxWidth().background(p.card)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(p.hair)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TabButton("任务", "list", current, onSelect, Modifier.weight(1f))
            TabButton("统计", "stats", current, onSelect, Modifier.weight(1f))
        }
    }
}

@Composable
private fun TabButton(
    label: String,
    value: String,
    current: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = Palette
    val active = value == current
    Box(
        modifier = modifier
            .fillMaxSize()
            .clickable { onSelect(value) },
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.material3.Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
            color = if (active) p.ink else p.ink2
        )
    }
}
