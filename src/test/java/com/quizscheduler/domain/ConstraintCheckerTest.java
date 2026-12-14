package com.quizscheduler.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ConstraintCheckerTest {

    private final ConstraintChecker checker = new ConstraintChecker();
    private ExamDay day1;
    private ExamDay day2;
    private PartialSchedule partial;

    @BeforeEach
    void setUp() {
        // 5 slots a day, so slot 1, 3 and 5 are all on the same day without being next to each other
        day1 = new ExamDay(1, List.of(new TimeSlot(1), new TimeSlot(2), new TimeSlot(3), new TimeSlot(4), new TimeSlot(5)));
        day2 = new ExamDay(2, List.of(new TimeSlot(1), new TimeSlot(2), new TimeSlot(3), new TimeSlot(4), new TimeSlot(5)));
        partial = new PartialSchedule();
    }

    private TimeSlot slot(ExamDay day, int index) {
        return day.getSlots().get(index - 1);
    }

    private Course course(String code, String... students) {
        return new Course(code, Set.of(students));
    }

    @Test
    void emptyScheduleAcceptsAnything() {
        assertTrue(checker.canPlace(course("CourseCode_01", "Std_ID_243"), day1, slot(day1, 1), partial));
    }

    @Test
    void fr7_sameStudentCannotHaveTwoExamsInOneSlot() {
        partial.add(course("CourseCode_01", "Std_ID_243"), day1, slot(day1, 1));
        assertFalse(checker.canPlace(course("CourseCode_03", "Std_ID_243"), day1, slot(day1, 1), partial));
    }

    @Test
    void fr7_differentStudentsCanShareASlot() {
        partial.add(course("CourseCode_01", "Std_ID_243"), day1, slot(day1, 1));
        assertTrue(checker.canPlace(course("CourseCode_03", "Std_ID_139"), day1, slot(day1, 1), partial));
    }

    @Test
    void fr8_consecutiveSlotsOnTheSameDayAreNotAllowed() {
        partial.add(course("CourseCode_01", "Std_ID_243"), day1, slot(day1, 2));
        assertFalse(checker.canPlace(course("CourseCode_03", "Std_ID_243"), day1, slot(day1, 3), partial));
        assertFalse(checker.canPlace(course("CourseCode_04", "Std_ID_243"), day1, slot(day1, 1), partial));
    }

    @Test
    void fr8_lastSlotOfOneDayAndFirstSlotOfNextDayAreFine() {
        partial.add(course("CourseCode_01", "Std_ID_243"), day1, slot(day1, 5));
        assertTrue(checker.canPlace(course("CourseCode_03", "Std_ID_243"), day2, slot(day2, 1), partial));
    }

    @Test
    void fr9_twoExamsADayAreAllowed() {
        partial.add(course("CourseCode_01", "Std_ID_243"), day1, slot(day1, 1));
        assertTrue(checker.canPlace(course("CourseCode_03", "Std_ID_243"), day1, slot(day1, 3), partial));
    }

    @Test
    void fr9_aThirdExamOnTheSameDayIsNotAllowed() {
        // Std_ID_243 takes CourseCode_01, CourseCode_03 and CourseCode_04 in the sample data
        partial.add(course("CourseCode_01", "Std_ID_243"), day1, slot(day1, 1));
        partial.add(course("CourseCode_03", "Std_ID_243"), day1, slot(day1, 3));
        assertFalse(checker.canPlace(course("CourseCode_04", "Std_ID_243"), day1, slot(day1, 5), partial));
    }

    @Test
    void oneBusyStudentBlocksTheWholeCourse() {
        partial.add(course("CourseCode_01", "Std_ID_139"), day1, slot(day1, 1));
        assertFalse(checker.canPlace(course("CourseCode_03", "Std_ID_243", "Std_ID_139", "Std_ID_136"), day1, slot(day1, 1), partial));
    }
}