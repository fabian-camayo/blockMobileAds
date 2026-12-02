package com.blockmobileads.col.adapter.persistence;

import com.blockmobileads.col.adapter.persistence.dao.DailyStatDao;
import com.blockmobileads.col.adapter.persistence.entity.DailyStatEntity;
import com.blockmobileads.col.domain.model.BlockKind;
import com.blockmobileads.col.domain.model.Platform;
import com.blockmobileads.col.domain.model.StatRow;
import com.blockmobileads.col.domain.port.StatsRepository;

import java.util.ArrayList;
import java.util.List;

public final class RoomStatsRepository implements StatsRepository {
    private final DailyStatDao dao;

    public RoomStatsRepository(DailyStatDao dao) {
        this.dao = dao;
    }

    @Override
    public void add(String day, Platform platform, BlockKind kind, long amount) {
        dao.add(day, platform.value(), kind.value(), amount);
    }

    @Override
    public List<StatRow> loadAll() {
        List<DailyStatEntity> rows = dao.loadAll();
        List<StatRow> out = new ArrayList<>(rows.size());
        for (DailyStatEntity e : rows) {
            out.add(new StatRow(e.day, Platform.fromValue(e.platform), BlockKind.fromValue(e.kind), e.count));
        }
        return out;
    }

    @Override
    public void clear() {
        dao.clear();
    }
}
