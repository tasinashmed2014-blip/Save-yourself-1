package com.example.dns

sealed class DomainValidationResult {
    data class Valid(val normalized: String) : DomainValidationResult()
    data class Invalid(val reason: String) : DomainValidationResult()
}

/**
 * Validates DNS-over-TLS hostnames and custom blocklist/allowlist domain entries
 * without allowing schemes, ports, paths, or malformed labels.
 */
object DnsValidator {

    private val labelRegex = Regex("^[a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?$")
    private val ipv4Regex = Regex("^\\d{1,3}(\\.\\d{1,3}){3}$")

    fun validateDotHostname(input: String): DomainValidationResult {
        val cleaned = input.trim().lowercase().removeSuffix(".")
        if (cleaned.isEmpty()) {
            return DomainValidationResult.Invalid("Hostname cannot be empty.")
        }
        if (cleaned.contains("://")) {
            return DomainValidationResult.Invalid("Enter only the hostname (remove https:// or tls://).")
        }
        if (cleaned.contains("/") || cleaned.contains("?") || cleaned.contains("#")) {
            return DomainValidationResult.Invalid("Remove paths or query parameters from the hostname.")
        }
        if (cleaned.contains(":")) {
            return DomainValidationResult.Invalid("Do not include a port number. Android Private DNS uses port 853.")
        }
        if (cleaned.any { it.isWhitespace() }) {
            return DomainValidationResult.Invalid("Hostname cannot contain spaces.")
        }
        if (ipv4Regex.matches(cleaned)) {
            return DomainValidationResult.Invalid("Android Private DNS requires a domain hostname (e.g. family.cloudflare-dns.com), not an IP address.")
        }
        return validateDomainLabels(cleaned)
    }

    fun validateRuleDomain(input: String): DomainValidationResult {
        val stripped = input.trim().lowercase()
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore("/")
            .substringBefore("?")
            .substringBefore("#")
            .substringBefore(":")
            .removePrefix("www.")
            .removeSuffix(".")
        if (stripped.isEmpty()) {
            return DomainValidationResult.Invalid("Enter a valid domain name such as example.com.")
        }
        if (stripped.any { it.isWhitespace() }) {
            return DomainValidationResult.Invalid("Domain cannot contain spaces.")
        }
        return validateDomainLabels(stripped)
    }

    private fun validateDomainLabels(domain: String): DomainValidationResult {
        if (domain.length > 253) {
            return DomainValidationResult.Invalid("Domain exceeds maximum length (253 characters).")
        }
        val labels = domain.split(".")
        if (labels.size < 2) {
            return DomainValidationResult.Invalid("Include a top-level domain (e.g. example.com).")
        }
        for (label in labels) {
            if (label.isEmpty() || !labelRegex.matches(label)) {
                return DomainValidationResult.Invalid("Invalid domain label '$label'. Use letters, numbers, and hyphens only.")
            }
        }
        val tld = labels.last()
        if (tld.length < 2 || tld.all { it.isDigit() }) {
            return DomainValidationResult.Invalid("Top-level domain '$tld' is not valid.")
        }
        return DomainValidationResult.Valid(domain)
    }
}
