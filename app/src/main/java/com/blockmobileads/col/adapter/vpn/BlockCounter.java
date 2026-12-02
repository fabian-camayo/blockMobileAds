package com.blockmobileads.col.adapter.vpn;

import com.blockmobileads.col.domain.model.BlockKind;
import com.blockmobileads.col.domain.model.Platform;

import java.util.EnumMap;
import java.util.Map;

/** Acumula bloqueos en memoria para escribir en Room por lotes, no por consulta. */
final class BlockCounter {
    private final Map<Platform, Map<BlockKind, Long>> counts = new EnumMap<>(Platform.class);

    synchronized void add(Platform platform, BlockKind kind) {
        counts.computeIfAbsent(platform, p -> new EnumMap<>(BlockKind.class)).merge(kind, 1L, Long::sum);
    }

    /** Devuelve lo acumulado y empieza de cero. */
    synchronized Map<Platform, Map<BlockKind, Long>> drain() {
        Map<Platform, Map<BlockKind, Long>> copy = new EnumMap<>(Platform.class);
        for (Map.Entry<Platform, Map<BlockKind, Long>> e : counts.entrySet()) {
            copy.put(e.getKey(), new EnumMap<>(e.getValue()));
        }
        counts.clear();
        return copy;
    }
}
