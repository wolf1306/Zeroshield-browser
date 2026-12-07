package com.zeroshield.browser

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** On-device browsing history (newest first, capped). Never leaves the phone. */
object HistoryStore {
    private const val PREFS = "zeroshield_history"
    private const val KEY = "list"
    private const val MAX = 400

    data class Entry(val title: String, val url: String, val time: Long)

    fun record(context: Context, title: String, url: String) {
        if (!url.startsWith("https://") && !url.startsWith("http://")) return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val list = load(context).toMutableList()
        if (list.firstOrNull()?.url == url) return
        list.add(0, Entry(title.ifBlank { url }, url, System.currentTimeMillis()))
        val trimmed = list.take(MAX)
        val arr = JSONArray()
        trimmed.forEach { e ->
            arr.put(JSONObject().put("t", e.title).put("u", e.url).put("ts", e.time))
        }
        prefs.edit().putString(KEY, arr.toString()).apply()
    }

    fun load(context: Context): List<Entry> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                Entry(o.optString("t"), o.optString("u"), o.optLong("ts"))
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY).apply()
    }
}
