package com.quizscheduler.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

class ImpossibilityChecksTest {

    private final ConstraintChecker checker = new ConstraintChecker();

    private ExamPeriod period(int days, int slots) {
        List<ExamDay> list = new ArrayList<>();
        for (int d = 1; d <= days; d++) {
            List<TimeSlot> s = new ArrayList<>();
            for (int i = 1; i <= slots; i++) {
                s.add(new TimeSlot(i));
            }
            list.add(new ExamDay(d, s));
        }
        return new ExamPeriod(list);
    }

    private List<Classroom> tenRoomsOf40() {
        List<Classroom> rooms = new ArrayList<>();
        for (int i = 1; i <= 10; i++) {
            rooms.add(new Classroom(String.format("Classroom_%02d", i), 40));
        }
        return rooms;
    }

    private Course course(String code, int from, int count) {
        Set<String> ids = new TreeSet<>();
        for (int i = from; i < from + count; i++) {
            ids.add(String.format("Std_ID_%03d", i));
        }
        return new Course(code, ids);
    }

    /** q courses where every two of them share one student, and no student has more than two exams. */
    private List<Course> conflictGroup(int q) {
        List<Set<String>> students = new ArrayList<>();
        for (int i = 0; i < q; i++) {
            students.add(new TreeSet<>());
        }
        int next = 1;
        for (int i = 0; i < q; i++) {
            for (int j = i + 1; j < q; j++) {
                String id = String.format("Std_ID_%03d", next++);
                students.get(i).add(id);
                students.get(j).add(id);
            }
        }
        List<Course> courses = new ArrayList<>();
        for (int i = 0; i < q; i++) {
            courses.add(new Course(String.format("CourseCode_%02d", i + 1), students.get(i)));
        }
        return courses;
    }

    @Test
    void capacity_courseLargerThanAllRoomsTogetherIsImpossible() {
        List<Classroom> rooms = List.of(new Classroom("Classroom_01", 40), new Classroom("Classroom_02", 40));
        assertTrue(checker.impossibilityReason(List.of(course("CourseCode_01", 1, 81)), rooms, period(5, 4)).isPresent());
        assertTrue(checker.impossibilityReason(List.of(course("CourseCode_01", 1, 80)), rooms, period(5, 4)).isEmpty());
    }

    @Test
    void studentLoad_withTwoSlotsADayAStudentHasAtMostOneExamPerDay() {
        // Std_ID_001 takes three courses; 2 days x 2 slots allows only one exam a day
        List<Course> courses = List.of(course("CourseCode_01", 1, 1), course("CourseCode_02", 1, 1),
                course("CourseCode_03", 1, 1));
        assertTrue(checker.impossibilityReason(courses, tenRoomsOf40(), period(2, 2)).isPresent());
        assertTrue(checker.impossibilityReason(courses, tenRoomsOf40(), period(3, 2)).isEmpty());
    }

    @Test
    void studentLoad_withMoreSlotsTwoExamsADayAreAllowed() {
        List<Course> courses = List.of(course("CourseCode_01", 1, 1), course("CourseCode_02", 1, 1),
                course("CourseCode_03", 1, 1));
        assertTrue(checker.impossibilityReason(courses, tenRoomsOf40(), period(2, 4)).isEmpty());
    }

    @Test
    void conflictGroup_twentyCoursesDoNotFitInFiveDaysOfFourSlots() {
        // like the sample data: all 20 courses share students; 5 x 4 gives at most 5 x 2 = 10
        assertTrue(checker.impossibilityReason(conflictGroup(20), tenRoomsOf40(), period(5, 4)).isPresent());
        assertTrue(checker.impossibilityReason(conflictGroup(20), tenRoomsOf40(), period(10, 4)).isEmpty());
    }

    @Test
    void conflictGroup_anOddNumberOfSlotsIsRoundedUp() {
        // 5 slots a day hold 3 of the group (slots 1, 3 and 5), so 7 days hold 21 >= 20
        assertTrue(checker.impossibilityReason(conflictGroup(20), tenRoomsOf40(), period(7, 5)).isEmpty());
        assertTrue(checker.impossibilityReason(conflictGroup(20), tenRoomsOf40(), period(6, 5)).isPresent());
    }
}