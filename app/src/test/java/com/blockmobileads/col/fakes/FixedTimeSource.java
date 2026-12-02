package com.blockmobileads.col.fakes;

import com.blockmobileads.col.domain.port.TimeSource;

public final class FixedTimeSource implements TimeSource {
    public String today = "2026-12-01";
    public String now = "2026-12-01T15:00:00Z";

    @Override
    public String today() {
        return today;
    }

    @Override
    public String nowIso() {
        return now;
    }
}
