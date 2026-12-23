package com.example.alivetasks.ui.home
import com.example.alivetasks.ui.home.tasks.*
import com.example.alivetasks.ui.tasks.*
import com.example.alivetasks.ui.notes.*
import com.example.alivetasks.ui.habits.*
import com.example.alivetasks.ui.settings.*
import com.example.alivetasks.ui.navigation.*
import com.example.alivetasks.ui.library.*
import com.example.alivetasks.ui.search.*
import com.example.alivetasks.ui.vault.*

import com.example.alivetasks.ui.common.*
import com.example.alivetasks.util.parseLocalDateOrNull

import android.content.SharedPreferences
import androidx.compose.runtime.*
import java.time.LocalDate
import com.example.alivetasks.data.model.Habit
import com.example.alivetasks.data.model.Task
import org.json.JSONArray

/** Only thread-specific preferences belong here. Room owns the underlying records. */
internal class DayPlan(private val prefs: SharedPreferences, private val day: LocalDate) {
    val date: LocalDate get() = day
    fun forDate(date: LocalDate): DayPlan = if (date == day) this else DayPlan(prefs, date)
    private fun key(field: String) = "$day/$field"
    var capacity by mutableIntStateOf(prefs.getInt(key("capacity"), if (day.dayOfWeek.value >= 6) 90 else 120))
        private set
    var order by mutableStateOf(prefs.getString(key("order"), "").orEmpty().split(",").filter(String::isNotEmpty))
        private set
    private val estimates = mutableStateMapOf<String, Int>()
    fun estimateOrNull(id: String): Int? = estimates[id] ?: if (prefs.contains(key("estimate/$id"))) prefs.getInt(key("estimate/$id"), 20) else null
    fun forTask(task: Task): DayPlan {
        val start = task.dueStartDate.parseLocalDateOrNull() ?: return this
        val end = task.dueEndDate.parseLocalDateOrNull() ?: start
        return if (day in start..end) this else forDate(start)
    }

    // Older estimates include automatically copied durations. Only an explicit edit
    // overrides a timed block, and resizing that block restores the new duration.
    fun estimateFor(task: Task): Int? {
        val saved = estimateOrNull(task.id)
        val duration = scheduledTaskMinutes(task, day) ?: return saved
        return if (prefs.getInt(key("estimateBase/${task.id}"), -1) == duration) saved ?: duration else duration
    }

    fun estimate(id: String) = estimateOrNull(id) ?: 20
    fun allocate(id: String, minutes: Int, scheduledMinutes: Int? = null) {
        val edit = prefs.edit().putInt(key("estimate/$id"), minutes)
        if (scheduledMinutes != null && scheduledMinutes != minutes) edit.putInt(key("estimateBase/$id"), scheduledMinutes)
        else edit.remove(key("estimateBase/$id"))
        edit.apply()
        estimates[id] = minutes
    }

    fun setEstimate(task: Task, minutes: Int) {
        allocate(task.id, minutes, scheduledTaskMinutes(task, day))
    }
    fun limit(minutes: Int) {
        capacity = minutes
        prefs.edit().putInt(key("capacity"), minutes).apply()
    }
    fun prioritize(ids: List<String>) {
        order = ids
        prefs.edit().putString(key("order"), ids.joinToString(",")).apply()
    }

    fun completedAt(id: String) = prefs.getLong("completion/$id", 0L)
    fun completedToday(id: String): Boolean {
        val time = completedAt(id)
        return time > 0 && java.time.Instant.ofEpochMilli(time).atZone(java.time.ZoneId.systemDefault()).toLocalDate() == day
    }
    fun recordCompletion(id: String, done: Boolean) {
        val edit = prefs.edit()
        if (done) edit.putLong("completion/$id", System.currentTimeMillis()) else edit.remove("completion/$id")
        edit.apply()
    }

    private val recentHistory = mutableStateMapOf<String, Set<String>>()
    fun history(habit: Habit): Set<String> {
        val previous = recentHistory[habit.id] ?: prefs.getStringSet("ritual/${habit.id}", emptySet()).orEmpty()
        val last = habit.lastCompletionDate.parseLocalDateOrNull()
        return if (last == null) previous else previous + (0 until habit.streak).map { last.minusDays(it.toLong()).toString() }
    }
    fun reviseHistory(habit: Habit, target: LocalDate): Habit {
        require(target <= LocalDate.now())
        val dates = history(habit).toMutableSet()
        if (!dates.remove(target.toString())) dates.add(target.toString())
        val ordered = dates.mapNotNull { it.parseLocalDateOrNull() }.sorted()
        var run = 0
        var best = 0
        ordered.forEachIndexed { index, date ->
            run = if (ordered.getOrNull(index - 1) == date.minusDays(1)) run + 1 else 1
            best = maxOf(best, run)
        }
        recentHistory[habit.id] = dates.toSet()
        prefs.edit().putStringSet("ritual/${habit.id}", dates).apply()
        return habit.copy(lastCompletionDate = ordered.lastOrNull()?.toString(), streak = run,
            maximumStreak = maxOf(habit.maximumStreak, best))
    }

    fun record(habit: Habit, checked: Boolean) {
        val dates = history(habit).toMutableSet()
        if (checked) dates.add(day.toString()) else dates.remove(day.toString())
        recentHistory[habit.id] = dates.toSet()
        prefs.edit().putStringSet("ritual/${habit.id}", dates).apply()
    }
}

