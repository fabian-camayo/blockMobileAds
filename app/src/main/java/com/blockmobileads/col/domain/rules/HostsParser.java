package com.blockmobileads.col.domain.rules;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Lee listas en formato hosts («0.0.0.0 dominio») o un dominio por línea. */
public final class HostsParser {

    private static final Set<String> RESERVED = Set.of(
            "localhost.localdomain", "local.host", "ip6-localhost.localdomain");

    private HostsParser() {
    }

    public static List<String> parse(Iterable<String> lines) {
        Set<String> out = new LinkedHashSet<>();
        for (String line : lines) out.addAll(parseLine(line));
        return new ArrayList<>(out);
    }

    /** Dominios válidos de una línea; vacío si es comentario, está vacía o no trae ninguno. */
    public static List<String> parseLine(String line) {
        if (!isContent(line)) return Collections.emptyList();
        String body = stripComment(line).trim();
        String[] tokens = body.split("\\s+");
        int first = isAddress(tokens[0]) ? 1 : 0;
        // Sin dirección delante la línea es un único dominio; con dirección, hosts admite varios.
        int last = first == 0 ? 1 : tokens.length;
        List<String> domains = new ArrayList<>();
        for (int i = first; i < last; i++) {
            String d = DomainNames.normalize(tokens[i]);
            if (DomainNames.isValid(d) && !RESERVED.contains(d)) domains.add(d);
        }
        return domains;
    }

    /** Línea con algo que no sea espacio ni comentario. */
    public static boolean isContent(String line) {
        return line != null && !stripComment(line).trim().isEmpty();
    }

    private static String stripComment(String line) {
        int hash = line.indexOf('#');
        String s = hash >= 0 ? line.substring(0, hash) : line;
        return s.startsWith("!") ? "" : s;
    }

    private static boolean isAddress(String token) {
        if (token.indexOf(':') >= 0) return true;
        for (int i = 0; i < token.length(); i++) {
            char c = token.charAt(i);
            if (c != '.' && (c < '0' || c > '9')) return false;
        }
        return !token.isEmpty();
    }
}
