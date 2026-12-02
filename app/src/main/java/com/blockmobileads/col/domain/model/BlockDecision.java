package com.blockmobileads.col.domain.model;

public final class BlockDecision {
    public static final BlockDecision ALLOW = new BlockDecision(false, null, null);

    public final boolean blocked;
    public final Platform platform;
    public final BlockKind kind;

    private BlockDecision(boolean blocked, Platform platform, BlockKind kind) {
        this.blocked = blocked;
        this.platform = platform;
        this.kind = kind;
    }

    public static BlockDecision block(Platform platform, BlockKind kind) {
        return new BlockDecision(true, platform, kind);
    }
}
