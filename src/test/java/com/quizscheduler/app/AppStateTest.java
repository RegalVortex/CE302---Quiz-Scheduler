package com.quizscheduler.domain;

import com.quizscheduler.domain.*;
import org.junit.jupiter.api.Test;

import java.io.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class AppStateTest {

    private static ExamPeriod period(int days) {
        java.util.ArrayList<ExamDay> list = new java.util.ArrayList<>();
        for (int i = 1; i <= days; i++) {
            list.add(new ExamDay(i, LocalDate.of(2026, 12, i),
                    List.of(new TimeSlot(1, LocalTime.of(9, 0)))));
        }
        return new ExamPeriod(list);
    }

    private static Schedule schedule() {
        return new Schedule(List.of(new ExamAssignment("CE101", 1, 1,
                List.of(new RoomAllocation("R1", Set.of("S1"))))));
    }

    private static void importRequiredData(AppState state) {
        state.replaceData(InputFileKind.CLASSROOMS, Map.of("R1", new Classroom("R1", 20)), "rooms.csv");
        state.replaceData(InputFileKind.ATTENDANCE, Map.of("CE101", Set.of("S1")), "attendance.csv");
    }

    @Test
    void startsEmptyWithNullableValuesHiddenBehindOptionalGetters() {
        AppState state = new AppState();
        assertTrue(state.getData().getCourses().isEmpty());
        assertFalse(state.getData().hasRequiredFiles());
        assertTrue(state.getPeriod().isEmpty());
        assertTrue(state.getSchedule().isEmpty());
        assertEquals(0L, state.getDataRevision());
    }

    @Test
    void importsCanArriveInAnyOrderAndPreserveOtherAcceptedData() {
        AppState state = new AppState();
        state.replaceData(InputFileKind.COURSES, Set.of("CE101", "CE102"), "courses.csv");
        state.replaceData(InputFileKind.STUDENTS, Set.of("S1", "S2"), "students.csv");
        importRequiredData(state);
        assertTrue(state.getData().hasRequiredFiles());
        assertEquals(Set.of("CE101", "CE102"), state.getData().getListedCourseCodes());
        assertEquals(Set.of("S1", "S2"), state.getData().getListedStudentIds());
        assertTrue(state.getData().getCourse("CE101").isPresent());
        assertEquals(1, state.getData().getStudents().size());
        assertEquals("attendance.csv", state.getImportedSources().get(InputFileKind.ATTENDANCE));
    }

    @Test
    void reimportDiscardsScheduleWithoutDiscardingOtherFiles() {
        AppState state = new AppState();
        importRequiredData(state);
        state.changePeriod(period(1));
        state.setSchedule(new ScheduleResult(GenerationStatus.SUCCESS, schedule(), "OK"));
        long before = state.getDataRevision();

        state.replaceData(InputFileKind.CLASSROOMS,
                Map.of("R2", new Classroom("R2", 30)), "new-rooms.csv");
        assertTrue(state.getSchedule().isEmpty());
        assertEquals(before + 1, state.getDataRevision());
        assertTrue(state.getData().getCourses().containsKey("CE101"));
        assertTrue(state.getData().getClassrooms().containsKey("R2"));
        assertFalse(state.getData().getClassrooms().containsKey("R1"));
    }

    @Test
    void periodChangeDiscardsScheduleAndRejectsOldGenerationResult() {
        AppState state = new AppState();
        importRequiredData(state);
        state.changePeriod(period(1));
        long oldRevision = state.getDataRevision();
        state.setSchedule(new ScheduleResult(GenerationStatus.SUCCESS, schedule(), "OK"));
        assertTrue(state.getSchedule().isPresent());
        state.changePeriod(period(2));
        assertTrue(state.getSchedule().isEmpty());
        assertEquals(2, state.getPeriod().orElseThrow().totalDays());
        assertFalse(state.setSchedule(new ScheduleResult(GenerationStatus.SUCCESS, schedule(), "late"), oldRevision));
        assertTrue(state.getSchedule().isEmpty());
    }

    @Test
    void onlySuccessfulScheduleResultsAreStored() {
        AppState state = new AppState();
        assertThrows(IllegalArgumentException.class,
                () -> state.setSchedule(new ScheduleResult(GenerationStatus.NO_SOLUTION, "none")));
        assertTrue(state.getSchedule().isEmpty());
        state.setSchedule(new ScheduleResult(GenerationStatus.SUCCESS, schedule(), "OK"));
        assertTrue(state.getSchedule().isPresent());
        state.clearSchedule();
        assertTrue(state.getSchedule().isEmpty());
    }

    @Test
    void rejectedImportDoesNotMutateExistingState() {
        AppState state = new AppState();
        importRequiredData(state);
        long before = state.getDataRevision();
        assertThrows(IllegalArgumentException.class,
                () -> state.replaceData(InputFileKind.CLASSROOMS,
                        Map.of("WRONG", new Classroom("R1", 20)), "bad.csv"));
        assertEquals(before, state.getDataRevision());
        assertTrue(state.getData().getClassrooms().containsKey("R1"));
    }

    @Test
    void serializationRetainsDataPeriodAndScheduleWithoutUsingOptionalFields() throws Exception {
        AppState state = new AppState();
        importRequiredData(state);
        state.changePeriod(period(1));
        state.setSchedule(new ScheduleResult(GenerationStatus.SUCCESS, schedule(), "OK"));

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) { out.writeObject(state); }
        AppState restored;
        try (ObjectInputStream in = new ObjectInputStream(
                new ByteArrayInputStream(bytes.toByteArray()))) {
            restored = (AppState) in.readObject();
        }
        assertEquals(1, restored.getData().getCourses().size());
        assertEquals("rooms.csv", restored.getImportedSources().get(InputFileKind.CLASSROOMS));
        assertEquals(1, restored.getPeriod().orElseThrow().totalDays());
        assertEquals("R1", restored.getSchedule().orElseThrow()
                .byCourse("CE101").orElseThrow().roomOf("S1").orElseThrow());
    }
}
