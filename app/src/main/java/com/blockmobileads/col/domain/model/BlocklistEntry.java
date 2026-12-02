package com.blockmobileads.col.domain.model;

/** Origen de un dominio bloqueado: a qué lista pertenece y de qué tipo es. */
public final class BlocklistEntry {
    public final Platform platform;
    public final BlockKind kind;

    public BlocklistEntry(Platform platform, BlockKind kind) {
        this.platform = platform;
        this.kind = kind;
    }
}
