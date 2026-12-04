package com.localwrapped.app.ui

object ArtColors {
    /** Two deterministic colours per name, used for album-art placeholder tiles. */
    fun pair(name: String): Pair<Int, Int> {
        val h = (name.lowercase().hashCode().toLong() and 0x7fffffffL).toInt() % 360
        val a = android.graphics.Color.HSVToColor(floatArrayOf(h.toFloat(), 0.55f, 0.82f))
        val b = android.graphics.Color.HSVToColor(floatArrayOf(((h + 45) % 360).toFloat(), 0.70f, 0.50f))
        return a to b
    }
}
