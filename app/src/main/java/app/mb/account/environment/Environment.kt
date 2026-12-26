package app.mb.account.environment

import java.net.URI
import java.time.ZoneId
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

/** Portrait panel dimensions. DPR and exposed hardware values are preset choices. */
internal enum class DevicePreset(
    val brand: String,
    val displayName: String,
    val model: String,
    val androidVersion: Int,
    val widthPx: Int,
    val heightPx: Int,
    val dpr: Double,
    val gpuVendor: String,
    val gpuRenderer: String,
    val cores: Int = 8,
    val memoryGiB: Int = 8,
    val touchPoints: Int = 10,
) {
    XIAOMI_13("Xiaomi", "小米 13", "2211133G", 13, 1080, 2400, 3.0,
        "Qualcomm", "Adreno (TM) 740"),
    GALAXY_S23("Samsung", "Galaxy S23", "SM-S911B", 14, 1080, 2340, 3.0,
        "Qualcomm", "Adreno (TM) 740"),
    PIXEL_7("Google", "Pixel 7", "Pixel 7", 14, 1080, 2400, 2.625,
        "ARM", "Mali-G710"),
    PIXEL_7_PRO("Google", "Pixel 7 Pro", "Pixel 7 Pro", 14, 1440, 3120, 3.5,
        "ARM", "Mali-G710"),
    ONEPLUS_11("OnePlus", "一加 11", "CPH2449", 13, 1440, 3216, 3.5,
        "Qualcomm", "Adreno (TM) 740"),
    ONEPLUS_12("OnePlus", "一加 12", "CPH2581", 14, 1440, 3168, 3.5,
        "Qualcomm", "Adreno (TM) 750");

    val cssWidth: Int get() = (widthPx / dpr).roundToInt()
    val cssHeight: Int get() = (heightPx / dpr).roundToInt()
}

internal data class Fingerprint(
    val device: DevicePreset,
    val seed: Long,
    val timeZone: String = "Asia/Shanghai",
    val language: String = "zh-CN",
) {
    init {
        // Only validated identifiers and enum constants enter the script.
        require(timeZone in ZoneId.getAvailableZoneIds())
        require(language.matches(Regex("[a-zA-Z]{2,3}(-[a-zA-Z0-9]{2,8})*")))
        require(Locale.forLanguageTag(language).toLanguageTag() == language)
    }
}

internal enum class ProxyProtocol { HTTP, SOCKS5 }

internal sealed interface ProxyRoute {
    data object Direct : ProxyRoute

    /** Only an opaque reference to the encrypted username/password pair. */
    data class Remote(
        val protocol: ProxyProtocol,
        val host: String,
        val port: Int,
        val credentialId: UUID? = null,
    ) : ProxyRoute {
        init {
            require(port in 1..65535)
            // Parse the host without DNS resolution. Never store a URL or user info.
            val authority = if (':' in host) "[$host]" else host
            val parsed = runCatching { URI("http://$authority") }.getOrNull()
            require(parsed?.host == authority)
        }
    }
}

/** Restoring a record requires its original identity, seed and explicit route. */
internal data class Environment(
    val id: UUID,
    val name: String,
    val createdAt: Long,
    val fingerprint: Fingerprint,
    val proxy: ProxyRoute,
    val desktop: Boolean = false,
) {
    init {
        require(name.isNotBlank())
    }

    val profileName: String get() = "mb_$id"

    companion object {
        fun create(name: String, device: DevicePreset, proxy: ProxyRoute): Environment =
            Environment(
                UUID.randomUUID(), name.trim(), System.currentTimeMillis(),
                Fingerprint(device, UUID.randomUUID().mostSignificantBits), proxy,
            )
    }
}
