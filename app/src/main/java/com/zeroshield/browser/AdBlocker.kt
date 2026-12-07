package com.zeroshield.browser

import android.content.Context
import android.net.Uri
import android.webkit.WebResourceResponse
import java.io.ByteArrayInputStream
import java.util.Locale

class AdBlocker(context: Context) {

    /** Extra anti-fingerprint / anti-tracker URL patterns (Settings toggle). */
    @Volatile
    var aggressive: Boolean = true

    private val aggressiveSubstrings = listOf(
        "/fbevents.js",
        "connect.facebook.net",
        "/hotjar",
        "static.hotjar",
        "/clarity.js",
        "clarity.ms",
        "/matomo",
        "/piwik",
        "/plausible",
        "/amplitude",
        "api.mixpanel",
        "/fullstory",
        "rs.fullstory",
        "/mouseflow",
        "/smartlook",
        "mc.yandex",
        "/metrika",
        "/telemetry",
        "browser-intake",
        "intake-analytics",
        "/bugsnag",
        "/sentry.io/api",
        "adsdk",
        "app-measurement",
        "measurement-api",
        "/g/collect",
        "doubleverify",
        "adsafeprotected",
        "scorecardresearch",
        "quantserve",
        "exelator",
        "criteo",
        "taboola",
        "outbrain",
        "smartadserver",
        "pubmatic",
        "rubiconproject",
        "casalemedia",
        "contextweb",
        "lijit",
        "sharethrough",
        "gumgum",
        "triplelift",
        "indexexchange"
    )

    private val blockedDomains = HashSet<String>(1024)

    // Fast host-prefix pattern for rotated ad, tracker, and telemetry subdomains
    private val blockedHostRegex = Regex(
        "^(ads?|ad[0-9]+|adserver|adservice|adsystem|adx|analytics|telemetry|tracker|tracking|pixel|metrics|beacon|prebid|popads?|syndication|pagead[0-9]*)[.-]"
    )

    // URL path/query patterns used by ad servers & YouTube ad delivery
    private val blockedUrlSubstrings = listOf(
        "/pagead/",
        "/ptracking",
        "/api/stats/ads",
        "/api/stats/atr",
        "/get_midroll_info",
        "/youtubei/v1/log_event",
        "adformat=",
        "&oad=",
        "?oad=",
        "ctier=L",
        "/adsid/",
        "/doubleclick/",
        "/adserver",
        "/adsystem",
        "/prebid",
        "googlesyndication",
        "googleadservices",
        "/pixel.gif",
        "/beacon.js",
        "/analytics.js",
        "/gtag/js",
        "/gtm.js"
    )

    init {
        try {
            context.assets.open("blocklist.txt").bufferedReader().useLines { lines ->
                lines.forEach { raw ->
                    val line = raw.trim().lowercase(Locale.US)
                    if (line.isNotEmpty() && !line.startsWith("#")) {
                        val domain = line.split(Regex("\\s+")).last()
                        if (domain.contains(".")) {
                            blockedDomains.add(domain)
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Fallback handled by substring rules if asset missing
        }
    }

    fun isBlocked(uri: Uri?): Boolean {
        if (uri == null) return false
        val host = uri.host?.lowercase(Locale.US) ?: return false

        if (blockedHostRegex.containsMatchIn(host)) {
            return true
        }

        var candidate = host
        while (true) {
            if (blockedDomains.contains(candidate)) {
                return true
            }
            val dotIndex = candidate.indexOf('.')
            if (dotIndex < 0 || dotIndex == candidate.length - 1) break
            candidate = candidate.substring(dotIndex + 1)
        }

        val fullUrl = uri.toString().lowercase(Locale.US)
        if (blockedUrlSubstrings.any { fullUrl.contains(it) }) return true
        return aggressive && aggressiveSubstrings.any { fullUrl.contains(it) }
    }

    fun emptyResponse(): WebResourceResponse {
        return WebResourceResponse(
            "text/plain",
            "utf-8",
            ByteArrayInputStream(ByteArray(0))
        )
    }
}
