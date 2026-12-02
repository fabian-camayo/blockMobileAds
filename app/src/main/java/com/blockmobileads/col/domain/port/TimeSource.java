package com.blockmobileads.col.domain.port;

public interface TimeSource {
    /** Fecha local del dispositivo en formato yyyy-MM-dd. */
    String today();

    String nowIso();
}
