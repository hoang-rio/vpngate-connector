package vn.unlimit.vpngate.ui.util

import androidx.compose.ui.graphics.Color
import java.util.Locale
import kotlin.math.abs

fun formatSpeedMbps(speedMbps: Int?): String {
    if (speedMbps == null) return "—"
    return if (speedMbps >= 1000) {
        String.format(Locale.US, "%.1f Gbps", speedMbps / 1000f)
    } else {
        "$speedMbps Mbps"
    }
}

fun formatPingMs(pingMs: Int?): String = pingMs?.let { "${it} ms" } ?: "—"

fun pingColor(pingMs: Int?): Color = when {
    pingMs == null -> Color(0xFF9E9E9E)
    pingMs < 80 -> Color(0xFF1B7F4B)
    pingMs < 180 -> Color(0xFF2E7D9A)
    pingMs < 350 -> Color(0xFFF57C00)
    else -> Color(0xFFD84315)
}

fun shortScore(score: Long): String {
    val value = abs(score)
    return when {
        value >= 1_000_000 -> String.format(Locale.US, "%.1fM", score / 1_000_000f)
        value >= 1_000 -> String.format(Locale.US, "%.1fk", score / 1_000f)
        else -> score.toString()
    }
}
