package com.zeroshield.browser

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Per-site data: hidden elements ("hide anything") and remembered page zoom. */
object SiteStore {
    private const val HIDDEN_PREFS = "zeroshield_hidden"
    private const val ZOOM_PREFS = "zeroshield_zoom"

    // ---------- hidden elements ----------
    fun hiddenSelectors(context: Context, host: String): List<String> {
        val raw = context.getSharedPreferences(HIDDEN_PREFS, Context.MODE_PRIVATE)
            .getString("map", null) ?: return emptyList()
        return try {
            val map = JSONObject(raw)
            val arr = map.optJSONArray(host) ?: return emptyList()
            (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun addHidden(context: Context, host: String, selector: String) {
        val prefs = context.getSharedPreferences(HIDDEN_PREFS, Context.MODE_PRIVATE)
        val map = try {
            JSONObject(prefs.getString("map", null) ?: "{}")
        } catch (e: Exception) {
            JSONObject()
        }
        val arr = map.optJSONArray(host) ?: JSONArray()
        val existing = (0 until arr.length()).map { arr.optString(it) }
        if (selector !in existing) {
            arr.put(selector)
            map.put(host, arr)
            prefs.edit().putString("map", map.toString()).apply()
        }
    }

    fun clearHidden(context: Context) {
        context.getSharedPreferences(HIDDEN_PREFS, Context.MODE_PRIVATE).edit().clear().apply()
    }

    // ---------- per-site zoom ----------
    fun siteZoom(context: Context, host: String): Int? {
        val prefs = context.getSharedPreferences(ZOOM_PREFS, Context.MODE_PRIVATE)
        val v = prefs.getInt(host, -1)
        return if (v > 0) v else null
    }

    fun setSiteZoom(context: Context, host: String, zoom: Int) {
        context.getSharedPreferences(ZOOM_PREFS, Context.MODE_PRIVATE)
            .edit().putInt(host, zoom).apply()
    }
}
