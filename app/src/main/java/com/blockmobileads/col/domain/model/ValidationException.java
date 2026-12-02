package com.blockmobileads.col.domain.model;

import java.util.Collections;
import java.util.List;

public final class ValidationException extends RuntimeException {
    private final List<ValidationError> errors;

    public ValidationException(List<ValidationError> errors) {
        super("validation failed: " + errors.size());
        this.errors = Collections.unmodifiableList(errors);
    }

    public List<ValidationError> errors() {
        return errors;
    }
}
