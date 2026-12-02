package com.blockmobileads.col.application;

import com.blockmobileads.col.domain.model.BlockDecision;
import com.blockmobileads.col.domain.model.Blocklist;
import com.blockmobileads.col.domain.model.BlocklistEntry;
import com.blockmobileads.col.domain.rules.DomainNames;

/** Decide si una consulta DNS se bloquea. La lista blanca del usuario gana siempre. */
public final class EvaluateDnsQueryUseCase {

    public BlockDecision evaluate(Blocklist list, boolean enabled, String host) {
        if (!enabled || host == null) return BlockDecision.ALLOW;
        String name = DomainNames.normalize(host);
        if (name.isEmpty() || list.allowed.match(name) != null) return BlockDecision.ALLOW;
        BlocklistEntry entry = list.blocked.match(name);
        return entry == null ? BlockDecision.ALLOW : BlockDecision.block(entry.platform, entry.kind);
    }
}
