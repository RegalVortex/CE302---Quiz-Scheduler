package com.quizscheduler.domain;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;


public final class ExamDay implements Serializable {
    @Serial private static final long serialVersionUID = 1L;
    private final int dayIndex;
    private final LocalDate date;
    private final List<TimeSlot> slots;

    public ExamDay(int dayIndex, LocalDate date, List<TimeSlot> slots) {
        if (dayIndex < 1) throw new IllegalArgumentException("dayIndex must be >= 1");
        Objects.requireNonNull(slots, "slots");
        if (slots.isEmpty()) throw new IllegalArgumentException("each day needs at least one slot");
        List<TimeSlot> copy = new ArrayList<>(slots);
        for (int i = 0; i < copy.size(); i++) {
            TimeSlot slot = Objects.requireNonNull(copy.get(i), "slot");
            if (slot.getIndex() != i + 1)
                throw new IllegalArgumentException("slot indices must be 1..N in order");
        }
        this.dayIndex = dayIndex;
        this.date = date;
        this.slots = Collections.unmodifiableList(copy);
    }

    public ExamDay(int dayIndex, List<TimeSlot> slots) { this(dayIndex, null, slots); }
    public int getDayIndex() { return dayIndex; }
    public Optional<LocalDate> getDate() { return Optional.ofNullable(date); }
    public List<TimeSlot> getSlots() { return slots; }
    public int slotCount() { return slots.size(); }
}
