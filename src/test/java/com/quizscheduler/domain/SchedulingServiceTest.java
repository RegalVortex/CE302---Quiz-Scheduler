package com.quizscheduler.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SchedulingServiceTest {

    private final SchedulingService service = new SchedulingService();
    private final ConstraintChecker checker = new ConstraintChecker();

    private ExamPeriod period(int days, int slots) {
        List<ExamDay> list = new ArrayList<>();
        for (int d = 1; d <= days; d++) {
            List<TimeSlot> s = new ArrayList<>();
            for (int k = 1; k <= slots; k++) {
                s.add(new TimeSlot(k));
            }
            list.add(new ExamDay(d, s));
        }
        return new ExamPeriod(list);
    }

    // 01 and 03 share Std_ID_243, 01 and 02 share Std_ID_139, 03 and 04 share Std_ID_136
    private List<Course> chain() {
        return List.of(
                new Course("CourseCode_01", Set.of("Std_ID_243", "Std_ID_139")),
                new Course("CourseCode_02", Set.of("Std_ID_139")),
                new Course("CourseCode_03", Set.of("Std_ID_243", "Std_ID_136")),
                new Course("CourseCode_04", Set.of("Std_ID_136")));
    }

    @Test
    void ordersByConflictsThenSizeThenCode() {
        List<String> codes = service.orderCourses(chain()).stream().map(Course::getCode).toList();
        assertEquals(List.of("CourseCode_01", "CourseCode_03", "CourseCode_02", "CourseCode_04"), codes);
    }

    @Test
    void schedulesEveryCourseAndPassesTheFinalCheck() {
        List<Course> courses = chain();
        List<Classroom> rooms = List.of(new Classroom("Classroom_01", 2), new Classroom("Classroom_02", 2));
        ExamPeriod period = period(2, 4);

        ScheduleResult result = service.generate(courses, rooms, period);

        assertEquals(GenerationStatus.SUCCESS, result.getStatus());
        Schedule schedule = result.getSchedule().orElseThrow();
        assertEquals(4, schedule.getAssignments().size());
        assertTrue(checker.checkComplete(schedule.getAssignments(), courses, rooms, period));
    }

    @Test
    void backtracksWhenTheFirstChoiceLeadsToADeadEnd() {
        // One room, one day, four slots: the greedy choice puts CourseCode_03 in slot 3,
        // then CourseCode_04 has nowhere to go, so the search must move 03 to slot 4.
        List<Course> courses = chain();
        List<Classroom> rooms = List.of(new Classroom("Classroom_01", 2));
        ExamPeriod period = period(1, 4);

        ScheduleResult result = service.generate(courses, rooms, period);

        assertEquals(GenerationStatus.SUCCESS, result.getStatus());
        Schedule schedule = result.getSchedule().orElseThrow();
        assertEquals(4, schedule.byCourse("CourseCode_03").orElseThrow().getSlotIndex());
        assertEquals(2, schedule.byCourse("CourseCode_04").orElseThrow().getSlotIndex());
        assertTrue(checker.checkComplete(schedule.getAssignments(), courses, rooms, period));
    }

    @Test
    void stopsEarlyWhenAnImpossibilityCheckFails() {
        Set<String> students = new java.util.TreeSet<>();
        for (int i = 1; i <= 81; i++) {
            students.add(String.format("Std_ID_%03d", i));
        }
        List<Course> courses = List.of(new Course("CourseCode_01", students));
        List<Classroom> rooms = List.of(new Classroom("Classroom_01", 40), new Classroom("Classroom_02", 40));

        ScheduleResult result = service.generate(courses, rooms, period(5, 4));

        assertEquals(GenerationStatus.NO_SOLUTION, result.getStatus());
        assertTrue(result.getSchedule().isEmpty());
        assertFalse(result.getMessage().isBlank());
    }

    @Test
    void returnsNoSolutionWhenTheSearchRunsOutOfOptions() {
        // No shared students and enough seats, but one room and three slots for four exams
        List<Course> courses = List.of(
                new Course("CourseCode_01", Set.of("Std_ID_001")),
                new Course("CourseCode_02", Set.of("Std_ID_002")),
                new Course("CourseCode_03", Set.of("Std_ID_003")),
                new Course("CourseCode_04", Set.of("Std_ID_004")));
        List<Classroom> rooms = List.of(new Classroom("Classroom_01", 1));

        ScheduleResult result = service.generate(courses, rooms, period(1, 3));

        assertEquals(GenerationStatus.NO_SOLUTION, result.getStatus());
        assertTrue(result.getSchedule().isEmpty());
    }

    @Test
    void returnsTimeoutWhenTheTimeLimitIsUsedUp() {
        SchedulingService noTime = new SchedulingService(0);
        List<Classroom> rooms = List.of(new Classroom("Classroom_01", 2), new Classroom("Classroom_02", 2));

        ScheduleResult result = noTime.generate(chain(), rooms, period(2, 4));

        assertEquals(GenerationStatus.TIMEOUT, result.getStatus());
        assertTrue(result.getSchedule().isEmpty());
    }
}