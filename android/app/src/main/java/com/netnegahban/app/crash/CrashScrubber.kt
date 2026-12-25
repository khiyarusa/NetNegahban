package com.netnegahban.app.crash

/**
 * Local crash report scrubber (stage 32): reports are written only on-device and contain
 * no identifiers. Strip IPs, MACs, URLs with credentials, emails, SSIDs/keys and control bytes.
 */
object CrashScrubber {
    private val ipv4 = Regex("""\b(?:\d{1,3}\.){3}\d{1,3}\b""")
    private val ipv6 = Regex("""(?i)(?<![0-9a-f:])(?:[0-9a-f]{0,4}:){2,7}[0-9a-f]{0,4}(?![0-9a-f:])""")
    private val mac = Regex("""(?i)\b(?:[0-9a-f]{2}:){5}[0-9a-f]{2}\b""")
    private val email = Regex("""[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}""")
    private val url = Regex("""(?i)\bhttps?://\S+""")
    private val keyValue = Regex("""(?i)\b(ssid|bssid|password|passwd|secret|token|api[_-]?key|authorization)\s*[:=]\s*\S+""")
    private val control = Regex("""[\u0000-\u0008\u000B\u000C\u000E-\u001F\u007F]""")

    fun scrub(raw: String, maxChars: Int = 16_000): String {
        var text = raw
        text = url.replace(text, "[url]")
        text = email.replace(text, "[email]")
        text = mac.replace(text, "[mac]")
        text = ipv4.replace(text, "[ip]")
        text = ipv6.replace(text, "[ip]")
        text = keyValue.replace(text) { m -> "${m.groupValues[1]}=[redacted]" }
        text = control.replace(text, "")
        if (text.length > maxChars) {
            text = text.take(maxChars) + "\n…[truncated]"
        }
        return text
    }

    fun describe(nowMs: Long, sdkInt: Int, manufacturer: String, appVersion: String): String =
        buildString {
            appendLine("time_ms=$nowMs")
            appendLine("android_sdk=$sdkInt")
            appendLine("manufacturer=${manufacturer.take(32)}")
            appendLine("app_version=$appVersion")
        }
}
