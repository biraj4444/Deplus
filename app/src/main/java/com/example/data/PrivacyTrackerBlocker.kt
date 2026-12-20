package com.example.data

import android.net.Uri
import android.webkit.WebResourceResponse
import java.io.ByteArrayInputStream
import java.util.Locale

object PrivacyTrackerBlocker {

    // Curated list of common third-party ad & analytics tracker hosts
    private val blockedDomains = setOf(
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "google-analytics.com",
        "googletagmanager.com",
        "googletagservices.com",
        "adservice.google.com",
        "pagead2.googlesyndication.com",
        "connect.facebook.net",
        "pixel.facebook.com",
        "analytics.tiktok.com",
        "ads-twitter.com",
        "bat.bing.com",
        "scorecardresearch.com",
        "quantserve.com",
        "taboola.com",
        "outbrain.com",
        "criteo.com",
        "criteo.net",
        "pubmatic.com",
        "rubiconproject.com",
        "openx.net",
        "adnxs.com",
        "hotjar.com",
        "clarity.ms",
        "mixpanel.com",
        "segment.io",
        "amplitude.com",
        "newrelic.com",
        "nr-data.net",
        "moatads.com",
        "adsrvr.org",
        "chartbeat.com",
        "popads.net"
    )

    fun isTrackerUrl(uri: Uri?): Boolean {
        val host = uri?.host?.lowercase(Locale.US) ?: return false
        return blockedDomains.any { blocked ->
            host == blocked || host.endsWith(".$blocked")
        }
    }

    fun emptyBlockedResponse(): WebResourceResponse {
        return WebResourceResponse(
            "text/plain",
            "UTF-8",
            204,
            "Blocked by Privacy Shield",
            emptyMap(),
            ByteArrayInputStream(ByteArray(0))
        )
    }

    fun privacyHeaders(settings: PrivacySettings): Map<String, String> {
        return if (settings.privacyShieldEnabled && settings.sendDntHeader) {
            mapOf(
                "DNT" to "1",
                "Sec-GPC" to "1"
            )
        } else {
            emptyMap()
        }
    }

    fun resolveUserAgent(
        desktopMode: Boolean,
        maskDeviceInfo: Boolean
    ): String? {
        return when {
            desktopMode -> "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
            maskDeviceInfo -> "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
            else -> null
        }
    }
}
