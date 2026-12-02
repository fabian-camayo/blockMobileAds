package com.blockmobileads.col.application;

import com.blockmobileads.col.domain.port.StatsRepository;

public final class ResetStatsUseCase {
    private final StatsRepository stats;

    public ResetStatsUseCase(StatsRepository stats) {
        this.stats = stats;
    }

    public void reset() {
        stats.clear();
    }
}
