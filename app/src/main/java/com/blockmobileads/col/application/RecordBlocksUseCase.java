package com.blockmobileads.col.application;

import com.blockmobileads.col.domain.model.BlockKind;
import com.blockmobileads.col.domain.model.Platform;
import com.blockmobileads.col.domain.port.StatsRepository;
import com.blockmobileads.col.domain.port.TimeSource;

import java.util.Map;

/** Suma bloqueos al contador del día actual. */
public final class RecordBlocksUseCase {
    private final StatsRepository stats;
    private final TimeSource time;

    public RecordBlocksUseCase(StatsRepository stats, TimeSource time) {
        this.stats = stats;
        this.time = time;
    }

    public void record(Platform platform, BlockKind kind, long amount) {
        if (amount <= 0) return;
        stats.add(time.today(), platform, kind, amount);
    }

    public void record(Map<Platform, Map<BlockKind, Long>> counts) {
        String today = time.today();
        for (Map.Entry<Platform, Map<BlockKind, Long>> byPlatform : counts.entrySet()) {
            for (Map.Entry<BlockKind, Long> byKind : byPlatform.getValue().entrySet()) {
                long amount = byKind.getValue();
                if (amount > 0) stats.add(today, byPlatform.getKey(), byKind.getKey(), amount);
            }
        }
    }
}
