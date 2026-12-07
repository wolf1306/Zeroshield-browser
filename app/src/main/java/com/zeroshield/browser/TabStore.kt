package com.zeroshield.browser

import android.webkit.WebView

/**
 * Shared tab state between MainActivity (which owns the WebViews) and
 * TabsActivity (the spaces/tabs switcher). Search Browser style:
 * a few named Spaces, each holding its own tabs.
 */
object TabStore {

    class Tab(val view: WebView) {
        var title: String = "New Tab"
        var dirty: Boolean = false // needs a reload of the start page when shown
        var isPrivate: Boolean = false // cookies/storage wiped when this tab closes
    }

    val spaceNames = listOf("Personal", "Work", "Watch")
    val spaces: LinkedHashMap<String, MutableList<Tab>> = linkedMapOf(
        "Personal" to mutableListOf(),
        "Work" to mutableListOf(),
        "Watch" to mutableListOf()
    )
    val activeIndex: MutableMap<String, Int> = mutableMapOf(
        "Personal" to 0, "Work" to 0, "Watch" to 0
    )
    var currentSpace: String = "Personal"

    // Last closed tab (for "Reopen closed tab")
    var lastClosedUrl: String? = null
    var lastClosedTitle: String? = null
    var lastClosedSpace: String? = null

    // Requests written by TabsActivity, applied by MainActivity.onResume
    var pendingNewTabIn: String? = null
    var pendingOpenUrl: String? = null
    val pendingClose: MutableList<Tab> = mutableListOf()

    fun currentTabs(): MutableList<Tab> = spaces[currentSpace] ?: mutableListOf()
    fun currentTab(): Tab? = currentTabs().getOrNull(activeIndex[currentSpace] ?: 0)
    fun totalTabs(): Int = spaces.values.sumOf { it.size }
}
