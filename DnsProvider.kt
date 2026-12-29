package com.example.dns

data class DnsProvider(
    val id: String,
    val name: String,
    val hostname: String,
    val description: String,
    val blocksAdultContent: Boolean,
    val blocksMalwarePhishing: Boolean,
    val recommended: Boolean = false
)

object DnsProviders {
    val CLOUDFLARE_FAMILY = DnsProvider(
        id = "cloudflare_family",
        name = "Cloudflare Families",
        hostname = "family.cloudflare-dns.com",
        description = "Recommended default resolver blocking known malware, phishing, and adult domains using fast DNS-over-TLS.",
        blocksAdultContent = true,
        blocksMalwarePhishing = true,
        recommended = true
    )

    val CLEANBROWSING_FAMILY = DnsProvider(
        id = "cleanbrowsing_family",
        name = "CleanBrowsing Family",
        hostname = "family-filter-dns.cleanbrowsing.org",
        description = "Strict family-safe filter blocking adult domains, proxies, and malicious hosts.",
        blocksAdultContent = true,
        blocksMalwarePhishing = true
    )

    val ADGUARD_FAMILY = DnsProvider(
        id = "adguard_family",
        name = "AdGuard Family",
        hostname = "family.adguard-dns.com",
        description = "Blocks adult content, ads, trackers, and phishing domains over encrypted DNS.",
        blocksAdultContent = true,
        blocksMalwarePhishing = true
    )

    val QUAD9_SECURITY = DnsProvider(
        id = "quad9_security",
        name = "Quad9 Security",
        hostname = "dns.quad9.net",
        description = "Threat-intelligence resolver for malware and phishing protection (does not filter adult domains by default).",
        blocksAdultContent = false,
        blocksMalwarePhishing = true
    )

    val allBuiltIn: List<DnsProvider> = listOf(
        CLOUDFLARE_FAMILY,
        CLEANBROWSING_FAMILY,
        ADGUARD_FAMILY,
        QUAD9_SECURITY
    )

    fun resolveProvider(providerId: String, customHostname: String): DnsProvider {
        if (providerId == "custom") {
            return DnsProvider(
                id = "custom",
                name = "Custom DNS Provider",
                hostname = customHostname.trim().lowercase(),
                description = "User-configured DNS-over-TLS resolver hostname.",
                blocksAdultContent = true,
                blocksMalwarePhishing = true
            )
        }
        return allBuiltIn.firstOrNull { it.id == providerId } ?: CLOUDFLARE_FAMILY
    }
}
