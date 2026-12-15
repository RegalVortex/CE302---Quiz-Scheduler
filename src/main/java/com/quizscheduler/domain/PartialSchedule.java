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

    /** One placed exam, and the room plan its slot had before it was added (so removeLast can restore it). */
    private record Placement(Course course, ExamDay day, TimeSlot slot,
                             Map<String, List<RoomAllocation>> roomsBefore) {}

    private final Deque<Placement> placements = new ArrayDeque<>();
    private final Map<String, List<Position>> positionsByStudent = new HashMap<>();
    private final Map<Position, List<Course>> coursesByPosition = new HashMap<>();
    private final Map<Position, Map<String, List<RoomAllocation>>> roomsByPosition = new HashMap<>();

    public void add(Course course, ExamDay day, TimeSlot slot) {
        add(course, day, slot, Map.of());
    }

    public void add(Course course, ExamDay day, TimeSlot slot, Map<String, List<RoomAllocation>> slotRooms) {
        Position p = new Position(day.getDayIndex(), slot.getIndex());
        placements.push(new Placement(course, day, slot, roomsByPosition.getOrDefault(p, Map.of())));
        for (String studentId : course.getStudentIds()) {
            positionsByStudent.computeIfAbsent(studentId, k -> new ArrayList<>()).add(p);
        }
        coursesByPosition.computeIfAbsent(p, k -> new ArrayList<>()).add(course);
        setRooms(p, slotRooms);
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
        setRooms(p, last.roomsBefore());
        return last.course();
    }

    public List<Position> slotsOf(String studentId) {
        return Collections.unmodifiableList(positionsByStudent.getOrDefault(studentId, List.of()));
    }

    public List<Course> examsIn(ExamDay day, TimeSlot slot) {
        Position p = new Position(day.getDayIndex(), slot.getIndex());
        return Collections.unmodifiableList(coursesByPosition.getOrDefault(p, List.of()));
    }

    /** Room plan of a slot: course code to its room allocations. */
    public Map<String, List<RoomAllocation>> roomsIn(ExamDay day, TimeSlot slot) {
        Position p = new Position(day.getDayIndex(), slot.getIndex());
        return roomsByPosition.getOrDefault(p, Map.of());
    }

    public int size() {
        return placements.size();
    }

    private void setRooms(Position p, Map<String, List<RoomAllocation>> rooms) {
        if (rooms.isEmpty()) {
            roomsByPosition.remove(p);
        } else {
            roomsByPosition.put(p, Map.copyOf(rooms));
        }
    }
}