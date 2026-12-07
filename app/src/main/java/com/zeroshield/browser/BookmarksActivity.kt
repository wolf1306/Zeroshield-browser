package com.zeroshield.browser

import android.graphics.Color
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class BookmarksActivity : AppCompatActivity() {

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("zeroshield_ui", MODE_PRIVATE)
        val themeIndex = prefs.getInt("theme_index", 0).coerceIn(0, 8)
        val bgColors = listOf("#0B0F14", "#000000", "#F1F5F9", "#04202E", "#1F0E12", "#17102B", "#08170F", "#200D14", "#0A0F24")
        val textColors = listOf("#F8FAFC", "#F5F5F5", "#0F172A", "#ECFEFF", "#FFF7ED", "#F3F0FF", "#ECFDF5", "#FFF1F2", "#EEF2FF")
        val accentColors = listOf("#38BDF8", "#4ADE80", "#0284C7", "#2DD4BF", "#FB923C", "#A78BFA", "#34D399", "#FB7185", "#7DD3FC")
        val surfaceColors = listOf("#1A222D", "#141414", "#E2E8F0", "#0B3D54", "#3D1E28", "#2A2150", "#14301F", "#3E1A29", "#1A2350")
        val bg = Color.parseColor(bgColors[themeIndex])
        val text = Color.parseColor(textColors[themeIndex])
        val accent = Color.parseColor(accentColors[themeIndex])
        val surface = Color.parseColor(surfaceColors[themeIndex])

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
            setPadding(dp(18), dp(18), dp(18), dp(18))
        }
        root.addView(TextView(this).apply {
            this.text = "⭐ Bookmarks"
            textSize = 21f
            setTextColor(text)
        })
        root.addView(TextView(this).apply {
            this.text = "Tap a bookmark to open it. Add new ones from the ⋮ menu while you're on a page."
            textSize = 13f
            setTextColor(text)
            setPadding(0, dp(6), 0, dp(8))
        })

        val bookmarks = BookmarkStore.all(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        if (bookmarks.isEmpty()) {
            content.addView(TextView(this).apply {
                this.text = "No bookmarks yet.\nOpen any website, tap ⋮ → ☆ Bookmark this page."
                textSize = 15f
                setTextColor(text)
                setPadding(dp(6), dp(16), 0, dp(16))
            })
        }
        for (b in bookmarks) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.CENTER_VERTICAL
                setBackgroundColor(surface)
                setPadding(dp(12), dp(10), dp(6), dp(10))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(6) }
            }
            row.addView(TextView(this).apply {
                this.text = b.title.take(40) + "\n" + b.url.removePrefix("https://").take(44)
                textSize = 14f
                setTextColor(text)
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                setOnClickListener {
                    TabStore.pendingOpenUrl = b.url
                    finish()
                }
            })
            row.addView(Button(this).apply {
                this.text = "✕"
                setOnClickListener {
                    BookmarkStore.remove(this@BookmarksActivity, b.url)
                    recreate()
                }
            })
            content.addView(row)
        }

        if (bookmarks.isNotEmpty()) {
            content.addView(Button(this).apply {
                this.text = "✕ Clear ALL bookmarks"
                setTextColor(Color.parseColor("#F87171"))
                setOnClickListener {
                    BookmarkStore.clear(this@BookmarksActivity)
                    recreate()
                }
            })
        }

        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
            )
            addView(content)
        }
        root.addView(scroll)

        root.addView(Button(this).apply {
            this.text = "Done"
            setBackgroundColor(accent)
            setTextColor(bg)
            setOnClickListener { finish() }
        })

        setContentView(root)
        window.statusBarColor = bg
        window.navigationBarColor = bg
    }
}
