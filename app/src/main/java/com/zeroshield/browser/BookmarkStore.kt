package com.zeroshield.browser

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Bookmarks, stored as a small JSON list in SharedPreferences. */
object BookmarkStore {

    data class Bookmark(val title: String, val url: String)

    private const val PREFS = "zeroshield_bookmarks"
    private const val KEY = "list"

    fun all(context: Context): MutableList<Bookmark> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]") ?: "[]"
        val out = ArrayList<Bookmark>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(Bookmark(o.optString("t"), o.optString("u")))
            }
        } catch (e: Exception) {
            // corrupted store: start fresh
        }
        return out
    }

    fun contains(context: Context, url: String): Boolean = all(context).any { it.url == url }

    fun add(context: Context, title: String, url: String) {
        val list = all(context)
        if (list.any { it.url == url }) return
        list.add(0, Bookmark(title.ifBlank { url }, url))
        save(context, list)
    }

    fun remove(context: Context, url: String) {
        val list = all(context)
        list.removeAll { it.url == url }
        save(context, list)
    }

    fun clear(context: Context) {
        save(context, mutableListOf())
    }

    private fun save(context: Context, list: List<Bookmark>) {
        val arr = JSONArray()
        for (b in list) {
            arr.put(JSONObject().put("t", b.title).put("u", b.url))
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY, arr.toString()).apply()
    }
}
