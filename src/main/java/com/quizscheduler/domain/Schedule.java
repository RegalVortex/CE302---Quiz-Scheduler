package com.quizscheduler.domain;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
 
public final class Schedule implements Serializable {
    @Serial private static final long serialVersionUID = 1L;

    private final List<ExamAssignment> assignments;

    public Schedule(List<ExamAssignment> assignments) {
        Objects.requireNonNull(assignments, "assignments");
        List<ExamAssignment> copy = new ArrayList<>();
        Set<String> courseCodes = new HashSet<>();
        for (ExamAssignment assignment : assignments) {
            ExamAssignment exam = Objects.requireNonNull(assignment, "assignment");
            if (!courseCodes.add(exam.getCourseCode()))
                throw new IllegalArgumentException("Multiple exams for course: " + exam.getCourseCode());
            copy.add(exam);
        }
        this.assignments = Collections.unmodifiableList(copy);
    }

    public List<ExamAssignment> getAssignments() { return assignments; }

    public List<ExamAssignment> byStudent(String studentId) {
        List<ExamAssignment> result = new ArrayList<>();
        for (ExamAssignment exam : assignments)
            if (exam.roomOf(studentId).isPresent()) result.add(exam);
        return Collections.unmodifiableList(result);
    }

    public Optional<ExamAssignment> byCourse(String courseCode) {
        for (ExamAssignment exam : assignments)
            if (exam.getCourseCode().equals(courseCode)) return Optional.of(exam);
        return Optional.empty();
    }

    public List<ExamAssignment> byRoom(String roomId) {
        List<ExamAssignment> result = new ArrayList<>();
        for (ExamAssignment exam : assignments)
            for (RoomAllocation allocation : exam.getAllocations())
                if (allocation.getRoomId().equals(roomId)) {
                    result.add(exam);
                    break;
                }
        return Collections.unmodifiableList(result);
    }

    public List<ExamAssignment> byDay(int dayIndex) {
        List<ExamAssignment> result = new ArrayList<>();
        for (ExamAssignment exam : assignments)
            if (exam.getDayIndex() == dayIndex) result.add(exam);
        return Collections.unmodifiableList(result);
    }
}
