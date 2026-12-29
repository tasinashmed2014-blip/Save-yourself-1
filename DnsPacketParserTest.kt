package com.example

import com.example.data.local.DomainRuleEntity
import com.example.data.local.RuleType
import com.example.vpn.DnsPacketParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DnsPacketParserTest {

    private fun buildSampleIpv4UdpDnsQuery(domain: String, qType: Int = 1): ByteArray {
        val labels = domain.split(".")
        val qNameBytes = mutableListOf<Byte>()
        labels.forEach { label ->
            qNameBytes.add(label.length.toByte())
            label.toByteArray(Charsets.US_ASCII).forEach { qNameBytes.add(it) }
        }
        qNameBytes.add(0)

        val dnsLen = 12 + qNameBytes.size + 4
        val udpLen = 8 + dnsLen
        val totalLen = 20 + udpLen
        val packet = ByteArray(totalLen)

        // IPv4 header
        packet[0] = 0x45
        packet[2] = ((totalLen ushr 8) and 0xFF).toByte()
        packet[3] = (totalLen and 0xFF).toByte()
        packet[8] = 64
        packet[9] = 17 // UDP
        // src IP 10.89.0.2
        packet[12] = 10; packet[13] = 89; packet[14] = 0; packet[15] = 2
        // dst IP 10.89.0.1
        packet[16] = 10; packet[17] = 89; packet[18] = 0; packet[19] = 1

        // UDP header (src 53000 -> dst 53)
        packet[20] = (53000 ushr 8).toByte()
        packet[21] = (53000 and 0xFF).toByte()
        packet[22] = 0
        packet[23] = 53
        packet[24] = ((udpLen ushr 8) and 0xFF).toByte()
        packet[25] = (udpLen and 0xFF).toByte()

        // DNS header
        val dns = 28
        packet[dns] = 0x12; packet[dns + 1] = 0x34 // TX ID
        packet[dns + 2] = 0x01; packet[dns + 3] = 0x00 // RD=1
        packet[dns + 4] = 0x00; packet[dns + 5] = 0x01 // QDCOUNT=1

        var pos = dns + 12
        qNameBytes.forEach { packet[pos++] = it }
        packet[pos++] = ((qType ushr 8) and 0xFF).toByte()
        packet[pos++] = (qType and 0xFF).toByte()
        packet[pos++] = 0x00; packet[pos] = 0x01 // QCLASS IN

        return packet
    }

    @Test
    fun parseAndBuildBlockedAResponse_returnsZeroIp() {
        val raw = buildSampleIpv4UdpDnsQuery("sub.blocked-site.example", qType = 1)
        val parsed = DnsPacketParser.parseIpv4UdpDnsQuery(raw)
        assertNotNull(parsed)
        assertEquals("sub.blocked-site.example", parsed!!.domain)
        assertEquals(0x1234, parsed.transactionId)
        assertEquals(1, parsed.qType)

        val blockedDns = DnsPacketParser.buildBlockedDnsPayload(parsed)
        assertEquals(0x81, blockedDns[2].toInt() and 0xFF) // QR=1, RD=1
        assertEquals(0x80, blockedDns[3].toInt() and 0xFF) // RA=1, NOERROR
        assertEquals(1, blockedDns[7].toInt() and 0xFF) // ANCOUNT=1
        // Last 4 bytes are 0.0.0.0
        assertEquals(0, blockedDns[blockedDns.size - 1].toInt())
        assertEquals(0, blockedDns[blockedDns.size - 4].toInt())

        val wrapped = DnsPacketParser.wrapDnsResponsePacket(parsed, blockedDns)
        // Src and dst IPs swapped
        assertEquals(10, wrapped[12].toInt() and 0xFF)
        assertEquals(1, wrapped[15].toInt() and 0xFF)
        assertEquals(10, wrapped[16].toInt() and 0xFF)
        assertEquals(2, wrapped[19].toInt() and 0xFF)
    }

    @Test
    fun buildBlockedAAAAResponse_returnsNxDomain() {
        val raw = buildSampleIpv4UdpDnsQuery("blocked.example", qType = 28)
        val parsed = DnsPacketParser.parseIpv4UdpDnsQuery(raw)!!
        val blockedDns = DnsPacketParser.buildBlockedDnsPayload(parsed)
        assertEquals(0x83, blockedDns[3].toInt() and 0xFF) // RA=1, NXDOMAIN (3)
        assertEquals(0, blockedDns[7].toInt() and 0xFF) // ANCOUNT=0
    }

    @Test
    fun shouldBlockDomain_respectsApprovedAllowAndRejectsUnapprovedAllow() {
        val rules = listOf(
            DomainRuleEntity(domain = "example.com", type = RuleType.BLOCK.name, isApproved = true),
            DomainRuleEntity(domain = "safe.example.com", type = RuleType.ALLOW.name, isApproved = true),
            DomainRuleEntity(domain = "pending.example.com", type = RuleType.ALLOW.name, isApproved = false)
        )

        assertTrue(DnsPacketParser.shouldBlockDomain("example.com", rules))
        assertTrue(DnsPacketParser.shouldBlockDomain("www.example.com", rules))
        assertFalse(DnsPacketParser.shouldBlockDomain("safe.example.com", rules))
        assertFalse(DnsPacketParser.shouldBlockDomain("docs.safe.example.com", rules))
        assertTrue(DnsPacketParser.shouldBlockDomain("pending.example.com", rules))
        assertFalse(DnsPacketParser.shouldBlockDomain("wikipedia.org", rules))
    }

    @Test
    fun upstreamIpForProvider_mapsExpectedFamilySafeResolvers() {
        assertEquals("1.1.1.3", DnsPacketParser.upstreamIpForProvider("cloudflare_family"))
        assertEquals("185.228.168.168", DnsPacketParser.upstreamIpForProvider("cleanbrowsing_family"))
        assertEquals("94.140.14.15", DnsPacketParser.upstreamIpForProvider("adguard_family"))
        assertEquals("9.9.9.9", DnsPacketParser.upstreamIpForProvider("quad9_security"))
    }
}
