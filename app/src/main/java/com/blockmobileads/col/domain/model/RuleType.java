package com.blockmobileads.col.domain.model;

public enum RuleType {
    BLOCK("block"),
    ALLOW("allow");

    private final String value;

    RuleType(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }

    public static RuleType fromValue(String value) {
        return ALLOW.value.equals(value) ? ALLOW : BLOCK;
    }
}
