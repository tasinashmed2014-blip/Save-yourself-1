package com.example

import com.example.dns.DnsProviders
import com.example.dns.DnsValidator
import com.example.dns.DomainValidationResult
import com.example.security.PinSecurityManager
import com.example.security.PinValidationResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CoreLogicTest {

    @Test
    fun pinFormatValidation_rejectsWeakAndAcceptsStrongPins() {
        assertTrue(PinSecurityManager.validatePinFormat("123") is PinValidationResult.Invalid)
        assertTrue(PinSecurityManager.validatePinFormat("1234567") is PinValidationResult.Invalid)
        assertTrue(PinSecurityManager.validatePinFormat("1111") is PinValidationResult.Invalid)
        assertTrue(PinSecurityManager.validatePinFormat("1234") is PinValidationResult.Invalid)
        assertTrue(PinSecurityManager.validatePinFormat("48a9") is PinValidationResult.Invalid)
        assertTrue(PinSecurityManager.validatePinFormat("4829") is PinValidationResult.Valid)
        assertTrue(PinSecurityManager.validatePinFormat("904715") is PinValidationResult.Valid)
    }

    @Test
    fun pinHashing_usesSaltAndVerifiesAccurately() {
        val first = PinSecurityManager.hashPin("7391")
        val second = PinSecurityManager.hashPin("7391")
        assertTrue(first.saltBase64 != second.saltBase64)
        assertTrue(first.hashBase64 != second.hashBase64)
        assertTrue(PinSecurityManager.verifyPin("7391", first.hashBase64, first.saltBase64))
        assertFalse(PinSecurityManager.verifyPin("7392", first.hashBase64, first.saltBase64))
    }

    @Test
    fun pinLockout_escalatesAfterRepeatedFailures() {
        assertEquals(0L, PinSecurityManager.computeLockoutDurationMs(1))
        assertEquals(0L, PinSecurityManager.computeLockoutDurationMs(2))
        assertEquals(15_000L, PinSecurityManager.computeLockoutDurationMs(3))
        assertEquals(30_000L, PinSecurityManager.computeLockoutDurationMs(4))
        assertEquals(60_000L, PinSecurityManager.computeLockoutDurationMs(5))
        assertEquals(300_000L, PinSecurityManager.computeLockoutDurationMs(7))
    }

    @Test
    fun dnsValidator_acceptsValidDotHostnamesAndRejectsMalformedInputs() {
        val ok = DnsValidator.validateDotHostname("  Family.Cloudflare-DNS.com. ")
        assertTrue(ok is DomainValidationResult.Valid)
        assertEquals("family.cloudflare-dns.com", (ok as DomainValidationResult.Valid).normalized)

        assertTrue(DnsValidator.validateDotHostname("https://family.cloudflare-dns.com") is DomainValidationResult.Invalid)
        assertTrue(DnsValidator.validateDotHostname("1.1.1.3") is DomainValidationResult.Invalid)
        assertTrue(DnsValidator.validateDotHostname("dns.example.com:853") is DomainValidationResult.Invalid)
        assertTrue(DnsValidator.validateDotHostname("localhost") is DomainValidationResult.Invalid)
        assertTrue(DnsValidator.validateDotHostname("bad host.com") is DomainValidationResult.Invalid)
    }

    @Test
    fun ruleDomainValidator_normalizesUrlsCleanly() {
        val res = DnsValidator.validateRuleDomain("https://www.Example.org/some/path?q=1")
        assertTrue(res is DomainValidationResult.Valid)
        assertEquals("example.org", (res as DomainValidationResult.Valid).normalized)
    }

    @Test
    fun dnsProviders_defaultsToCloudflareFamilies() {
        val resolved = DnsProviders.resolveProvider("unknown_id", "")
        assertEquals("family.cloudflare-dns.com", resolved.hostname)
        assertTrue(resolved.blocksAdultContent)
        assertTrue(resolved.blocksMalwarePhishing)
    }
}
