package com.edgevolume.app

import android.content.Context

object EdgeVolumePrefs {

    private const val PREFS_NAME = "edge_volume_settings"

    private const val KEY_EDGE = "edge_side"
    private const val KEY_HANDLE_ALPHA = "handle_alpha"

    const val EDGE_RIGHT = "right"
    const val EDGE_LEFT = "left"

    fun getEdge(context: Context): String {
        return prefs(context).getString(KEY_EDGE, EDGE_RIGHT)
            ?: EDGE_RIGHT
    }

    fun setEdge(context: Context, edge: String) {
        prefs(context).edit()
            .putString(KEY_EDGE, edge)
            .apply()
    }

    fun getHandleAlpha(context: Context): Float {
        return prefs(context).getFloat(KEY_HANDLE_ALPHA, 0.72f)
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}