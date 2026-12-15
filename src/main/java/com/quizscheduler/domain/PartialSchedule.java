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

    public Course removeLast() {
        if (placements.isEmpty()) {
            throw new IllegalStateException("Nothing to remove");
        }
        Placement last = placements.pop();
        Position p = new Position(last.day().getDayIndex(), last.slot().getIndex());
        for (String studentId : last.course().getStudentIds()) {
            List<Position> list = positionsByStudent.get(studentId);
            list.remove(list.size() - 1);
            if (list.isEmpty()) {
                positionsByStudent.remove(studentId);
            }
        }
        List<Course> inSlot = coursesByPosition.get(p);
        inSlot.remove(inSlot.size() - 1);
        if (inSlot.isEmpty()) {
            coursesByPosition.remove(p);
        }
        return last.course();
    }

    public List<Position> slotsOf(String studentId) {
        return Collections.unmodifiableList(positionsByStudent.getOrDefault(studentId, List.of()));
    }

    public List<Course> examsIn(ExamDay day, TimeSlot slot) {
        Position p = new Position(day.getDayIndex(), slot.getIndex());
        return Collections.unmodifiableList(coursesByPosition.getOrDefault(p, List.of()));
    }

    public int size() {
        return placements.size();
    }
}
