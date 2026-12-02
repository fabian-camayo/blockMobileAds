package com.blockmobileads.col.adapter.vpn;

import org.junit.Test;

import java.io.ByteArrayOutputStream;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public final class DnsMessageTest {

    /** Consulta A con RD=1 y un registro OPT (EDNS) adicional, como la manda Android. */
    static byte[] query(String name, int id) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(id >> 8);
        out.write(id);
        out.write(0x01);
        out.write(0x00);
        out.write(0); out.write(1);
        out.write(0); out.write(0);
        out.write(0); out.write(0);
        out.write(0); out.write(1);
        for (String label : name.split("\\.")) {
            out.write(label.length());
            out.writeBytes(label.getBytes());
        }
        out.write(0);
        out.write(0); out.write(1);
        out.write(0); out.write(1);
        out.writeBytes(new byte[]{0, 0, 41, 0x10, 0, 0, 0, 0, 0, 0, 0});
        return out.toByteArray();
    }

    @Test
    public void readsQuestionNameInLowercase() {
        assertEquals("ads.tiktok.com", DnsMessage.questionName(query("Ads.TikTok.com", 7)));
    }

    @Test
    public void nxdomainKeepsIdAndQuestionAndDropsAdditional() {
        byte[] q = query("doubleclick.net", 0xBEEF);
        byte[] r = DnsMessage.nxdomain(q);
        int questionEnd = 12 + "doubleclick.net".length() + 2 + 4;
        assertEquals(questionEnd, r.length);
        assertEquals((byte) 0xBE, r[0]);
        assertEquals((byte) 0xEF, r[1]);
        assertEquals(0x81, r[2] & 0xFF);
        assertEquals(0x83, r[3] & 0xFF);
        assertArrayEquals(new byte[]{0, 1, 0, 0, 0, 0, 0, 0}, java.util.Arrays.copyOfRange(r, 4, 12));
        assertArrayEquals(java.util.Arrays.copyOfRange(q, 12, questionEnd), java.util.Arrays.copyOfRange(r, 12, questionEnd));
    }

    @Test
    public void rejectsResponsesCompressionAndTruncation() {
        byte[] q = query("a.com", 1);
        byte[] response = q.clone();
        response[2] |= (byte) 0x80;
        assertNull(DnsMessage.questionName(response));

        byte[] pointer = q.clone();
        pointer[12] = (byte) 0xC0;
        assertNull(DnsMessage.questionName(pointer));

        assertNull(DnsMessage.questionName(java.util.Arrays.copyOf(q, 15)));
        assertNull(DnsMessage.questionName(null));
        assertNull(DnsMessage.nxdomain(new byte[5]));
    }

    @Test
    public void rejectsMoreThanOneQuestion() {
        byte[] q = query("a.com", 1);
        q[5] = 2;
        assertNull(DnsMessage.questionName(q));
    }
}
