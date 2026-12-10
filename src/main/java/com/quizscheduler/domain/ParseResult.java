package com.quizscheduler.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class ParseResult<T> {
    private final T data; 
    private final List<String> errors;

    public ParseResult(T data, List<String> errors) {
        Objects.requireNonNull(errors, "errors");
        this.errors = Collections.unmodifiableList(new ArrayList<>(errors));
        if (!errors.isEmpty() && data != null)
            throw new IllegalArgumentException("Rejected input must not expose accepted data");
        this.data = data;
    }

    public static <T> ParseResult<T> success(T data) {
        return new ParseResult<>(Objects.requireNonNull(data, "data"), List.of());
    }

    public static <T> ParseResult<T> failure(List<String> errors) {
        if (Objects.requireNonNull(errors, "errors").isEmpty())
            throw new IllegalArgumentException("Failure requires at least one diagnostic");
        return new ParseResult<>(null, errors);
    }

    public Optional<T> getData() { return Optional.ofNullable(data); }
    public List<String> getErrors() { return errors; }
    public boolean isValid() { return errors.isEmpty() && data != null; }
}
