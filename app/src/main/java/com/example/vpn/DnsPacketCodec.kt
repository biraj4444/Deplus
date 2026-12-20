package com.example.vpn

/**
 * Lightweight, bounds-checked IPv4 + UDP + DNS wire-format parser and response builder.
 */
object DnsPacketCodec {

    data class ParsedUdpDnsQuery(
        val srcIp: ByteArray,
        val dstIp: ByteArray,
        val srcPort: Int,
        val dstPort: Int,
        val dnsPayload: ByteArray,
        val domain: String,
        val queryType: Int
    )

    fun parseIpv4UdpDns(packet: ByteArray, length: Int): ParsedUdpDnsQuery? {
        if (length < 28) return null
        val version = (packet[0].toInt() ushr 4) and 0x0F
        if (version != 4) return null

        val ihl = (packet[0].toInt() and 0x0F) * 4
        if (ihl < 20 || length < ihl + 8) return null

        val protocol = packet[9].toInt() and 0xFF
        if (protocol != 17) return null // UDP only

        val srcIp = packet.copyOfRange(12, 16)
        val dstIp = packet.copyOfRange(16, 20)

        val srcPort = readUInt16(packet, ihl)
        val dstPort = readUInt16(packet, ihl + 2)
        if (dstPort != 53) return null

        val udpLength = readUInt16(packet, ihl + 4)
        val dnsStart = ihl + 8
        val dnsLen = (udpLength - 8).coerceAtMost(length - dnsStart)
        if (dnsLen < 12) return null

        val dnsPayload = packet.copyOfRange(dnsStart, dnsStart + dnsLen)
        val (domain, qType) = parseQuestion(dnsPayload) ?: return null

        return ParsedUdpDnsQuery(
            srcIp = srcIp,
            dstIp = dstIp,
            srcPort = srcPort,
            dstPort = dstPort,
            dnsPayload = dnsPayload,
            domain = domain,
            queryType = qType
        )
    }

    /**
     * Parses the first question QNAME and QTYPE from a DNS query payload.
     */
    private fun parseQuestion(dns: ByteArray): Pair<String, Int>? {
        if (dns.size < 12) return null
        val qdCount = readUInt16(dns, 4)
        if (qdCount <= 0) return null

        val sb = StringBuilder()
        var pos = 12
        var jumps = 0
        while (pos < dns.size && jumps < 64) {
            jumps++
            val len = dns[pos].toInt() and 0xFF
            if (len == 0) {
                pos++
                break
            }
            // Disallow unexpected compression pointers in question section
            if ((len and 0xC0) == 0xC0) return null
            pos++
            if (pos + len > dns.size) return null
            if (sb.isNotEmpty()) sb.append('.')
            for (i in 0 until len) {
                sb.append((dns[pos + i].toInt() and 0xFF).toChar())
            }
            pos += len
        }
        val qType = if (pos + 2 <= dns.size) readUInt16(dns, pos) else 1
        return sb.toString().lowercase() to qType
    }

    /**
     * Builds a DNS NXDOMAIN response (RCODE = 3) to cleanly block tracker/ad domains.
     */
    fun buildNxDomainResponse(query: ByteArray): ByteArray {
        val resp = query.copyOf()
        if (resp.size < 12) return resp
        // Flags: QR=1 (response), OPCODE=0, RD copied, RA=1, RCODE=3 (NXDOMAIN)
        val rd = resp[2].toInt() and 0x01
        resp[2] = (0x80 or rd).toByte()
        resp[3] = (0x80 or 0x03).toByte()
        // ANCOUNT = 0, NSCOUNT = 0, ARCOUNT = 0
        resp[6] = 0; resp[7] = 0
        resp[8] = 0; resp[9] = 0
        resp[10] = 0; resp[11] = 0
        return resp
    }

    /**
     * Builds a DNS SERVFAIL response (RCODE = 2) when upstream DoH fails temporarily.
     */
    fun buildServFailResponse(query: ByteArray): ByteArray {
        val resp = query.copyOf()
        if (resp.size < 12) return resp
        val rd = resp[2].toInt() and 0x01
        resp[2] = (0x80 or rd).toByte()
        resp[3] = (0x80 or 0x02).toByte()
        resp[6] = 0; resp[7] = 0
        resp[8] = 0; resp[9] = 0
        resp[10] = 0; resp[11] = 0
        return resp
    }

    /**
     * Wraps a DNS response payload into a valid IPv4 + UDP reply packet with swapped endpoints.
     */
    fun buildIpv4UdpReply(query: ParsedUdpDnsQuery, dnsReply: ByteArray): ByteArray {
        val ipHeaderLen = 20
        val udpHeaderLen = 8
        val totalLen = ipHeaderLen + udpHeaderLen + dnsReply.size
        val out = ByteArray(totalLen)

        // IPv4 Header
        out[0] = 0x45.toByte() // Version 4, IHL 5 (20 bytes)
        out[1] = 0x00 // DSCP/ECN
        writeUInt16(out, 2, totalLen)
        writeUInt16(out, 4, 0) // Identification
        writeUInt16(out, 6, 0x4000) // Don't Fragment
        out[8] = 64.toByte() // TTL
        out[9] = 17.toByte() // UDP
        // Swap src and dst IP
        System.arraycopy(query.dstIp, 0, out, 12, 4)
        System.arraycopy(query.srcIp, 0, out, 16, 4)

        val ipChecksum = computeIpHeaderChecksum(out, ipHeaderLen)
        writeUInt16(out, 10, ipChecksum)

        // UDP Header (swap ports; checksum 0 is legal for IPv4 UDP)
        val udpLen = udpHeaderLen + dnsReply.size
        writeUInt16(out, ipHeaderLen, query.dstPort)
        writeUInt16(out, ipHeaderLen + 2, query.srcPort)
        writeUInt16(out, ipHeaderLen + 4, udpLen)
        writeUInt16(out, ipHeaderLen + 6, 0)

        // DNS Payload
        System.arraycopy(dnsReply, 0, out, ipHeaderLen + udpHeaderLen, dnsReply.size)
        return out
    }

    /**
     * Patches the 2-byte transaction ID at the start of a cached DNS reply to match a new query.
     */
    fun patchTransactionId(cachedReply: ByteArray, query: ByteArray): ByteArray {
        if (cachedReply.size < 2 || query.size < 2) return cachedReply
        val copy = cachedReply.copyOf()
        copy[0] = query[0]
        copy[1] = query[1]
        return copy
    }

    private fun computeIpHeaderChecksum(buf: ByteArray, length: Int): Int {
        var sum = 0
        var i = 0
        while (i < length) {
            if (i != 10) {
                sum += readUInt16(buf, i)
            }
            i += 2
        }
        while ((sum ushr 16) != 0) {
            sum = (sum and 0xFFFF) + (sum ushr 16)
        }
        return sum.inv() and 0xFFFF
    }

    private fun readUInt16(buf: ByteArray, offset: Int): Int {
        return ((buf[offset].toInt() and 0xFF) shl 8) or (buf[offset + 1].toInt() and 0xFF)
    }

    private fun writeUInt16(buf: ByteArray, offset: Int, value: Int) {
        buf[offset] = ((value ushr 8) and 0xFF).toByte()
        buf[offset + 1] = (value and 0xFF).toByte()
    }
}
