package com.blockmobileads.col.domain.port;

import com.blockmobileads.col.domain.model.BlockKind;
import com.blockmobileads.col.domain.model.Platform;
import com.blockmobileads.col.domain.model.StatRow;

import java.util.List;

public interface StatsRepository {
    /** Suma {@code amount} al contador del día; lo crea si no existe. */
    void add(String day, Platform platform, BlockKind kind, long amount);

    List<StatRow> loadAll();

    void clear();
}
