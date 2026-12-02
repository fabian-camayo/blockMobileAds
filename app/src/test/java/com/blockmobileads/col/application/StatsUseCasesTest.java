package com.blockmobileads.col.application;

import com.blockmobileads.col.domain.model.BlockKind;
import com.blockmobileads.col.domain.model.Platform;
import com.blockmobileads.col.domain.model.StatsSummary;
import com.blockmobileads.col.fakes.FixedTimeSource;
import com.blockmobileads.col.fakes.InMemoryStatsRepository;

import org.junit.Test;

import java.util.EnumMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;

public final class StatsUseCasesTest {

    private final InMemoryStatsRepository repo = new InMemoryStatsRepository();
    private final FixedTimeSource time = new FixedTimeSource();
    private final RecordBlocksUseCase record = new RecordBlocksUseCase(repo, time);
    private final ComputeStatsUseCase compute = new ComputeStatsUseCase(repo, time);

    @Test
    public void todayAndTotalByPlatformAndKind() {
        time.today = "2026-11-30";
        record.record(Platform.YOUTUBE, BlockKind.DNS_AD, 5);
        time.today = "2026-12-01";
        record.record(Platform.YOUTUBE, BlockKind.DNS_AD, 2);
        record.record(Platform.YOUTUBE, BlockKind.SCREEN_AD, 1);
        record.record(Platform.TIKTOK, BlockKind.DNS_TRACKER, 3);

        StatsSummary s = compute.compute();
        assertEquals(6, s.today);
        assertEquals(11, s.total);
        assertEquals(3, s.byPlatform.get(Platform.YOUTUBE).today);
        assertEquals(8, s.byPlatform.get(Platform.YOUTUBE).total);
        assertEquals(7L, (long) s.byPlatform.get(Platform.YOUTUBE).totalByKind.get(BlockKind.DNS_AD));
        assertEquals(1L, (long) s.byPlatform.get(Platform.YOUTUBE).todayByKind.get(BlockKind.SCREEN_AD));
        assertEquals(0, s.byPlatform.get(Platform.FACEBOOK).total);
    }

    @Test
    public void batchRecordIgnoresZeroAndSumsTheRest() {
        Map<Platform, Map<BlockKind, Long>> batch = new EnumMap<>(Platform.class);
        Map<BlockKind, Long> other = new EnumMap<>(BlockKind.class);
        other.put(BlockKind.DNS_AD, 4L);
        other.put(BlockKind.DNS_TRACKER, 0L);
        batch.put(Platform.OTHER, other);
        record.record(batch);
        record.record(batch);
        record.record(Platform.OTHER, BlockKind.DNS_AD, -3);

        assertEquals(8, compute.compute().today);
        assertEquals(1, repo.loadAll().size());
    }

    @Test
    public void resetClearsEverything() {
        record.record(Platform.FACEBOOK, BlockKind.DNS_AD, 9);
        new ResetStatsUseCase(repo).reset();
        StatsSummary s = compute.compute();
        assertEquals(0, s.today);
        assertEquals(0, s.total);
        assertEquals(Platform.values().length, s.byPlatform.size());
    }
}
