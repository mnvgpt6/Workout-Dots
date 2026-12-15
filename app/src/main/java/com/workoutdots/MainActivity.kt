package com.workoutdots

import android.app.Activity
import android.app.DatePickerDialog
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class MainActivity : Activity() {

    private lateinit var store: Store
    private lateinit var dots: DotsView
    private lateinit var todayBtn: Button
    private lateinit var stats: TextView
    private lateinit var fromBtn: Button
    private lateinit var toBtn: Button
    private val swatches = mutableListOf<View>()
    private val bgButtons = mutableListOf<Button>()
    private var dirty = false

    private val dayFmt = DateTimeFormatter.ofPattern("EEE d MMM")
    private val btnFmt = DateTimeFormatter.ofPattern("d MMM yyyy")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        store = Store(this)

        dots = findViewById(R.id.dots)
        todayBtn = findViewById(R.id.today)
        stats = findViewById(R.id.stats)
        fromBtn = findViewById(R.id.from)
        toBtn = findViewById(R.id.to)

        val (w, h) = Updater.screenSize(this)
        dots.aspect = h.toFloat() / w

        dots.onDayTap = { i ->
            val d = store.start.plusDays(i.toLong())
            if (d.isAfter(LocalDate.now())) {
                toast("That day hasn't happened yet")
            } else {
                val on = store.toggle(d)
                toast((if (on) "Workout on " else "Unmarked ") + d.format(dayFmt))
                changed()
            }
        }

        todayBtn.setOnClickListener {
            store.toggle(LocalDate.now())
            changed()
            Updater.apply(this) // logging today updates the wallpaper straight away
            dirty = false
        }

        fromBtn.setOnClickListener { pickDate(store.start) { d ->
            if (d.isAfter(store.end)) toast("Start date must be on or before the end date")
            else { store.start = d; changed() }
        } }
        toBtn.setOnClickListener { pickDate(store.end) { d ->
            if (d.isBefore(store.start)) toast("End date must be on or after the start date")
            else { store.end = d; changed() }
        } }

        val goal = findViewById<EditText>(R.id.goal)
        if (store.goal > 0) goal.setText(store.goal.toString())
        goal.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {
                store.goal = s?.toString()?.toIntOrNull() ?: 0
                changed()
            }
        })

        buildSwatches()
        buildBackgrounds()

        val target = findViewById<RadioGroup>(R.id.target)
        target.check(if (store.target == 0) R.id.lockOnly else R.id.both)
        target.setOnCheckedChangeListener { _, id ->
            store.target = if (id == R.id.lockOnly) 0 else 1
            changed()
        }

        findViewById<Button>(R.id.apply).setOnClickListener {
            Updater.apply(this)
            dirty = false
            toast("Wallpaper updated")
        }

        refresh()
        Updater.schedule(this)
    }

    override fun onResume() {
        super.onResume()
        refresh() // the tile or midnight may have changed things
    }

    override fun onPause() {
        super.onPause()
        if (dirty) { Updater.apply(this); dirty = false }
    }

    private fun changed() { dirty = true; refresh() }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun buildSwatches() {
        val row = findViewById<LinearLayout>(R.id.accents)
        for (color in Renderer.ACCENTS) {
            val v = View(this)
            val lp = LinearLayout.LayoutParams(dp(44), dp(44))
            lp.marginEnd = dp(12)
            v.layoutParams = lp
            v.tag = color
            v.setOnClickListener { store.accent = color; changed() }
            row.addView(v)
            swatches.add(v)
        }
    }

    private fun buildBackgrounds() {
        val row = findViewById<LinearLayout>(R.id.bgs)
        Renderer.BG_NAMES.forEachIndexed { i, name ->
            val b = Button(this, null, 0, R.style.Chip)
            val lp = LinearLayout.LayoutParams(0, dp(48), 1f)
            if (i < Renderer.BG_NAMES.size - 1) lp.marginEnd = dp(8)
            b.layoutParams = lp
            b.text = name
            b.setOnClickListener { store.bg = i; changed() }
            row.addView(b)
            bgButtons.add(b)
        }
    }

    private fun pickDate(current: LocalDate, done: (LocalDate) -> Unit) {
        DatePickerDialog(this, { _, y, m, d -> done(LocalDate.of(y, m + 1, d)) },
            current.year, current.monthValue - 1, current.dayOfMonth).show()
    }

    private fun refresh() {
        val s = store.state()
        dots.state = s
        val today = LocalDate.now()
        val done = today.toEpochDay() in s.marks

        todayBtn.text = if (done) "✓ Trained today — tap to undo" else "I worked out today"
        todayBtn.background = GradientDrawable().apply {
            cornerRadius = dp(16).toFloat()
            if (done) { setColor(0x00000000); setStroke(dp(2), s.accent) } else setColor(s.accent)
        }
        todayBtn.setTextColor(if (done) 0xFFF2F2EE.toInt() else 0xFF111111.toInt())

        fromBtn.text = "From  " + s.start.format(btnFmt)
        toBtn.text = "To  " + s.end.format(btnFmt)

        // Stats for the chosen period
        val startE = s.start.toEpochDay()
        val endE = s.end.toEpochDay()
        val inRange = s.marks.count { it in startE..endE }
        val elapsed = (minOf(today.toEpochDay(), endE) - startE + 1).coerceAtLeast(0)
        val todayE = today.toEpochDay()
        // days still available to train: every day after today in the range, plus today if not yet logged
        val left = (endE - maxOf(todayE, startE - 1)).coerceAtLeast(0) +
            (if (todayE in startE..endE && !done) 1 else 0)
        val sb = StringBuilder()
        sb.append("$inRange workout").append(if (inRange == 1) "" else "s").append(" in this period")
        if (elapsed > 0) sb.append(" · ${Math.round(inRange * 100.0 / elapsed)}% of days so far")
        if (s.goal > 0) {
            val need = (s.goal - inRange).coerceAtLeast(0)
            sb.append("\n")
            if (need == 0) sb.append("Target of ${s.goal} reached")
            else sb.append("$need more to hit ${s.goal} · $left days available")
                .append(if (need > left) " (out of reach)" else "")
        }
        stats.text = sb.toString()

        for (v in swatches) {
            val c = v.tag as Int
            v.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(c)
                if (c == s.accent) setStroke(dp(3), 0xFFFFFFFF.toInt()) else setStroke(dp(1), 0xFF2E3134.toInt())
            }
            v.contentDescription = if (c == s.accent) "Selected colour" else "Colour"
        }
        bgButtons.forEachIndexed { i, b ->
            b.alpha = if (i == s.bg) 1f else 0.55f
            b.setTypeface(null, if (i == s.bg) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL)
        }
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}
