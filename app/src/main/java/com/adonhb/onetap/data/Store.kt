package com.adonhb.onetap.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONObject
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

enum class Status { OK, PASS }

/** 一条打卡记录：只有两种状态，留空不落库。 */
data class Record(
    val status: Status,
    val at: Long,
    val source: Int
)

/**
 * 一个任务。规则全在任务上（PRD D11）：提醒时间 + 排除节假日主开关 + 两个子开关。
 * 记录的主键是 (taskId, date)，任务本身就是记录的分组，因此任何统计都必须先落到某个任务上。
 */
data class Task(
    val id: String,
    val name: String,
    val time: LocalTime,
    val createdAt: LocalDate,
    val excludeHoliday: Boolean = true,
    val skipWeekend: Boolean = true,
    val skipHoliday: Boolean = true,
    val records: Map<LocalDate, Record> = emptyMap()
) {
    fun record(date: LocalDate): Record? = records[date]
}

/**
 * 任务与记录的存储：单个 JSON 文件，原子写。
 *
 * 不用 Room（PRD §5.1）：上限 5 个任务 × 365 天 = 1825 条、四个字段、零查询需求，
 * 而「导出一份文件就是完整备份」是产品承诺——JSON 交给分享面板就是可读原文。
 */
object TaskStore {
    const val MAX_TASKS = 5
    private const val FILE_NAME = "checkins.json"

    private lateinit var file: File
    private val tasks = mutableListOf<Task>()

    @Synchronized
    fun init(context: Context) {
        file = File(context.applicationContext.filesDir, FILE_NAME)
        tasks.clear()
        if (!file.exists()) return
        runCatching {
            val array = JSONObject(file.readText()).optJSONArray("tasks") ?: return@runCatching
            for (i in 0 until array.length()) {
                tasks.add(parse(array.getJSONObject(i)))
            }
        }
    }

    @Synchronized
    fun all(): List<Task> = tasks.toList()

    @Synchronized
    fun find(id: String): Task? = tasks.firstOrNull { it.id == id }

    @Synchronized
    fun count(): Int = tasks.size

    @Synchronized
    fun canAdd(): Boolean = tasks.size < MAX_TASKS

    /** 达到上限返回 null（PRD E14：即使入口被绕过也不产生第 6 个）。 */
    @Synchronized
    fun add(
        name: String,
        time: LocalTime,
        createdAt: LocalDate = LocalDate.now()
    ): Task? {
        if (tasks.size >= MAX_TASKS) return null
        val task = Task(
            id = UUID.randomUUID().toString(),
            name = name.trim().ifEmpty { "每日打卡" }.take(24),
            time = time,
            createdAt = createdAt
        )
        tasks.add(task)
        return if (persist()) task else null
    }

    @Synchronized
    fun update(task: Task): Boolean {
        val index = tasks.indexOfFirst { it.id == task.id }
        if (index < 0) return false
        val old = tasks[index]
        tasks[index] = task
        if (persist()) return true
        tasks[index] = old
        return false
    }

    /** status = null 表示清除回留空。返回是否成功落盘（失败必须由调用方兜底提示）。 */
    @Synchronized
    fun setRecord(taskId: String, date: LocalDate, status: Status?, source: Int): Boolean {
        val index = tasks.indexOfFirst { it.id == taskId }
        if (index < 0) return false
        val old = tasks[index]
        val records = if (status == null) old.records - date
        else old.records + (date to Record(status, System.currentTimeMillis(), source))
        tasks[index] = old.copy(records = records)
        if (persist()) return true
        tasks[index] = old
        return false
    }

    @Synchronized
    fun delete(taskId: String): Boolean {
        val index = tasks.indexOfFirst { it.id == taskId }
        if (index < 0) return false
        val removed = tasks.removeAt(index)
        if (persist()) return true
        tasks.add(index, removed)
        return false
    }

