package com.quizscheduler.domain;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalTime;
import java.util.Optional;


public final class TimeSlot implements Serializable {
    @Serial private static final long serialVersionUID = 1L;
    private final int slotIndex;
    private final LocalTime startTime;

    public TimeSlot(int slotIndex, LocalTime startTime) {
        if (slotIndex < 1) throw new IllegalArgumentException("slotIndex must be >= 1");
        this.slotIndex = slotIndex;
        this.startTime = startTime;
    }

    public TimeSlot(int slotIndex) { this(slotIndex, null); }
    public int getIndex() { return slotIndex; }
    public int getSlotIndex() { return slotIndex; }
    public Optional<LocalTime> getStartTime() { return Optional.ofNullable(startTime); }
}
