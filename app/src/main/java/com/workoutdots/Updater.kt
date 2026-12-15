package com.workoutdots

import android.app.AlarmManager
import android.app.PendingIntent
import android.app.WallpaperManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.util.DisplayMetrics
import android.util.Log
import android.view.WindowManager
import java.time.LocalDate
import java.time.ZoneId
import kotlin.concurrent.thread

/** Renders the grid to a bitmap and sets it as the wallpaper, and keeps a midnight alarm armed. */
object Updater {

    /** Set the wallpaper in the background and re-arm tomorrow's alarm. */
    fun apply(ctx: Context) {
        val app = ctx.applicationContext
        thread { applyNow(app) }
        schedule(app)
    }

    fun applyNow(ctx: Context) {
        try {
            val st = Store(ctx)
            val (w, h) = screenSize(ctx)
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            Renderer.draw(Canvas(bmp), w.toFloat(), h.toFloat(), st.state())
            val flags = if (st.target == 0) WallpaperManager.FLAG_LOCK
            else WallpaperManager.FLAG_LOCK or WallpaperManager.FLAG_SYSTEM
            WallpaperManager.getInstance(ctx).setBitmap(bmp, null, true, flags)
            bmp.recycle()
        } catch (e: Exception) {
            Log.w("WorkoutDots", "Could not set wallpaper", e)
        }
    }

    /** Full screen size in portrait pixels. */
    fun screenSize(ctx: Context): Pair<Int, Int> {
        val wm = ctx.getSystemService(WindowManager::class.java)
        val w: Int
        val h: Int
        if (Build.VERSION.SDK_INT >= 30) {
            val b = wm.maximumWindowMetrics.bounds
            w = b.width(); h = b.height()
        } else {
            val m = DisplayMetrics()
            @Suppress("DEPRECATION")
            wm.defaultDisplay.getRealMetrics(m)
            w = m.widthPixels; h = m.heightPixels
        }
        return Pair(minOf(w, h), maxOf(w, h))
    }

    /** Wake shortly after the next midnight so "today" moves along. */
    fun schedule(ctx: Context) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val next = LocalDate.now().plusDays(1)
            .atStartOfDay(ZoneId.systemDefault()).plusMinutes(1)
            .toInstant().toEpochMilli()
        val pi = PendingIntent.getBroadcast(
            ctx, 0, Intent(ctx, TickReceiver::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pi)
    }
}

/** Fires at midnight, after boot, after an app update and when the time or time zone changes. */
class TickReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val pending = goAsync()
        val app = ctx.applicationContext
        thread {
            try {
                Updater.applyNow(app)
                Updater.schedule(app)
            } finally {
                pending.finish()
            }
        }
    }
}
