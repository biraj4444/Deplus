package com.example.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.InetAddress
import java.net.Socket
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocketFactory

/**
 * Real on-device DNS Privacy VPN using Android's VpnService API.
 *
 * Routes ONLY the virtual DNS IP (10.88.0.2/32) through the TUN interface so:
 *  - Every DNS query is filtered locally (ad/tracker blocking) and resolved via encrypted DNS-over-HTTPS.
 *  - All normal web/video/app traffic runs directly at full speed over Wi-Fi/Cellular.
 *  - Does NOT change or mask the device's public IP address.
 */
class PocketDnsVpnService : VpnService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var tunnelJob: Job? = null
    private var vpnInterface: ParcelFileDescriptor? = null

    @Volatile
    private var currentProvider: DohProvider = DohProvider.CLOUDFLARE

    @Volatile
    private var blockTrackers: Boolean = true

    private data class CachedDnsEntry(val response: ByteArray, val expiresAtMs: Long)
    private val dnsCache = ConcurrentHashMap<String, CachedDnsEntry>()

    private val protectedSslSocketFactory: SSLSocketFactory by lazy {
        val base = SSLContext.getDefault().socketFactory
        object : SSLSocketFactory() {
            override fun getDefaultCipherSuites(): Array<String> = base.defaultCipherSuites
            override fun getSupportedCipherSuites(): Array<String> = base.supportedCipherSuites
            override fun createSocket(s: Socket?, host: String?, port: Int, autoClose: Boolean): Socket {
                val sock = base.createSocket(s, host, port, autoClose)
                protect(sock)
                return sock
            }
            override fun createSocket(host: String?, port: Int): Socket {
                val sock = base.createSocket(host, port)
                protect(sock)
                return sock
            }
            override fun createSocket(host: String?, port: Int, localHost: InetAddress?, localPort: Int): Socket {
                val sock = base.createSocket(host, port, localHost, localPort)
                protect(sock)
                return sock
            }
            override fun createSocket(host: InetAddress?, port: Int): Socket {
                val sock = base.createSocket(host, port)
                protect(sock)
                return sock
            }
            override fun createSocket(address: InetAddress?, port: Int, localAddress: InetAddress?, localPort: Int): Socket {
                val sock = base.createSocket(address, port, localAddress, localPort)
                protect(sock)
                return sock
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopVpn()
                return START_NOT_STICKY
            }
            ACTION_UPDATE_CONFIG -> {
                intent.getStringExtra(EXTRA_PROVIDER)?.let { name ->
                    currentProvider = DohProvider.entries.firstOrNull { it.name == name } ?: currentProvider
                }
                if (intent.hasExtra(EXTRA_BLOCK_TRACKERS)) {
                    blockTrackers = intent.getBooleanExtra(EXTRA_BLOCK_TRACKERS, true)
                }
                DnsVpnStateHolder.updateConfig(currentProvider, blockTrackers)
                updateNotification()
                return START_STICKY
            }
            else -> {
                val providerName = intent?.getStringExtra(EXTRA_PROVIDER)
                currentProvider = DohProvider.entries.firstOrNull { it.name == providerName } ?: DohProvider.CLOUDFLARE
                blockTrackers = intent?.getBooleanExtra(EXTRA_BLOCK_TRACKERS, true) ?: true
                startVpn()
                return START_STICKY
            }
        }
    }

    private fun startVpn() {
        ensureNotificationChannel()
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, notification)
        }

        if (vpnInterface != null) {
            DnsVpnStateHolder.updateConfig(currentProvider, blockTrackers)
            updateNotification()
            return
        }

        try {
            val builder = Builder()
                .setSession("PocketScreen DNS Privacy VPN")
                .setMtu(1500)
                .addAddress(VIRTUAL_CLIENT_IP, 32)
                .addDnsServer(VIRTUAL_DNS_IP)
                .addRoute(VIRTUAL_DNS_IP, 32)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                builder.setMetered(false)
            }

            val pfd = builder.establish()
            if (pfd == null) {
                DnsVpnStateHolder.setError("VPN permission was revoked or unavailable.")
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return
            }

            vpnInterface = pfd
            dnsCache.clear()
            DnsVpnStateHolder.setRunning(true, currentProvider, blockTrackers)
            updateNotification()

            tunnelJob?.cancel()
            tunnelJob = scope.launch {
                runPacketLoop(pfd)
            }
        } catch (e: Exception) {
            DnsVpnStateHolder.setError(e.message ?: "Failed to start DNS VPN")
            stopVpn()
        }
    }

    private suspend fun runPacketLoop(pfd: ParcelFileDescriptor) {
        val input = FileInputStream(pfd.fileDescriptor)
        val output = FileOutputStream(pfd.fileDescriptor)
        val writeLock = Any()
        val buffer = ByteArray(4096)

        try {
            while (scope.isActive && vpnInterface != null) {
                val read = input.read(buffer)
                if (read <= 0) continue

                val query = DnsPacketCodec.parseIpv4UdpDns(buffer, read) ?: continue
                scope.launch {
                    handleDnsQuery(query, output, writeLock)
                }
            }
        } catch (_: Exception) {
            // Stream closed cleanly when stopping VPN
        } finally {
            try { input.close() } catch (_: Exception) {}
            try { output.close() } catch (_: Exception) {}
        }
    }

    private fun handleDnsQuery(
        query: DnsPacketCodec.ParsedUdpDnsQuery,
        output: FileOutputStream,
        writeLock: Any
    ) {
        val domain = query.domain
        val shouldBlock = blockTrackers && DnsVpnStateHolder.isBlockedDomain(domain)

        val dnsReply: ByteArray
        val blocked: Boolean
        val cached: Boolean

        if (shouldBlock) {
            dnsReply = DnsPacketCodec.buildNxDomainResponse(query.dnsPayload)
            blocked = true
            cached = false
        } else {
            val cacheKey = "${currentProvider.name}:$domain:${query.queryType}"
            val now = System.currentTimeMillis()
            val hit = dnsCache[cacheKey]?.takeIf { it.expiresAtMs > now }
            if (hit != null) {
                dnsReply = DnsPacketCodec.patchTransactionId(hit.response, query.dnsPayload)
                blocked = false
                cached = true
            } else {
                val resolved = resolveViaDoh(query.dnsPayload, currentProvider)
                if (resolved != null) {
                    if (dnsCache.size > MAX_CACHE_ENTRIES) {
                        dnsCache.clear()
                    }
                    dnsCache[cacheKey] = CachedDnsEntry(resolved, now + CACHE_TTL_MS)
                    dnsReply = resolved
                } else {
                    dnsReply = DnsPacketCodec.buildServFailResponse(query.dnsPayload)
                }
                blocked = false
                cached = false
            }
        }

        val replyPacket = DnsPacketCodec.buildIpv4UdpReply(query, dnsReply)
        try {
            synchronized(writeLock) {
                output.write(replyPacket)
                output.flush()
            }
        } catch (_: Exception) {
            // Interface closed while replying
        }

        DnsVpnStateHolder.recordQuery(domain, blocked, cached)
        val total = DnsVpnStateHolder.state.value.queriesHandled
        if (blocked || total % 10L == 0L) {
            updateNotification()
        }
    }

    private fun resolveViaDoh(dnsQuery: ByteArray, provider: DohProvider): ByteArray? {
        var conn: HttpsURLConnection? = null
        return try {
            val url = URL(provider.endpointUrl)
            conn = (url.openConnection() as HttpsURLConnection).apply {
                sslSocketFactory = protectedSslSocketFactory
                requestMethod = "POST"
                connectTimeout = 4500
                readTimeout = 4500
                doOutput = true
                useCaches = false
                setRequestProperty("Content-Type", "application/dns-message")
                setRequestProperty("Accept", "application/dns-message")
                setRequestProperty("Host", provider.hostHeader)
            }
            conn.outputStream.use { os ->
                os.write(dnsQuery)
                os.flush()
            }
            if (conn.responseCode in 200..299) {
                conn.inputStream.use { it.readBytes() }.takeIf { it.size >= 12 }
            } else {
                DnsVpnStateHolder.setError("${provider.label} DoH returned HTTP ${conn.responseCode}")
                null
            }
        } catch (e: Exception) {
            DnsVpnStateHolder.setError("DoH unreachable: ${e.javaClass.simpleName}")
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun stopVpn() {
        tunnelJob?.cancel()
        tunnelJob = null
        try { vpnInterface?.close() } catch (_: Exception) {}
        vpnInterface = null
        dnsCache.clear()
        DnsVpnStateHolder.setRunning(false, currentProvider, blockTrackers)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onRevoke() {
        stopVpn()
        super.onRevoke()
    }

    override fun onDestroy() {
        stopVpn()
        scope.cancel()
        super.onDestroy()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                "DNS Privacy VPN",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows live PocketScreen on-device DNS Privacy VPN status"
                setShowBadge(false)
            }
            mgr?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val st = DnsVpnStateHolder.state.value
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, PocketDnsVpnService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val text = if (st.isRunning) {
            "${currentProvider.label} DoH • ${st.trackersBlocked} trackers blocked • ${st.queriesHandled} queries"
        } else {
            "Starting ${currentProvider.label} encrypted DNS…"
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentTitle("PocketScreen DNS Privacy VPN")
            .setContentText(text)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(openAppIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Turn Off", stopIntent)
            .build()
    }

    private fun updateNotification() {
        try {
            val mgr = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            mgr.notify(NOTIF_ID, buildNotification())
        } catch (_: Exception) {
            // Notification permission may not be granted on API 33+
        }
    }

    companion object {
        const val ACTION_START = "com.example.vpn.ACTION_START"
        const val ACTION_STOP = "com.example.vpn.ACTION_STOP"
        const val ACTION_UPDATE_CONFIG = "com.example.vpn.ACTION_UPDATE_CONFIG"
        const val EXTRA_PROVIDER = "extra_doh_provider"
        const val EXTRA_BLOCK_TRACKERS = "extra_block_trackers"

        private const val VIRTUAL_CLIENT_IP = "10.88.0.1"
        private const val VIRTUAL_DNS_IP = "10.88.0.2"
        private const val CHANNEL_ID = "pocket_dns_vpn_channel"
        private const val NOTIF_ID = 4401
        private const val CACHE_TTL_MS = 120_000L
        private const val MAX_CACHE_ENTRIES = 300

        fun startService(context: Context, provider: DohProvider, blockTrackers: Boolean) {
            val intent = Intent(context, PocketDnsVpnService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_PROVIDER, provider.name)
                putExtra(EXTRA_BLOCK_TRACKERS, blockTrackers)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun updateConfig(context: Context, provider: DohProvider, blockTrackers: Boolean) {
            if (!DnsVpnStateHolder.state.value.isRunning) return
            val intent = Intent(context, PocketDnsVpnService::class.java).apply {
                action = ACTION_UPDATE_CONFIG
                putExtra(EXTRA_PROVIDER, provider.name)
                putExtra(EXTRA_BLOCK_TRACKERS, blockTrackers)
            }
            context.startService(intent)
        }

        fun stopService(context: Context) {
            val intent = Intent(context, PocketDnsVpnService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
