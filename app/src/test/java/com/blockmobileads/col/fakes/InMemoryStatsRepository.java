package com.blockmobileads.col.fakes;

import com.blockmobileads.col.domain.model.BlockKind;
import com.blockmobileads.col.domain.model.Platform;
import com.blockmobileads.col.domain.model.StatRow;
import com.blockmobileads.col.domain.port.StatsRepository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class InMemoryStatsRepository implements StatsRepository {
    private final Map<String, StatRow> rows = new LinkedHashMap<>();

    @Override
    public void add(String day, Platform platform, BlockKind kind, long amount) {
        String key = day + '|' + platform.value() + '|' + kind.value();
        StatRow old = rows.get(key);
        rows.put(key, new StatRow(day, platform, kind, (old == null ? 0 : old.count) + amount));
    }

    @Override
    public List<StatRow> loadAll() {
        return new ArrayList<>(rows.values());
    }

    @Override
    public void clear() {
        rows.clear();
    }
}
