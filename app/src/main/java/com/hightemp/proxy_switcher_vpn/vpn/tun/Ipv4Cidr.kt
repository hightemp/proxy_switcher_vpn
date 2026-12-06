package com.hightemp.proxy_switcher_vpn.vpn.tun

/** Minimal IPv4 prefix arithmetic for building TUN route lists. */
object Ipv4Cidr {
    private const val ADDRESS_SPACE = 1L shl 32

    /** Smallest list of prefixes covering the IPv4 space minus [excluded], in address order. */
    fun complement(excluded: List<TunRoute>): List<TunRoute> {
        val ranges = excluded
            .map { route ->
                val start = parse(route.destination) and mask(route.prefixLength)
                start to start + blockSize(route.prefixLength)
            }
            .sortedBy { it.first }
        val result = mutableListOf<TunRoute>()
        var cursor = 0L
        for ((start, end) in ranges) {
            if (start > cursor) result += cover(cursor, start)
            cursor = maxOf(cursor, end)
        }
        if (cursor < ADDRESS_SPACE) result += cover(cursor, ADDRESS_SPACE)
        return result
    }

    /** Whether [address] falls inside any of [routes]. */
    fun contains(routes: List<TunRoute>, address: String): Boolean {
        val value = parse(address)
        return routes.any { route ->
            val start = parse(route.destination) and mask(route.prefixLength)
            value >= start && value < start + blockSize(route.prefixLength)
        }
    }

    /** Prefixes exactly covering the half-open range [start, end). */
    private fun cover(start: Long, end: Long): List<TunRoute> {
        val result = mutableListOf<TunRoute>()
        var current = start
        while (current < end) {
            var prefix = 32 - java.lang.Long.numberOfTrailingZeros(current or ADDRESS_SPACE).coerceAtMost(32)
            while (current + blockSize(prefix) > end) prefix++
            result += TunRoute(format(current), prefix)
            current += blockSize(prefix)
        }
        return result
    }

    private fun blockSize(prefixLength: Int): Long = 1L shl (32 - prefixLength)

    private fun mask(prefixLength: Int): Long = (ADDRESS_SPACE - blockSize(prefixLength))

    internal fun parse(address: String): Long {
        val parts = address.split('.')
        require(parts.size == 4) { "Not an IPv4 address: $address" }
        return parts.fold(0L) { acc, part ->
            val octet = part.toInt()
            require(octet in 0..255) { "Not an IPv4 address: $address" }
            (acc shl 8) or octet.toLong()
        }
    }

    private fun format(value: Long): String {
        return (3 downTo 0).joinToString(".") { shift -> ((value shr (shift * 8)) and 0xff).toString() }
    }
}
