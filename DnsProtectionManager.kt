package com.example.dns

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

enum class ProtectionVerificationStatus {
    VERIFIED_MATCH,
    ACTIVE_DIFFERENT_HOST,
    ACTIVE_OPPORTUNISTIC,
    NOT_ACTIVE,
    OFFLINE,
    DNS_UNREACHABLE,
    INVALID_CONFIG,
    UNKNOWN_LEGACY_API
}

data class DnsCheckResult(
    val status: ProtectionVerificationStatus,
    val isConnected: Boolean,
    val transportLabel: String,
    val systemPrivateDnsActive: Boolean,
    val systemPrivateDnsServerName: String?,
    val expectedHostname: String,
    val resolverReachable: Boolean,
    val latencyMs: Long?,
    val headline: String,
    val detail: String,
    val checkedAtMs: Long = System.currentTimeMillis()
)

/**
 * Performs genuine Android connectivity inspection, public LinkProperties Private DNS
 * verification (API 28+), and real TLS port-853 reachability check to the configured
 * DNS-over-TLS resolver. Never simulates or fakes protection status.
 */
class DnsProtectionManager(private val context: Context) {

    fun inspectSystemPrivateDns(): Triple<Boolean, Boolean, Pair<String?, String>> {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return Triple(false, false, null to "Unknown")
        val network = cm.activeNetwork ?: return Triple(false, false, null to "Offline")
        val caps = cm.getNetworkCapabilities(network)
        val isOnline = caps != null && (
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ||
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN))
            )
        val transport = when {
            caps == null -> "Offline"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile Data"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
            else -> "Connected"
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val linkProps = cm.getLinkProperties(network)
            val active = linkProps?.isPrivateDnsActive ?: false
            val serverName = linkProps?.privateDnsServerName
            return Triple(isOnline, active, serverName to transport)
        }
        return Triple(isOnline, false, null to transport)
    }

    suspend fun verifyProtection(expectedHostname: String): DnsCheckResult =
        withContext(Dispatchers.IO) {
            val validation = DnsValidator.validateDotHostname(expectedHostname)
            if (validation is DomainValidationResult.Invalid) {
                return@withContext DnsCheckResult(
                    status = ProtectionVerificationStatus.INVALID_CONFIG,
                    isConnected = false,
                    transportLabel = "—",
                    systemPrivateDnsActive = false,
                    systemPrivateDnsServerName = null,
                    expectedHostname = expectedHostname,
                    resolverReachable = false,
                    latencyMs = null,
                    headline = "Invalid DNS Configuration",
                    detail = validation.reason
                )
            }
            val normalizedHost = (validation as DomainValidationResult.Valid).normalized
            val (isOnline, systemPrivateDnsActive, serverAndTransport) = inspectSystemPrivateDns()
            val systemServerName = serverAndTransport.first
            val transport = serverAndTransport.second

            if (!isOnline) {
                return@withContext DnsCheckResult(
                    status = ProtectionVerificationStatus.OFFLINE,
                    isConnected = false,
                    transportLabel = "Offline",
                    systemPrivateDnsActive = systemPrivateDnsActive,
                    systemPrivateDnsServerName = systemServerName,
                    expectedHostname = normalizedHost,
                    resolverReachable = false,
                    latencyMs = null,
                    headline = "No Internet Connection",
                    detail = "Reconnect to Wi-Fi or mobile data, then run the verification check again."
                )
            }

            // Real DNS-over-TLS handshake check on TCP port 853
            val reachability = probeDotEndpoint(normalizedHost)
            val reachable = reachability.first
            val latencyMs = reachability.second

            if (!reachable) {
                return@withContext DnsCheckResult(
                    status = ProtectionVerificationStatus.DNS_UNREACHABLE,
                    isConnected = true,
                    transportLabel = transport,
                    systemPrivateDnsActive = systemPrivateDnsActive,
                    systemPrivateDnsServerName = systemServerName,
                    expectedHostname = normalizedHost,
                    resolverReachable = false,
                    latencyMs = null,
                    headline = "DNS Resolver Unreachable",
                    detail = "Could not complete a TLS connection to $normalizedHost:853. Your network may block port 853 or the hostname may be unavailable."
                )
            }

            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
                return@withContext DnsCheckResult(
                    status = ProtectionVerificationStatus.UNKNOWN_LEGACY_API,
                    isConnected = true,
                    transportLabel = transport,
                    systemPrivateDnsActive = false,
                    systemPrivateDnsServerName = null,
                    expectedHostname = normalizedHost,
                    resolverReachable = true,
                    latencyMs = latencyMs,
                    headline = "Resolver Reachable (Android 8 or older)",
                    detail = "Android Private DNS settings inspection requires Android 9 (API 28) or higher. The resolver $normalizedHost responded in ${latencyMs}ms."
                )
            }

            when {
                systemPrivateDnsActive && systemServerName.equals(normalizedHost, ignoreCase = true) -> {
                    DnsCheckResult(
                        status = ProtectionVerificationStatus.VERIFIED_MATCH,
                        isConnected = true,
                        transportLabel = transport,
                        systemPrivateDnsActive = true,
                        systemPrivateDnsServerName = systemServerName,
                        expectedHostname = normalizedHost,
                        resolverReachable = true,
                        latencyMs = latencyMs,
                        headline = "Verified Active",
                        detail = "Android Private DNS is active and matches $normalizedHost (${latencyMs}ms TLS handshake)."
                    )
                }

                systemPrivateDnsActive && !systemServerName.isNullOrBlank() -> {
                    DnsCheckResult(
                        status = ProtectionVerificationStatus.ACTIVE_DIFFERENT_HOST,
                        isConnected = true,
                        transportLabel = transport,
                        systemPrivateDnsActive = true,
                        systemPrivateDnsServerName = systemServerName,
                        expectedHostname = normalizedHost,
                        resolverReachable = true,
                        latencyMs = latencyMs,
                        headline = "Different DNS Host Active",
                        detail = "Android Private DNS is set to '$systemServerName' instead of '$normalizedHost'. Update system settings if you intended to use $normalizedHost."
                    )
                }

                systemPrivateDnsActive -> {
                    DnsCheckResult(
                        status = ProtectionVerificationStatus.ACTIVE_OPPORTUNISTIC,
                        isConnected = true,
                        transportLabel = transport,
                        systemPrivateDnsActive = true,
                        systemPrivateDnsServerName = null,
                        expectedHostname = normalizedHost,
                        resolverReachable = true,
                        latencyMs = latencyMs,
                        headline = "Automatic Private DNS Mode",
                        detail = "Android Private DNS is set to Automatic, not a family-safe hostname. Select 'Private DNS provider hostname' and enter $normalizedHost."
                    )
                }

                else -> {
                    DnsCheckResult(
                        status = ProtectionVerificationStatus.NOT_ACTIVE,
                        isConnected = true,
                        transportLabel = transport,
                        systemPrivateDnsActive = false,
                        systemPrivateDnsServerName = null,
                        expectedHostname = normalizedHost,
                        resolverReachable = true,
                        latencyMs = latencyMs,
                        headline = "Private DNS Not Active",
                        detail = "$normalizedHost is reachable (${latencyMs}ms), but Android Private DNS is currently Off or unverified on this network."
                    )
                }
            }
        }

    private fun probeDotEndpoint(hostname: String, timeoutMs: Int = 4500): Pair<Boolean, Long?> {
        val start = System.currentTimeMillis()
        var socket: SSLSocket? = null
        return try {
            val factory = SSLSocketFactory.getDefault() as SSLSocketFactory
            socket = factory.createSocket() as SSLSocket
            socket.connect(InetSocketAddress(hostname, 853), timeoutMs)
            socket.soTimeout = timeoutMs
            socket.startHandshake()
            val elapsed = (System.currentTimeMillis() - start).coerceAtLeast(1L)
            true to elapsed
        } catch (_: Exception) {
            false to null
        } finally {
            runCatching { socket?.close() }
        }
    }
}
