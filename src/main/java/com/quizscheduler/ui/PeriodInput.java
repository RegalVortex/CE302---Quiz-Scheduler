package com.quizscheduler.ui;

import java.util.OptionalInt;

public final class PeriodInput {

    public static final String DAYS_ERROR = "Number of days must be a whole number of at least 1.";
    public static final String SLOTS_ERROR = "Number of time slots per day must be a whole number of at least 1.";

    private PeriodInput() {
    }

    public static OptionalInt parseCount(String text) {
        if (text == null) {
            return OptionalInt.empty();
        }
        String trimmed = text.trim();
        if (!trimmed.matches("\\d{1,4}")) {
            return OptionalInt.empty();
        }
        int value = Integer.parseInt(trimmed);
        return value >= 1 ? OptionalInt.of(value) : OptionalInt.empty();
    }
}
