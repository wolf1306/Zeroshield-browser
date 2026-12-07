package com.zeroshield.browser

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.net.Uri
import android.os.Environment
import android.webkit.URLUtil
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebViewDatabase
import android.content.Intent
import android.widget.PopupMenu
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.appcompat.app.AppCompatActivity
import com.zeroshield.browser.databinding.ActivityMainBinding
import java.net.URLEncoder
import java.util.concurrent.atomic.AtomicInteger
import android.webkit.JavascriptInterface
import android.text.Editable
import android.text.TextWatcher

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var adBlocker: AdBlocker

    private var shieldEnabled = true
    private val blockedCount = AtomicInteger(0)

    private var customView: View? = null
    private var customViewCallback: WebChromeClient.CustomViewCallback? = null

    private val homeUrl = "https://duckduckgo.com/?kae=d&kp=1&k1=-1"

    // Built-in start page (no sponsored content, no ads, no tiles-for-sale)
    private val startBase = "https://zeroshield.start/"
    private var onStartPage = false

    private data class UiTheme(
        val name: String,
        val bg: Int,
        val bar: Int,
        val surface: Int,
        val stroke: Int,
        val text: Int,
        val muted: Int,
        val accent: Int
    )

    private val uiThemes = listOf(
        UiTheme("Midnight", Color.parseColor("#0B0F14"), Color.parseColor("#11161E"), Color.parseColor("#1A222D"), Color.parseColor("#2A3544"), Color.parseColor("#F8FAFC"), Color.parseColor("#94A3B8"), Color.parseColor("#38BDF8")),
        UiTheme("AMOLED Black", Color.parseColor("#000000"), Color.parseColor("#050505"), Color.parseColor("#141414"), Color.parseColor("#262626"), Color.parseColor("#F5F5F5"), Color.parseColor("#A3A3A3"), Color.parseColor("#4ADE80")),
        UiTheme("Light", Color.parseColor("#F1F5F9"), Color.parseColor("#FFFFFF"), Color.parseColor("#E2E8F0"), Color.parseColor("#CBD5E1"), Color.parseColor("#0F172A"), Color.parseColor("#64748B"), Color.parseColor("#0284C7")),
        UiTheme("Ocean", Color.parseColor("#04202E"), Color.parseColor("#063144"), Color.parseColor("#0B3D54"), Color.parseColor("#155E75"), Color.parseColor("#ECFEFF"), Color.parseColor("#7FB3C8"), Color.parseColor("#2DD4BF")),
        UiTheme("Sunset", Color.parseColor("#1F0E12"), Color.parseColor("#2C141B"), Color.parseColor("#3D1E28"), Color.parseColor("#5B2A38"), Color.parseColor("#FFF7ED"), Color.parseColor("#C4A29A"), Color.parseColor("#FB923C")),
        UiTheme("Violet", Color.parseColor("#17102B"), Color.parseColor("#1E1538"), Color.parseColor("#2A2150"), Color.parseColor("#453A75"), Color.parseColor("#F3F0FF"), Color.parseColor("#A79FD1"), Color.parseColor("#A78BFA")),
        UiTheme("Forest", Color.parseColor("#08170F"), Color.parseColor("#0C2117"), Color.parseColor("#14301F"), Color.parseColor("#1F4A30"), Color.parseColor("#ECFDF5"), Color.parseColor("#8FB8A2"), Color.parseColor("#34D399")),
        UiTheme("Rose", Color.parseColor("#200D14"), Color.parseColor("#2C121D"), Color.parseColor("#3E1A29"), Color.parseColor("#5C2A3E"), Color.parseColor("#FFF1F2"), Color.parseColor("#C49AA6"), Color.parseColor("#FB7185")),
        UiTheme("Aurora", Color.parseColor("#0A0F24"), Color.parseColor("#101736"), Color.parseColor("#1A2350"), Color.parseColor("#2C3A75"), Color.parseColor("#EEF2FF"), Color.parseColor("#93A0CC"), Color.parseColor("#7DD3FC"))
    )

    private var themeIndex: Int = 0

    // Customization settings (edited in SettingsActivity, stored in SharedPreferences)
    private var barSizeIndex: Int = 1       // 0 Medium, 1 Large (default), 2 Extra Large
    private var barAtBottom: Boolean = true
    private var searchEngineIndex: Int = 0  // 0 DuckDuckGo, 1 Google, 2 Bing, 3 Brave
    private var textZoomIndex: Int = 0      // 0 = 100%, 1 = 125%, 2 = 150%
    private var desktopMode: Boolean = false
    private var startWall: Int = 0       // 0 theme, 1 Ocean, 2 Sunset, 3 Forest, 4 Aurora, 5 Rose

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun loadSettings() {
        val prefs = getSharedPreferences("zeroshield_ui", MODE_PRIVATE)
        themeIndex = prefs.getInt("theme_index", 0).coerceIn(0, uiThemes.size - 1)
        barSizeIndex = prefs.getInt("bar_size", 1).coerceIn(0, 2)
        barAtBottom = prefs.getBoolean("bar_bottom", true)
        searchEngineIndex = prefs.getInt("search_engine", 0).coerceIn(0, 3)
        textZoomIndex = prefs.getInt("text_zoom", 0).coerceIn(0, 2)
        desktopMode = prefs.getBoolean("desktop_mode", false)
        shieldEnabled = prefs.getBoolean("shield_enabled", true)
        startWall = prefs.getInt("start_wall", 0).coerceIn(0, 5)
    }

    private fun applyBarSize() {
        // Two separate rows (Chrome style): address pill on top, icons on bottom.
        val topH = intArrayOf(58, 64, 72)
        val botH = intArrayOf(60, 68, 78)
        val btnH = intArrayOf(46, 52, 60)
        val iconSp = floatArrayOf(20f, 22f, 25f)
        val pillH = intArrayOf(42, 48, 54)
        val urlSp = floatArrayOf(15f, 16f, 18f)
        binding.topBar.layoutParams = binding.topBar.layoutParams.apply { height = dp(topH[barSizeIndex]) }
        binding.bottomBar.layoutParams = binding.bottomBar.layoutParams.apply { height = dp(botH[barSizeIndex]) }
        listOf(binding.btnBack, binding.btnReload).forEach { b ->
            b.layoutParams = b.layoutParams.apply { height = dp(btnH[barSizeIndex]) }
            b.textSize = iconSp[barSizeIndex]
        }
        listOf(binding.btnHome, binding.btnBookmarks, binding.btnTabs, binding.btnMenu).forEach { b ->
            b.layoutParams = b.layoutParams.apply { height = dp(btnH[barSizeIndex]) }
        }
        binding.urlPill.layoutParams = binding.urlPill.layoutParams.apply { height = dp(pillH[barSizeIndex]) }
        binding.urlInput.textSize = urlSp[barSizeIndex]
    }

    private fun applyWebSettings() {
        adBlocker.aggressive = getSharedPreferences("zeroshield_ui", MODE_PRIVATE)
            .getBoolean("aggressive_block", true)
        for (tabList in TabStore.spaces.values) {
            for (tab in tabList) {
                val ws = tab.view.settings
                ws.textZoom = intArrayOf(100, 125, 150)[textZoomIndex]
                if (desktopMode) {
                    ws.userAgentString = "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
                } else {
                    ws.userAgentString = null
                }
                ws.useWideViewPort = true
                ws.loadWithOverviewMode = true
            }
        }
        updateBlockedBadge()
    }

    private fun applyAllSettings(reloadStart: Boolean) {
        loadSettings()
        applyTheme()
        applyBarSize()
        applyWebSettings()
        if (reloadStart && onStartPage) loadHome()
    }

    override fun onResume() {
        super.onResume()
        if (::adBlocker.isInitialized && TabStore.totalTabs() > 0) {
            applyPendingTabOps()
            applyAllSettings(reloadStart = true)
            TabStore.pendingOpenUrl?.let { url ->
                TabStore.pendingOpenUrl = null
                loadTarget(url)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Keep the address bar clear of the phone's status bar (time/battery)
        // and the icon bar clear of the gesture bar at the bottom.
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val status = insets.getInsets(WindowInsetsCompat.Type.statusBars())
            val nav = insets.getInsets(WindowInsetsCompat.Type.navigationBars())
            binding.browserContainer.setPadding(0, status.top, 0, nav.bottom)
            insets
        }

        loadSettings()

        adBlocker = AdBlocker(applicationContext)

        initTabs()
        applyAllSettings(reloadStart = false)
        setupControls()
        setupBackNavigation()

        val initialUrl = intent?.dataString?.takeIf { it.startsWith("https://") }
        if (initialUrl != null) {
            loadTarget(initialUrl)
        } else if (!restoredSession) {
            loadHome()
        }
    }

    private fun currentTheme(): UiTheme = uiThemes[themeIndex]

    private fun roundedBox(fill: Int, stroke: Int, radiusDp: Float): GradientDrawable {
        return GradientDrawable().apply {
            setColor(fill)
            cornerRadius = radiusDp * resources.displayMetrics.density
            setStroke((1 * resources.displayMetrics.density).toInt(), stroke)
        }
    }

    private fun applyTheme() {
        val t = currentTheme()
        binding.root.setBackgroundColor(t.bg)
        binding.browserContainer.setBackgroundColor(t.bg)
        binding.topBar.setBackgroundColor(t.bar)
        binding.bottomBar.setBackgroundColor(t.bar)
        binding.findBar.setBackgroundColor(t.bar)
        binding.findInput.setTextColor(t.text)
        binding.findInput.setHintTextColor(t.muted)
        binding.urlPill.background = roundedBox(t.surface, t.stroke, 24f)
        binding.urlInput.setTextColor(t.text)
        binding.urlInput.setHintTextColor(t.muted)
        listOf(binding.btnBack, binding.btnReload, binding.btnHome, binding.btnBookmarks, binding.btnTabs, binding.btnMenu, binding.findPrev, binding.findNext, binding.findClose)
            .forEach { it.setTextColor(t.text) }
        binding.tvBlockedCount.setTextColor(t.accent)
        binding.progressBar.progressTintList = ColorStateList.valueOf(t.accent)
        window.statusBarColor = t.bar
        window.navigationBarColor = t.bar
    }

    private fun wv(): WebView = TabStore.currentTab()?.view ?: error("no tab")

    private fun updateTabsButton() {
        binding.btnTabs.text = "\u25A6 " + TabStore.totalTabs()
    }

    private fun showActiveTab() {
        if (TabStore.currentTabs().isEmpty()) {
            val view = createWebView()
            val fresh = TabStore.Tab(view)
            TabStore.currentTabs().add(fresh)
            TabStore.activeIndex[TabStore.currentSpace] = 0
            binding.webContainer.removeAllViews()
            binding.webContainer.addView(
                view,
                android.widget.FrameLayout.LayoutParams(
                    android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                    android.widget.FrameLayout.LayoutParams.MATCH_PARENT
                )
            )
            loadHome()
            updateTabsButton()
            return
        }
        val tab = TabStore.currentTab() ?: return
        // Sleeping tabs: hidden pages pause (Search Browser style — lighter memory)
        for (l in TabStore.spaces.values) for (tb in l) if (tb.view != tab.view) tb.view.onPause()
        tab.view.onResume()
        binding.webContainer.removeAllViews()
        binding.webContainer.addView(
            tab.view,
            android.widget.FrameLayout.LayoutParams(
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        if (tab.dirty) {
            tab.dirty = false
            loadHome()
        } else {
            val u = tab.view.url
            onStartPage = u.isNullOrBlank() || u.startsWith(startBase)
            if (!binding.urlInput.hasFocus()) {
                binding.urlInput.setText(if (onStartPage) "" else u)
            }
        }
        updateTabsButton()
    }

    private fun newTab(space: String, makeCurrent: Boolean, privateTab: Boolean = false): TabStore.Tab {
        val view = createWebView()
        val tab = TabStore.Tab(view)
        tab.isPrivate = privateTab
        val list = TabStore.spaces[space] ?: mutableListOf()
        list.add(tab)
        TabStore.spaces[space] = list
        if (makeCurrent) {
            TabStore.currentSpace = space
            TabStore.activeIndex[space] = list.size - 1
            showActiveTab()
            loadHome()
        } else {
            tab.dirty = true
            updateTabsButton()
        }
        return tab
    }

    private fun applyPendingTabOps() {
        // closes requested from TabsActivity
        var closedPrivate = false
        for (tab in TabStore.pendingClose) {
            if (tab.isPrivate) closedPrivate = true
            for ((space, list) in TabStore.spaces) {
                val idx = list.indexOf(tab)
                if (idx >= 0) {
                    val u = tab.view.url
                    if (!u.isNullOrBlank() && u.startsWith("http")) {
                        TabStore.lastClosedUrl = u
                        TabStore.lastClosedTitle = tab.title
                        TabStore.lastClosedSpace = space
                    }
                    list.removeAt(idx)
                    (tab.view.parent as? android.view.ViewGroup)?.removeView(tab.view)
                    tab.view.destroy()
                    val cur = TabStore.activeIndex[space] ?: 0
                    if (cur >= list.size) TabStore.activeIndex[space] = maxOf(0, list.size - 1)
                }
            }
        }
        TabStore.pendingClose.clear()
        if (closedPrivate) wipeAllSessionData()
        // new tab requested from TabsActivity
        TabStore.pendingNewTabIn?.let { space ->
            if ((TabStore.spaces[space]?.size ?: 0) >= 8) {
                Toast.makeText(this, "That space is full (8 tabs) — close one first", Toast.LENGTH_SHORT).show()
            } else {
                newTab(space, makeCurrent = true)
            }
            TabStore.pendingNewTabIn = null
        }
        // Spaces stay empty until used — the app opens with ONE tab, not three.
        showActiveTab()
    }

    private var restoredSession = false

    private fun initTabs() {
        val restoreOn = getSharedPreferences("zeroshield_ui", MODE_PRIVATE)
            .getBoolean("restore_tabs", true)
        restoredSession = restoreOn && restoreSession()
        if (!restoredSession) {
            newTab(TabStore.currentSpace, makeCurrent = true)
        }
        updateTabsButton()
    }

    /** Rebuild the tabs that were open last time (URLs only — cookies stay wiped). */
    private fun restoreSession(): Boolean {
        return try {
            val raw = getSharedPreferences("zeroshield_session", MODE_PRIVATE)
                .getString("state", null) ?: return false
            val root = org.json.JSONObject(raw)
            val arr = root.optJSONArray("tabs") ?: return false
            if (arr.length() == 0) return false
            val act = root.optJSONObject("act")
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val space = o.optString("s", "Personal")
                val url = o.optString("u")
                if (!url.startsWith("http")) continue
                if ((TabStore.spaces[space]?.size ?: 0) >= 8) continue
                val tab = newTab(space, makeCurrent = false)
                tab.dirty = false
                tab.title = o.optString("t", url)
                tab.view.loadUrl(url)
            }
            if (TabStore.totalTabs() == 0) return false
            val cur = root.optString("cur", "Personal")
            if (TabStore.spaces.containsKey(cur)) TabStore.currentSpace = cur
            if (act != null) {
                for (space in TabStore.spaceNames) {
                    val idx = act.optInt(space, 0)
                    val size = TabStore.spaces[space]?.size ?: 0
                    TabStore.activeIndex[space] = idx.coerceIn(0, maxOf(0, size - 1))
                }
            }
            showActiveTab()
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun saveSession() {
        try {
            val arr = org.json.JSONArray()
            for ((space, list) in TabStore.spaces) {
                for (tab in list) {
                    val u = tab.view.url
                    if (!u.isNullOrBlank() && u.startsWith("http")) {
                        arr.put(org.json.JSONObject().put("s", space).put("u", u).put("t", tab.title))
                    }
                }
            }
            val act = org.json.JSONObject()
            for ((space, idx) in TabStore.activeIndex) act.put(space, idx)
            val root = org.json.JSONObject()
                .put("tabs", arr).put("act", act).put("cur", TabStore.currentSpace)
            getSharedPreferences("zeroshield_session", MODE_PRIVATE)
                .edit().putString("state", root.toString()).apply()
        } catch (_: Exception) {
        }
    }

    private fun loadHome() {
        onStartPage = true
        binding.urlInput.setText("")
        wv().loadDataWithBaseURL(
            startBase,
            buildStartPageHtml(),
            "text/html",
            "UTF-8",
            null
        )
    }

    private fun searchAction(): String = when (searchEngineIndex) {
        1 -> "https://www.google.com/search"
        2 -> "https://www.bing.com/search"
        3 -> "https://search.brave.com/search"
        else -> "https://duckduckgo.com/"
    }

    private fun searchHiddenInputs(): String =
        if (searchEngineIndex == 0)
            "<input type=\"hidden\" name=\"k1\" value=\"-1\"><input type=\"hidden\" name=\"kp\" value=\"1\">"
        else ""

    private fun wallBackground(): String {
        val t = currentTheme()
        fun hex(c: Int) = String.format("#%06X", 0xFFFFFF and c)
        return when (startWall) {
            1 -> "linear-gradient(160deg, #02141F 0%, #063A5C 55%, #0A6E8A 130%)"
            2 -> "linear-gradient(160deg, #2B0A1E 0%, #8A2A44 55%, #D97B3F 130%)"
            3 -> "linear-gradient(160deg, #04120B 0%, #0D3520 55%, #1D7A46 130%)"
            4 -> "linear-gradient(160deg, #050818 0%, #14225E 48%, #3B2A7A 78%, #0E5A6D 130%)"
            5 -> "linear-gradient(160deg, #220812 0%, #5C1A30 55%, #C65D78 130%)"
            else -> "linear-gradient(160deg, ${hex(t.bg)} 0%, ${hex(t.surface)} 130%)"
        }
    }

    private fun buildStartPageHtml(): String {
        val t = currentTheme()
        fun hex(c: Int) = String.format("#%06X", 0xFFFFFF and c)
        return """
        <!DOCTYPE html>
        <html><head><meta charset="utf-8">
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <style>
          body { margin:0; font-family: 'Segoe UI', Roboto, sans-serif;
            background: ${wallBackground()};
            color:${hex(t.text)}; min-height:100vh; }
          .wrap { max-width:560px; margin:0 auto; padding:64px 22px 30px; text-align:center; }
          .logo { width:86px; height:86px; margin:0 auto; border-radius:26px; font-size:44px;
            display:flex; align-items:center; justify-content:center;
            background:${hex(t.surface)}; border:1px solid ${hex(t.stroke)};
            box-shadow:0 10px 28px rgba(0,0,0,.35), 0 0 0 5px ${hex(t.surface)}55; }
          h1 { font-size:27px; margin:16px 0 4px; letter-spacing:.4px; }
          .sub { color:${hex(t.muted)}; font-size:13px; margin-bottom:28px; }
          form { display:flex; gap:8px; background:${hex(t.surface)}; padding:5px; border-radius:999px;
            border:1px solid ${hex(t.stroke)}; box-shadow:0 6px 20px rgba(0,0,0,.25); }
          input[type=text] { flex:1; padding:11px 14px; font-size:16px; border:none; background:transparent;
            color:${hex(t.text)}; outline:none; min-width:0; }
          button { padding:11px 20px; font-size:15px; border:none; border-radius:999px;
            background:${hex(t.accent)}; color:${hex(t.bg)}; font-weight:bold; }
          .grid { display:grid; grid-template-columns:repeat(3,1fr); gap:11px; margin-top:30px; }
          .tile { display:block; padding:19px 6px; border-radius:18px; text-decoration:none;
            background:${hex(t.surface)}; color:${hex(t.text)}; font-size:14px;
            border:1px solid ${hex(t.stroke)}; box-shadow:0 4px 14px rgba(0,0,0,.18); }
          .foot { margin-top:36px; color:${hex(t.muted)}; font-size:12px; }
        </style></head><body><div class="wrap">
          <div class="logo">🛡️</div>
          <h1>ZeroShield</h1>
          <div class="sub">Private search, no sponsored anything</div>
          <form action="${searchAction()}" method="get">
            <input type="text" name="q" placeholder="Search or type a URL" autocomplete="off">
            ${searchHiddenInputs()}
            <button type="submit">Go</button>
          </form>
          <div class="grid">
            <a class="tile" href="https://www.youtube.com">YouTube</a>
            <a class="tile" href="https://www.google.com">Google</a>
            <a class="tile" href="https://en.wikipedia.org">Wikipedia</a>
            <a class="tile" href="https://www.reddit.com">Reddit</a>
            <a class="tile" href="https://x.com">X</a>
            <a class="tile" href="https://www.espn.com">ESPN</a>
            <a class="tile" href="zeroshield://bookmarks">⭐ Bookmarks</a>
            <a class="tile" href="zeroshield://history">📜 History</a>
          </div>
          <div class="foot">No sponsored content on this page. Ever.</div>
        </div></body></html>
        """.trimIndent()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createWebView(): WebView {
        val webView = WebView(this)
        val settings = webView.settings

        // Enable JS & DOM storage so YouTube, video players, and HTML5 games work
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.mediaPlaybackRequiresUserGesture = false

        // Ultra-strict privacy & security hardening
        settings.allowFileAccess = false
        settings.allowContentAccess = false
        @Suppress("DEPRECATION")
        settings.allowFileAccessFromFileURLs = false
        @Suppress("DEPRECATION")
        settings.allowUniversalAccessFromFileURLs = false
        @Suppress("DEPRECATION")
        settings.saveFormData = false
        settings.setGeolocationEnabled(false)
        settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        settings.safeBrowsingEnabled = true
        settings.setSupportMultipleWindows(false)
        settings.javaScriptCanOpenWindowsAutomatically = false
        settings.cacheMode = WebSettings.LOAD_DEFAULT
        settings.useWideViewPort = true
        settings.loadWithOverviewMode = true

        // Block third-party tracking cookies
        val cookieManager = CookieManager.getInstance()
        cookieManager.setAcceptCookie(true)
        cookieManager.setAcceptThirdPartyCookies(webView, false)

        // Bridge for the element zapper (hide-anything) — one method only
        webView.addJavascriptInterface(ZsBridge(), "ZS")

        webView.webViewClient = object : WebViewClient() {

            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?
            ): WebResourceResponse? {
                val uri = request?.url ?: return null

                // Enforce HTTPS-Only: block cleartext HTTP subresources
                if (uri.scheme.equals("http", ignoreCase = true)) {
                    incrementBlocked()
                    return adBlocker.emptyResponse()
                }

                if (shieldEnabled && adBlocker.isBlocked(uri)) {
                    incrementBlocked()
                    return adBlocker.emptyResponse()
                }

                return super.shouldInterceptRequest(view, request)
            }

            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val uri = request?.url ?: return true
                val scheme = uri.scheme?.lowercase() ?: return true

                // Built-in pages
                if (scheme == "zeroshield") {
                    when (uri.host) {
                        "bookmarks" -> startActivity(Intent(this@MainActivity, BookmarksActivity::class.java))
                        "history" -> startActivity(Intent(this@MainActivity, HistoryActivity::class.java))
                    }
                    return true
                }

                // Block adware intent://, market://, or unknown external app launches
                if (scheme != "https" && scheme != "http") {
                    Toast.makeText(
                        this@MainActivity,
                        getString(R.string.blocked_redirect),
                        Toast.LENGTH_SHORT
                    ).show()
                    return true
                }

                // Auto-upgrade http:// navigation to https://
                if (scheme == "http") {
                    val upgraded = uri.buildUpon().scheme("https").build().toString()
                    view?.loadUrl(upgraded)
                    return true
                }

                // Strip tracking parameters (utm_*, fbclid, gclid…) from page addresses
                if (scheme == "https" && request.isForMainFrame) {
                    val cleaned = stripTracking(uri.toString())
                    if (cleaned != uri.toString()) {
                        view?.loadUrl(cleaned)
                        return true
                    }
                }

                // Block top-level navigation to known ad/malvertising domains
                if (shieldEnabled && adBlocker.isBlocked(uri)) {
                    incrementBlocked()
                    return true
                }

                return false
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                if (view == TabStore.currentTab()?.view) {
                    onStartPage = url?.startsWith(startBase) == true
                    if (!url.isNullOrBlank() && !binding.urlInput.hasFocus()) {
                        binding.urlInput.setText(if (onStartPage) "" else url)
                    }
                }
                if (shieldEnabled) {
                    view?.evaluateJavascript(CosmeticAndYouTubeBlocker.INJECTION_SCRIPT, null)
                    val host = url?.let { Uri.parse(it).host }
                    if (!host.isNullOrBlank()) {
                        val js = PageTools.hiddenRulesJs(SiteStore.hiddenSelectors(this@MainActivity, host))
                        if (js.isNotEmpty()) view?.evaluateJavascript(js, null)
                    }
                }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                TabStore.spaces.values.flatten().firstOrNull { it.view == view }?.let { tab ->
                    val pageTitle = view?.title
                    if (!pageTitle.isNullOrBlank()) tab.title = pageTitle
                }
                if (shieldEnabled) {
                    view?.evaluateJavascript(CosmeticAndYouTubeBlocker.INJECTION_SCRIPT, null)
                }
                if (view != null && !url.isNullOrBlank() && url.startsWith("https://")) {
                    val host = Uri.parse(url).host ?: ""
                    SiteStore.siteZoom(this@MainActivity, host)?.let { z -> view.settings.textZoom = z }
                    val owning = TabStore.spaces.values.flatten().firstOrNull { it.view == view }
                    if (owning?.isPrivate != true) {
                        HistoryStore.record(this@MainActivity, view.title ?: url, url)
                    }
                }
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                if (view != TabStore.currentTab()?.view) return
                binding.progressBar.visibility = if (newProgress < 100) View.VISIBLE else View.GONE
                binding.progressBar.progress = newProgress
            }

            override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                if (customView != null) {
                    callback?.onCustomViewHidden()
                    return
                }
                customView = view
                customViewCallback = callback
                binding.browserContainer.visibility = View.GONE
                binding.fullscreenContainer.visibility = View.VISIBLE
                binding.fullscreenContainer.addView(view)
                requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            }

            override fun onHideCustomView() {
                if (customView == null) return
                binding.fullscreenContainer.removeView(customView)
                binding.fullscreenContainer.visibility = View.GONE
                binding.browserContainer.visibility = View.VISIBLE
                customView = null
                customViewCallback?.onCustomViewHidden()
                customViewCallback = null
                requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
        setupDownloads(webView)
        return webView
    }

    private var pendingDownload: (() -> Unit)? = null

    private fun setupDownloads(webView: WebView) {
        webView.setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
            if (url.startsWith("blob:", ignoreCase = true) || url.startsWith("data:", ignoreCase = true)) {
                Toast.makeText(this, "This kind of download isn't supported by the browser engine", Toast.LENGTH_LONG).show()
                return@setDownloadListener
            }
            val startIt = { enqueueDownload(url, userAgent, contentDisposition, mimeType) }
            if (android.os.Build.VERSION.SDK_INT < 29 &&
                checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
            ) {
                pendingDownload = startIt
                requestPermissions(arrayOf(android.Manifest.permission.WRITE_EXTERNAL_STORAGE), 7001)
            } else {
                startIt()
            }
        }
    }

    private fun enqueueDownload(url: String, userAgent: String?, contentDisposition: String?, mimeType: String?) {
        try {
            val fileName = URLUtil.guessFileName(url, contentDisposition, mimeType)
            val request = DownloadManager.Request(Uri.parse(url)).apply {
                setMimeType(mimeType)
                addRequestHeader("User-Agent", userAgent ?: "")
                val cookie = CookieManager.getInstance().getCookie(url)
                if (!cookie.isNullOrBlank()) addRequestHeader("Cookie", cookie)
                setTitle(fileName)
                setDescription("ZeroShield download")
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
            }
            val dm = getSystemService(DOWNLOAD_SERVICE) as DownloadManager
            dm.enqueue(request)
            Toast.makeText(this, "Downloading $fileName to Downloads", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Download failed: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 7001) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                pendingDownload?.invoke()
            } else {
                Toast.makeText(this, "Storage permission denied — download cancelled", Toast.LENGTH_LONG).show()
            }
            pendingDownload = null
        }
    }

    private fun runReader() {
        wv().evaluateJavascript(PageTools.READER_JS) { result ->
            if (result != null && (result.contains("none") || result.contains("err"))) {
                Toast.makeText(this, "No article found on this page", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun runZapper() {
        wv().evaluateJavascript(PageTools.ZAPPER_JS, null)
        Toast.makeText(this, "Tap the thing you want gone — it stays hidden on this site", Toast.LENGTH_LONG).show()
    }

    /** Bridge the zapper calls when an element is hidden. */
    inner class ZsBridge {
        @JavascriptInterface
        fun hide(host: String, selector: String) {
            runOnUiThread {
                SiteStore.addHidden(this@MainActivity, host, selector)
                Toast.makeText(this@MainActivity, "Hidden for good on $host", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun setupControls() {
        binding.btnBack.setOnClickListener {
            if (wv().canGoBack()) wv().goBack()
        }
        binding.btnReload.setOnClickListener {
            wv().reload()
        }
        binding.btnHome.setOnClickListener {
            loadHome()
        }
        binding.btnBookmarks.setOnClickListener {
            startActivity(Intent(this, BookmarksActivity::class.java))
        }
        binding.btnTabs.setOnClickListener {
            startActivity(Intent(this, TabsActivity::class.java))
        }
        binding.btnMenu.setOnClickListener { anchor ->
            val menu = PopupMenu(this, anchor)
            menu.menu.add(0, 9, 0, "☆ Bookmark this page")
            menu.menu.add(0, 10, 1, "⭐ Bookmarks")
            menu.menu.add(0, 15, 2, "📜 History")
            menu.menu.add(0, 20, 15, "⬇ Downloads")
            menu.menu.add(0, 17, 16, "↩ Reopen closed tab")
            menu.menu.add(0, 18, 17, "📤 Share page…")
            menu.menu.add(0, 19, 18, "🔗 Copy link")
            menu.menu.add(0, 7, 3, "New tab")
            menu.menu.add(0, 16, 4, "🔒 New private tab")
            menu.menu.add(0, 11, 5, "📖 Reading mode")
            menu.menu.add(0, 12, 6, "👆 Hide something on this page")
            menu.menu.add(0, 13, 7, "🔍 Zoom for this site")
            menu.menu.add(0, 14, 8, "🔎 Find on page")
            menu.menu.add(0, 1, 9, "Forward")
            menu.menu.add(0, 2, 10, "Tabs & Spaces")
            menu.menu.add(0, 4, 11, "Settings")
            menu.menu.add(0, 5, 12, "Make default browser")
            menu.menu.add(0, 8, 13, "Close all tabs")
            menu.menu.add(0, 6, 14, "Clear session (wipe)")
            menu.setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    9 -> {
                        val u = wv().url
                        if (u.isNullOrBlank() || u.startsWith(startBase) || u == "about:blank") {
                            Toast.makeText(this@MainActivity, "Open a website first, then bookmark it", Toast.LENGTH_SHORT).show()
                        } else if (BookmarkStore.contains(this@MainActivity, u)) {
                            Toast.makeText(this@MainActivity, "Already bookmarked", Toast.LENGTH_SHORT).show()
                        } else {
                            BookmarkStore.add(this@MainActivity, wv().title ?: u, u)
                            Toast.makeText(this@MainActivity, "Bookmarked ⭐", Toast.LENGTH_SHORT).show()
                        }
                    }
                    10 -> startActivity(Intent(this@MainActivity, BookmarksActivity::class.java))
                    15 -> startActivity(Intent(this@MainActivity, HistoryActivity::class.java))
                    20 -> startActivity(Intent(this@MainActivity, DownloadsActivity::class.java))
                    17 -> {
                        val url = TabStore.lastClosedUrl
                        if (url == null) {
                            Toast.makeText(this@MainActivity, "No closed tab to reopen", Toast.LENGTH_SHORT).show()
                        } else {
                            TabStore.lastClosedUrl = null
                            val space = TabStore.lastClosedSpace ?: TabStore.currentSpace
                            if ((TabStore.spaces[space]?.size ?: 0) >= 8) {
                                Toast.makeText(this@MainActivity, "That space is full (8 tabs)", Toast.LENGTH_SHORT).show()
                            } else {
                                newTab(space, makeCurrent = true)
                                loadTarget(url)
                            }
                        }
                    }
                    18 -> {
                        val u = wv().url
                        if (u.isNullOrBlank() || u.startsWith(startBase)) {
                            Toast.makeText(this@MainActivity, "Open a website first", Toast.LENGTH_SHORT).show()
                        } else {
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, u)
                                putExtra(Intent.EXTRA_SUBJECT, wv().title ?: "Shared from ZeroShield")
                            }
                            startActivity(Intent.createChooser(send, "Share page"))
                        }
                    }
                    19 -> {
                        val u = wv().url
                        if (u.isNullOrBlank() || u.startsWith(startBase)) {
                            Toast.makeText(this@MainActivity, "Open a website first", Toast.LENGTH_SHORT).show()
                        } else {
                            val cm = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
                            cm.setPrimaryClip(android.content.ClipData.newPlainText("ZeroShield link", u))
                            Toast.makeText(this@MainActivity, "Link copied", Toast.LENGTH_SHORT).show()
                        }
                    }
                    16 -> {
                        if (TabStore.currentTabs().size >= 8) {
                            Toast.makeText(this@MainActivity, "This space is full (8 tabs) — close one first", Toast.LENGTH_SHORT).show()
                        } else {
                            newTab(TabStore.currentSpace, makeCurrent = true, privateTab = true)
                            Toast.makeText(this@MainActivity, "🔒 Private tab — cookies wiped when it closes", Toast.LENGTH_SHORT).show()
                        }
                    }
                    11 -> runReader()
                    12 -> runZapper()
                    13 -> {
                        val host = wv().url?.let { Uri.parse(it).host } ?: ""
                        if (host.isBlank()) {
                            Toast.makeText(this@MainActivity, "Open a website first", Toast.LENGTH_SHORT).show()
                        } else {
                            val cur = SiteStore.siteZoom(this@MainActivity, host)
                                ?: intArrayOf(100, 125, 150)[textZoomIndex]
                            val steps = intArrayOf(100, 125, 150, 175)
                            val next = steps[(steps.indexOf(cur) + 1) % steps.size]
                            SiteStore.setSiteZoom(this@MainActivity, host, next)
                            wv().settings.textZoom = next
                            Toast.makeText(this@MainActivity, "Zoom for $host: $next% (remembered)", Toast.LENGTH_SHORT).show()
                        }
                    }
                    14 -> {
                        binding.findBar.visibility = View.VISIBLE
                        binding.findInput.requestFocus()
                        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
                        imm.showSoftInput(binding.findInput, InputMethodManager.SHOW_IMPLICIT)
                    }
                    7 -> {
                        if (TabStore.currentTabs().size >= 8) {
                            Toast.makeText(this@MainActivity, "This space is full (8 tabs) — close one first", Toast.LENGTH_SHORT).show()
                        } else {
                            newTab(TabStore.currentSpace, makeCurrent = true)
                        }
                    }
                    1 -> if (wv().canGoForward()) wv().goForward()
                    2 -> startActivity(Intent(this, TabsActivity::class.java))
                    4 -> startActivity(Intent(this, SettingsActivity::class.java))
                    5 -> requestDefaultBrowser()
                    8 -> closeAllTabs()
                    6 -> {
                        wipeAllSessionData()
                        Toast.makeText(this, getString(R.string.session_cleared), Toast.LENGTH_SHORT).show()
                        loadHome()
                    }
                }
                true
            }
            menu.show()
        }
        binding.findInput.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                val q = s?.toString().orEmpty()
                if (q.isNotEmpty()) wv().findAllAsync(q) else wv().clearMatches()
            }
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        })
        binding.findNext.setOnClickListener { wv().findNext(true) }
        binding.findPrev.setOnClickListener { wv().findNext(false) }
        binding.findClose.setOnClickListener {
            wv().clearMatches()
            binding.findBar.visibility = View.GONE
            hideKeyboard(binding.findInput)
        }

        binding.tvBlockedCount.setOnClickListener {
            shieldEnabled = !shieldEnabled
            getSharedPreferences("zeroshield_ui", MODE_PRIVATE)
                .edit().putBoolean("shield_enabled", shieldEnabled).apply()
            val status = if (shieldEnabled) getString(R.string.shield_on) else getString(R.string.shield_off)
            Toast.makeText(this, status, Toast.LENGTH_SHORT).show()
            updateBlockedBadge()
            wv().reload()
        }

        binding.urlInput.setOnEditorActionListener { v, actionId, event ->
            val isEnter = event?.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_DOWN
            if (actionId == EditorInfo.IME_ACTION_GO || isEnter) {
                val query = v.text.toString().trim()
                hideKeyboard(v)
                wv().requestFocus()
                loadTarget(query)
                true
            } else {
                false
            }
        }
    }

    private fun closeAllTabs() {
        TabStore.currentTab()?.view?.url?.let { u ->
            if (u.startsWith("http")) {
                TabStore.lastClosedUrl = u
                TabStore.lastClosedTitle = TabStore.currentTab()?.title
                TabStore.lastClosedSpace = TabStore.currentSpace
            }
        }
        val hadPrivate = TabStore.spaces.values.flatten().any { it.isPrivate }
        for ((space, list) in TabStore.spaces) {
            for (tab in list) {
                (tab.view.parent as? android.view.ViewGroup)?.removeView(tab.view)
                tab.view.destroy()
            }
            list.clear()
            TabStore.activeIndex[space] = 0
        }
        showActiveTab()
        if (hadPrivate) wipeAllSessionData()
        Toast.makeText(this, "All tabs closed", Toast.LENGTH_SHORT).show()
    }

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
            startActivity(Intent(android.provider.Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
        } catch (e: Exception) {
            Toast.makeText(this, "Open Android Settings \u2192 Apps \u2192 Default apps \u2192 Browser app", Toast.LENGTH_LONG).show()
        }
    }

    private fun setupBackNavigation() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (customView != null) {
                    wv().webChromeClient?.onHideCustomView()
                } else if (wv().canGoBack()) {
                    wv().goBack()
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })
    }

    private fun stripTracking(url: String): String {
        return try {
            val uri = Uri.parse(url)
            val q = uri.query ?: return url
            val bad = setOf(
                "utm_source", "utm_medium", "utm_campaign", "utm_term", "utm_content", "utm_id",
                "fbclid", "gclid", "dclid", "msclkid", "twclid", "ttclid", "igshid",
                "mc_cid", "mc_eid", "s_kwcid", "wbraid", "gbraid", "yclid", "rb_clickid",
                "_openstat", "vero_id", "s_cid"
            )
            val parts = q.split("&")
            val kept = parts.filter { part ->
                part.substringBefore("=").lowercase() !in bad
            }
            if (kept.size == parts.size) return url
            val b = uri.buildUpon().clearQuery()
            kept.forEach { part ->
                val k = part.substringBefore("=")
                val v = if (part.contains("=")) Uri.decode(part.substringAfter("=")) else ""
                b.appendQueryParameter(k, v)
            }
            b.build().toString()
        } catch (e: Exception) {
            url
        }
    }

    private fun loadTarget(input: String) {
        if (input.isBlank()) return
        when (input.trim().lowercase()) {
            "zs bookmarks" -> { startActivity(Intent(this, BookmarksActivity::class.java)); return }
            "zs history" -> { startActivity(Intent(this, HistoryActivity::class.java)); return }
            "zs tabs" -> { startActivity(Intent(this, TabsActivity::class.java)); return }
            "zs read", "zs reader" -> { runReader(); return }
            "zs zap" -> { runZapper(); return }
            "zs close all" -> { closeAllTabs(); return }
            "zs home" -> { loadHome(); return }
        }
        val targetUrl = when {
            input.startsWith("https://", ignoreCase = true) -> stripTracking(input)
            input.startsWith("http://", ignoreCase = true) -> stripTracking("https://" + input.removePrefix("http://"))
            !input.contains(" ") && input.contains(".") -> "https://$input"
            else -> {
                val q = URLEncoder.encode(input, "UTF-8")
                when (searchEngineIndex) {
                    1 -> "https://www.google.com/search?q=$q"
                    2 -> "https://www.bing.com/search?q=$q"
                    3 -> "https://search.brave.com/search?q=$q"
                    else -> "https://duckduckgo.com/?q=$q&kae=d&kp=1&k1=-1"
                }
            }
        }
        wv().loadUrl(targetUrl)
    }

    private fun incrementBlocked() {
        val count = blockedCount.incrementAndGet()
        runOnUiThread {
            if (shieldEnabled) {
                binding.tvBlockedCount.text = "🛡$count"
            }
        }
    }

    private fun updateBlockedBadge() {
        if (shieldEnabled) {
            binding.tvBlockedCount.text = "🛡${blockedCount.get()}"
            binding.tvBlockedCount.alpha = 1.0f
        } else {
            binding.tvBlockedCount.text = "OFF"
            binding.tvBlockedCount.alpha = 0.5f
        }
    }

    private fun wipeAllSessionData() {
        for (tabList in TabStore.spaces.values) {
            for (tab in tabList) {
                tab.view.stopLoading()
                tab.view.clearHistory()
                tab.view.clearFormData()
                tab.view.clearCache(true)
                tab.title = "New Tab"
                if (tab.view != TabStore.currentTab()?.view) tab.dirty = true
            }
        }
        WebStorage.getInstance().deleteAllData()
        CookieManager.getInstance().removeAllCookies(null)
        CookieManager.getInstance().flush()
        HistoryStore.clear(this)
        getSharedPreferences("zeroshield_session", MODE_PRIVATE).edit().clear().apply()
        @Suppress("DEPRECATION")
        WebViewDatabase.getInstance(applicationContext).clearHttpAuthUsernamePassword()
        blockedCount.set(0)
        updateBlockedBadge()
    }

    private fun hideKeyboard(view: View) {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(view.windowToken, 0)
    }

    override fun onPause() {
        super.onPause()
        if (TabStore.totalTabs() > 0) {
            TabStore.currentTab()?.view?.onPause()
            saveSession()
        }
    }

    override fun onDestroy() {
        wipeAllSessionData()
        for (tabList in TabStore.spaces.values) {
            for (tab in tabList) tab.view.destroy()
            tabList.clear()
        }
        super.onDestroy()
    }
}
