package org.nexustv.networking

/** Alamat TV di jaringan lokal. Alamat di luar jaringan lokal sengaja ditolak. */
data class TvAddress(val host: String, val port: Int = DEFAULT_PORT) {
    override fun toString() = "$host:$port"

    companion object {
        const val DEFAULT_PORT = 5555

        fun parse(input: String): TvAddress? {
            val parts = input.trim().split(':')
            if (parts.size > 2) return null
            val port = if (parts.size == 2) parts[1].toIntOrNull() ?: return null else DEFAULT_PORT
            if (port !in 1..65535) return null
            val octets = parts[0].split('.')
            if (octets.size != 4) return null
            val numbers = octets.map { text ->
                if (text.isEmpty() || text.length > 3 || !text.all { it in '0'..'9' }) return null
                text.toInt().also { if (it > 255) return null }
            }
            val (a, b) = numbers
            val local = a == 10 || (a == 172 && b in 16..31) || (a == 192 && b == 168) || (a == 169 && b == 254)
            return if (local) TvAddress(numbers.joinToString("."), port) else null
        }
    }
}
