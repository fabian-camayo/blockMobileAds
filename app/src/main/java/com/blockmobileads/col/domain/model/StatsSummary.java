package com.blockmobileads.col.domain.model;

import java.util.EnumMap;
import java.util.Map;

public final class StatsSummary {
    public long today;
    public long total;
    public final Map<Platform, PlatformStats> byPlatform = new EnumMap<>(Platform.class);

    public StatsSummary() {
        for (Platform p : Platform.values()) byPlatform.put(p, new PlatformStats());
    }
}
