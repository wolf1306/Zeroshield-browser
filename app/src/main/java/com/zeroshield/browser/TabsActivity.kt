package com.zeroshield.browser

import android.graphics.Color
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class TabsActivity : AppCompatActivity() {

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
            this.text = "Spaces & Tabs"
            textSize = 21f
            setTextColor(text)
        })
        root.addView(TextView(this).apply {
            this.text = "Spaces keep groups of tabs separate — like the Search Browser. Tap a tab to jump to it."
            textSize = 13f
            setTextColor(text)
            setPadding(0, dp(6), 0, dp(8))
        })

        root.addView(Button(this).apply {
            this.text = "✕✕ CLOSE EVERYTHING — all tabs, all spaces"
            setTextColor(Color.parseColor("#F87171"))
            setOnClickListener {
                for (list in TabStore.spaces.values) TabStore.pendingClose.addAll(list)
                finish()
            }
        })

        val scrollContent = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        for (space in TabStore.spaceNames) {
            val tabs = TabStore.spaces[space] ?: mutableListOf()
            val isCurrentSpace = space == TabStore.currentSpace
            scrollContent.addView(TextView(this).apply {
                this.text = (if (space == "Personal") "🏠 " else if (space == "Work") "💼 " else "🎬 ") +
                    space.uppercase() + if (isCurrentSpace) "  ·  current" else ""
                textSize = 14f
                setTextColor(accent)
                setPadding(0, dp(14), 0, dp(6))
            })

            if (tabs.isEmpty()) {
                scrollContent.addView(TextView(this).apply {
                    this.text = "No tabs yet — tap here to open one"
                    textSize = 13f
                    setTextColor(accent)
                    setPadding(dp(6), dp(8), 0, dp(8))
                    setOnClickListener {
                        TabStore.pendingNewTabIn = space
                        finish()
                    }
                })
            }
            tabs.forEachIndexed { index, tab ->
                val isActive = isCurrentSpace && index == (TabStore.activeIndex[space] ?: 0)
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = android.view.Gravity.CENTER_VERTICAL
                    setBackgroundColor(if (isActive) accent else surface)
                    setPadding(dp(12), dp(10), dp(6), dp(10))
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = dp(6) }
                }
                val label = TextView(this).apply {
                    val url = tab.view.url ?: ""
                    this.text = if (url.startsWith("https://zeroshield.start") || url.isBlank() || url == "about:blank") {
                        "🛡️ Start page"
                    } else {
                        (if (tab.isPrivate) "🔒 " else "") + tab.title.take(34) + "\n" + url.removePrefix("https://").take(40)
                    }
                    textSize = 14f
                    setTextColor(if (isActive) bg else text)
                    layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                    setOnClickListener {
                        TabStore.currentSpace = space
                        TabStore.activeIndex[space] = index
                        finish()
                    }
                }
                row.addView(label)
                val close = Button(this).apply {
                    this.text = "✕"
                    setTextColor(if (isActive) bg else text)
                    setOnClickListener {
                        TabStore.pendingClose.add(tab)
                        finish()
                    }
                }
                row.addView(close)
                scrollContent.addView(row)
            }

            scrollContent.addView(Button(this).apply {
                this.text = "+ New tab in $space"
                setOnClickListener {
                    TabStore.pendingNewTabIn = space
                    finish()
                }
            })
            if (tabs.isNotEmpty()) {
                scrollContent.addView(Button(this).apply {
                    this.text = "✕ Close ALL tabs in $space"
                    setTextColor(Color.parseColor("#F87171"))
                    setOnClickListener {
                        TabStore.pendingClose.addAll(tabs)
                        finish()
                    }
                })
            }
        }

        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
            )
            addView(scrollContent)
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
