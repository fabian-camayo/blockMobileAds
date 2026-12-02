package com.blockmobileads.col.domain.model;

public final class ValidationError {
    public static final String DOMAIN_INVALID = "domain_invalid";

    public final String field;
    public final String code;

    public ValidationError(String field, String code) {
        this.field = field;
        this.code = code;
    }
}
