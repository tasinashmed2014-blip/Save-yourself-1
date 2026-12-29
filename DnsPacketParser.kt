package com.example.vpn

import com.example.data.local.DomainRuleEntity
import com.example.data.local.RuleType

data class ParsedDnsQuery(
    val transactionId: Int,
    val domain: String,
    val qType: Int,
    val ipHeaderLength: Int,
    val srcIp: ByteArray,
    val dstIp: ByteArray,
    val srcPort: Int,
    val dstPort: Int,
    val dnsPayload: ByteArray
)

/**
 * Pure Kotlin IPv4/UDP/DNS packet parser and response builder for the DNS-only VpnService.
 * Free of Android framework dependencies so every packet edge case is unit-testable.
 */
object DnsPacketParser {
    private const val IPV4_VERSION = 4
    private const val PROTOCOL_UDP = 17
    private const val UDP_HEADER_SIZE = 8
    private const val DNS_HEADER_SIZE = 12
    private const val DNS_PORT = 53
    private const val QTYPE_A = 1

    fun upstreamIpForProvider(providerId: String): String = when (providerId) {
        "cloudflare_family" -> "1.1.1.3"
        "cleanbrowsing_family" -> "185.228.168.168"
        "adguard_family" -> "94.140.14.15"
        "quad9_security" -> "9.9.9.9"
        else -> "1.1.1.3"
    }

    fun normalizeDomain(raw: String): String =
        raw.trim().lowercase().trimEnd('.')

    /**
     * Evaluates local Room rules first:
     * - Approved ALLOW rules take priority over BLOCK rules (exact or subdomain match).
     * - Unapproved ALLOW requests do not bypass BLOCK rules.
     */
    fun shouldBlockDomain(domain: String, rules: List<DomainRuleEntity>): Boolean {
        val target = normalizeDomain(domain)
        if (target.isBlank()) return false

        val approvedAllows = rules.filter {
            it.type == RuleType.ALLOW.name && it.isApproved
        }
        if (approvedAllows.any { matchesDomain(target, it.domain) }) {
            return false
        }

        val blocks = rules.filter { it.type == RuleType.BLOCK.name }
        return blocks.any { matchesDomain(target, it.domain) }
    }

    private fun matchesDomain(target: String, rawRule: String): Boolean {
        val rule = normalizeDomain(rawRule)
        if (rule.isBlank()) return false
        return target == rule || target.endsWith(".$rule")
    }

    fun parseIpv4UdpDnsQuery(packet: ByteArray, length: Int = packet.size): ParsedDnsQuery? {
        if (length < 20 + UDP_HEADER_SIZE + DNS_HEADER_SIZE) return null
        val versionAndIhl = packet[0].toInt() and 0xFF
        val version = versionAndIhl ushr 4
        if (version != IPV4_VERSION) return null

        val ipHeaderLen = (versionAndIhl and 0x0F) * 4
        if (ipHeaderLen < 20 || length < ipHeaderLen + UDP_HEADER_SIZE + DNS_HEADER_SIZE) return null

        val protocol = packet[9].toInt() and 0xFF
        if (protocol != PROTOCOL_UDP) return null

        val srcPort = readUInt16(packet, ipHeaderLen)
        val dstPort = readUInt16(packet, ipHeaderLen + 2)
        if (dstPort != DNS_PORT) return null

        val udpLength = readUInt16(packet, ipHeaderLen + 4)
        if (udpLength < UDP_HEADER_SIZE + DNS_HEADER_SIZE) return null

        val dnsOffset = ipHeaderLen + UDP_HEADER_SIZE
        val availableDnsLen = minOf(length - dnsOffset, udpLength - UDP_HEADER_SIZE)
        if (availableDnsLen < DNS_HEADER_SIZE) return null

        val flags = readUInt16(packet, dnsOffset + 2)
        val isResponse = (flags and 0x8000) != 0
        if (isResponse) return null

        val qdCount = readUInt16(packet, dnsOffset + 4)
        if (qdCount < 1) return null

        val parsedQuestion = parseQuestion(packet, dnsOffset, dnsOffset + availableDnsLen) ?: return null
        val txId = readUInt16(packet, dnsOffset)
        val srcIp = packet.copyOfRange(12, 16)
        val dstIp = packet.copyOfRange(16, 20)
        val dnsPayload = packet.copyOfRange(dnsOffset, dnsOffset + availableDnsLen)

        return ParsedDnsQuery(
            transactionId = txId,
            domain = parsedQuestion.first,
            qType = parsedQuestion.second,
            ipHeaderLength = ipHeaderLen,
            srcIp = srcIp,
            dstIp = dstIp,
            srcPort = srcPort,
            dstPort = dstPort,
            dnsPayload = dnsPayload
        )
    }

