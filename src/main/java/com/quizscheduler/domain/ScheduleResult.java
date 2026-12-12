package com.quizscheduler.domain;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;


public final class ScheduleResult implements Serializable {
    @Serial private static final long serialVersionUID = 1L;

    private final GenerationStatus status;
    private final Schedule schedule; 
    private final Integer suggestedDays; 
    private final String message;

    public ScheduleResult(GenerationStatus status, Schedule schedule, Integer suggestedDays,
                          String message) {
        this.status = Objects.requireNonNull(status, "status");
        if (status == GenerationStatus.SUCCESS && schedule == null)
            throw new IllegalArgumentException("SUCCESS needs a schedule");
        if (status != GenerationStatus.SUCCESS && schedule != null)
            throw new IllegalArgumentException("Only SUCCESS may contain a schedule");
        if (suggestedDays != null && suggestedDays < 1)
            throw new IllegalArgumentException("suggestedDays must be positive");
        this.schedule = schedule;
        this.suggestedDays = suggestedDays;
        this.message = Objects.requireNonNull(message, "message");
    }

    public ScheduleResult(GenerationStatus status, Schedule schedule, String message) {
        this(status, schedule, null, message);
    }

    public ScheduleResult(GenerationStatus status, String message) {
        this(status, null, null, message);
    }

    public GenerationStatus getStatus() { return status; }
    public Optional<Schedule> getSchedule() { return Optional.ofNullable(schedule); }
    public OptionalInt getSuggestedDays() {
        return suggestedDays == null ? OptionalInt.empty() : OptionalInt.of(suggestedDays);
    }
    public String getMessage() { return message; }
    public boolean isSuccess() { return status == GenerationStatus.SUCCESS; }
    public ScheduleResult withSuggestedDays(int days) {
        return new ScheduleResult(status, schedule, days, message);
    }
}
