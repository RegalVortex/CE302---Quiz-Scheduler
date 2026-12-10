package com.quizscheduler.domain;
import java.io.Serial;
import java.io.Serializable;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

public final class RoomAllocation implements Serializable {
    @Serial private static final long serialVersionUID = 1L;

    private final String roomId;
    private final Set<String> studentIds;

    public RoomAllocation(String roomId, Set<String> studentIds) {
        this.roomId = Student.requireId(roomId, "roomId");
        Objects.requireNonNull(studentIds, "studentIds");
        LinkedHashSet<String> copy = new LinkedHashSet<>();
        for (String id : studentIds) copy.add(Student.requireId(id, "studentId"));
        this.studentIds = Collections.unmodifiableSet(copy);
    }

    public String getRoomId() { return roomId; }
    public Set<String> getStudentIds() { return studentIds; }
    public int studentCount() { return studentIds.size(); }
}
