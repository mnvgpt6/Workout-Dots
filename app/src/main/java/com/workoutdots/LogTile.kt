package com.workoutdots

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import java.time.LocalDate

/** Quick Settings tile: tap to log (or un-log) today's workout without opening the app. */
class LogTile : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        refresh()
    }

    override fun onClick() {
        super.onClick()
        Store(this).toggle(LocalDate.now())
        refresh()
        Updater.apply(this)
    }

    private fun refresh() {
        val tile = qsTile ?: return
        val done = Store(this).isMarked(LocalDate.now())
        tile.state = if (done) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = if (done) "Workout logged" else "Log workout"
        tile.updateTile()
    }
}
