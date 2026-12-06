package com.adonhb.onetap.domain

import android.content.Context
import com.adonhb.onetap.data.Status
import com.adonhb.onetap.data.Task
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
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

enum class DayKind {
    OK, PASS, BLANK, REST, FUTURE,
    /** 今天还没到该任务的提醒时刻：尚未形成「未打卡」，UI 不该催。 */
    TODAY_PENDING,
    /** 任务创建之前的日子：淡化且不可编辑（PRD D15）。 */
    BEFORE_CREATED
}

/** 统计区间结果。恒等式：ok + pass + blank == days。 */
data class Stat(
    val ok: Int,
    val pass: Int,
    val blank: Int,
    val days: Int,
    val from: LocalDate,
    val to: LocalDate,
    val longest: Int
)

/**
 * 规则只依赖「哪个任务 + 哪一天」，不读全局设置（PRD FR-6 唯一真源）。
 * 日历置灰、通知调度、统计口径三处共用同一份实现。
 */
object Rules {

    fun isRemindDay(task: Task, date: LocalDate): Boolean {
        if (!task.excludeHoliday) return true

        val type = HolidayTable[date]
        if (type == true) return !task.skipHoliday      // 法定假日
        if (type == false) return true                  // 调休上班日：不看周末

        val weekend = date.dayOfWeek == DayOfWeek.SATURDAY ||
            date.dayOfWeek == DayOfWeek.SUNDAY
        return if (weekend) !task.skipWeekend else true
    }

    fun kindOf(task: Task, date: LocalDate, today: LocalDate, now: LocalTime): DayKind {
        if (date.isBefore(task.createdAt)) return DayKind.BEFORE_CREATED
        task.record(date)?.let {
            return if (it.status == Status.OK) DayKind.OK else DayKind.PASS
        }
        if (date.isAfter(today)) return DayKind.FUTURE
        if (!isRemindDay(task, date)) return DayKind.REST
        if (date == today && now.isBefore(task.time)) return DayKind.TODAY_PENDING
        return DayKind.BLANK
    }

    /**
     * 当前连续 OK 天数（不是「区间内最长」）。
     * PASS 与留空中断；非提醒日跳过（既不中断也不计数）；今天还没回应时不停表。
     */
    fun streak(task: Task, today: LocalDate): Int {
        var cursor = today
        var count = 0
        var guard = 0
        while (guard < 800 && !cursor.isBefore(task.createdAt)) {
            guard++
            val record = task.record(cursor)
            when {
                cursor == today && record == null -> Unit
                record != null && record.status == Status.OK -> count++
                record != null -> return count
                !isRemindDay(task, cursor) -> Unit
                else -> return count
            }
            cursor = cursor.minusDays(1)
        }
        return count
    }

    /** 区间内最长连续 OK 天数（统计卡脚注用，与 streak 语义不同）。 */
    fun longestOk(task: Task, from: LocalDate, to: LocalDate, today: LocalDate, now: LocalTime): Int {
        var best = 0
        var current = 0
        var date = if (from.isBefore(task.createdAt)) task.createdAt else from
        while (!date.isAfter(to)) {
            val record = task.record(date)
            when {
                record?.status == Status.OK -> {
                    current++
                    if (current > best) best = current
                }
                record?.status == Status.PASS -> current = 0
                date.isAfter(task.createdAt) && isRemindDay(task, date) &&
                    !(date == today && now.isBefore(task.time)) -> current = 0
            }
            date = date.plusDays(1)
        }
        return best
    }

    /**
     * 区间统计。未打卡的三类排除（PRD §12.3）：
     * 非提醒日、任务创建当天、今天且尚未到提醒时刻。
     * 返回 null 表示该区间内任务还没创建。
     */
    fun stat(task: Task, from: LocalDate, to: LocalDate, today: LocalDate, now: LocalTime): Stat? {
        val start = if (from.isBefore(task.createdAt)) task.createdAt else from
        if (start.isAfter(to)) return null

        var ok = 0
        var pass = 0
        var blank = 0
        var date = start
        while (!date.isAfter(to)) {
            val record = task.record(date)
            when {
                record?.status == Status.OK -> ok++
                record?.status == Status.PASS -> pass++
                date.isAfter(task.createdAt) && isRemindDay(task, date) &&
                    !(date == today && now.isBefore(task.time)) -> blank++
            }
            date = date.plusDays(1)
        }
        return Stat(
            ok = ok,
            pass = pass,
            blank = blank,
            days = ok + pass + blank,
            from = start,
            to = to,
            longest = longestOk(task, start, to, today, now)
        )
    }

    /** 详情页统计行：该任务、当月。 */
    fun monthCount(task: Task, month: YearMonth): Pair<Int, Int> {
        var ok = 0
        var pass = 0
        task.records.forEach { (date, record) ->
            if (YearMonth.from(date) == month) {
                if (record.status == Status.OK) ok++ else pass++
            }
        }
        return ok to pass
    }
}
