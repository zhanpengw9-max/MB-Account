package app.mb.account.environment

import app.mb.account.feasibility.Probe
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class FingerprintScriptTest {
    private val base = Fingerprint(DevicePreset.XIAOMI_13, 97L)

    @Test fun reopeningKeepsBothHalvesOfSeed() {
        val config = base.copy(seed = Long.MAX_VALUE)
        val first = FingerprintScript(config)
        assertEquals(first.script, FingerprintScript(config.copy()).script)
        assertTrue(first.script.contains("seedLow = -1, seedHigh = 2147483647"))
        assertFalse(first.script.contains("Math.random"))
        for (bit in listOf(0, 32, 63)) {
            val other = FingerprintScript(config.copy(seed = config.seed xor (1L shl bit)))
            assertNotEquals(first.script, other.script)
            assertEquals(first.userAgent, other.userAgent)
        }
    }

    @Test fun deviceValuesAgreeAcrossSurfaces() {
        val presets = DevicePreset.entries
        assertTrue(presets.size >= 6)
        assertEquals(presets.size, presets.map { it.model }.distinct().size)
        for (d in presets) {
            val identity = FingerprintScript(base.copy(device = d))
            assertTrue(identity.userAgent.contains("Android ${d.androidVersion}; ${d.model}"))
            assertTrue(identity.userAgent.contains("Chrome/${identity.fullVersion} Mobile"))
            assertEquals("${d.androidVersion}.0.0", identity.platformVersion)
            assertEquals(identity.majorVersion, identity.fullVersion.substringBefore('.'))
            val expected = listOf(
                "'userAgent', '${identity.userAgent}'", "'userAgentData'", "getHighEntropyValues",
                "brand:'${identity.browserBrand}', version:'${identity.majorVersion}'",
                "model:'${d.model}'", "platformVersion:'${identity.platformVersion}'",
                "uaFullVersion:'${identity.fullVersion}'", "fullVersionList", "mobile:true",
                "'hardwareConcurrency', ${d.cores}", "'deviceMemory', ${d.memoryGiB}",
                "'maxTouchPoints', ${d.touchPoints}", "'devicePixelRatio', ${d.dpr}",
                "['width','availWidth']) expose(screen, key, ${d.cssWidth})",
                "['height','availHeight']) expose(screen, key, ${d.cssHeight})",
                "WebGLRenderingContext", "WebGL2RenderingContext", "37445", "37446",
                "'${d.gpuVendor}'", "'${d.gpuRenderer}'",
                "proto.getImageData", "toDataURL", "toBlob", "noise(image",
            )
            for (part in expected) assertTrue(part, part in identity.script)
            assertEquals(d.widthPx.toDouble(), d.cssWidth * d.dpr, d.dpr / 2)
            assertEquals(d.heightPx.toDouble(), d.cssHeight * d.dpr, d.dpr / 2)
        }
    }

    @Test fun localeAndZoneAreValidatedBeforeInterpolation() {
        val script = FingerprintScript(base.copy(language = "ja-JP", timeZone = "Asia/Tokyo")).script
        for (part in listOf("ja-JP", "Asia/Tokyo", "'language'", "'languages'",
            "Intl.DateTimeFormat", "getTimezoneOffset")) {
            assertTrue(part, part in script)
        }
        for (invalid in listOf("", "x';alert(1)//", "zh_CN", "en\nUS")) {
            assertThrows(IllegalArgumentException::class.java) { base.copy(language = invalid) }
            assertThrows(IllegalArgumentException::class.java) { base.copy(timeZone = invalid) }
        }
    }

    @Test fun probeOnlyUsesKnownFixtures() {
        val a = Probe("a")
        val b = Probe("b")
        assertEquals("mb_feas_a", a.profile)
        assertEquals("mb_feas_b", b.profile)
        assertEquals(FingerprintScript(base).script, a.script)
        assertNotEquals(a.identity.device.gpuRenderer, b.identity.device.gpuRenderer)
        assertNotEquals(a.identity.device.cssWidth, b.identity.device.cssWidth)
        assertThrows(IllegalStateException::class.java) { Probe("c") }
    }

    @Test fun renamingKeepsIdentityAndNeverEmbedsRouteInScript() {
        val proxy = ProxyRoute.Remote(ProxyProtocol.SOCKS5, "proxy.invalid", 1080, UUID.randomUUID())
        val env = Environment.create("名称", base.device, proxy)
        val renamed = env.copy(name = "新名称")
        assertEquals("mb_${env.id}", renamed.profileName)
        assertEquals(env.createdAt, renamed.createdAt)
        assertEquals(env.fingerprint, renamed.fingerprint)
        assertEquals(proxy, renamed.proxy)
        val script = FingerprintScript(renamed.fingerprint).script
        for (value in listOf(proxy.host, proxy.credentialId.toString(), env.id.toString(), renamed.name)) {
            assertFalse(value in script)
        }
        val other = Environment.create("名称", base.device, ProxyRoute.Direct)
        assertNotEquals(env.profileName, other.profileName)
        assertNotEquals(env.fingerprint.seed, other.fingerprint.seed)
    }

    @Test fun invalidProxyDoesNotBecomeDirect() {
        for (invalid in listOf("", "user:password@address", "https://address", "host:1080", "a b")) {
            assertThrows(IllegalArgumentException::class.java) {
                ProxyRoute.Remote(ProxyProtocol.HTTP, invalid, 3128)
            }
        }
        for (port in listOf(-1, 0, 65536)) {
            assertThrows(IllegalArgumentException::class.java) {
                ProxyRoute.Remote(ProxyProtocol.SOCKS5, "::1", port)
            }
        }
    }
}
