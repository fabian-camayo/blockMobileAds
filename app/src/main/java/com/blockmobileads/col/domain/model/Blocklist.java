package com.blockmobileads.col.domain.model;

import com.blockmobileads.col.domain.rules.DomainMatcher;

/** Instantánea inmutable de lo que se bloquea y se permite; el servicio VPN la lee sin bloqueo. */
public final class Blocklist {
    public static final Blocklist EMPTY = new Blocklist(new DomainMatcher<>(), new DomainMatcher<>());

    public final DomainMatcher<BlocklistEntry> blocked;
    public final DomainMatcher<Boolean> allowed;

    public Blocklist(DomainMatcher<BlocklistEntry> blocked, DomainMatcher<Boolean> allowed) {
        this.blocked = blocked;
        this.allowed = allowed;
    }

    public int size() {
        return blocked.size();
    }
}
