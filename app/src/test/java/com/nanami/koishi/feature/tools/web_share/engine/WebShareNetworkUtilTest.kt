package com.nanami.koishi.feature.tools.web_share.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WebShareNetworkUtilTest {

    @Test
    fun findAvailablePortUsesPreferredWhenFree() {
        val port = WebShareNetworkUtil.findAvailablePort(
            preferredPort = 8080,
            maxAttempts = 10,
            isPortAvailable = { it == 8080 },
            ephemeralPortProvider = { 54321 }
        )
        assertEquals(8080, port)
    }

    @Test
    fun findAvailablePortIncrementsWhenOccupied() {
        val occupied = setOf(8080, 8081, 8082)
        val port = WebShareNetworkUtil.findAvailablePort(
            preferredPort = 8080,
            maxAttempts = 10,
            isPortAvailable = { it !in occupied },
            ephemeralPortProvider = { 54321 }
        )
        assertEquals(8083, port)
    }

    @Test
    fun findAvailablePortFallsBackToEphemeralWhenRangeExhausted() {
        val port = WebShareNetworkUtil.findAvailablePort(
            preferredPort = 8080,
            maxAttempts = 5,
            isPortAvailable = { false },
            ephemeralPortProvider = { 49152 }
        )
        assertEquals(49152, port)
    }

    @Test
    fun buildAccessUrlsFiltersInvalidAndPrioritizesPrivateSubnets() {
        val urls = WebShareNetworkUtil.buildAccessUrls(
            addresses = listOf(
                "127.0.0.1",
                "169.254.10.2",
                "10.0.0.5",
                "172.16.0.4",
                "192.168.1.25",
                "192.168.1.25",
                "not-an-ip",
                "0.0.0.0"
            ),
            port = 8080
        )
        assertEquals(
            listOf(
                "http://192.168.1.25:8080",
                "http://10.0.0.5:8080",
                "http://172.16.0.4:8080"
            ),
            urls
        )
    }

    @Test
    fun buildAccessUrlRejectsInvalidHostOrPort() {
        assertNull(WebShareNetworkUtil.buildAccessUrl("", 8080))
        assertNull(WebShareNetworkUtil.buildAccessUrl("192.168.1.5", 0))
        assertNull(WebShareNetworkUtil.buildAccessUrl("192.168.1.5", 70000))
        assertEquals("http://192.168.1.5:8081", WebShareNetworkUtil.buildAccessUrl("192.168.1.5", 8081))
    }
}
