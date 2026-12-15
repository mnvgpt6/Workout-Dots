package com.workoutdots

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** Draws the dot grid. Used both for the in-app preview and for the real wallpaper bitmap. */
object Renderer {
    val ACCENTS = intArrayOf(
        0xFFFF5A1F.toInt(), // orange
        0xFFC8F53C.toInt(), // lime
        0xFF4CC2FF.toInt(), // sky
        0xFFFF4F9A.toInt(), // pink
        0xFFF2F2EE.toInt()  // white
    )
    val BGS = intArrayOf(0xFF000000.toInt(), 0xFF0D1424.toInt(), 0xFFF3F1EC.toInt())
    val BG_NAMES = arrayOf("Black", "Navy", "Paper")

    data class State(
        val start: LocalDate,
        val end: LocalDate,
        val marks: Set<Long>,
        val goal: Int,
        val accent: Int,
        val bg: Int
    ) {
        val days: Int get() = (end.toEpochDay() - start.toEpochDay() + 1).toInt().coerceAtLeast(1)
    }

    class Grid(val x0: Float, val y0: Float, val cell: Float, val cols: Int, val rows: Int)

    /** Fits n dots into the area below the lock-screen clock, choosing the column count that gives the biggest dots. */
    fun grid(w: Float, h: Float, n: Int): Grid {
        val ax = w * 0.12f
        val aw = w * 0.76f
        val ay = h * 0.31f
        val ah = h * 0.50f
        var best = 0f
        var bestCols = 7
        for (c in 4..40) {
            val r = (n + c - 1) / c
            val cell = minOf(aw / c, ah / r)
            if (cell > best) { best = cell; bestCols = c }
        }
        val cell = minOf(best, w * 0.09f) // short ranges shouldn't get giant dots
        val rows = (n + bestCols - 1) / bestCols
        val gw = cell * bestCols
        return Grid(ax + (aw - gw) / 2f, ay, cell, bestCols, rows)
    }

    /** Which day index (0-based from start) sits under the point, or null. */
    fun indexAt(w: Float, h: Float, n: Int, x: Float, y: Float): Int? {
        val g = grid(w, h, n)
        val col = Math.floor(((x - g.x0) / g.cell).toDouble()).toInt()
        val row = Math.floor(((y - g.y0) / g.cell).toDouble()).toInt()
        if (col < 0 || col >= g.cols || row < 0 || row >= g.rows) return null
        val i = row * g.cols + col
        return if (i < n) i else null
    }

    private val rangeFmt = DateTimeFormatter.ofPattern("d MMM yyyy")

    fun draw(c: Canvas, w: Float, h: Float, s: State, today: LocalDate = LocalDate.now()) {
        val dark = s.bg != 2
        c.drawColor(BGS[s.bg])
        val n = s.days
        val g = grid(w, h, n)
        val t = today.toEpochDay() - s.start.toEpochDay() // today's index; may be outside the range
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val past = if (dark) 0x4DFFFFFF else 0x52000000
        val future = if (dark) 0x1AFFFFFF else 0x17000000
        val fg = if (dark) Color.WHITE else 0xFF111111.toInt()
        val mute = if (dark) 0xB3FFFFFF.toInt() else 0xA6000000.toInt()
        val faint = if (dark) 0x80FFFFFF.toInt() else 0x80000000.toInt()
        val r = g.cell * 0.3f
        var count = 0

        for (i in 0 until n) {
            val il = i.toLong()
            val cx = g.x0 + (i % g.cols + 0.5f) * g.cell
            val cy = g.y0 + (i / g.cols + 0.5f) * g.cell
            val marked = (s.start.toEpochDay() + il) in s.marks
            if (marked) count++
            p.style = Paint.Style.FILL
            when {
                marked -> { p.color = s.accent; c.drawCircle(cx, cy, r * 1.12f, p) }
                il == t -> {
                    p.style = Paint.Style.STROKE; p.strokeWidth = g.cell * 0.08f
                    p.color = s.accent; c.drawCircle(cx, cy, r * 0.95f, p)
                }
                else -> { p.color = if (il < t) past else future; c.drawCircle(cx, cy, r * 0.8f, p) }
            }
            if (marked && il == t) {
                p.style = Paint.Style.STROKE; p.strokeWidth = g.cell * 0.05f
                p.color = fg; c.drawCircle(cx, cy, r * 1.5f, p)
            }
        }

        // Caption under the grid: "12/60 workouts" ........ "43 days left"
        val fs = (g.cell * 0.55f).coerceIn(w * 0.03f, w * 0.045f)
        val left = g.x0 + g.cell * 0.2f
        val right = g.x0 + g.cols * g.cell - g.cell * 0.2f
        val ty = g.y0 + g.rows * g.cell + fs * 2f
        p.style = Paint.Style.FILL
        p.textSize = fs
        p.textAlign = Paint.Align.LEFT
        p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        val num = if (s.goal > 0) "$count/${s.goal}" else "$count"
        p.color = s.accent
        c.drawText(num, left, ty, p)
        val nw = p.measureText(num)
        p.typeface = Typeface.DEFAULT
        p.color = mute
        c.drawText(if (count == 1 && s.goal == 0) " workout" else " workouts", left + nw, ty, p)
        val status = when {
            t < 0 -> "starts in ${-t} days"
            t >= n -> "complete"
            else -> "${n - 1 - t} days left"
        }
        p.textAlign = Paint.Align.RIGHT
        c.drawText(status, right, ty, p)

        // Range label above the grid
        p.textAlign = Paint.Align.LEFT
        p.textSize = fs * 0.8f
        p.color = faint
        c.drawText("${s.start.format(rangeFmt)} – ${s.end.format(rangeFmt)}", left, g.y0 - fs * 0.8f, p)
    }
}
