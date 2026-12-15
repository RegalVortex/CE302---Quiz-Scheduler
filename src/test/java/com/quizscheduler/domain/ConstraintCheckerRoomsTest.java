package com.quizscheduler.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ConstraintCheckerRoomsTest {

    private final ConstraintChecker checker = new ConstraintChecker();
    private ExamDay day1;
    private PartialSchedule partial;

    @BeforeEach
    void setUp() {
        day1 = new ExamDay(1, List.of(new TimeSlot(1), new TimeSlot(2), new TimeSlot(3), new TimeSlot(4)));
        partial = new PartialSchedule();
    }

    private TimeSlot slot(int index) {
        return day1.getSlots().get(index - 1);
    }

    /** A course with students Std_ID_(from) ... Std_ID_(from + count - 1). */
    private Course course(String code, int from, int count) {
        Set<String> ids = new TreeSet<>();
        for (int i = from; i < from + count; i++) {
            ids.add(String.format("Std_ID_%03d", i));
        }
        return new Course(code, ids);
    }

    private List<String> roomIds(List<RoomAllocation> allocations) {
        List<String> ids = new ArrayList<>();
        for (RoomAllocation a : allocations) {
            ids.add(a.getRoomId());
        }
        return ids;
    }

    @Test
    void courseThatFillsARoomExactlyGetsThatOneRoom() {
        // like the sample data: 40 students, 40-seat classrooms
        List<Classroom> rooms = List.of(new Classroom("Classroom_01", 40), new Classroom("Classroom_02", 40));
        Map<String, List<RoomAllocation>> plan =
                checker.allocateRooms(course("CourseCode_01", 1, 40), day1, slot(1), partial, rooms).orElseThrow();
        assertEquals(List.of("Classroom_01"), roomIds(plan.get("CourseCode_01")));
    }

    @Test
    void smallestRoomThatFitsIsChosen() {
        List<Classroom> rooms = List.of(new Classroom("Classroom_01", 60), new Classroom("Classroom_02", 30));
        Map<String, List<RoomAllocation>> plan =
                checker.allocateRooms(course("CourseCode_01", 1, 25), day1, slot(1), partial, rooms).orElseThrow();
        assertEquals(List.of("Classroom_02"), roomIds(plan.get("CourseCode_01")));
    }

    @Test
    void fr11_courseLargerThanEveryRoomIsSplit() {
        List<Classroom> rooms = List.of(new Classroom("Classroom_01", 40), new Classroom("Classroom_02", 40));
        Map<String, List<RoomAllocation>> plan =
                checker.allocateRooms(course("CourseCode_01", 1, 70), day1, slot(1), partial, rooms).orElseThrow();
        List<RoomAllocation> a = plan.get("CourseCode_01");
        assertEquals(2, a.size());
        assertEquals(40, a.get(0).getStudentIds().size());
        assertEquals(30, a.get(1).getStudentIds().size());
    }

    @Test
    void fr13_studentsAreSeatedInIdOrder() {
        List<Classroom> rooms = List.of(new Classroom("Classroom_01", 40), new Classroom("Classroom_02", 40));
        Map<String, List<RoomAllocation>> plan =
                checker.allocateRooms(course("CourseCode_01", 1, 50), day1, slot(1), partial, rooms).orElseThrow();
        List<RoomAllocation> a = plan.get("CourseCode_01");
        assertTrue(a.get(0).getStudentIds().contains("Std_ID_001"));
        assertTrue(a.get(0).getStudentIds().contains("Std_ID_040"));
        assertTrue(a.get(1).getStudentIds().contains("Std_ID_041"));
    }

    @Test
    void fr10_twoExamsInOneSlotGetDifferentRooms() {
        List<Classroom> rooms = List.of(new Classroom("Classroom_01", 40), new Classroom("Classroom_02", 40));
        Course first = course("CourseCode_01", 1, 40);
        partial.add(first, day1, slot(1),
                checker.allocateRooms(first, day1, slot(1), partial, rooms).orElseThrow());

        Map<String, List<RoomAllocation>> plan =
                checker.allocateRooms(course("CourseCode_02", 101, 40), day1, slot(1), partial, rooms).orElseThrow();
        assertNotEquals(roomIds(plan.get("CourseCode_01")), roomIds(plan.get("CourseCode_02")));
    }

    @Test
    void fr12_noRoomLeftMeansTheExamCannotBePlaced() {
        List<Classroom> rooms = List.of(new Classroom("Classroom_01", 40));
        Course first = course("CourseCode_01", 1, 40);
        partial.add(first, day1, slot(1),
                checker.allocateRooms(first, day1, slot(1), partial, rooms).orElseThrow());

        assertFalse(checker.canAllocateRooms(course("CourseCode_02", 101, 10), day1, slot(1), partial, rooms));
    }

    @Test
    void exactSearchFindsAPlanTheFastRuleMisses() {
        // fast rule gives the 50-student course both 40-seat rooms and leaves 10 seats for 20 students;
        // the right plan is 50 -> 40 + 10 and 20 -> the other 40
        List<Classroom> rooms = List.of(new Classroom("Classroom_01", 40), new Classroom("Classroom_02", 40),
                new Classroom("Classroom_03", 10));
        Course big = course("CourseCode_01", 1, 50);
        partial.add(big, day1, slot(1), checker.allocateRooms(big, day1, slot(1), partial, rooms).orElseThrow());

        assertTrue(checker.canAllocateRooms(course("CourseCode_02", 101, 20), day1, slot(1), partial, rooms));
    }

    @Test
    void removeLastBringsBackTheOldRoomPlan() {
        List<Classroom> rooms = List.of(new Classroom("Classroom_01", 40), new Classroom("Classroom_02", 40),
                new Classroom("Classroom_03", 10));
        Course big = course("CourseCode_01", 1, 50);
        partial.add(big, day1, slot(1), checker.allocateRooms(big, day1, slot(1), partial, rooms).orElseThrow());
        Map<String, List<RoomAllocation>> before = partial.roomsIn(day1, slot(1));

        Course small = course("CourseCode_02", 101, 20);
        partial.add(small, day1, slot(1), checker.allocateRooms(small, day1, slot(1), partial, rooms).orElseThrow());
        partial.removeLast();

        assertEquals(roomIds(before.get("CourseCode_01")), roomIds(partial.roomsIn(day1, slot(1)).get("CourseCode_01")));
        assertNull(partial.roomsIn(day1, slot(1)).get("CourseCode_02"));
    }
}