package com.quizscheduler.domain;

import java.io.Serial;
import java.io.Serializable;

public final class Classroom implements Serializable {
    @Serial private static final long serialVersionUID = 1L;
    private final String roomId;
    private final int capacity;

    public Classroom(String roomId, int capacity) {
        this.roomId = Student.requireId(roomId, "roomId");
        if (capacity <= 0) throw new IllegalArgumentException("capacity must be positive");
        this.capacity = capacity;
    }

    public String getRoomId() { return roomId; }
    public int getCapacity() { return capacity; }
}
