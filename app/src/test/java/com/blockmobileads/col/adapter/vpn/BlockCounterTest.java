package com.blockmobileads.col.adapter.vpn;

import com.blockmobileads.col.domain.model.BlockKind;
import com.blockmobileads.col.domain.model.Platform;

import org.junit.Test;

import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public final class BlockCounterTest {

    @Test
    public void drainReturnsCountsAndResets() {
        BlockCounter c = new BlockCounter();
        c.add(Platform.YOUTUBE, BlockKind.DNS_AD);
        c.add(Platform.YOUTUBE, BlockKind.DNS_AD);
        c.add(Platform.OTHER, BlockKind.DNS_TRACKER);

        Map<Platform, Map<BlockKind, Long>> first = c.drain();
        assertEquals(2L, (long) first.get(Platform.YOUTUBE).get(BlockKind.DNS_AD));
        assertEquals(1L, (long) first.get(Platform.OTHER).get(BlockKind.DNS_TRACKER));
        assertTrue(c.drain().isEmpty());
    }
}
