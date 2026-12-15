package com.workoutdots

import android.content.Context
import java.time.LocalDate

/** Everything the app remembers, kept in SharedPreferences on the phone. */
class Store(ctx: Context) {
    private val p = ctx.applicationContext.getSharedPreferences("dots", Context.MODE_PRIVATE)

    private fun yearStart() = LocalDate.now().withDayOfYear(1)

    /** First day of the tracked range (inclusive). Defaults to 1 January this year. */
    var start: LocalDate
        get() = LocalDate.ofEpochDay(p.getLong("start", yearStart().toEpochDay()))
        set(v) = p.edit().putLong("start", v.toEpochDay()).apply()

    /** Last day of the tracked range (inclusive). Defaults to 31 December this year. */
    var end: LocalDate
        get() = LocalDate.ofEpochDay(p.getLong("end", yearStart().plusYears(1).minusDays(1).toEpochDay()))
        set(v) = p.edit().putLong("end", v.toEpochDay()).apply()

    /** Target number of workout days in the range; 0 means no target. */
    var goal: Int
        get() = p.getInt("goal", 0)
        set(v) = p.edit().putInt("goal", v).apply()

    var accent: Int
        get() = p.getInt("accent", Renderer.ACCENTS[0])
        set(v) = p.edit().putInt("accent", v).apply()

    /** Index into Renderer.BGS. */
    var bg: Int
        get() = p.getInt("bg", 0).coerceIn(0, Renderer.BGS.size - 1)
        set(v) = p.edit().putInt("bg", v).apply()

    /** 0 = lock screen only, 1 = lock and home screen. */
    var target: Int
        get() = p.getInt("target", 0)
        set(v) = p.edit().putInt("target", v).apply()

    fun marks(): Set<Long> =
        (p.getStringSet("marks", emptySet()) ?: emptySet()).mapNotNull { it.toLongOrNull() }.toSet()

    fun isMarked(d: LocalDate) = d.toEpochDay() in marks()

    /** Marks or unmarks a day. Returns true if the day is now marked. */
    fun toggle(d: LocalDate): Boolean {
        val s = marks().toMutableSet()
        val e = d.toEpochDay()
        val on = if (s.remove(e)) false else { s.add(e); true }
        p.edit().putStringSet("marks", s.map { it.toString() }.toSet()).apply()
        return on
    }

    fun state() = Renderer.State(start, end, marks(), goal, accent, bg)
}
