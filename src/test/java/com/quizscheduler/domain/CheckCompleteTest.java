package com.quizscheduler.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CheckCompleteTest {

    private final ConstraintChecker checker = new ConstraintChecker();
    private ExamPeriod period;
    private List<Classroom> rooms;
    private List<Course> courses;

    @BeforeEach
    void setUp() {
        List<ExamDay> days = new ArrayList<>();
        for (int d = 1; d <= 2; d++) {
            days.add(new ExamDay(d, List.of(new TimeSlot(1), new TimeSlot(2), new TimeSlot(3), new TimeSlot(4), new TimeSlot(5))));
        }
        period = new ExamPeriod(days);
        rooms = List.of(new Classroom("Classroom_01", 2), new Classroom("Classroom_02", 2));
        // Std_ID_243 takes all three courses, as CourseCode_01, 03 and 04 in the sample data
        courses = List.of(
                new Course("CourseCode_01", Set.of("Std_ID_243", "Std_ID_139")),
                new Course("CourseCode_03", Set.of("Std_ID_243")),
                new Course("CourseCode_04", Set.of("Std_ID_243", "Std_ID_136")));
    }

    private ExamAssignment exam(String code, int day, int slot, String room, String... students) {
        return new ExamAssignment(code, day, slot, List.of(new RoomAllocation(room, Set.of(students))));
    }

    private List<ExamAssignment> validSchedule() {
        return List.of(
                exam("CourseCode_01", 1, 1, "Classroom_01", "Std_ID_243", "Std_ID_139"),
                exam("CourseCode_03", 1, 3, "Classroom_01", "Std_ID_243"),
                exam("CourseCode_04", 2, 1, "Classroom_02", "Std_ID_243", "Std_ID_136"));
    }

    @Test
    void aValidScheduleHasNoViolations() {
        assertEquals(List.of(), checker.findViolations(validSchedule(), courses, rooms, period));
        assertTrue(checker.checkComplete(validSchedule(), courses, rooms, period));
    }

    @Test
    void fr6_aMissingCourseIsCaught() {
        List<ExamAssignment> exams = new ArrayList<>(validSchedule());
        exams.remove(2);
        assertFalse(checker.checkComplete(exams, courses, rooms, period));
    }

    @Test
    void fr7_twoExamsOfOneStudentInTheSameSlotAreCaught() {
        List<ExamAssignment> exams = List.of(
                exam("CourseCode_01", 1, 1, "Classroom_01", "Std_ID_243", "Std_ID_139"),
                exam("CourseCode_03", 1, 1, "Classroom_02", "Std_ID_243"),
                exam("CourseCode_04", 2, 1, "Classroom_02", "Std_ID_243", "Std_ID_136"));
        assertFalse(checker.checkComplete(exams, courses, rooms, period));
    }

    @Test
    void fr8_consecutiveSlotsAreCaught() {
        List<ExamAssignment> exams = List.of(
                exam("CourseCode_01", 1, 1, "Classroom_01", "Std_ID_243", "Std_ID_139"),
                exam("CourseCode_03", 1, 2, "Classroom_01", "Std_ID_243"),
                exam("CourseCode_04", 2, 1, "Classroom_02", "Std_ID_243", "Std_ID_136"));
        assertFalse(checker.checkComplete(exams, courses, rooms, period));
    }

    @Test
    void fr9_aThirdExamOnOneDayIsCaught() {
        List<ExamAssignment> exams = List.of(
                exam("CourseCode_01", 1, 1, "Classroom_01", "Std_ID_243", "Std_ID_139"),
                exam("CourseCode_03", 1, 3, "Classroom_01", "Std_ID_243"),
                exam("CourseCode_04", 1, 5, "Classroom_02", "Std_ID_243", "Std_ID_136"));
        assertFalse(checker.checkComplete(exams, courses, rooms, period));
    }

    @Test
    void fr10_oneRoomForTwoExamsInTheSameSlotIsCaught() {
        List<Course> twoCourses = List.of(new Course("CourseCode_05", Set.of("Std_ID_001")),
                new Course("CourseCode_06", Set.of("Std_ID_002")));
        List<ExamAssignment> exams = List.of(
                exam("CourseCode_05", 1, 1, "Classroom_01", "Std_ID_001"),
                exam("CourseCode_06", 1, 1, "Classroom_01", "Std_ID_002"));
        assertFalse(checker.checkComplete(exams, twoCourses, rooms, period));
    }

    @Test
    void fr12_aRoomOverCapacityIsCaught() {
        List<Course> big = List.of(new Course("CourseCode_05", Set.of("Std_ID_001", "Std_ID_002", "Std_ID_003")));
        List<ExamAssignment> exams = List.of(exam("CourseCode_05", 1, 1, "Classroom_01", "Std_ID_001", "Std_ID_002", "Std_ID_003"));
        assertFalse(checker.checkComplete(exams, big, rooms, period));
    }

    @Test
    void fr13_aStudentWithoutASeatIsCaught() {
        List<ExamAssignment> exams = List.of(
                exam("CourseCode_01", 1, 1, "Classroom_01", "Std_ID_243"),
                exam("CourseCode_03", 1, 3, "Classroom_01", "Std_ID_243"),
                exam("CourseCode_04", 2, 1, "Classroom_02", "Std_ID_243", "Std_ID_136"));
        assertFalse(checker.checkComplete(exams, courses, rooms, period));
    }
}