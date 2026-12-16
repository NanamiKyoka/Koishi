package com.nanami.koishi.feature.tools.web_share.engine

import com.nanami.koishi.feature.tools.lan_transfer.engine.discovery.NetworkInterfaceProvider
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.ServerSocket

object WebShareNetworkUtil {

    const val DEFAULT_PORT = 8080
    private const val MAX_SEQUENTIAL_ATTEMPTS = 50

    fun findAvailablePort(
        preferredPort: Int = DEFAULT_PORT,
        maxAttempts: Int = MAX_SEQUENTIAL_ATTEMPTS,
        isPortAvailable: (Int) -> Boolean = ::probeTcpPort,
        ephemeralPortProvider: () -> Int = ::allocateEphemeralPort
    ): Int {
        val startPort = preferredPort.coerceIn(1024, 65535)
        val attempts = maxAttempts.coerceAtLeast(1)
        for (offset in 0 until attempts) {
            val candidate = startPort + offset
            if (candidate > 65535) break
            if (isPortAvailable(candidate)) return candidate
        }
        return ephemeralPortProvider()
    }

    fun discoverLanAddresses(
        provider: NetworkInterfaceProvider = NetworkInterfaceProvider()
    ): List<String> {
        val addresses = provider.activeIpv4Interfaces()
            .map { it.address.hostAddress.orEmpty() }
            .filter { it.isNotBlank() }
        return sortAndFilterLanAddresses(addresses)
    }

    fun sortAndFilterLanAddresses(addresses: List<String>): List<String> = addresses
        .map { it.trim() }
        .filter { isValidIpv4Host(it) }
        .distinct()
        .sortedBy { addressPriority(it) }

    fun buildAccessUrl(host: String, port: Int): String? {
        val trimmed = host.trim()
        if (trimmed.isEmpty() || port !in 1..65535) return null
        return "http://$trimmed:$port"
    }

    fun buildAccessUrls(addresses: List<String>, port: Int): List<String> {
        if (port !in 1..65535) return emptyList()
        return sortAndFilterLanAddresses(addresses).mapNotNull { buildAccessUrl(it, port) }
    }

    private fun isValidIpv4Host(host: String): Boolean {
        if (host.isBlank() || host.startsWith("127.") || host.startsWith("169.254.") || host == "0.0.0.0") {
            return false
        }
        val parts = host.split('.')
        if (parts.size != 4) return false
        return parts.all { segment ->
            val value = segment.toIntOrNull()
            value != null && value in 0..255
        }
    }

    private fun addressPriority(host: String): Int = when {
        host.startsWith("192.168.") -> 0
        host.startsWith("10.") -> 1
        isPrivate172(host) -> 2
        else -> 3
    }

    private fun isPrivate172(host: String): Boolean {
        if (!host.startsWith("172.")) return false
        val secondOctet = host.split('.').getOrNull(1)?.toIntOrNull() ?: return false
        return secondOctet in 16..31
    }

    private fun probeTcpPort(port: Int): Boolean = runCatching {
        ServerSocket().use { socket ->
            socket.reuseAddress = true
            socket.bind(InetSocketAddress("0.0.0.0", port))
        }
        true
    }.getOrDefault(false)

    private fun allocateEphemeralPort(): Int = ServerSocket(0).use { it.localPort }

    @Suppress("unused")
    internal fun filterIpv4Addresses(addresses: List<Inet4Address>): List<String> =
        sortAndFilterLanAddresses(addresses.mapNotNull { it.hostAddress })
}
