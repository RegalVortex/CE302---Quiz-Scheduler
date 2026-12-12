package com.quizscheduler.domain;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public final class ExamAssignment implements Serializable {
    @Serial private static final long serialVersionUID = 1L;

    private final String courseCode;
    private final int dayIndex;
    private final int slotIndex;
    private final List<RoomAllocation> allocations;

    public ExamAssignment(String courseCode, int dayIndex, int slotIndex,
                          List<RoomAllocation> allocations) {
        this.courseCode = Student.requireId(courseCode, "courseCode");
        if (dayIndex < 1 || slotIndex < 1)
            throw new IllegalArgumentException("dayIndex and slotIndex must be >= 1");
        Objects.requireNonNull(allocations, "allocations");
        if (allocations.isEmpty())
            throw new IllegalArgumentException("An exam requires at least one room allocation");
        List<RoomAllocation> copy = new ArrayList<>();
        Set<String> roomIds = new LinkedHashSet<>();
        Set<String> students = new LinkedHashSet<>();
        for (RoomAllocation allocation : allocations) {
            RoomAllocation part = Objects.requireNonNull(allocation, "allocation");
            if (!roomIds.add(part.getRoomId()))
                throw new IllegalArgumentException("Classroom repeated in exam: " + part.getRoomId());
            for (String studentId : part.getStudentIds()) {
                if (!students.add(studentId))
                    throw new IllegalArgumentException("Student assigned to multiple rooms in one exam: " + studentId);
            }
            copy.add(part);
        }
        this.dayIndex = dayIndex;
        this.slotIndex = slotIndex;
        this.allocations = Collections.unmodifiableList(copy);
    }

    public String getCourseCode() { return courseCode; }
    public int getDayIndex() { return dayIndex; }
    public int getSlotIndex() { return slotIndex; }
    public List<RoomAllocation> getAllocations() { return allocations; }

    public Optional<String> roomOf(String studentId) {
        for (RoomAllocation allocation : allocations)
            if (allocation.getStudentIds().contains(studentId))
                return Optional.of(allocation.getRoomId());
        return Optional.empty();
    }

    public Set<String> assignedStudents() {
        Set<String> ids = new LinkedHashSet<>();
        for (RoomAllocation allocation : allocations) ids.addAll(allocation.getStudentIds());
        return Collections.unmodifiableSet(ids);
    }
}