    @Synchronized
    fun clearAll(): Boolean {
        val backup = tasks.toList()
        tasks.clear()
        if (persist()) return true
        tasks.addAll(backup)
        return false
    }

    private fun persist(): Boolean = runCatching {
        val array = org.json.JSONArray()
        tasks.forEach { task ->
            val records = JSONObject()
            task.records.toSortedMap().forEach { (date, record) ->
                records.put(
                    date.toString(),
                    JSONObject()
                        .put("status", if (record.status == Status.OK) "ok" else "pass")
                        .put("at", record.at)
                        .put("src", record.source)
                )
            }
            array.put(
                JSONObject()
                    .put("id", task.id)
                    .put("name", task.name)
                    .put("time", "%02d:%02d".format(task.time.hour, task.time.minute))
                    .put("createdAt", task.createdAt.toString())
                    .put("exclude", task.excludeHoliday)
                    .put("skipWeekend", task.skipWeekend)
                    .put("skipHoliday", task.skipHoliday)
                    .put("records", records)
            )
        }
        val json = JSONObject().put("version", 1).put("tasks", array)
        val tmp = File(file.parentFile, "$FILE_NAME.tmp")
        tmp.writeText(json.toString())
        if (file.exists()) file.delete()
        tmp.renameTo(file)
    }.getOrDefault(false)

    private fun parse(item: JSONObject): Task {
        val time = runCatching {
            val parts = item.optString("time", "21:00").split(":")
            LocalTime.of(parts[0].toInt().coerceIn(0, 23), parts[1].toInt().coerceIn(0, 59))
        }.getOrDefault(LocalTime.of(21, 0))
        val created = runCatching { LocalDate.parse(item.getString("createdAt")) }
            .getOrDefault(LocalDate.now())
        val records = LinkedHashMap<LocalDate, Record>()
        item.optJSONObject("records")?.let { obj ->
            obj.keys().forEach { key ->
                val record = obj.optJSONObject(key) ?: return@forEach
                runCatching {
                    val date = LocalDate.parse(key)
                    records[date] = Record(
                        status = if (record.optString("status") == "ok") Status.OK else Status.PASS,
                        at = record.optLong("at", 0L),
                        source = record.optInt("src", 2)
                    )
                }
            }
        }
        return Task(
            id = item.optString("id").ifEmpty { UUID.randomUUID().toString() },
            name = item.optString("name", "每日打卡"),
            time = time,
            createdAt = created,
            excludeHoliday = item.optBoolean("exclude", true),
            skipWeekend = item.optBoolean("skipWeekend", true),
            skipHoliday = item.optBoolean("skipHoliday", true),
            records = records
        )
    }
}

/**
 * 全局设置。任务的提醒时间与三个开关不在这里（PRD D11），只放跨任务的东西。
 */
object SettingsStore {
    private lateinit var sp: SharedPreferences

    fun init(context: Context) {
        sp = context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)
    }

    /** null = 启动进入任务列表；否则进入该任务详情（PRD D10）。 */
    var autoOpenTaskId: String?
        get() = sp.getString("autoOpenTaskId", null)
        set(value) = sp.edit().apply {
            if (value == null) remove("autoOpenTaskId") else putString("autoOpenTaskId", value)
        }.apply()

    var showStreak: Boolean
        get() = sp.getBoolean("showStreak", true)
        set(value) = sp.edit().putBoolean("showStreak", value).apply()

    /** 0 = 关闭补打卡。 */
    var editWindowDays: Int
        get() = sp.getInt("editWindowDays", 7)
        set(value) = sp.edit().putInt("editWindowDays", value).apply()

    /** system / light / dark */
    var theme: String
        get() = sp.getString("theme", "system") ?: "system"
        set(value) = sp.edit().putString("theme", value).apply()

    var firstLaunchDone: Boolean
        get() = sp.getBoolean("firstLaunchDone", false)
        set(value) = sp.edit().putBoolean("firstLaunchDone", value).apply()
}
