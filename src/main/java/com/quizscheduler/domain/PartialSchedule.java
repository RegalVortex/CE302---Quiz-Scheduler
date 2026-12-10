package com.quizscheduler.domain;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PartialSchedule {

    public record Position(int day, int slot) {}

    private record Placement(Course course, ExamDay day, TimeSlot slot) {}

    private final Deque<Placement> placements = new ArrayDeque<>();
    private final Map<String, List<Position>> positionsByStudent = new HashMap<>();
    private final Map<Position,List<Course>> coursesByPosition = new HashMap<>();

    public void add(Course course, ExamDay day, TimeSlot slot) {
        placements.push(new Placement(course, day, slot));
        Position p = new Position(day.getDayIndex(), slot.getIndex());
        for(String studentId : course.getStudentIds()) {
            positionsByStudent.computeIfAbsent(studentId, k->new ArrayList<>()).add(p);
        }
        coursesByPosition.computeIfAbsent(p, k->new ArrayList<>()).add(course);
    }
    public int size() {
        return placements.size();
    }
}
