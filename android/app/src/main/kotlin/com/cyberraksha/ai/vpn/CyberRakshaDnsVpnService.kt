package com.cyberraksha.ai.vpn

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.room.Room
import com.cyberraksha.ai.MainActivity
import com.cyberraksha.ai.core.AppPreferences
import com.cyberraksha.ai.data.local.AppDatabase
import com.cyberraksha.ai.data.local.ThreatIncidentEntity
import com.cyberraksha.ai.data.remote.NetworkModule
import com.cyberraksha.ai.data.remote.SecurityEventApiRequest
import com.cyberraksha.ai.notifications.NotificationHelper
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.nio.ByteBuffer
import java.util.concurrent.ConcurrentHashMap

class CyberRakshaDnsVpnService : VpnService() {

    companion object {
        private const val TAG = "CyberRakshaVpn"
        private const val FOREGROUND_NOTIFICATION_ID = 88001
        const val ACTION_START = "com.cyberraksha.ai.vpn.START"
        const val ACTION_STOP  = "com.cyberraksha.ai.vpn.STOP"

        @Volatile
        var isRunning: Boolean = false
            private set

        private val _isRunningFlow = MutableStateFlow(false)
        val isRunningFlow: StateFlow<Boolean> = _isRunningFlow.asStateFlow()

        private val _blockedCountFlow = MutableStateFlow(0)
        val blockedCountFlow: StateFlow<Int> = _blockedCountFlow.asStateFlow()

        private val _lastBlockedDomainFlow = MutableStateFlow<String?>(null)
        val lastBlockedDomainFlow: StateFlow<String?> = _lastBlockedDomainFlow.asStateFlow()

        private val recentBlockedTimestamps = ConcurrentHashMap<String, Long>()
        private const val DEDUP_COOLDOWN_MS = 5 * 60 * 1000L

        // Locally synchronized set of known malicious domains and phishing signatures
        val BLOCKED_DOMAINS = ConcurrentHashMap.newKeySet<String>().apply {
            addAll(
                listOf(
                    "sbi-netbanking-update.xyz",
                    "hdfc-kyc-verify.xyz",
                    "sbi-kyc-verify.xyz",
                    "yono-sbi-login.top",
                    "paytm-cashback-claim.site",
                    "phonepe-reward-winner.online",
                    "cbi-digital-arrest.xyz",
                    "customs-parcel-clearance.top",
                    "indiapost-parcel-delivery.xyz",
                    "kbc-lottery-winner.online"
                )
            )
        }

        private val RISKY_TLDS = setOf("xyz", "top", "site", "online", "club", "tk", "vip", "live", "link", "ru", "cn")
        private val BRAND_TERMS = listOf("sbi", "hdfc", "icici", "yono", "paytm", "phonepe", "kyc", "cbi", "customs", "indiapost", "axisbank", "kotak")
        private val LEGIT_ROOTS = setOf("sbi.co.in", "onlinesbi.sbi", "hdfcbank.com", "icicibank.com", "paytm.com", "phonepe.com", "axisbank.com", "kotak.com", "indiapost.gov.in")

        /**
         * Detects suspicious domains heuristically (punycode or brand impersonation on risky TLDs).
         * Normal mode warns only; optional strict mode blocks via DNS sinkhole.
         */
        fun isSuspiciousHeuristicDomain(rawDomain: String): Boolean {
            val d = rawDomain.lowercase().trim().trimEnd('.')
            if (d.isBlank() || LEGIT_ROOTS.any { d == it || d.endsWith(".$it") }) return false
            if (d.startsWith("xn--") || d.contains(".xn--")) return true
            val tld = d.substringAfterLast('.', "")
            val hasRiskyTld = tld in RISKY_TLDS
            val hasBrand = BRAND_TERMS.any { d.contains(it) }
            return hasRiskyTld && hasBrand
        }

        fun addBlockedDomains(domains: Collection<String>) {
            BLOCKED_DOMAINS.addAll(domains.map { it.lowercase().trim() })
        }

        fun start(context: Context) {
            val intent = Intent(context, CyberRakshaDnsVpnService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, CyberRakshaDnsVpnService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }

    private var vpnInterface: ParcelFileDescriptor? = null
    private val vpnScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var vpnJob: Job? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopVpn()
                stopSelf()
            }
            else -> {
                promoteToForeground()
                startVpn()
            }
        }
        return START_STICKY
    }

    private fun promoteToForeground() {
        NotificationHelper.createChannels(this)
        val notification = buildForegroundNotification()
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    FOREGROUND_NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(FOREGROUND_NOTIFICATION_ID, notification)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to promote VPN service to foreground: ${e.message}", e)
        }
    }

    private fun buildForegroundNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, CyberRakshaDnsVpnService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, NotificationHelper.CHANNEL_GENERAL)
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentTitle(com.cyberraksha.ai.core.CurrentStrings.trf("f_web_domain_shield_active_d63c59"))
            .setContentText(com.cyberraksha.ai.core.CurrentStrings.trf("f_filtering_dns_queries_against_known_phishing_and_b1bd23"))
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(openIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, com.cyberraksha.ai.core.CurrentStrings.trf("f_stop_11a755"), stopIntent)
            .build()
    }

    private fun startVpn() {
        if (isRunning) return

        try {
            val configureIntent = PendingIntent.getActivity(
                this,
                0,
                Intent(this, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE
            )

            // Configure local DNS proxy TUN interface
            val builder = Builder()
                .setSession(com.cyberraksha.ai.core.CurrentStrings.trf("f_cyber_raksha_web_shield_b88992"))
                .setConfigureIntent(configureIntent)
                // Virtual IP in local CGNAT / private range
                .addAddress("10.254.1.2", 30)
                // Direct only DNS queries to this TUN interface
                .addDnsServer("10.254.1.1")
                .addRoute("10.254.1.1", 32)
                .setMtu(1500)

            vpnInterface = builder.establish()
            if (vpnInterface == null) {
                Log.e(TAG, "Failed to establish VPN interface (user may have denied consent).")
                return
            }

            isRunning = true
            _isRunningFlow.value = true
            Log.i(TAG, "Cyber Raksha DNS Web Shield successfully established.")

            // Load persisted offline threat-intel domains immediately
            val persisted = com.cyberraksha.ai.core.ThreatListStore.getDomains(applicationContext)
            if (persisted.isNotEmpty()) {
                addBlockedDomains(persisted)
            }

            // Sync active threat intelligence domains from backend and persist offline
            vpnScope.launch {
                runCatching {
                    val prefs = AppPreferences(applicationContext)
                    val backendUrl = prefs.backendUrl.firstOrNull() ?: AppPreferences.DEFAULT_BACKEND_URL
                    val api = NetworkModule.getApiService(backendUrl)
                    val resp = api.getThreatIndicators()
                    if (resp.isSuccessful && resp.body() != null) {
                        val domains = resp.body()!!
                            .filter { it.indicatorType.equals("DOMAIN", true) || it.indicatorType.equals("URL", true) }
                            .mapNotNull {
                                runCatching {
                                    val v = it.indicatorValue.trim().lowercase()
                                    if (v.startsWith("http")) java.net.URI(v).host ?: v else v
                                }.getOrNull()
                            }
                        if (domains.isNotEmpty()) {
                            addBlockedDomains(domains)
                            com.cyberraksha.ai.core.ThreatListStore.saveDomains(applicationContext, domains)
                        }
                    }
                }
            }

            vpnJob = vpnScope.launch {
                runDnsLoop(vpnInterface!!)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error starting Cyber Raksha VPN", e)
            stopVpn()
        }
    }

    private suspend fun runDnsLoop(pfd: ParcelFileDescriptor) {
        val inputStream = FileInputStream(pfd.fileDescriptor)
        val outputStream = FileOutputStream(pfd.fileDescriptor)
        val packet = ByteBuffer.allocate(32767)

        val upstreamDns = InetAddress.getByName("1.1.1.1")
        val upstreamSocket = DatagramSocket()
        protect(upstreamSocket) // Prevent VPN from routing its own upstream DNS traffic in a loop

        while (isRunning && currentCoroutineContext().isActive) {
            try {
                packet.clear()
                val length = withContext(Dispatchers.IO) {
                    inputStream.read(packet.array())
                }

                if (length > 0) {
                    packet.limit(length)
                    // Check if IPv4 UDP packet on port 53 (DNS)
                    if (isDnsPacket(packet)) {
                        val domain = extractDomainFromDns(packet)
                        if (domain != null) {
                            val isBlocked = checkIsDomainBlocked(domain)
                            if (isBlocked) {
                                Log.w(TAG, "BLOCKED malicious domain access: $domain")
                                handleDomainBlocked(domain)
                                // Synthesize DNS sinkhole response (0.0.0.0)
                                val sinkholeResponse = buildSinkholeResponse(packet)
                                if (sinkholeResponse != null) {
                                    withContext(Dispatchers.IO) {
                                        outputStream.write(sinkholeResponse)
                                    }
                                }
                                continue
                            } else if (isSuspiciousHeuristicDomain(domain)) {
                                val strictMode = AppPreferences(applicationContext).dnsStrictBlockEnabled.firstOrNull() ?: false
                                val now = System.currentTimeMillis()
                                val prev = recentBlockedTimestamps[domain]
                                if (prev == null || now - prev > DEDUP_COOLDOWN_MS) {
                                    recentBlockedTimestamps[domain] = now
                                    NotificationHelper.showExplainableAlert(
                                        context = applicationContext,
                                        title = if (strictMode) com.cyberraksha.ai.core.CurrentStrings.trf("f_strict_mode_suspicious_domain_blocked_bc2095") else com.cyberraksha.ai.core.CurrentStrings.trf("f_suspicious_domain_warning_dc99e3"),
                                        whyFlagged = com.cyberraksha.ai.core.CurrentStrings.trf("f_domain_0_matches_punycode_or_brand_impersonation_6427e2", domain),
                                        doNotAction = com.cyberraksha.ai.core.CurrentStrings.trf("f_do_not_enter_banking_passwords_otps_or_upi_pins_172267"),
                                        severity = "HIGH",
                                        notificationId = domain.hashCode()
                                    )
                                }
                                if (strictMode) {
                                    val sinkholeResponse = buildSinkholeResponse(packet)
                                    if (sinkholeResponse != null) {
                                        withContext(Dispatchers.IO) {
                                            outputStream.write(sinkholeResponse)
                                        }
                                    }
                                    continue
                                }
                            }
                        }

                        // Benign DNS packet: forward payload to upstream DNS (1.1.1.1)
                        forwardDnsQuery(packet, upstreamSocket, upstreamDns, outputStream)
                    }
                }
            } catch (e: Exception) {
                if (isRunning) {
                    Log.d(TAG, "DNS loop packet processing notice: ${e.message}")
                }
            }
        }

        try { upstreamSocket.close() } catch (_: Exception) {}
    }

    private fun isDnsPacket(buffer: ByteBuffer): Boolean {
        if (buffer.remaining() < 28) return false
        val ipHeaderLength = (buffer.get(0).toInt() and 0x0F) * 4
        val protocol = buffer.get(9).toInt() and 0xFF
        if (protocol != 17) return false // Protocol 17 = UDP
        val destPort = buffer.getShort(ipHeaderLength + 2).toInt() and 0xFFFF
        return destPort == 53
    }

    private fun extractDomainFromDns(buffer: ByteBuffer): String? {
        return try {
            val ipHeaderLength = (buffer.get(0).toInt() and 0x0F) * 4
            val dnsOffset = ipHeaderLength + 8 // IP Header + UDP Header (8 bytes)
            if (buffer.limit() < dnsOffset + 12) return null

            var pos = dnsOffset + 12 // Skip DNS header (12 bytes) to question section
            val labels = mutableListOf<String>()

            while (pos < buffer.limit()) {
                val len = buffer.get(pos).toInt() and 0xFF
                if (len == 0) break
                if (len > 63) return null // Compression or invalid label
                pos++
                val bytes = ByteArray(len)
                for (i in 0 until len) {
                    bytes[i] = buffer.get(pos + i)
                }
                labels.add(String(bytes))
                pos += len
            }

            if (labels.isNotEmpty()) labels.joinToString(".") else null
        } catch (_: Exception) {
            null
        }
    }

    private fun checkIsDomainBlocked(domain: String): Boolean {
        val lower = domain.lowercase().trim()
        if (BLOCKED_DOMAINS.contains(lower)) return true

        // Subdomain matching
        for (blocked in BLOCKED_DOMAINS) {
            if (lower.endsWith(".$blocked")) return true
        }

        // Deceptive phishing pattern heuristic matching
        if (lower.contains("sbi") && (lower.endsWith(".xyz") || lower.endsWith(".top") || lower.endsWith(".site"))) return true
        if (lower.contains("hdfc") && (lower.endsWith(".xyz") || lower.endsWith(".top"))) return true
        if (lower.contains("digital-arrest") || lower.contains("kyc-update")) return true

        return false
    }

    private fun buildSinkholeResponse(packet: ByteBuffer): ByteArray? {
        return try {
            val ipHeaderLen = (packet.get(0).toInt() and 0x0F) * 4
            val dnsOffset = ipHeaderLen + 8
            val dnsLen = packet.limit() - dnsOffset
            if (dnsLen < 12) return null

            val dnsPayload = ByteArray(dnsLen)
            val dup = packet.duplicate()
            dup.position(dnsOffset)
            dup.get(dnsPayload)

            // Set QR=1 (Response), RA=1, RCODE=3 (NXDOMAIN) in DNS flags
            dnsPayload[2] = ((dnsPayload[2].toInt() and 0xFF) or 0x81).toByte()
            dnsPayload[3] = (((dnsPayload[3].toInt() and 0xFF) and 0xF0) or 0x83).toByte()
            // Answer RRs = 0, Authority RRs = 0, Additional RRs = 0
            dnsPayload[6] = 0; dnsPayload[7] = 0
            dnsPayload[8] = 0; dnsPayload[9] = 0
            dnsPayload[10] = 0; dnsPayload[11] = 0

            wrapIpv4UdpResponse(packet, dnsPayload)
        } catch (_: Exception) {
            null
        }
    }

    private fun wrapIpv4UdpResponse(requestPacket: ByteBuffer, dnsResponsePayload: ByteArray): ByteArray? {
        if (requestPacket.limit() < 28) return null
        val reqIpHeaderLen = (requestPacket.get(0).toInt() and 0x0F) * 4
        val ipHeaderLen = 20
        val udpHeaderLen = 8
        val totalLen = ipHeaderLen + udpHeaderLen + dnsResponsePayload.size
        val out = ByteArray(totalLen)

        // IPv4 Header (20 bytes)
        out[0] = 0x45.toByte() // Version 4, IHL 5
        out[1] = 0x00
        out[2] = ((totalLen shr 8) and 0xFF).toByte()
        out[3] = (totalLen and 0xFF).toByte()
        out[4] = requestPacket.get(4)
        out[5] = requestPacket.get(5)
        out[6] = 0x40.toByte() // Don't fragment
        out[7] = 0x00
        out[8] = 64.toByte()   // TTL
        out[9] = 17.toByte()   // UDP
        out[10] = 0; out[11] = 0

        // Swap Source IP (bytes 12..15) and Dest IP (bytes 16..19)
        for (i in 0 until 4) {
            out[12 + i] = requestPacket.get(16 + i)
            out[16 + i] = requestPacket.get(12 + i)
        }

        // IPv4 Header Checksum
        var sum = 0
        for (i in 0 until ipHeaderLen step 2) {
            val word = ((out[i].toInt() and 0xFF) shl 8) or (out[i + 1].toInt() and 0xFF)
            sum += word
        }
        while ((sum ushr 16) != 0) {
            sum = (sum and 0xFFFF) + (sum ushr 16)
        }
        val checksum = sum.inv() and 0xFFFF
        out[10] = ((checksum shr 8) and 0xFF).toByte()
        out[11] = (checksum and 0xFF).toByte()

        // UDP Header (swap src port & dst port)
        val udpLen = udpHeaderLen + dnsResponsePayload.size
        out[20] = requestPacket.get(reqIpHeaderLen + 2)
        out[21] = requestPacket.get(reqIpHeaderLen + 3)
        out[22] = requestPacket.get(reqIpHeaderLen)
        out[23] = requestPacket.get(reqIpHeaderLen + 1)
        out[24] = ((udpLen shr 8) and 0xFF).toByte()
        out[25] = (udpLen and 0xFF).toByte()
        out[26] = 0; out[27] = 0 // UDP checksum optional in IPv4

        System.arraycopy(dnsResponsePayload, 0, out, ipHeaderLen + udpHeaderLen, dnsResponsePayload.size)
        return out
    }

    private suspend fun forwardDnsQuery(
        packet: ByteBuffer,
        socket: DatagramSocket,
        upstreamDns: InetAddress,
        outputStream: FileOutputStream
    ) = withContext(Dispatchers.IO) {
        try {
            val ipHeaderLength = (packet.get(0).toInt() and 0x0F) * 4
            val dnsOffset = ipHeaderLength + 8
            val dnsLength = packet.limit() - dnsOffset
            if (dnsLength <= 0) return@withContext

            val queryBytes = ByteArray(dnsLength)
            val dup = packet.duplicate()
            dup.position(dnsOffset)
            dup.get(queryBytes)

            socket.soTimeout = 1500
            val outPacket = DatagramPacket(queryBytes, queryBytes.size, upstreamDns, 53)
            socket.send(outPacket)

            val respBuf = ByteArray(4096)
            val respPacket = DatagramPacket(respBuf, respBuf.size)
            socket.receive(respPacket)
            val dnsRespBytes = respBuf.copyOf(respPacket.length)
            val wrapped = wrapIpv4UdpResponse(packet, dnsRespBytes)
            if (wrapped != null) {
                outputStream.write(wrapped)
            }
        } catch (_: Exception) {}
    }

    private fun handleDomainBlocked(domain: String) {
        val now = System.currentTimeMillis()
        val prev = recentBlockedTimestamps[domain]
        if (prev != null && (now - prev) < DEDUP_COOLDOWN_MS) {
            return
        }
        recentBlockedTimestamps[domain] = now
        _blockedCountFlow.value = _blockedCountFlow.value + 1
        _lastBlockedDomainFlow.value = domain

        vpnScope.launch {
            val context = applicationContext
            val db = Room.databaseBuilder(
                context,
                AppDatabase::class.java,
                "cyber_raksha_db"
            ).fallbackToDestructiveMigration().build()

            val incId = db.threatIncidentDao().insertIncident(
                ThreatIncidentEntity(
                    incidentType = "WEB_DNS",
                    indicator = domain,
                    category = "PHISHING_DOMAIN",
                    severity = "CRITICAL",
                    riskScore = 96.0f,
                    description = com.cyberraksha.ai.core.CurrentStrings.trf("f_malicious_phishing_domain_blocked_at_network_lay_d96c23", domain)
                )
            )

            val guardianPhone = AppPreferences(context).guardianPhone.firstOrNull()
            NotificationHelper.showExplainableAlert(
                context = context,
                title = com.cyberraksha.ai.core.CurrentStrings.trf("f_malicious_website_blocked_f4e946"),
                whyFlagged = com.cyberraksha.ai.core.CurrentStrings.trf("f_cyber_raksha_dns_shield_sinkholed_dangerous_doma_97534c", domain),
                doNotAction = com.cyberraksha.ai.core.CurrentStrings.trf("f_do_not_re_open_this_link_or_enter_banking_otp_cr_05b1e2"),
                severity = "CRITICAL",
                notificationId = domain.hashCode(),
                guardianPhone = guardianPhone
            )

            try {
                val prefs = AppPreferences(context)
                val deviceId = prefs.deviceId.firstOrNull() ?: "android-device"
                val backendUrl = prefs.backendUrl.firstOrNull() ?: AppPreferences.DEFAULT_BACKEND_URL
                val api = NetworkModule.getApiService(backendUrl)

                api.reportSecurityEvent(
                    SecurityEventApiRequest(
                        eventType = "MALICIOUS_DOMAIN_BLOCKED",
                        severity = "CRITICAL",
                        sourceComponent = "ANDROID_DNS_VPN",
                        deviceId = deviceId,
                        threatIndicator = domain,
                        riskScore = 96.0f,
                        detectionReason = com.cyberraksha.ai.core.CurrentStrings.trf("f_phishing_domain_blocked_via_cyber_raksha_dns_net_34ca3d"),
                        description = com.cyberraksha.ai.core.CurrentStrings.trf("f_blocked_connection_to_0_0e8782", domain)
                    )
                )
                db.threatIncidentDao().markAsSynced(listOf(incId))
            } catch (_: Exception) {}

            db.close()
        }
    }

    private fun stopVpn() {
        isRunning = false
        _isRunningFlow.value = false
        vpnJob?.cancel()
        vpnJob = null
        try {
            vpnInterface?.close()
        } catch (_: Exception) {}
        vpnInterface = null
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        } catch (_: Exception) {}
        Log.i(TAG, "Cyber Raksha DNS Web Shield stopped.")
    }

    override fun onDestroy() {
        super.onDestroy()
        stopVpn()
    }
}

