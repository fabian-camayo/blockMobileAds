package com.blockmobileads.col.domain.rules;

import java.util.HashMap;
import java.util.Map;

/** Índice de dominios con coincidencia por etiqueta completa: «ads.x.com» cubre «a.ads.x.com», no «myads.x.com». */
public final class DomainMatcher<T> {
    private final Map<String, T> entries = new HashMap<>();

    public void put(String domain, T value) {
        entries.put(domain, value);
    }

    public void putIfAbsent(String domain, T value) {
        entries.putIfAbsent(domain, value);
    }

    /** Valor del sufijo más específico que coincide con {@code host}; null si ninguno. */
    public T match(String host) {
        String h = host;
        while (true) {
            T value = entries.get(h);
            if (value != null) return value;
            int dot = h.indexOf('.');
            if (dot < 0) return null;
            h = h.substring(dot + 1);
        }
    }

    public int size() {
        return entries.size();
    }
}
