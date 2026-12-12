package com.quizscheduler.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;


public final class ValidationResult {
    private final boolean valid;
    private final List<String> errors;

    public ValidationResult(boolean valid, List<String> errors) {
        Objects.requireNonNull(errors, "errors");
        if (valid && !errors.isEmpty())
            throw new IllegalArgumentException("Valid result cannot contain errors");
        if (!valid && errors.isEmpty())
            throw new IllegalArgumentException("Invalid result requires diagnostics");
        this.valid = valid;
        this.errors = Collections.unmodifiableList(new ArrayList<>(errors));
    }

    public static ValidationResult success() { return new ValidationResult(true, List.of()); }
    public static ValidationResult failure(List<String> errors) {
        return new ValidationResult(false, errors);
    }
    public boolean isValid() { return valid; }
    public List<String> getErrors() { return errors; }
}