internal data class FocusSession(val endedAt: Long, val elapsedMillis: Long)

internal class ThreadTimer(private val prefs: SharedPreferences, private val onChanged: () -> Unit = {}) {
    private var savedSessionVersion by mutableIntStateOf(0)
    var taskId by mutableStateOf(prefs.getString("focus.task", null))
        private set
    var sessionToken: String? = prefs.getString("focus.token", null)
        ?: taskId?.let { "existing-$it" }
        private set
    var deadline by mutableLongStateOf(prefs.getLong("focus.end", 0))
        private set
    var remaining by mutableLongStateOf(prefs.getLong("focus.left", 0))
        private set
    var duration by mutableLongStateOf(prefs.getLong("focus.duration", 0))
        private set
    private var elapsedBeforeRun by mutableLongStateOf(prefs.getLong(
        "focus.elapsed",
        if (prefs.getLong("focus.end", 0L) == 0L)
            (prefs.getLong("focus.duration", 0L) - prefs.getLong("focus.left", 0L)).coerceAtLeast(0L)
        else 0L
    ))
    private var runningSince by mutableLongStateOf(
        prefs.getLong("focus.runningSince", (prefs.getLong("focus.end", 0L) - prefs.getLong("focus.duration", 0L)).coerceAtLeast(0L))
    )
    var energy by mutableStateOf(prefs.getString("focus.energy", "Steady") ?: "Steady")
        private set
    var needsPickup by mutableStateOf(taskId != null)
        private set
    fun left(now: Long) = if (deadline == 0L) remaining else (deadline - now).coerceAtLeast(0)
    fun elapsed(now: Long) = elapsedBeforeRun + if (deadline > 0L) (now - runningSince).coerceAtLeast(0L) else 0L
    fun recordedMillis(task: String): Long {
        savedSessionVersion
        return prefs.getLong("focus.total/$task", 0L)
    }
    fun lastSessionDuration(task: String): Long = prefs.getLong("focus.lastDuration/$task", 0L)
    fun history(task: String): List<FocusSession> {
        savedSessionVersion
        val rows = JSONArray(prefs.getString("focus.history/$task", null) ?: "[]")
        return List(rows.length()) { index ->
            val row = rows.getJSONArray(index)
            FocusSession(row.getLong(0), row.getLong(1))
        }
    }
    fun focusedMillis(task: String, now: Long): Long =
        recordedMillis(task) + if (taskId == task) elapsed(now) else 0L
    fun focusedMinutes(task: String, now: Long): Int? =
        focusedMillis(task, now).takeIf { it > 0L }?.let(::roundedFocusMinutes)
    fun estimateRemaining(task: String, estimateMinutes: Int, now: Long): Long =
        (estimateMinutes * 60_000L - focusedMillis(task, now)).coerceAtLeast(0L)
    fun selectEnergy(value: String) {
        energy = value
        prefs.edit().putString("focus.energy", value).apply()
    }
    fun start(id: String, minutes: Int, energyChoice: String? = null) {
        taskId = id
        sessionToken = java.util.UUID.randomUUID().toString()
        needsPickup = false
        elapsedBeforeRun = 0L
        energyChoice?.let(::selectEnergy)
        duration = minutes * 60_000L
        remaining = duration
        resume()
    }
    fun resume() {
        needsPickup = false
        val now = System.currentTimeMillis()
        runningSince = now
        deadline = now + remaining
        save()
    }
    fun markForPickup() {
        if (taskId != null) needsPickup = true
    }
    fun pause() {
        val now = System.currentTimeMillis()
        elapsedBeforeRun = elapsed(now)
        remaining = (duration - elapsedBeforeRun).coerceAtLeast(0L)
        deadline = 0
        save()
    }
    fun end(recordedSession: Long? = null) {
        val edit = prefs.edit()
        taskId?.let { id ->
            val endedAt = System.currentTimeMillis()
            val actual = recordedSession ?: elapsed(endedAt)
            if (actual > 0L) {
                val rows = JSONArray(prefs.getString("focus.history/$id", null) ?: "[]")
                rows.put(JSONArray().put(endedAt).put(actual))
                edit.putLong("focus.total/$id", recordedMillis(id) + actual)
                    .putLong("focus.lastDuration/$id", duration)
                    .putString("focus.history/$id", rows.toString())
            }
        }
        taskId = null
        sessionToken = null
        elapsedBeforeRun = 0L
        runningSince = 0L
        remaining = 0
        deadline = 0
        save(edit)
        savedSessionVersion++
    }
    private fun save(edit: SharedPreferences.Editor = prefs.edit()) {
        edit.putString("focus.task", taskId).putString("focus.token", sessionToken).putLong("focus.end", deadline)
            .putLong("focus.left", remaining).putLong("focus.duration", duration)
            .putString("focus.energy", energy).putLong("focus.elapsed", elapsedBeforeRun)
            .putLong("focus.runningSince", runningSince).apply()
        onChanged()
    }
}

internal fun roundedFocusMinutes(millis: Long): Int = ((millis + 30_000L) / 60_000L).toInt().coerceAtLeast(1)

internal fun focusDurationLabel(millis: Long): String {
    val seconds = millis / 1000L
    return if (seconds < 60) "${seconds}s" else "${seconds / 60}m ${seconds % 60}s"
}

