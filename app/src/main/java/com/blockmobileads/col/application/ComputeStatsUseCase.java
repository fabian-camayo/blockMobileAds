package com.blockmobileads.col.application;

import com.blockmobileads.col.domain.model.PlatformStats;
import com.blockmobileads.col.domain.model.StatRow;
import com.blockmobileads.col.domain.model.StatsSummary;
import com.blockmobileads.col.domain.port.StatsRepository;
import com.blockmobileads.col.domain.port.TimeSource;

/** Hoy y total, por plataforma y por tipo. Siempre trae las cinco agrupaciones, con ceros si no hay datos. */
public final class ComputeStatsUseCase {
    private final StatsRepository stats;
    private final TimeSource time;

    public ComputeStatsUseCase(StatsRepository stats, TimeSource time) {
        this.stats = stats;
        this.time = time;
    }

    public StatsSummary compute() {
        String today = time.today();
        StatsSummary summary = new StatsSummary();
        for (StatRow row : stats.loadAll()) {
            PlatformStats p = summary.byPlatform.get(row.platform);
            p.total += row.count;
            p.totalByKind.merge(row.kind, row.count, Long::sum);
            summary.total += row.count;
            if (today.equals(row.day)) {
                p.today += row.count;
                p.todayByKind.merge(row.kind, row.count, Long::sum);
                summary.today += row.count;
            }
        }
        return summary;
    }
}
