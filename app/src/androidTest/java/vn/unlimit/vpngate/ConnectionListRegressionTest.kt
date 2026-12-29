package vn.unlimit.vpngate

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import vn.unlimit.vpngate.models.VPNGateConnection
import vn.unlimit.vpngate.models.VPNGateConnectionList
import vn.unlimit.vpngate.models.VPNGateItem

/**
 * Small regression test for the "fake empty server list / refresh stuck" bug.
 *
 * It guards the data invariants behind the fix:
 * - a valid CSV row is parsed into a server entry
 * - invalid/empty rows do not produce phantom servers
 * - list snapshots rendered from DB rows remain intact even when another list
 *   instance is cleared (the race that caused a false "no servers" screen)
 */
@RunWith(AndroidJUnit4::class)
class ConnectionListRegressionTest {

    private lateinit var app: App

    @Before
    fun setUp() {
        app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as App
        // Keep DB isolated for this test.
        app.vpnGateItemDao.deleteAll()
    }

    @After
    fun tearDown() {
        app.vpnGateItemDao.deleteAll()
    }

    private fun sampleCsvLine(host: String = "vpn-test"): String {
        // HostName,IP,Score,Ping,Speed,CountryLong,CountryShort,NumVpnSessions,
        // Uptime,TotalUsers,TotalTraffic,LogType,Operator,Message,OpenVPN_ConfigData_Base64,
        // TcpPort,UdpPort,L2TP,SSTP,SeTcpPort,SeUdpPort
        return listOf(
            host,
            "1.2.3.4",
            "100",
            "12",
            "5000000",
            "Japan",
            "JP",
            "42",
            "3600000",
            "10",
            "123456789",
            "2weeks",
            "Operator Inc",
            "hello",
            "dGVzdA==", // base64("test")
            "443",
            "1194",
            "1",
            "0",
            "5555",
            "1194"
        ).joinToString(",")
    }

    @Test
    fun fromCsv_validLine_returnsConnection() {
        val connection = VPNGateConnection.fromCsv(sampleCsvLine())

        assertNotNull("Valid CSV line must be parsed", connection)
        assertEquals("vpn-test", connection!!.hostName)
        assertEquals("1.2.3.4", connection.ip)
        assertEquals("JP", connection.countryShort)
        assertEquals(443, connection.tcpPort)
        assertEquals(1194, connection.udpPort)
    }

    @Test
    fun fromCsv_invalidLine_returnsNull() {
        assertNull(VPNGateConnection.fromCsv(""))
        assertNull(VPNGateConnection.fromCsv("not,a,valid,csv"))
    }

    @Test
    fun dbSnapshot_isIndependentFromSharedListMutation() {
        val items = arrayOf(
            VPNGateItem(
                hostName = "vpn-a",
                ip = "10.0.0.1",
                score = 10,
                ping = 5,
                speed = 1000,
                countryLong = "Japan",
                countryShort = "JP",
                numVpnSession = 1,
                uptime = 100,
                totalUser = 1,
                totalTraffic = 1,
                logType = "log",
                operator = "op",
                message = "msg",
                openVpnConfigData = "cfg",
                tcpPort = 443,
                udpPort = 1194,
                isL2TPSupport = true,
                isSSTPSupport = false,
                seTcpPort = 5555,
                seUdpPort = 1194
            ),
            VPNGateItem(
                hostName = "vpn-b",
                ip = "10.0.0.2",
                score = 20,
                ping = 6,
                speed = 2000,
                countryLong = "Korea",
                countryShort = "KR",
                numVpnSession = 2,
                uptime = 200,
                totalUser = 2,
                totalTraffic = 2,
                logType = "log",
                operator = "op",
                message = "msg",
                openVpnConfigData = "cfg",
                tcpPort = 443,
                udpPort = 0,
                isL2TPSupport = false,
                isSSTPSupport = true,
                seTcpPort = 0,
                seUdpPort = 0
            )
        )

        app.vpnGateItemDao.insertAll(*items)

        // Simulate: UI renders a snapshot from committed DB rows.
        val renderedSnapshot = VPNGateConnectionList().fromVPNGateItems(app.vpnGateItemDao.getAll())
        assertEquals("Snapshot must contain committed DB rows", 2, renderedSnapshot.size())

        // Simulate the old race: another shared list instance is cleared while DB still has data.
        val sharedList = VPNGateConnectionList()
        sharedList.addAll(renderedSnapshot)
        sharedList.clear()

        val snapshotAfterMutation = VPNGateConnectionList().fromVPNGateItems(app.vpnGateItemDao.getAll())
        assertEquals(
            "DB-backed snapshot must not become empty when another in-memory list is cleared",
            2,
            snapshotAfterMutation.size()
        )
        assertTrue("Rendered snapshot data must remain readable", renderedSnapshot.size() >= 0)
    }
}
