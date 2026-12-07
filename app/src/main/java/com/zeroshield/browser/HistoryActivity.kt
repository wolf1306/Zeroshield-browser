package com.zeroshield.browser

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.text.DateFormat
import java.util.Date

class HistoryActivity : AppCompatActivity() {

    private val themeBg = listOf("#0B0F14", "#000000", "#F1F5F9", "#04202E", "#1F0E12", "#17102B", "#08170F", "#200D14", "#0A0F24")
    private val themeSurface = listOf("#1A222D", "#141414", "#E2E8F0", "#0B3D54", "#3D1E28", "#2A2150", "#14301F", "#3E1A29", "#1A2350")
    private val themeText = listOf("#F8FAFC", "#F5F5F5", "#0F172A", "#ECFEFF", "#FFF7ED", "#F3F0FF", "#ECFDF5", "#FFF1F2", "#EEF2FF")
    private val themeAccent = listOf("#38BDF8", "#4ADE80", "#0284C7", "#2DD4BF", "#FB923C", "#A78BFA", "#34D399", "#FB7185", "#7DD3FC")

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("zeroshield_ui", MODE_PRIVATE)
        val ti = prefs.getInt("theme_index", 0).coerceIn(0, themeBg.size - 1)
        val cBg = Color.parseColor(themeBg[ti])
        val cSurface = Color.parseColor(themeSurface[ti])
        val cText = Color.parseColor(themeText[ti])
        val cAccent = Color.parseColor(themeAccent[ti])

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(cBg)
            setPadding(dp(18), dp(18), dp(18), dp(24))
        }
        root.addView(TextView(this).apply {
            text = "📜 History"
            textSize = 22f
            setTextColor(cText)
            setPadding(0, 0, 0, dp(4))
        })
        root.addView(TextView(this).apply {
            text = "Kept only on this phone. Tap a page to open it."
            textSize = 13f
            setTextColor(cAccent)
            setPadding(0, 0, 0, dp(12))
        })

        val entries = HistoryStore.load(this)
        if (entries.isEmpty()) {
            root.addView(TextView(this).apply {
                text = "Nothing here yet — pages you visit will appear."
                textSize = 15f
                setTextColor(cText)
            })
        } else {
            val fmt = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
            entries.forEach { entry ->
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    setBackgroundColor(cSurface)
                    setPadding(dp(12), dp(10), dp(8), dp(10))
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = dp(8) }
                }
                val texts = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                }
                texts.addView(TextView(this).apply {
                    text = entry.title
                    textSize = 15f
                    maxLines = 1
                    setTextColor(cText)
                })
                texts.addView(TextView(this).apply {
                    text = entry.url + "  ·  " + fmt.format(Date(entry.time))
                    textSize = 12f
                    maxLines = 1
                    setTextColor(cAccent)
                })
                row.addView(texts)
                row.setOnClickListener {
                    TabStore.pendingOpenUrl = entry.url
                    startActivity(Intent(this@HistoryActivity, MainActivity::class.java))
                    finish()
                }
                root.addView(row)
            }
            val clearBtn = Button(this).apply {
                text = "🗑 Clear history"
                setOnClickListener {
                    AlertDialog.Builder(this@HistoryActivity)
                        .setTitle("Clear history?")
                        .setMessage("Every saved page will be removed from this phone.")
                        .setPositiveButton("Clear") { _, _ ->
                            HistoryStore.clear(this@HistoryActivity)
                            Toast.makeText(this@HistoryActivity, "History cleared", Toast.LENGTH_SHORT).show()
                            recreate()
                        }
                        .setNegativeButton("Cancel", null)
                        .show()
                }
            }
            root.addView(clearBtn)
        }

        val doneBtn = Button(this).apply {
            text = "Done"
            setBackgroundColor(cAccent)
            setTextColor(cBg)
            setOnClickListener { finish() }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(18) }
        }
        root.addView(doneBtn)

        setContentView(ScrollView(this).apply { addView(root) })
        window.statusBarColor = cBg
        window.navigationBarColor = cBg
    }
}
