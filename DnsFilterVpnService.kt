package com.example.vpn

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.MainActivity
import com.example.R
import com.example.SaveYourselfApp
import com.example.data.local.DomainRuleEntity
import com.example.data.local.EventCategory
import com.example.data.local.EventSeverity
import com.example.dns.DnsProviders
import com.example.notifications.NotificationHelper
import com.example.streak.StreakDateCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.util.concurrent.atomic.AtomicBoolean

data class VpnDnsRuntimeState(
    val isRunning: Boolean = false,
    val upstreamIp: String = "1.1.1.3",
    val upstreamName: String = "Cloudflare Families",
    val queriesToday: Int = 0,
    val blockedToday: Int = 0,
    val lastBlockedDomain: String? = null,
    val lastError: String? = null
)

/**
 * Lightweight, user-consented DNS-only Android VpnService.
 * Routes ONLY the virtual DNS IP (10.89.0.1/32) through the TUN interface so regular app
 * traffic is never intercepted, slowed down, or logged.
 */
class DnsFilterVpnService : VpnService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var vpnInterface: ParcelFileDescriptor? = null
    private var packetLoopJob: Job? = null
    private var rulesJob: Job? = null
    private val running = AtomicBoolean(false)

    @Volatile
    private var cachedRules: List<DomainRuleEntity> = emptyList()

    @Volatile
    private var upstreamIp: String = "1.1.1.3"

    @Volatile
    private var upstreamName: String = "Cloudflare Families"

    @Volatile
    private var activeEpochDay: Long = StreakDateCalculator.todayEpochDay()

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopVpnInternal(userInitiated = true)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START, null -> {
                startVpnInternal()
                return START_STICKY
            }
        }
        return START_NOT_STICKY
    }

    private fun startVpnInternal() {
        if (running.get()) return
        val app = application as SaveYourselfApp
        val settingsRepo = app.container.settingsRepository
        val ruleRepo = app.container.domainRuleRepository
        val eventRepo = app.container.appEventRepository

        NotificationHelper.ensureChannels(this)
        val notification = buildForegroundNotification("Starting DNS-only protection...")
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)

        running.set(true)

        rulesJob?.cancel()
        rulesJob = serviceScope.launch {
            ruleRepo.rules.collect { rules ->
                cachedRules = rules
            }
        }

        packetLoopJob?.cancel()
        packetLoopJob = serviceScope.launch {
            try {
                val settings = settingsRepo.settings.first()
                val provider = DnsProviders.resolveProvider(
                    settings.selectedProviderId,
                    settings.customDnsHostname
                )
                upstreamIp = DnsPacketParser.upstreamIpForProvider(provider.id)
                upstreamName = provider.name

                val today = StreakDateCalculator.todayEpochDay()
                activeEpochDay = today
                val initialBlocked = if (settings.vpnCounterEpochDay == today) settings.vpnBlockedToday else 0
                val initialTotal = if (settings.vpnCounterEpochDay == today) settings.vpnQueriesToday else 0

                val pfd = Builder()
                    .setSession("Save Yourself DNS Shield")
                    .addAddress(VPN_CLIENT_IP, 32)
                    .addDnsServer(VPN_VIRTUAL_DNS_IP)
                    // Route ONLY the virtual DNS address so unrelated traffic bypasses the TUN
                    .addRoute(VPN_VIRTUAL_DNS_IP, 32)
                    .setMtu(1500)
                    .setBlocking(true)
                    .establish()

                if (pfd == null) {
                    handleStartFailure("VPN interface could not be established. Please grant VPN consent again.")
                    return@launch
                }

                vpnInterface = pfd
                settingsRepo.setVpnDnsActiveIntent(true)
                settingsRepo.updateVpnDailyCounters(today, initialBlocked, initialTotal)
                _runtimeState.value = VpnDnsRuntimeState(
                    isRunning = true,
                    upstreamIp = upstreamIp,
                    upstreamName = upstreamName,
                    queriesToday = initialTotal,
                    blockedToday = initialBlocked,
                    lastBlockedDomain = null,
                    lastError = null
                )
                updateNotification("Protecting DNS via $upstreamName ($upstreamIp)")
                eventRepo.logEvent(
                    EventCategory.PROTECTION,
                    EventSeverity.INFO,
                    "Local DNS VPN active",
                    "DNS-only filtering started with upstream $upstreamName ($upstreamIp)."
                )

                val input = FileInputStream(pfd.fileDescriptor)
                val output = FileOutputStream(pfd.fileDescriptor)
                val buffer = ByteArray(32767)
                var queries = initialTotal
                var blocked = initialBlocked
                var sincePersist = 0
                val upstreamAddress = InetAddress.getByName(upstreamIp)

                while (isActive && running.get()) {
                    val length = try {
                        input.read(buffer)
                    } catch (e: Exception) {
                        if (running.get()) Log.w(TAG, "TUN read ended: ${e.message}")
                        break
                    }
                    if (length <= 0) continue

                    val query = DnsPacketParser.parseIpv4UdpDnsQuery(buffer, length) ?: continue

                    val currentDay = StreakDateCalculator.todayEpochDay()
                    if (currentDay != activeEpochDay) {
                        activeEpochDay = currentDay
                        queries = 0
                        blocked = 0
                    }

                    queries++
                    val shouldBlock = DnsPacketParser.shouldBlockDomain(query.domain, cachedRules)

                    val responsePacket = if (shouldBlock) {
                        blocked++
                        val blockedDns = DnsPacketParser.buildBlockedDnsPayload(query)
                        _runtimeState.update {
                            it.copy(
                                queriesToday = queries,
                                blockedToday = blocked,
                                lastBlockedDomain = query.domain
                            )
                        }
                        DnsPacketParser.wrapDnsResponsePacket(query, blockedDns)
                    } else {
                        val upstreamReply = forwardDnsQuery(query.dnsPayload, upstreamAddress)
                        _runtimeState.update {
                            it.copy(queriesToday = queries, blockedToday = blocked)
                        }
                        upstreamReply?.let { DnsPacketParser.wrapDnsResponsePacket(query, it) }
                    }

                    if (responsePacket != null) {
                        try {
                            output.write(responsePacket)
                        } catch (e: Exception) {
                            Log.w(TAG, "TUN write failed: ${e.message}")
                        }
                    }

                    sincePersist++
                    if (sincePersist >= 5 || shouldBlock) {
                        sincePersist = 0
                        settingsRepo.updateVpnDailyCounters(activeEpochDay, blocked, queries)
                    }
                }

                settingsRepo.updateVpnDailyCounters(activeEpochDay, blocked, queries)
            } catch (e: Exception) {
                Log.e(TAG, "DNS VPN loop failed", e)
                handleStartFailure(e.message ?: "Local DNS VPN stopped unexpectedly.")
            } finally {
                cleanupInterface()
            }
        }
    }

    private fun forwardDnsQuery(dnsPayload: ByteArray, upstreamAddress: InetAddress): ByteArray? {
        return try {
            DatagramSocket().use { socket ->
                if (!protect(socket)) {
                    Log.w(TAG, "Failed to protect upstream DNS socket")
                    return null
                }
                socket.soTimeout = 2500
                val sendPacket = DatagramPacket(dnsPayload, dnsPayload.size, upstreamAddress, 53)
                socket.send(sendPacket)

                val recvBuf = ByteArray(2048)
                val recvPacket = DatagramPacket(recvBuf, recvBuf.size)
                socket.receive(recvPacket)
                recvBuf.copyOfRange(0, recvPacket.length)
            }
        } catch (e: Exception) {
            Log.d(TAG, "Upstream DNS forward timeout/error: ${e.message}")
            null
        }
    }

    private suspend fun handleStartFailure(message: String) {
        _runtimeState.update { it.copy(isRunning = false, lastError = message) }
        val app = application as? SaveYourselfApp
        app?.container?.settingsRepository?.setVpnDnsActiveIntent(false)
        stopVpnInternal(userInitiated = false)
        stopSelf()
    }

    private fun stopVpnInternal(userInitiated: Boolean) {
        running.set(false)
        packetLoopJob?.cancel()
        rulesJob?.cancel()
        cleanupInterface()
        _runtimeState.update { it.copy(isRunning = false) }
        val app = application as? SaveYourselfApp
        if (userInitiated && app != null) {
            CoroutineScope(Dispatchers.IO).launch {
                app.container.settingsRepository.setVpnDnsActiveIntent(false)
                app.container.appEventRepository.logEvent(
                    EventCategory.PROTECTION,
                    EventSeverity.WARN,
                    "Local DNS VPN stopped",
                    "DNS-only filtering was turned off by user."
                )
            }
        }
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
    }

    private fun cleanupInterface() {
        runCatching { vpnInterface?.close() }
        vpnInterface = null
    }

    override fun onRevoke() {
        val app = application as? SaveYourselfApp
        _runtimeState.update {
            it.copy(isRunning = false, lastError = "VPN permission was revoked in Android Settings.")
        }
        if (app != null) {
            CoroutineScope(Dispatchers.IO).launch {
                app.container.settingsRepository.setVpnDnsActiveIntent(false)
                app.container.appEventRepository.logEvent(
                    EventCategory.TAMPER,
                    EventSeverity.ALERT,
                    "Local DNS VPN disconnected",
                    "Android revoked or replaced the Save Yourself VPN connection."
                )
            }
        }
        stopVpnInternal(userInitiated = false)
        super.onRevoke()
    }

    override fun onDestroy() {
        stopVpnInternal(userInitiated = false)
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun updateNotification(contentText: String) {
        runCatching {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? android.app.NotificationManager
            manager?.notify(NOTIFICATION_ID, buildForegroundNotification(contentText))
        }
    }

    private fun buildForegroundNotification(contentText: String) =
        NotificationCompat.Builder(this, NotificationHelper.CHANNEL_VPN)
            .setSmallIcon(R.drawable.ic_shield_notification)
            .setContentTitle("Save Yourself • Local DNS Shield")
            .setContentText(contentText)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(
                PendingIntent.getActivity(
                    this,
                    NOTIFICATION_ID,
                    Intent(this, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            .addAction(
                0,
                "Stop",
                PendingIntent.getService(
                    this,
                    NOTIFICATION_ID + 1,
                    Intent(this, DnsFilterVpnService::class.java).setAction(ACTION_STOP),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            .build()

    companion object {
        private const val TAG = "DnsFilterVpnService"
        private const val NOTIFICATION_ID = 4901
        const val ACTION_START = "com.saveyourself.protection.action.START_DNS_VPN"
        const val ACTION_STOP = "com.saveyourself.protection.action.STOP_DNS_VPN"
        const val VPN_CLIENT_IP = "10.89.0.2"
        const val VPN_VIRTUAL_DNS_IP = "10.89.0.1"

        private val _runtimeState = MutableStateFlow(VpnDnsRuntimeState())
        val runtimeState: StateFlow<VpnDnsRuntimeState> = _runtimeState.asStateFlow()

        fun start(context: Context) {
            val intent = Intent(context, DnsFilterVpnService::class.java).setAction(ACTION_START)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, DnsFilterVpnService::class.java).setAction(ACTION_STOP)
            context.startService(intent)
        }
    }
}
