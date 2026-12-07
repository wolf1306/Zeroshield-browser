package com.zeroshield.browser

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.Environment
import android.view.ViewGroup
import android.webkit.MimeTypeMap
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import java.io.File
import java.text.DateFormat
import java.util.Date

class DownloadsActivity : AppCompatActivity() {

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
            text = "⬇ Downloads"
            textSize = 22f
            setTextColor(cText)
            setPadding(0, 0, 0, dp(4))
        })
        root.addView(TextView(this).apply {
            text = "Files in your Downloads folder. Tap to open, ✕ to delete."
            textSize = 13f
            setTextColor(cAccent)
            setPadding(0, 0, 0, dp(12))
        })

        @Suppress("DEPRECATION")
        val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        val files = (dir?.listFiles()?.filter { it.isFile } ?: emptyList())
            .sortedByDescending { it.lastModified() }

        if (files.isEmpty()) {
            root.addView(TextView(this).apply {
                text = "No downloads yet."
                textSize = 15f
                setTextColor(cText)
            })
        } else {
            val fmt = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
            files.forEach { file ->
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
                    text = file.name
                    textSize = 15f
                    maxLines = 1
                    setTextColor(cText)
                })
                val kb = file.length() / 1024
                texts.addView(TextView(this).apply {
                    text = (if (kb >= 1024) "${kb / 1024} MB" else "$kb KB") +
                        "  ·  " + fmt.format(Date(file.lastModified()))
                    textSize = 12f
                    setTextColor(cAccent)
                })
                row.addView(texts)
                val del = Button(this).apply {
                    text = "✕"
                    setOnClickListener {
                        AlertDialog.Builder(this@DownloadsActivity)
                            .setTitle("Delete file?")
                            .setMessage(file.name)
                            .setPositiveButton("Delete") { _, _ ->
                                if (file.delete()) recreate()
                                else Toast.makeText(this@DownloadsActivity, "Could not delete that file", Toast.LENGTH_SHORT).show()
                            }
                            .setNegativeButton("Cancel", null)
                            .show()
                    }
                }
                row.addView(del)
                row.setOnClickListener { openFile(file) }
                root.addView(row)
            }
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

    private fun openFile(file: File) {
        try {
            val uri = FileProvider.getUriForFile(this, "com.zeroshield.browser.files", file)
            val ext = file.extension.lowercase()
            val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "No app on this phone can open that file", Toast.LENGTH_SHORT).show()
        }
    }
}
