package com.zeroshield.browser

import android.graphics.Color
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.widget.Button
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class SettingsActivity : AppCompatActivity() {

    private val prefs by lazy { getSharedPreferences("zeroshield_ui", MODE_PRIVATE) }

    private val themeNames = listOf("Midnight", "AMOLED Black", "Light", "Ocean", "Sunset", "Violet", "Forest", "Rose", "Aurora")
    private val themeBg = listOf("#0B0F14", "#000000", "#F1F5F9", "#04202E", "#1F0E12", "#17102B", "#08170F", "#200D14", "#0A0F24")
    private val themeSurface = listOf("#1A222D", "#141414", "#E2E8F0", "#0B3D54", "#3D1E28", "#2A2150", "#14301F", "#3E1A29", "#1A2350")
    private val themeText = listOf("#F8FAFC", "#F5F5F5", "#0F172A", "#ECFEFF", "#FFF7ED", "#F3F0FF", "#ECFDF5", "#FFF1F2", "#EEF2FF")
    private val themeAccent = listOf("#38BDF8", "#4ADE80", "#0284C7", "#2DD4BF", "#FB923C", "#A78BFA", "#34D399", "#FB7185", "#7DD3FC")

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun requestDefaultBrowser() {
        try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                val roleManager = getSystemService(android.app.role.RoleManager::class.java)
                if (roleManager != null &&
                    roleManager.isRoleAvailable(android.app.role.RoleManager.ROLE_BROWSER) &&
                    !roleManager.isRoleHeld(android.app.role.RoleManager.ROLE_BROWSER)
                ) {
                    @Suppress("DEPRECATION")
                    startActivityForResult(roleManager.createRequestRoleIntent(android.app.role.RoleManager.ROLE_BROWSER), 8001)
                    return
                }
                if (roleManager != null && roleManager.isRoleHeld(android.app.role.RoleManager.ROLE_BROWSER)) {
                    Toast.makeText(this, "ZeroShield is already your default browser", Toast.LENGTH_SHORT).show()
                    return
                }
            }
            startActivity(android.content.Intent(android.provider.Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
        } catch (e: Exception) {
            try {
                startActivity(android.content.Intent(android.provider.Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
            } catch (e2: Exception) {
                Toast.makeText(this, "Open Android Settings → Apps → Default apps → Browser app and pick ZeroShield", Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val themeIndex = prefs.getInt("theme_index", 0).coerceIn(0, themeNames.size - 1)
        val cBg = Color.parseColor(themeBg[themeIndex])
        val cSurface = Color.parseColor(themeSurface[themeIndex])
        val cText = Color.parseColor(themeText[themeIndex])
        val cAccent = Color.parseColor(themeAccent[themeIndex])

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(cBg)
            setPadding(dp(20), dp(20), dp(20), dp(28))
        }

        fun title(txt: String) {
            root.addView(TextView(this).apply {
                text = txt
                textSize = 22f
                setTextColor(cText)
                setPadding(0, 0, 0, dp(6))
            })
        }

        fun section(txt: String) {
            root.addView(TextView(this).apply {
                text = txt
                textSize = 14f
                setTextColor(cAccent)
                setPadding(0, dp(22), 0, dp(6))
            })
        }

        fun radioGroup(options: List<String>, selected: Int, onPick: (Int) -> Unit) {
            val group = RadioGroup(this).apply { orientation = RadioGroup.VERTICAL }
            options.forEachIndexed { i, label ->
                val rb = RadioButton(this).apply {
                    text = label
                    textSize = 16f
                    setTextColor(cText)
                    id = i
                    setPadding(dp(6), dp(7), 0, dp(7))
                }
                group.addView(rb)
            }
            group.check(selected)
            group.setOnCheckedChangeListener { _, checkedId -> if (checkedId >= 0) onPick(checkedId) }
            root.addView(group)
        }

        fun switchRow(label: String, key: String, default: Boolean) {
            val sw = Switch(this).apply {
                text = label
                textSize = 16f
                setTextColor(cText)
                isChecked = prefs.getBoolean(key, default)
                setPadding(dp(6), dp(10), 0, dp(10))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                )
                setOnCheckedChangeListener { _, checked ->
                    prefs.edit().putBoolean(key, checked).apply()
                }
            }
            root.addView(sw)
        }

        title("⚙ ZeroShield Settings")

        section("THEME")
        radioGroup(themeNames, themeIndex) { i ->
            prefs.edit().putInt("theme_index", i).apply()
            Toast.makeText(this, "Theme: ${themeNames[i]} — reopen Settings to see it here", Toast.LENGTH_SHORT).show()
        }

        section("BAR SIZE")
        radioGroup(listOf("Medium", "Large", "Extra Large"), prefs.getInt("bar_size", 1)) { i ->
            prefs.edit().putInt("bar_size", i).apply()
        }

        section("START PAGE WALL")
        radioGroup(
            listOf("Match theme", "Ocean Deep", "Sunset Glow", "Forest Mist", "Aurora Night", "Rose Dawn"),
            prefs.getInt("start_wall", 0)
        ) { i ->
            prefs.edit().putInt("start_wall", i).apply()
        }

        section("SEARCH ENGINE")
        radioGroup(listOf("DuckDuckGo", "Google", "Bing", "Brave Search"), prefs.getInt("search_engine", 0)) { i ->
            prefs.edit().putInt("search_engine", i).apply()
        }

        section("PAGE TEXT SIZE")
        radioGroup(listOf("100%", "125%", "150%"), prefs.getInt("text_zoom", 0)) { i ->
            prefs.edit().putInt("text_zoom", i).apply()
        }

        section("BROWSING")
        switchRow("Shield — block ads & trackers", "shield_enabled", true)
        switchRow("Aggressive blocking — fingerprinters & extra trackers", "aggressive_block", true)
        switchRow("Desktop mode — show desktop sites", "desktop_mode", false)
        switchRow("Restore open tabs on launch", "restore_tabs", true)

        section("DEFAULT BROWSER")
        val defaultBtn = Button(this).apply {
            text = "Make ZeroShield my default browser"
            setOnClickListener { requestDefaultBrowser() }
        }
        root.addView(defaultBtn)

        section("SESSION")
        val wipeBtn = Button(this).apply {
            text = "Clear session, cookies & cache now"
            setOnClickListener {
                WebStorage.getInstance().deleteAllData()
                CookieManager.getInstance().removeAllCookies(null)
                CookieManager.getInstance().flush()
                Toast.makeText(this@SettingsActivity, "Session cleared", Toast.LENGTH_SHORT).show()
            }
        }
        root.addView(wipeBtn)

        val doneBtn = Button(this).apply {
            text = "Done"
            setBackgroundColor(cAccent)
            setTextColor(cBg)
            setOnClickListener { finish() }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(26) }
        }
        root.addView(doneBtn)

        setContentView(ScrollView(this).apply { addView(root) })
        window.statusBarColor = cBg
        window.navigationBarColor = cBg
    }
}
