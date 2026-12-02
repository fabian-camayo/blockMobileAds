package com.blockmobileads.col.domain;

import com.blockmobileads.col.domain.rules.DomainNames;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class DomainNamesTest {

    @Test
    public void normalizeStripsUrlParts() {
        assertEquals("tracker.example.com", DomainNames.normalize("https://Tracker.Example.com/pixel?id=1"));
        assertEquals("example.com", DomainNames.normalize("http://user@example.com:8080/x"));
        assertEquals("example.com", DomainNames.normalize("example.com."));
        assertEquals("", DomainNames.normalize(null));
    }

    @Test
    public void validDomains() {
        assertTrue(DomainNames.isValid("example.com"));
        assertTrue(DomainNames.isValid("a-b.c_d.example.co"));
        assertTrue(DomainNames.isValid("x1.example.com"));
    }

    @Test
    public void invalidDomains() {
        assertFalse(DomainNames.isValid(""));
        assertFalse(DomainNames.isValid("localhost"));
        assertFalse(DomainNames.isValid("no válido"));
        assertFalse(DomainNames.isValid("-bad.com"));
        assertFalse(DomainNames.isValid("bad-.com"));
        assertFalse(DomainNames.isValid("a..com"));
        assertFalse(DomainNames.isValid("0.0.0.0"));
        assertFalse(DomainNames.isValid("192.168.1.1"));
    }

    @Test
    public void lengthLimits() {
        String label63 = "a".repeat(63);
        assertTrue(DomainNames.isValid(label63 + ".com"));
        assertFalse(DomainNames.isValid("a".repeat(64) + ".com"));
        String longName = (label63 + ".").repeat(4) + "com";
        assertFalse(DomainNames.isValid(longName));
    }
}
