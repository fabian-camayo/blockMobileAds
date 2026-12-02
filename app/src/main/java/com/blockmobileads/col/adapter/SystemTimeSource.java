package com.blockmobileads.col.adapter;

import com.blockmobileads.col.domain.port.TimeSource;

import java.time.Instant;
import java.time.LocalDate;

public final class SystemTimeSource implements TimeSource {
    @Override
    public String today() {
        return LocalDate.now().toString();
    }

    @Override
    public String nowIso() {
        return Instant.now().toString();
    }
}
