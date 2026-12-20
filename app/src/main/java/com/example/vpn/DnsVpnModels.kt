package com.example.vpn

import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class DohProvider(
    val label: String,
    val subtitle: String,
    val ipLiteral: String,
    val hostHeader: String,
    val path: String
) {
    CLOUDFLARE(
        label = "Cloudflare",
        subtitle = "1.1.1.1 • Fast encrypted DNS",
        ipLiteral = "1.1.1.1",
        hostHeader = "cloudflare-dns.com",
        path = "/dns-query"
    ),
    QUAD9(
        label = "Quad9",
        subtitle = "9.9.9.9 • Malware & phishing filter",
        ipLiteral = "9.9.9.9",
        hostHeader = "dns.quad9.net",
        path = "/dns-query"
    ),
    ADGUARD(
        label = "AdGuard",
        subtitle = "94.140.14.14 • Built-in ad/tracker filter",
        ipLiteral = "94.140.14.14",
        hostHeader = "dns.adguard-dns.com",
        path = "/dns-query"
    );

    val endpointUrl: String
        get() = "https://$ipLiteral$path"
}

data class DnsLogEntry(
    val domain: String,
    val blocked: Boolean,
    val cached: Boolean,
    val timestampMs: Long = System.currentTimeMillis()
)

data class DnsVpnLiveState(
    val isRunning: Boolean = false,
    val provider: DohProvider = DohProvider.CLOUDFLARE,
    val blockTrackers: Boolean = true,
    val queriesHandled: Long = 0L,
    val trackersBlocked: Long = 0L,
    val cacheHits: Long = 0L,
    val startedAtMs: Long = 0L,
    val recentLogs: List<DnsLogEntry> = emptyList(),
    val lastError: String? = null
)

object DnsVpnStateHolder {
    private val _state = MutableStateFlow(DnsVpnLiveState())
    val state: StateFlow<DnsVpnLiveState> = _state.asStateFlow()

    fun setRunning(running: Boolean, provider: DohProvider, blockTrackers: Boolean) {
        _state.update {
            if (running) {
                DnsVpnLiveState(
                    isRunning = true,
                    provider = provider,
                    blockTrackers = blockTrackers,
                    startedAtMs = System.currentTimeMillis()
                )
            } else {
                it.copy(isRunning = false, lastError = null)
            }
        }
    }

    fun updateConfig(provider: DohProvider, blockTrackers: Boolean) {
        _state.update { it.copy(provider = provider, blockTrackers = blockTrackers) }
    }

    fun recordQuery(domain: String, blocked: Boolean, cached: Boolean) {
        val cleanDomain = domain.trim().trimEnd('.').ifBlank { "unknown" }
        _state.update { cur ->
            val newLogs = (listOf(DnsLogEntry(cleanDomain, blocked, cached)) + cur.recentLogs).take(18)
            cur.copy(
                queriesHandled = cur.queriesHandled + 1L,
                trackersBlocked = cur.trackersBlocked + if (blocked) 1L else 0L,
                cacheHits = cur.cacheHits + if (cached) 1L else 0L,
                recentLogs = newLogs,
                lastError = null
            )
        }
    }

    fun setError(message: String) {
        _state.update { it.copy(lastError = message) }
    }

    fun isBlockedDomain(domain: String): Boolean {
        return com.example.data.PrivacyTrackerBlocker.isTrackerUrl(Uri.parse("https://$domain/"))
    }
}
