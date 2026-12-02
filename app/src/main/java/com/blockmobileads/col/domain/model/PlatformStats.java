package com.blockmobileads.col.domain.model;

import java.util.EnumMap;
import java.util.Map;

public final class PlatformStats {
    public long today;
    public long total;
    public final Map<BlockKind, Long> todayByKind = new EnumMap<>(BlockKind.class);
    public final Map<BlockKind, Long> totalByKind = new EnumMap<>(BlockKind.class);

    public PlatformStats() {
        for (BlockKind k : BlockKind.values()) {
            todayByKind.put(k, 0L);
            totalByKind.put(k, 0L);
        }
    }
}
