package vn.unlimit.vpngate.prototype

import androidx.compose.runtime.Immutable

enum class ProtoStyle(val key: String, val label: String) {
    HUB("hub", "Hub"),
    CLEAN("clean", "Clean M3"),
    COMPACT("compact", "Compact Pro");

    companion object {
        fun fromKey(key: String?): ProtoStyle = entries.firstOrNull { it.key == key } ?: HUB
    }
}

enum class ProtoNav(val key: String) { BOTTOM("bottom"), DRAWER("drawer");
    companion object { fun fromKey(key: String?) = entries.firstOrNull { it.key == key } ?: BOTTOM }
}

enum class ProtoSwitcher(val key: String) { S1("s1"), S2("s2");
    companion object { fun fromKey(key: String?) = entries.firstOrNull { it.key == key } ?: S1 }
}

enum class ProtoScreen(val key: String) { LIST("list"), STATUS("status"), DETAIL("detail"), SETTINGS("settings"), PAID_HOME("paid_home");
    companion object { fun fromKey(key: String?) = entries.firstOrNull { it.key == key } ?: LIST }
}

enum class ConnState { DISCONNECTED, CONNECTING, CONNECTED }

@Immutable
data class MockServer(
    val id: Int,
    val countryEn: String,
    val countryVi: String,
    val cityEn: String,
    val cityVi: String,
    val flag: String,
    val ip: String,
    val pingMs: Int?, // null = timeout
    val speedMbps: Int?,
    val score: Int,
    val uptimeHours: Int,
    val sessions: Int,
    val totalSessions: Int,
    val owner: String,
    val protocols: List<String>,
    val isAd: Boolean = false,
)

fun mockServers(): List<MockServer> = listOf(
    MockServer(1, "Japan", "Nhật Bản", "Tokyo", "Tokyo", "🇯🇵", "219.100.37.52", 18, 850, 98520, 420, 34, 120, "vpngate-daily", listOf("OpenVPN TCP", "OpenVPN UDP", "SSTP")),
    MockServer(2, "South Korea", "Hàn Quốc", "Seoul - Korea Telecom Datacenter Long Name", "Seoul - Trung tâm dữ liệu Korea Telecom tên rất dài", "🇰🇷", "121.166.23.88", 35, 420, 72110, 210, 12, 64, "public-vpn-kr", listOf("OpenVPN TCP", "SSTP", "L2TP")),
    MockServer(3, "United States", "Hoa Kỳ", "Los Angeles", "Los Angeles", "🇺🇸", "45.32.118.201", 95, 120, 55340, 980, 88, 256, "us-volunteer", listOf("OpenVPN TCP", "OpenVPN UDP")),
    MockServer(4, "Vietnam", "Việt Nam", "Hanoi", "Hà Nội", "🇻🇳", "113.161.77.12", 42, 95, 44120, 72, 5, 32, "vn-free-node", listOf("OpenVPN TCP", "L2TP")),
    MockServer(5, "Germany", "Đức", "Frankfurt am Main", "Frankfurt am Main", "🇩🇪", "88.198.44.10", 120, 210, 39002, 1500, 41, 96, "de-node-01", listOf("OpenVPN UDP", "SSTP")),
    MockServer(6, "Singapore", "Singapore", "Singapore", "Singapore", "🇸🇬", "139.99.88.7", 58, 350, 61200, 340, 19, 80, "sg-fast", listOf("OpenVPN TCP", "OpenVPN UDP", "SSTP", "L2TP")),
    MockServer(7, "France", "Pháp", "Paris", "Paris", "🇫🇷", "51.15.220.9", 140, 76, 22880, 55, 67, 72, "fr-vol", listOf("OpenVPN TCP")),
    MockServer(8, "Thailand", "Thái Lan", "Bangkok", "Bangkok", "🇹🇭", "171.96.11.203", 280, 35, 15440, 26, 3, 24, "th-public", listOf("OpenVPN TCP", "L2TP")),
    MockServer(9, "United Kingdom", "Vương quốc Anh", "London - Ultra Long City Name For Wrapping Test", "London - Tên thành phố rất dài để kiểm tra xuống dòng", "🇬🇧", "185.44.76.2", 165, null, 12050, 18, 2, 16, "uk-node", listOf("SSTP")),
    MockServer(10, "Russia", "Nga", "Moscow", "Moscow", "🇷🇺", "95.31.12.44", null, 55, 9800, 11, 0, 8, "ru-free", listOf("OpenVPN TCP", "OpenVPN UDP")),
    MockServer(11, "Canada", "Canada", "Toronto", "Toronto", "🇨🇦", "142.44.10.90", 110, 180, 33400, 640, 27, 64, "ca-volunteer-node", listOf("OpenVPN UDP", "SSTP")),
    MockServer(12, "Australia", "Úc", "Sydney", "Sydney", "🇦🇺", "103.21.58.4", 220, 68, 18770, 88, 9, 40, "au-node", listOf("OpenVPN TCP", "L2TP")),
)

fun mockAds(): List<MockServer> = listOf(
    MockServer(-1, "Ad", "Quảng cáo", "", "", "AD", "", null, null, 0, 0, 0, 0, "", emptyList(), isAd = true),
    MockServer(-2, "Ad", "Quảng cáo", "", "", "AD", "", null, null, 0, 0, 0, 0, "", emptyList(), isAd = true),
)

data class PaidSessionMock(val time: String, val server: String, val up: String, val down: String)
fun mockPaidSessions() = listOf(
    PaidSessionMock("2026-04-04 09:12", "JP-Tokyo-01", "120 MB", "1.8 GB"),
    PaidSessionMock("2026-04-03 21:40", "SG-Singapore-02", "42 MB", "560 MB"),
    PaidSessionMock("2026-04-03 08:05", "US-LA-03", "18 MB", "210 MB"),
    PaidSessionMock("2026-04-02 19:22", "VN-Hanoi-01", "95 MB", "1.2 GB"),
)