    /**
     * Builds a blocked DNS answer payload:
     * - For IPv4 A queries: NOERROR with answer 0.0.0.0 (TTL 60s).
     * - For other query types (e.g. AAAA): NXDOMAIN (RCODE=3).
     */
    fun buildBlockedDnsPayload(query: ParsedDnsQuery): ByteArray {
        val req = query.dnsPayload
        val questionEnd = findQuestionEnd(req, DNS_HEADER_SIZE) ?: req.size
        val querySection = req.copyOfRange(0, questionEnd)

        return if (query.qType == QTYPE_A) {
            val answer = byteArrayOf(
                0xC0.toByte(), 0x0C, // Pointer to QNAME at offset 12
                0x00, 0x01,          // TYPE A
                0x00, 0x01,          // CLASS IN
                0x00, 0x00, 0x00, 0x3C, // TTL 60 seconds
                0x00, 0x04,          // RDLENGTH 4
                0x00, 0x00, 0x00, 0x00  // 0.0.0.0
            )
            val response = querySection + answer
            // QR=1, copy RD, RA=1, RCODE=0
            val rd = req[2].toInt() and 0x01
            response[2] = (0x80 or rd).toByte()
            response[3] = 0x80.toByte()
            writeUInt16(response, 4, 1) // QDCOUNT
            writeUInt16(response, 6, 1) // ANCOUNT
            writeUInt16(response, 8, 0) // NSCOUNT
            writeUInt16(response, 10, 0) // ARCOUNT
            response
        } else {
            val response = querySection.copyOf()
            val rd = req[2].toInt() and 0x01
            response[2] = (0x80 or rd).toByte()
            response[3] = 0x83.toByte() // RA=1, RCODE=3 (NXDOMAIN)
            writeUInt16(response, 4, 1)
            writeUInt16(response, 6, 0)
            writeUInt16(response, 8, 0)
            writeUInt16(response, 10, 0)
            response
        }
    }

    /**
     * Wraps a raw DNS response payload in an IPv4 + UDP packet addressed back to the querying app.
     */
    fun wrapDnsResponsePacket(query: ParsedDnsQuery, dnsResponse: ByteArray): ByteArray {
        val ipHeaderLen = 20
        val udpLen = UDP_HEADER_SIZE + dnsResponse.size
        val totalLen = ipHeaderLen + udpLen
        val out = ByteArray(totalLen)

        // IPv4 header
        out[0] = 0x45 // Version 4, IHL 5 (20 bytes)
        out[1] = 0x00
        writeUInt16(out, 2, totalLen)
        writeUInt16(out, 4, query.transactionId and 0xFFFF)
        out[6] = 0x00
        out[7] = 0x00
        out[8] = 64 // TTL
        out[9] = PROTOCOL_UDP.toByte()
        // Swap dst -> src and src -> dst
        System.arraycopy(query.dstIp, 0, out, 12, 4)
        System.arraycopy(query.srcIp, 0, out, 16, 4)
        writeUInt16(out, 10, computeIpv4Checksum(out, ipHeaderLen))

        // UDP header
        writeUInt16(out, ipHeaderLen, query.dstPort)
        writeUInt16(out, ipHeaderLen + 2, query.srcPort)
        writeUInt16(out, ipHeaderLen + 4, udpLen)
        writeUInt16(out, ipHeaderLen + 6, 0) // Optional checksum (0 valid for IPv4 UDP)

        System.arraycopy(dnsResponse, 0, out, ipHeaderLen + UDP_HEADER_SIZE, dnsResponse.size)
        return out
    }

    private fun parseQuestion(packet: ByteArray, dnsOffset: Int, endOffset: Int): Pair<String, Int>? {
        val labels = mutableListOf<String>()
        var idx = dnsOffset + DNS_HEADER_SIZE
        var guard = 0
        while (idx < endOffset && guard++ < 128) {
            val len = packet[idx].toInt() and 0xFF
            if (len == 0) {
                idx++
                break
            }
            // Do not follow pointers in question section
            if ((len and 0xC0) != 0) return null
            idx++
            if (idx + len > endOffset) return null
            labels.add(String(packet, idx, len, Charsets.US_ASCII).lowercase())
            idx += len
        }
        if (labels.isEmpty() || idx + 4 > endOffset) return null
        val qType = readUInt16(packet, idx)
        return labels.joinToString(".") to qType
    }

    private fun findQuestionEnd(dnsPayload: ByteArray, start: Int): Int? {
        var idx = start
        var guard = 0
        while (idx < dnsPayload.size && guard++ < 128) {
            val len = dnsPayload[idx].toInt() and 0xFF
            if (len == 0) {
                idx++
                return if (idx + 4 <= dnsPayload.size) idx + 4 else null
            }
            if ((len and 0xC0) != 0) {
                return if (idx + 6 <= dnsPayload.size) idx + 6 else null
            }
            idx += 1 + len
        }
        return null
    }

    internal fun computeIpv4Checksum(header: ByteArray, length: Int): Int {
        var sum = 0
        var i = 0
        while (i < length) {
            if (i != 10) {
                sum += readUInt16(header, i)
            }
            i += 2
        }
        while ((sum ushr 16) != 0) {
            sum = (sum and 0xFFFF) + (sum ushr 16)
        }
        return sum.inv() and 0xFFFF
    }

    private fun readUInt16(data: ByteArray, offset: Int): Int =
        ((data[offset].toInt() and 0xFF) shl 8) or (data[offset + 1].toInt() and 0xFF)

    private fun writeUInt16(data: ByteArray, offset: Int, value: Int) {
        data[offset] = ((value ushr 8) and 0xFF).toByte()
        data[offset + 1] = (value and 0xFF).toByte()
    }
}
