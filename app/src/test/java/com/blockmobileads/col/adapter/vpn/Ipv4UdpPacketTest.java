package com.blockmobileads.col.adapter.vpn;

import org.junit.Test;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

public final class Ipv4UdpPacketTest {

    private static final byte[] CLIENT = {10, 111, (byte) 222, 1};
    private static final byte[] DNS = {10, 111, (byte) 222, 2};

    static byte[] udp(byte[] src, byte[] dst, int srcPort, int dstPort, byte[] payload) {
        int total = 28 + payload.length;
        byte[] p = new byte[total];
        p[0] = 0x45;
        p[2] = (byte) (total >> 8);
        p[3] = (byte) total;
        p[8] = 64;
        p[9] = 17;
        System.arraycopy(src, 0, p, 12, 4);
        System.arraycopy(dst, 0, p, 16, 4);
        p[20] = (byte) (srcPort >> 8);
        p[21] = (byte) srcPort;
        p[22] = (byte) (dstPort >> 8);
        p[23] = (byte) dstPort;
        p[24] = (byte) ((8 + payload.length) >> 8);
        p[25] = (byte) (8 + payload.length);
        System.arraycopy(payload, 0, p, 28, payload.length);
        return p;
    }

    @Test
    public void parsesUdpDatagram() {
        byte[] payload = DnsMessageTest.query("a.com", 3);
        byte[] raw = udp(CLIENT, DNS, 40000, 53, payload);
        Ipv4UdpPacket p = Ipv4UdpPacket.parse(raw, raw.length);
        assertNotNull(p);
        assertEquals(40000, p.sourcePort);
        assertEquals(53, p.destinationPort);
        assertArrayEquals(CLIENT, p.sourceAddress);
        assertArrayEquals(payload, p.payload);
    }

    @Test
    public void replySwapsEndpointsAndHasValidChecksum() {
        byte[] raw = udp(CLIENT, DNS, 40000, 53, new byte[]{1, 2, 3});
        byte[] reply = Ipv4UdpPacket.buildReply(Ipv4UdpPacket.parse(raw, raw.length), new byte[]{9, 8, 7, 6});

        Ipv4UdpPacket parsed = Ipv4UdpPacket.parse(reply, reply.length);
        assertNotNull(parsed);
        assertArrayEquals(DNS, parsed.sourceAddress);
        assertArrayEquals(CLIENT, parsed.destinationAddress);
        assertEquals(53, parsed.sourcePort);
        assertEquals(40000, parsed.destinationPort);
        assertArrayEquals(new byte[]{9, 8, 7, 6}, parsed.payload);
        // Una cabecera IPv4 correcta suma 0 al recalcular incluyendo su propio campo de verificación.
        assertEquals(0, Ipv4UdpPacket.checksum(reply, 0, 20));
    }

    @Test
    public void rejectsNonUdpFragmentsAndBadLengths() {
        byte[] raw = udp(CLIENT, DNS, 1, 53, new byte[4]);

        byte[] tcp = raw.clone();
        tcp[9] = 6;
        assertNull(Ipv4UdpPacket.parse(tcp, tcp.length));

        byte[] v6 = raw.clone();
        v6[0] = 0x60;
        assertNull(Ipv4UdpPacket.parse(v6, v6.length));

        byte[] fragment = raw.clone();
        fragment[6] = 0x20;
        assertNull(Ipv4UdpPacket.parse(fragment, fragment.length));

        assertNull(Ipv4UdpPacket.parse(raw, raw.length - 1));
        assertNull(Ipv4UdpPacket.parse(raw, 10));
        assertNull(Ipv4UdpPacket.parse(null, 0));
    }
}
