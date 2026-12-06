package com.adonhb.onetap.domain

import android.content.Context
import com.adonhb.onetap.data.CheckIn
import com.adonhb.onetap.data.SettingsStore
import com.adonhb.onetap.data.Status
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/**
 * 节假日表：assets/holidays.json。
 * type = "holiday" 为法定假日，type = "workday" 为调休上班日。
 * 表为空时（尚未填入当年公告）自动降级为仅按周末判断，见 PRD E10。
 */
object HolidayTable {
    private var days: Map<LocalDate, Boolean> = emptyMap()

    fun init(context: Context) {
        days = runCatching {
            val text = context.assets.open("holidays.json").bufferedReader().use { it.readText() }
            val array = JSONObject(text).optJSONArray("days") ?: return@runCatching emptyMap()
            val parsed = HashMap<LocalDate, Boolean>()
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                parsed[LocalDate.parse(item.getString("date"))] = item.optString("type") == "holiday"
            }
            parsed
        }.getOrDefault(emptyMap())
    }

    operator fun get(date: LocalDate): Boolean? = days[date]

    val isEmpty: Boolean get() = days.isEmpty()
}

enum class DayKind { OK, PASS, BLANK, REST, FUTURE, TODAY_PENDING }

/**
 * 提醒规则与日历渲染共用这一套判断，保证通知和日历永远一致。
 */
object Rules {

    fun isRemindDay(date: LocalDate): Boolean {
        if (!SettingsStore.excludeHolidayEnabled) return true

        val type = HolidayTable[date]
        if (type == true) return !SettingsStore.skipStatutoryHoliday   // 法定假日
        if (type == false) return true                                  // 调休上班日

        val weekend = date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY
        return if (weekend) !SettingsStore.skipWeekend else true
    }

    fun kindOf(date: LocalDate, today: LocalDate, record: CheckIn?): DayKind {
        if (record != null) return if (record.status == Status.OK) DayKind.OK else DayKind.PASS
        if (date.isAfter(today)) return DayKind.FUTURE
        if (!isRemindDay(date)) return DayKind.REST
        return if (date == today) DayKind.TODAY_PENDING else DayKind.BLANK
    }

    /**
     * 连续 OK 天数：PASS 与留空中断，非提醒日跳过（既不中断也不计数）。
     * 今天还没回应时不停表，显示截至昨天的连续数。
     */
    fun streak(today: LocalDate, records: Map<LocalDate, CheckIn>): Int {
        var cursor = today
        var count = 0
        var guard = 0
        while (guard < 730) {
            guard++
            val record = records[cursor]
            when {
                cursor == today && record == null -> Unit
                record != null && record.status == Status.OK -> count++
                record != null -> return count
                !isRemindDay(cursor) -> Unit
                else -> return count
            }
            cursor = cursor.minusDays(1)
        }
        return count
    }

    fun okCount(month: YearMonth, records: Map<LocalDate, CheckIn>): Int =
        records.values.count { it.status == Status.OK && YearMonth.from(it.date) == month }
}
