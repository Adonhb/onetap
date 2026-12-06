package com.adonhb.onetap.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDate

enum class Status { OK, PASS }

data class CheckIn(
    val date: LocalDate,
    val status: Status,
    val respondedAt: Long,
    val source: Int
)

/**
 * 设置项。全部走 SharedPreferences，读写都是同步内存操作，量极小。
 */
object SettingsStore {
    private lateinit var sp: SharedPreferences

    fun init(context: Context) {
        sp = context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)
    }

    var habitName: String
        get() = sp.getString("habitName", null) ?: "每日打卡"
        set(value) = sp.edit().putString("habitName", value).apply()

    var remindHour: Int
        get() = sp.getInt("remindHour", 21)
        set(value) = sp.edit().putInt("remindHour", value).apply()

    var remindMinute: Int
        get() = sp.getInt("remindMinute", 0)
        set(value) = sp.edit().putInt("remindMinute", value).apply()

    var excludeHolidayEnabled: Boolean
        get() = sp.getBoolean("excludeHoliday", true)
        set(value) = sp.edit().putBoolean("excludeHoliday", value).apply()

    var skipWeekend: Boolean
        get() = sp.getBoolean("skipWeekend", true)
        set(value) = sp.edit().putBoolean("skipWeekend", value).apply()

    var skipStatutoryHoliday: Boolean
        get() = sp.getBoolean("skipHoliday", true)
        set(value) = sp.edit().putBoolean("skipHoliday", value).apply()

    var showStreak: Boolean
        get() = sp.getBoolean("showStreak", true)
        set(value) = sp.edit().putBoolean("showStreak", value).apply()

    var editWindowDays: Int
        get() = sp.getInt("editWindowDays", 7)
        set(value) = sp.edit().putInt("editWindowDays", value).apply()

    var firstLaunchDone: Boolean
        get() = sp.getBoolean("firstLaunchDone", false)
        set(value) = sp.edit().putBoolean("firstLaunchDone", value).apply()
}

/**
 * 打卡记录：一天一条，留空日不落库。
 *
 * 用单个 JSON 文件而不是 Room：一年最多 365 行、只有四个字段、没有查询需求，
 * 而「导出一份文件就是完整备份」是产品的既定能力。写盘走临时文件 + 重命名，避免半截文件。
 */
object CheckInStore {
    private lateinit var file: File
    private val cache = LinkedHashMap<LocalDate, CheckIn>()

    @Synchronized
    fun init(context: Context) {
        file = File(context.applicationContext.filesDir, "checkins.json")
        cache.clear()
        if (!file.exists()) return
        runCatching {
            val array = JSONObject(file.readText()).optJSONArray("records") ?: return@runCatching
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                val date = LocalDate.parse(item.getString("date"))
                cache[date] = CheckIn(
                    date = date,
                    status = if (item.optInt("status", 1) == 1) Status.OK else Status.PASS,
                    respondedAt = item.optLong("respondedAt", 0L),
                    source = item.optInt("source", 2)
                )
            }
        }
    }

    fun get(date: LocalDate): CheckIn? = cache[date]

    fun all(): Map<LocalDate, CheckIn> = LinkedHashMap(cache)

    @Synchronized
    fun set(date: LocalDate, status: Status, source: Int): Boolean {
        cache[date] = CheckIn(date, status, System.currentTimeMillis(), source)
        return persist()
    }

    @Synchronized
    fun clear(date: LocalDate): Boolean {
        cache.remove(date)
        return persist()
    }

    private fun persist(): Boolean = runCatching {
        val array = JSONArray()
        cache.values.sortedBy { it.date }.forEach { record ->
            array.put(JSONObject().apply {
                put("date", record.date.toString())
                put("status", if (record.status == Status.OK) 1 else 2)
                put("respondedAt", record.respondedAt)
                put("source", record.source)
            })
        }
        val tmp = File(file.parentFile, "checkins.json.tmp")
        tmp.writeText(JSONObject().put("records", array).toString())
        if (file.exists()) file.delete()
        tmp.renameTo(file)
    }.getOrDefault(false)
}
