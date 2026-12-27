package com.joy.workout

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class RoutineItem(
    val id: String,
    val time: String,
    val label: String
)

data class ExerciseItem(
    val id: String,
    val name: String,
    val target: String
)

data class DayRecord(
    val status: String, // "done", "rest", or ""
    val routineDone: Set<String>,
    val exercisesDone: Set<String>
)

object WorkoutStore {
    private const val PREF = "workout_prefs"
    private const val KEY_DAYS = "days_json"

    const val STATUS_NONE = ""
    const val STATUS_DONE = "done"
    const val STATUS_REST = "rest"

    val MORNING_ROUTINE = listOf(
        RoutineItem("water", "৬:৩০", "১ গ্লাস পানি"),
        RoutineItem("breakfast", "৭:০০", "নাস্তা — রুটি, ডাল ও ডিম"),
        RoutineItem("workout", "৮:০০", "ব্যায়াম")
    )

    val EXERCISES = listOf(
        ExerciseItem("jumping_jacks", "Jumping Jacks", "৩০ সেকেন্ড"),
        ExerciseItem("squats", "Squats", "১৫ বার"),
        ExerciseItem("push_ups", "Push-ups", "১০ বার"),
        ExerciseItem("mountain_climbers", "Mountain Climbers", "৩০ সেকেন্ড"),
        ExerciseItem("plank", "Plank", "৩০ সেকেন্ড"),
        ExerciseItem("leg_raises", "Leg Raises", "১২ বার"),
        ExerciseItem("high_knees", "High Knees", "৩০ সেকেন্ড")
    )

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    private fun keyFormat() = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun todayKey(): String = keyFormat().format(Date())

    fun displayDateToday(): String {
        return SimpleDateFormat("EEEE, dd MMM yyyy", Locale.US).format(Date())
    }

    private fun loadAllDays(ctx: Context): JSONObject {
        val raw = prefs(ctx).getString(KEY_DAYS, "{}") ?: "{}"
        return try {
            JSONObject(raw)
        } catch (_: Exception) {
            JSONObject()
        }
    }

    private fun saveAllDays(ctx: Context, all: JSONObject) {
        prefs(ctx).edit().putString(KEY_DAYS, all.toString()).apply()
    }

    private fun readSet(obj: JSONObject, key: String): MutableSet<String> {
        val set = LinkedHashSet<String>()
        val arr = obj.optJSONArray(key) ?: return set
        for (i in 0 until arr.length()) {
            val v = arr.optString(i, "")
            if (v.isNotEmpty()) set.add(v)
        }
        return set
    }

    private fun writeSet(set: Set<String>): JSONArray {
        val arr = JSONArray()
        for (item in set) arr.put(item)
        return arr
    }

    fun getDay(ctx: Context, dateKey: String = todayKey()): DayRecord {
        val all = loadAllDays(ctx)
        val obj = all.optJSONObject(dateKey) ?: return DayRecord(STATUS_NONE, emptySet(), emptySet())
        return DayRecord(
            status = obj.optString("status", STATUS_NONE),
            routineDone = readSet(obj, "routine"),
            exercisesDone = readSet(obj, "exercises")
        )
    }

    private fun saveDay(ctx: Context, dateKey: String, record: DayRecord) {
        val all = loadAllDays(ctx)
        val obj = JSONObject()
        obj.put("status", record.status)
        obj.put("routine", writeSet(record.routineDone))
        obj.put("exercises", writeSet(record.exercisesDone))
        all.put(dateKey, obj)
        saveAllDays(ctx, all)
    }

    fun setTodayStatus(ctx: Context, status: String) {
        val key = todayKey()
        val cur = getDay(ctx, key)
        val next = if (cur.status == status) STATUS_NONE else status
        val updatedRoutine = cur.routineDone.toMutableSet()
        if (next == STATUS_DONE) {
            updatedRoutine.add("workout")
        }
        saveDay(ctx, key, cur.copy(status = next, routineDone = updatedRoutine))
    }

    fun setRoutineChecked(ctx: Context, itemId: String, checked: Boolean) {
        val key = todayKey()
        val cur = getDay(ctx, key)
        val next = cur.routineDone.toMutableSet()
        if (checked) next.add(itemId) else next.remove(itemId)
        saveDay(ctx, key, cur.copy(routineDone = next))
    }

    fun setExerciseChecked(ctx: Context, itemId: String, checked: Boolean) {
        val key = todayKey()
        val cur = getDay(ctx, key)
        val next = cur.exercisesDone.toMutableSet()
        if (checked) next.add(itemId) else next.remove(itemId)
        saveDay(ctx, key, cur.copy(exercisesDone = next))
    }

    /**
     * Consecutive streak count:
     * Both "done" and "rest" keep the streak alive.
     * If today is not marked yet, start counting from yesterday so active streak doesn't flash 0 mid-day.
     */
    fun getCurrentStreak(ctx: Context): Int {
        val all = loadAllDays(ctx)
        val fmt = keyFormat()
        val cal = Calendar.getInstance()
        val todayStatus = all.optJSONObject(fmt.format(cal.time))?.optString("status", STATUS_NONE) ?: STATUS_NONE
        if (todayStatus != STATUS_DONE && todayStatus != STATUS_REST) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        var streak = 0
        for (i in 0 until 3650) {
            val k = fmt.format(cal.time)
            val st = all.optJSONObject(k)?.optString("status", STATUS_NONE) ?: STATUS_NONE
            if (st == STATUS_DONE || st == STATUS_REST) {
                streak++
                cal.add(Calendar.DAY_OF_YEAR, -1)
            } else {
                break
            }
        }
        return streak
    }

    fun getLast7Days(ctx: Context): List<Pair<String, String>> {
        val all = loadAllDays(ctx)
        val fmt = keyFormat()
        val labelFmt = SimpleDateFormat("EE", Locale.US)
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -6)
        val result = ArrayList<Pair<String, String>>()
        for (i in 0 until 7) {
            val k = fmt.format(cal.time)
            val st = all.optJSONObject(k)?.optString("status", STATUS_NONE) ?: STATUS_NONE
            result.add(Pair(labelFmt.format(cal.time).take(2), st))
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return result
    }
}
