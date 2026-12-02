package com.blockmobileads.col.domain.model;

/** Dominio que el usuario bloquea o permite siempre. */
public final class CustomRule {
    public final String domain;
    public final RuleType type;
    public final String createdAt;

    public CustomRule(String domain, RuleType type, String createdAt) {
        this.domain = domain;
        this.type = type;
        this.createdAt = createdAt;
    }
}
