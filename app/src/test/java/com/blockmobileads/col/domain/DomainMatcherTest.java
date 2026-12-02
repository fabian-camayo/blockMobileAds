package com.blockmobileads.col.domain;

import com.blockmobileads.col.domain.rules.DomainMatcher;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public final class DomainMatcherTest {

    @Test
    public void matchesDomainAndSubdomains() {
        DomainMatcher<String> m = new DomainMatcher<>();
        m.put("doubleclick.net", "ads");
        assertEquals("ads", m.match("doubleclick.net"));
        assertEquals("ads", m.match("googleads.g.doubleclick.net"));
    }

    @Test
    public void doesNotMatchPartialLabel() {
        DomainMatcher<String> m = new DomainMatcher<>();
        m.put("doubleclick.net", "ads");
        assertNull(m.match("notdoubleclick.net"));
        assertNull(m.match("doubleclick.net.evil.org"));
        assertNull(m.match("net"));
    }

    @Test
    public void mostSpecificSuffixWins() {
        DomainMatcher<String> m = new DomainMatcher<>();
        m.put("example.com", "general");
        m.put("ads.example.com", "specific");
        assertEquals("specific", m.match("x.ads.example.com"));
        assertEquals("general", m.match("www.example.com"));
    }

    @Test
    public void putIfAbsentKeepsFirstOwner() {
        DomainMatcher<String> m = new DomainMatcher<>();
        m.putIfAbsent("a.com", "first");
        m.putIfAbsent("a.com", "second");
        assertEquals("first", m.match("a.com"));
        assertEquals(1, m.size());
    }
}
