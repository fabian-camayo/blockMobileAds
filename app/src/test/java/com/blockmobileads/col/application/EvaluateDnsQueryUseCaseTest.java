package com.blockmobileads.col.application;

import com.blockmobileads.col.domain.model.BlockDecision;
import com.blockmobileads.col.domain.model.BlockKind;
import com.blockmobileads.col.domain.model.Blocklist;
import com.blockmobileads.col.domain.model.BlocklistEntry;
import com.blockmobileads.col.domain.model.Platform;
import com.blockmobileads.col.domain.rules.DomainMatcher;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class EvaluateDnsQueryUseCaseTest {

    private final EvaluateDnsQueryUseCase evaluate = new EvaluateDnsQueryUseCase();

    private static Blocklist list() {
        DomainMatcher<BlocklistEntry> blocked = new DomainMatcher<>();
        blocked.put("doubleclick.net", new BlocklistEntry(Platform.YOUTUBE, BlockKind.DNS_AD));
        DomainMatcher<Boolean> allowed = new DomainMatcher<>();
        allowed.put("safe.doubleclick.net", Boolean.TRUE);
        return new Blocklist(blocked, allowed);
    }

    @Test
    public void blocksListedDomainWithItsOrigin() {
        BlockDecision d = evaluate.evaluate(list(), true, "GoogleAds.g.DoubleClick.net.");
        assertTrue(d.blocked);
        assertEquals(Platform.YOUTUBE, d.platform);
        assertEquals(BlockKind.DNS_AD, d.kind);
    }

    @Test
    public void allowListAlwaysWins() {
        assertFalse(evaluate.evaluate(list(), true, "a.safe.doubleclick.net").blocked);
    }

    @Test
    public void pausedShieldOrUnknownDomainPasses() {
        assertFalse(evaluate.evaluate(list(), false, "doubleclick.net").blocked);
        assertFalse(evaluate.evaluate(list(), true, "google.com").blocked);
        assertFalse(evaluate.evaluate(list(), true, null).blocked);
        assertFalse(evaluate.evaluate(list(), true, "").blocked);
    }
}
