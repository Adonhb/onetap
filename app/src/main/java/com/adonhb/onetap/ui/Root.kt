package com.adonhb.onetap.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.adonhb.onetap.data.CheckInStore
import com.adonhb.onetap.data.SettingsStore
import com.adonhb.onetap.data.Status
import com.adonhb.onetap.domain.Rules
import java.time.LocalDate
import java.time.YearMonth

private enum class Screen { Calendar, Settings }

@Composable
fun Root() {
    OneTapTheme {
        var screen by remember { mutableStateOf(Screen.Calendar) }
        var refresh by remember { mutableStateOf(0) }
        var month by remember { mutableStateOf(YearMonth.now()) }
        var selected by remember { mutableStateOf<LocalDate?>(null) }

        val today = remember { LocalDate.now() }
        val records = remember(refresh) { CheckInStore.all() }
        val streak = remember(refresh, records) { Rules.streak(today, records) }

        when (screen) {
            Screen.Calendar -> CalendarScreen(
                today = today,
                month = month,
                records = records,
                streak = streak,
                onMonthChange = { month = it },
                onDayClick = { selected = it },
                onOpenSettings = { screen = Screen.Settings }
            )

            Screen.Settings -> SettingsScreen(
                onBack = {
                    screen = Screen.Calendar
                    refresh++
                }
            )
        }

        val date = selected
        if (date != null) {
            val window = SettingsStore.editWindowDays
            val editable = !date.isAfter(today) &&
                (window == 0 || date.isAfter(today.minusDays(window.toLong())))
            DayDialog(
                date = date,
                editable = editable,
                hasRecord = records[date] != null,
                onChoose = { status ->
                    if (status == null) CheckInStore.clear(date)
                    else CheckInStore.set(date, status, source = 2)
                    selected = null
                    refresh++
                },
                onDismiss = { selected = null }
            )
        }
    }
}
