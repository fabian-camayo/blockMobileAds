package com.blockmobileads.col.domain.model;

/** Contador agregado de un día; no guarda dominios ni horas (privacidad P-3). */
public final class StatRow {
    public final String day;
    public final Platform platform;
    public final BlockKind kind;
    public final long count;

    public StatRow(String day, Platform platform, BlockKind kind, long count) {
        this.day = day;
        this.platform = platform;
        this.kind = kind;
        this.count = count;
    }
}
