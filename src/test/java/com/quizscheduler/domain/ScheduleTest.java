package com.quizscheduler.domain;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** M3-04: tests all four Schedule queries and related result classes. */
class ScheduleTest {

    private static Schedule exampleSchedule() {
        ExamAssignment ce = new ExamAssignment("CE302", 1, 1, List.of(
                new RoomAllocation("R101", Set.of("S001", "S002")),
                new RoomAllocation("R102", Set.of("S003"))));
        ExamAssignment math = new ExamAssignment("MATH250", 1, 3, List.of(
                new RoomAllocation("R101", Set.of("S001", "S004"))));
        ExamAssignment eee = new ExamAssignment("EEE242", 2, 1, List.of(
                new RoomAllocation("R103", Set.of("S005"))));
        return new Schedule(List.of(ce, math, eee));
    }

    @Test
    void byStudentReturnsOnlyTheStudentsExams() {
        Schedule schedule = exampleSchedule();
        assertEquals(List.of("CE302", "MATH250"), schedule.byStudent("S001")
                .stream().map(ExamAssignment::getCourseCode).toList());
        assertEquals(List.of("CE302"), schedule.byStudent("S003")
                .stream().map(ExamAssignment::getCourseCode).toList());
        assertTrue(schedule.byStudent("UNKNOWN").isEmpty());
    }

    @Test
    void byCourseReturnsMatchingExamOrEmpty() {
        Schedule schedule = exampleSchedule();
        ExamAssignment exam = schedule.byCourse("CE302").orElseThrow();
        assertEquals(1, exam.getDayIndex());
        assertEquals(1, exam.getSlotIndex());
        assertTrue(schedule.byCourse("UNKNOWN").isEmpty());
    }

    @Test
    void byRoomReturnsExamsInThatClassroomIncludingSplitExams() {
        Schedule schedule = exampleSchedule();
        assertEquals(List.of("CE302", "MATH250"), schedule.byRoom("R101")
                .stream().map(ExamAssignment::getCourseCode).toList());
        assertEquals(List.of("CE302"), schedule.byRoom("R102")
                .stream().map(ExamAssignment::getCourseCode).toList());
        assertTrue(schedule.byRoom("UNKNOWN").isEmpty());
    }

    @Test
    void byDayReturnsOnlyTheSelectedDaysExams() {
        Schedule schedule = exampleSchedule();
        assertEquals(List.of("CE302", "MATH250"), schedule.byDay(1)
                .stream().map(ExamAssignment::getCourseCode).toList());
        assertEquals(List.of("EEE242"), schedule.byDay(2)
                .stream().map(ExamAssignment::getCourseCode).toList());
        assertTrue(schedule.byDay(3).isEmpty());
    }

    @Test
    void roomOfAndAssignedStudentsWorkForMultipleRooms() {
        ExamAssignment exam = exampleSchedule().byCourse("CE302").orElseThrow();
        assertEquals("R101", exam.roomOf("S001").orElseThrow());
        assertEquals("R102", exam.roomOf("S003").orElseThrow());
        assertTrue(exam.roomOf("UNKNOWN").isEmpty());
        assertEquals(Set.of("S001", "S002", "S003"), exam.assignedStudents());
    }

    @Test
    void duplicateCourseRoomOrStudentAllocationsAreRejected() {
        ExamAssignment ce = exampleSchedule().byCourse("CE302").orElseThrow();
        assertThrows(IllegalArgumentException.class,
                () -> new Schedule(List.of(ce, ce)));
        assertThrows(IllegalArgumentException.class,
                () -> new ExamAssignment("CE302", 1, 1, List.of(
                        new RoomAllocation("R101", Set.of("S001")),
                        new RoomAllocation("R101", Set.of("S002")))));
        assertThrows(IllegalArgumentException.class,
                () -> new ExamAssignment("CE302", 1, 1, List.of(
                        new RoomAllocation("R101", Set.of("S001")),
                        new RoomAllocation("R102", Set.of("S001")))));
    }

    @Test
    void resultStatusesAndSuggestedDaysAreConsistent() {
        Schedule schedule = exampleSchedule();
        ScheduleResult success = new ScheduleResult(GenerationStatus.SUCCESS, schedule, "OK");
        assertTrue(success.isSuccess());
        assertEquals(3, success.getSchedule().orElseThrow().getAssignments().size());
        assertTrue(success.getSuggestedDays().isEmpty());
        ScheduleResult suggested = success.withSuggestedDays(7);
        assertEquals(7, suggested.getSuggestedDays().orElseThrow());
        assertTrue(success.getSuggestedDays().isEmpty()); // immutable result

        ScheduleResult timeout = new ScheduleResult(GenerationStatus.TIMEOUT, "Deadline reached");
        assertFalse(timeout.isSuccess());
        assertTrue(timeout.getSchedule().isEmpty());
        assertThrows(IllegalArgumentException.class,
                () -> new ScheduleResult(GenerationStatus.SUCCESS, "missing schedule"));
        assertThrows(IllegalArgumentException.class,
                () -> new ScheduleResult(GenerationStatus.NO_SOLUTION, schedule, "invalid"));
    }

    @Test
    void parseAndValidationResultsPreserveErrors() {
        ParseResult<String> parsed = ParseResult.success("data");
        assertEquals("data", parsed.getData().orElseThrow());
        assertTrue(parsed.isValid());
        ParseResult<String> failed = ParseResult.failure(List.of("bad line"));
        assertFalse(failed.isValid());
        assertTrue(failed.getData().isEmpty());
        assertEquals(List.of("bad line"), failed.getErrors());
        assertTrue(ValidationResult.success().isValid());
        assertEquals(List.of("invalid capacity"),
                ValidationResult.failure(List.of("invalid capacity")).getErrors());
    }

    @Test
    void scheduleResultSurvivesSerialization() throws Exception {
        ScheduleResult result = new ScheduleResult(GenerationStatus.SUCCESS,
                exampleSchedule(), "OK").withSuggestedDays(7);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) { out.writeObject(result); }
        ScheduleResult restored;
        try (ObjectInputStream in = new ObjectInputStream(
                new ByteArrayInputStream(bytes.toByteArray()))) {
            restored = (ScheduleResult) in.readObject();
        }
        assertEquals(7, restored.getSuggestedDays().orElseThrow());
        assertEquals(2, restored.getSchedule().orElseThrow().byStudent("S001").size());
    }
}
