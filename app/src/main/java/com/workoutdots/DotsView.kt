package com.workoutdots

import android.content.Context
import android.graphics.Canvas
import android.graphics.Outline
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.ViewOutlineProvider

/** Phone-shaped preview of the wallpaper. Tapping a dot reports its day index. */
class DotsView(ctx: Context, attrs: AttributeSet?) : View(ctx, attrs) {

    var state: Renderer.State? = null
        set(v) { field = v; invalidate() }

    var onDayTap: ((Int) -> Unit)? = null

    /** height / width of the phone screen */
    var aspect = 2.16f
        set(v) { field = v; requestLayout() }

    init {
        val radius = 28f * resources.displayMetrics.density
        outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(v: View, o: Outline) {
                o.setRoundRect(0, 0, v.width, v.height, radius)
            }
        }
        clipToOutline = true
    }

    override fun onMeasure(widthSpec: Int, heightSpec: Int) {
        val w = MeasureSpec.getSize(widthSpec)
        setMeasuredDimension(w, (w * aspect).toInt())
    }

    override fun onDraw(c: Canvas) {
        val s = state ?: return
        Renderer.draw(c, width.toFloat(), height.toFloat(), s)
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.action == MotionEvent.ACTION_UP) {
            val s = state
            if (s != null) {
                Renderer.indexAt(width.toFloat(), height.toFloat(), s.days, e.x, e.y)?.let { onDayTap?.invoke(it) }
            }
            performClick()
        }
        return true
    }

    override fun performClick(): Boolean = super.performClick()
}
