package com.quizscheduler.domain;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public final class ExamPeriod implements Serializable {
    @Serial private static final long serialVersionUID = 1L;
    private final List<ExamDay> days;

    public ExamPeriod(List<ExamDay> days) {
        Objects.requireNonNull(days, "days");
        if (days.isEmpty()) throw new IllegalArgumentException("period needs at least one day");
        List<ExamDay> copy = new ArrayList<>(days);
        int expectedSlots = Objects.requireNonNull(copy.get(0), "day").slotCount();
        for (int i = 0; i < copy.size(); i++) {
            ExamDay day = Objects.requireNonNull(copy.get(i), "day");
            if (day.getDayIndex() != i + 1)
                throw new IllegalArgumentException("day indices must be 1..N in order");
            if (day.slotCount() != expectedSlots)
                throw new IllegalArgumentException("every day must have the same slot count");
        }
        this.days = Collections.unmodifiableList(copy);
    }

    public List<ExamDay> getDays() { return days; }
    public int totalDays() { return days.size(); }
    public int slotsPerDay() { return days.get(0).slotCount(); }
}
