package com.blockmobileads.col.domain.model;

public enum BlockKind {
    DNS_AD("dns_ad"),
    DNS_TRACKER("dns_tracker"),
    SCREEN_AD("screen_ad");

    private final String value;

    BlockKind(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }

    public static BlockKind fromValue(String value) {
        for (BlockKind k : values()) {
            if (k.value.equals(value)) return k;
        }
        return DNS_AD;
    }
}
