package com.blockmobileads.col.domain;

import com.blockmobileads.col.domain.rules.HostsParser;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class HostsParserTest {

    @Test
    public void readsHostsFormatWithAnyAddress() {
        assertEquals(List.of("ads.example.com"), HostsParser.parseLine("0.0.0.0 ads.example.com"));
        assertEquals(List.of("ads.example.com"), HostsParser.parseLine("127.0.0.1\tads.example.com"));
        assertEquals(List.of("ads.example.com"), HostsParser.parseLine(":: ads.example.com"));
    }

    @Test
    public void hostsLineMayListSeveralDomains() {
        assertEquals(List.of("a.com", "b.com"), HostsParser.parseLine("0.0.0.0 a.com b.com"));
    }

    @Test
    public void readsOneDomainPerLineAndNormalizes() {
        assertEquals(List.of("tracker.example.com"), HostsParser.parseLine("  Tracker.Example.COM.  "));
    }

    @Test
    public void acceptsWildcardsAndAdblockSyntax() {
        assertEquals(List.of("ads.example.com"), HostsParser.parseLine("*.ads.example.com"));
        assertEquals(List.of("ads.example.com"), HostsParser.parseLine("||ads.example.com^"));
    }

    @Test
    public void ignoresCommentsBlankLinesAndLocalhost() {
        assertTrue(HostsParser.parseLine("# comentario").isEmpty());
        assertTrue(HostsParser.parseLine("! adblock comment").isEmpty());
        assertTrue(HostsParser.parseLine("   ").isEmpty());
        assertTrue(HostsParser.parseLine("127.0.0.1 localhost").isEmpty());
        assertTrue(HostsParser.parseLine("127.0.0.1 localhost.localdomain").isEmpty());
        assertEquals(List.of("a.com"), HostsParser.parseLine("0.0.0.0 a.com # trailing"));
    }

    @Test
    public void contentDetectionSeparatesCommentsFromGarbage() {
        assertFalse(HostsParser.isContent("# solo comentario"));
        assertFalse(HostsParser.isContent(""));
        assertTrue(HostsParser.isContent("no válido"));
    }

    @Test
    public void parseDeduplicatesKeepingOrder() {
        List<String> out = HostsParser.parse(Arrays.asList("b.com", "0.0.0.0 a.com", "B.com", "# x"));
        assertEquals(List.of("b.com", "a.com"), out);
    }
}
