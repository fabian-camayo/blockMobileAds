package com.blockmobileads.col.adapter.vpn;

import com.blockmobileads.col.domain.rules.ShieldLimits;

import java.util.Locale;

/** Lectura de la pregunta de una consulta DNS y construcción de la respuesta NXDOMAIN (RFC 1035). */
final class DnsMessage {
    private static final int HEADER = 12;
    private static final int QTYPE_QCLASS = 4;
    private static final int RCODE_NXDOMAIN = 3;

    private DnsMessage() {
    }

    /** Nombre consultado en minúsculas y sin punto final; null si no es una consulta de una sola pregunta bien formada. */
    static String questionName(byte[] dns) {
        if (questionEnd(dns) < 0) return null;
        StringBuilder name = new StringBuilder();
        int i = HEADER;
        while (dns[i] != 0) {
            int len = dns[i] & 0xFF;
            if (name.length() > 0) name.append('.');
            for (int k = 1; k <= len; k++) name.append((char) (dns[i + k] & 0xFF));
            i += len + 1;
        }
        return name.toString().toLowerCase(Locale.ROOT);
    }

    /** Misma cabecera e id, QR=1, RA=1, RCODE=3 y la pregunta original; sin respuestas ni registros adicionales. */
    static byte[] nxdomain(byte[] query) {
        int end = questionEnd(query);
        if (end < 0) return null;
        byte[] out = new byte[end];
        System.arraycopy(query, 0, out, 0, end);
        // Conserva opcode y RD de la consulta; marca respuesta.
        out[2] = (byte) (0x80 | (query[2] & 0x79));
        out[3] = (byte) (0x80 | RCODE_NXDOMAIN);
        for (int i = 6; i < HEADER; i++) out[i] = 0;
        return out;
    }

    /** Desplazamiento justo después de QTYPE/QCLASS, o −1 si el mensaje no sirve. */
    private static int questionEnd(byte[] dns) {
        if (dns == null || dns.length < HEADER + 1 + QTYPE_QCLASS) return -1;
        if ((dns[2] & 0x80) != 0) return -1;
        if (Ipv4UdpPacket.u16(dns, 4) != 1) return -1;
        int i = HEADER;
        int nameLength = 0;
        while (true) {
            if (i >= dns.length) return -1;
            int len = dns[i] & 0xFF;
            if (len == 0) break;
            // La pregunta de una consulta nunca usa compresión; un puntero aquí es un mensaje malicioso o roto.
            if ((len & 0xC0) != 0 || len > ShieldLimits.MAX_LABEL_LENGTH) return -1;
            nameLength += len + (nameLength == 0 ? 0 : 1);
            if (nameLength > ShieldLimits.MAX_DOMAIN_LENGTH) return -1;
            i += len + 1;
        }
        int end = i + 1 + QTYPE_QCLASS;
        return end <= dns.length ? end : -1;
    }
}
