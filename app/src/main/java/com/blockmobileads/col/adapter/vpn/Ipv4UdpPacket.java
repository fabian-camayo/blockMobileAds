package com.blockmobileads.col.adapter.vpn;

import java.util.Arrays;

/** Datagrama UDP sobre IPv4 leído del TUN. Solo lo justo para responder consultas DNS. */
final class Ipv4UdpPacket {
    private static final int IPV4_HEADER = 20;
    private static final int UDP_HEADER = 8;
    private static final int PROTOCOL_UDP = 17;
    private static final int DEFAULT_TTL = 64;

    final byte[] sourceAddress;
    final byte[] destinationAddress;
    final int sourcePort;
    final int destinationPort;
    final byte[] payload;

    private Ipv4UdpPacket(byte[] src, byte[] dst, int srcPort, int dstPort, byte[] payload) {
        this.sourceAddress = src;
        this.destinationAddress = dst;
        this.sourcePort = srcPort;
        this.destinationPort = dstPort;
        this.payload = payload;
    }

    /** null si no es IPv4 + UDP, viene fragmentado o las longitudes no cuadran. */
    static Ipv4UdpPacket parse(byte[] buf, int len) {
        if (buf == null || len < IPV4_HEADER + UDP_HEADER || len > buf.length) return null;
        if ((buf[0] >> 4 & 0x0F) != 4) return null;
        int ihl = (buf[0] & 0x0F) * 4;
        int total = u16(buf, 2);
        if (ihl < IPV4_HEADER || total > len || total < ihl + UDP_HEADER) return null;
        if ((buf[9] & 0xFF) != PROTOCOL_UDP) return null;
        if ((u16(buf, 6) & 0x3FFF) != 0) return null;

        int udpLen = u16(buf, ihl + 4);
        if (udpLen < UDP_HEADER || ihl + udpLen > total) return null;
        return new Ipv4UdpPacket(
                Arrays.copyOfRange(buf, 12, 16),
                Arrays.copyOfRange(buf, 16, 20),
                u16(buf, ihl),
                u16(buf, ihl + 2),
                Arrays.copyOfRange(buf, ihl + UDP_HEADER, ihl + udpLen));
    }

    /** Respuesta al mismo flujo: origen y destino invertidos. UDP sobre IPv4 admite suma de verificación 0. */
    static byte[] buildReply(Ipv4UdpPacket request, byte[] payload) {
        int total = IPV4_HEADER + UDP_HEADER + payload.length;
        byte[] out = new byte[total];
        out[0] = 0x45;
        put16(out, 2, total);
        out[8] = (byte) DEFAULT_TTL;
        out[9] = (byte) PROTOCOL_UDP;
        System.arraycopy(request.destinationAddress, 0, out, 12, 4);
        System.arraycopy(request.sourceAddress, 0, out, 16, 4);
        put16(out, 10, checksum(out, 0, IPV4_HEADER));

        put16(out, IPV4_HEADER, request.destinationPort);
        put16(out, IPV4_HEADER + 2, request.sourcePort);
        put16(out, IPV4_HEADER + 4, UDP_HEADER + payload.length);
        System.arraycopy(payload, 0, out, IPV4_HEADER + UDP_HEADER, payload.length);
        return out;
    }

    static int checksum(byte[] buf, int offset, int length) {
        long sum = 0;
        for (int i = offset; i < offset + length - 1; i += 2) sum += u16(buf, i);
        if ((length & 1) != 0) sum += (buf[offset + length - 1] & 0xFF) << 8;
        while ((sum >> 16) != 0) sum = (sum & 0xFFFF) + (sum >> 16);
        return (int) (~sum & 0xFFFF);
    }

    static int u16(byte[] buf, int offset) {
        return ((buf[offset] & 0xFF) << 8) | (buf[offset + 1] & 0xFF);
    }

    private static void put16(byte[] buf, int offset, int value) {
        buf[offset] = (byte) (value >> 8);
        buf[offset + 1] = (byte) value;
    }
}
