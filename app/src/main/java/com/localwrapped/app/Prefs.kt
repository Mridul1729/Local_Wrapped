package com.localwrapped.app

import android.content.Context

object Prefs {
    private fun sp(c: Context) = c.getSharedPreferences("phases_prefs", Context.MODE_PRIVATE)

    fun name(c: Context): String = sp(c).getString("name", "") ?: ""
    fun setName(c: Context, v: String) = sp(c).edit().putString("name", v.trim()).apply()

    /** null = follow the system theme. */
    fun dark(c: Context): Boolean? = if (sp(c).contains("dark")) sp(c).getBoolean("dark", true) else null
    fun setDark(c: Context, v: Boolean) = sp(c).edit().putBoolean("dark", v).apply()
}
