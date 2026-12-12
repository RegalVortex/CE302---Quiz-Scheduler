package com.quizscheduler.domain;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** M3-03: tests the eight core data types against their current constructors/API. */
class DomainSmokeTest {

    @Test
    void studentAndClassroomValidateIdentifiersAndCapacity() {
        Student student = new Student("S001");
        Classroom classroom = new Classroom("R101", 40);
        assertEquals("S001", student.getId());
        assertEquals("S001", student.getStudentId());
        assertEquals("R101", classroom.getRoomId());
        assertEquals(40, classroom.getCapacity());
        assertThrows(IllegalArgumentException.class, () -> new Student("  "));
        assertThrows(IllegalArgumentException.class, () -> new Classroom("R101", 0));
    }

    @Test
    void courseCountsEnrollmentAndProtectsStudentSet() {
        Set<String> enrollment = new java.util.LinkedHashSet<>(Set.of("S001", "S002"));
        Course course = new Course("CE302", enrollment);
        enrollment.add("S003"); // input mutation must not affect the course
        assertEquals("CE302", course.getCode());
        assertEquals(2, course.enrollmentCount());
        assertTrue(course.hasStudent("S001"));
        assertFalse(course.hasStudent("S003"));
        assertThrows(UnsupportedOperationException.class, () -> course.getStudentIds().add("S004"));
    }

    @Test
    void optionalDatesAndTimesHaveEmptyAndPresentGetters() {
        TimeSlot withoutTime = new TimeSlot(1);
        TimeSlot withTime = new TimeSlot(2, LocalTime.of(13, 30));
        assertEquals(1, withoutTime.getIndex());
        assertTrue(withoutTime.getStartTime().isEmpty());
        assertEquals(LocalTime.of(13, 30), withTime.getStartTime().orElseThrow());

        ExamDay undated = new ExamDay(1, List.of(withoutTime, withTime));
        ExamDay dated = new ExamDay(2, LocalDate.of(2026, 12, 15),
                List.of(new TimeSlot(1), new TimeSlot(2)));
        assertTrue(undated.getDate().isEmpty());
        assertEquals(LocalDate.of(2026, 12, 15), dated.getDate().orElseThrow());
        assertEquals(2, dated.slotCount());
    }

    @Test
    void examDayAndPeriodRequireValidSequentialIndices() {
        assertThrows(IllegalArgumentException.class,
                () -> new TimeSlot(0));
        assertThrows(IllegalArgumentException.class,
                () -> new ExamDay(1, List.of(new TimeSlot(2))));
        assertThrows(IllegalArgumentException.class,
                () -> new ExamPeriod(List.of(new ExamDay(2, List.of(new TimeSlot(1))))));
        assertThrows(IllegalArgumentException.class,
                () -> new ExamPeriod(List.of(
                        new ExamDay(1, List.of(new TimeSlot(1))),
                        new ExamDay(2, List.of(new TimeSlot(1), new TimeSlot(2))))));
        ExamPeriod period = new ExamPeriod(List.of(
                new ExamDay(1, List.of(new TimeSlot(1), new TimeSlot(2))),
                new ExamDay(2, List.of(new TimeSlot(1), new TimeSlot(2)))));
        assertEquals(2, period.totalDays());
        assertEquals(2, period.slotsPerDay());
        assertThrows(UnsupportedOperationException.class,
                () -> period.getDays().add(new ExamDay(3, List.of(new TimeSlot(1), new TimeSlot(2)))));
    }

    @Test
    void inputDataDerivesCoursesStudentsAndOptionalFileFlags() {
        InputData data = InputData.fromAttendance(
                Map.of("CE302", Set.of("S001", "S002"), "MATH250", Set.of("S002")),
                Map.of("R101", new Classroom("R101", 50)),
                Set.of(InputFileKind.ATTENDANCE, InputFileKind.CLASSROOMS),
                Set.of(), Set.of());
        assertTrue(data.hasRequiredFiles());
        assertFalse(data.hasFile(InputFileKind.COURSES));
        assertEquals(2, data.getCourses().size());
        assertEquals(2, data.getStudents().size());
        assertEquals(2, data.getCourse("CE302").orElseThrow().enrollmentCount());
        assertEquals(50, data.getClassroom("R101").orElseThrow().getCapacity());
        assertTrue(data.getStudent("UNKNOWN").isEmpty());
        assertThrows(UnsupportedOperationException.class, () -> data.getCourses().clear());
        assertFalse(InputData.empty().hasRequiredFiles());
    }

    @Test
    void modelGraphCanBeSerializedAndRestored() throws Exception {
        InputData data = InputData.fromAttendance(
                Map.of("CE302", Set.of("S001")),
                Map.of("R101", new Classroom("R101", 40)),
                Set.of(InputFileKind.ATTENDANCE, InputFileKind.CLASSROOMS),
                Set.of(), Set.of());
        ExamPeriod period = new ExamPeriod(List.of(new ExamDay(1,
                LocalDate.of(2026, 12, 15), List.of(new TimeSlot(1, LocalTime.of(9, 0))))));
        assertEquals("CE302", roundTrip(data).getCourse("CE302").orElseThrow().getCode());
        assertEquals(LocalTime.of(9, 0), roundTrip(period).getDays().get(0)
                .getSlots().get(0).getStartTime().orElseThrow());
    }

    @SuppressWarnings("unchecked")
    private static <T> T roundTrip(T value) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) { out.writeObject(value); }
        try (ObjectInputStream in = new ObjectInputStream(
                new ByteArrayInputStream(bytes.toByteArray()))) { return (T) in.readObject(); }
    }
}
