package com.quizscheduler.app;

import com.quizscheduler.data.CsvImportService;
import com.quizscheduler.data.ScheduleStore;
import com.quizscheduler.domain.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ApplicationControllerTest {
    @TempDir Path dir;

    private ApplicationController controller() {
        return new ApplicationController(new CsvImportService(), new ValidationService(),
                new SchedulingService(), new ScheduleStore(dir.resolve("state.ser")));
    }

    private Path csv(String name, String content) throws IOException {
        return Files.writeString(dir.resolve(name), content);
    }

    private ExamPeriod period(int days, int slots) {
        List<ExamDay> list = new ArrayList<>();
        for (int d = 1; d <= days; d++) {
            List<TimeSlot> timeSlots = new ArrayList<>();
            for (int s = 1; s <= slots; s++) timeSlots.add(new TimeSlot(s));
            list.add(new ExamDay(d, timeSlots));
        }
        return new ExamPeriod(list);
    }

    private void importSmallExample(ApplicationController app) throws IOException {
        Path rooms = csv("rooms.csv", "ClassroomID;Capacity\nR1;4\n");
        Path attendance = csv("attendance.csv", "C1\n[S1,S2]\n\nC2\n[S3]\n");
        assertTrue(app.importFile(InputFileKind.CLASSROOMS, rooms).isValid());
        assertTrue(app.importFile(InputFileKind.ATTENDANCE, attendance).isValid());
    }

    @Test
    void initializesEmptyWhenNoStateFileExists() {
        ApplicationController app = controller();
        app.initialize();
        assertTrue(app.getState().getSchedule().isEmpty());
        assertTrue(app.getState().getPeriod().isEmpty());
        assertTrue(app.getStartupWarning().isEmpty());
    }

    @Test
    void unreadableFileGivesTheCatalogueMessageWithoutThePath() throws IOException {
        ApplicationController app = controller();
        Path file = Files.write(dir.resolve("rooms.csv"), new byte[] {(byte) 0xC3, (byte) 0x28});
        ValidationResult result = app.importFile(InputFileKind.CLASSROOMS, file);
        assertFalse(result.isValid());
        assertEquals(List.of("Cannot read file \u201crooms.csv\u201d."), result.getErrors());
    }

    @Test
    void rejectsGenerateWhenRequiredFilesAreMissing() {
        ApplicationController app = controller();
        assertEquals(GenerationStatus.INVALID_INPUT, app.generate().getStatus());
        assertTrue(app.getState().getSchedule().isEmpty());
    }

    @Test
    void importsPeriodGeneratesAndSupportsAllFourQueries() throws Exception {
        ApplicationController app = controller();
        importSmallExample(app);
        assertTrue(app.setPeriod(period(1, 2)).isValid());
        ScheduleResult result = app.generate();
        assertEquals(GenerationStatus.SUCCESS, result.getStatus(), result.getMessage());
        assertEquals(2, result.getSchedule().orElseThrow().getAssignments().size());
        assertEquals(1, app.byStudent("S1").size());
        assertTrue(app.byCourse("C1").isPresent());
        assertEquals(2, app.byRoom("R1").size());
        assertEquals(2, app.byDay(1).size());
        assertTrue(Files.exists(dir.resolve("state.ser")));
    }

    @Test
    void reimportInvalidatesPreviousScheduleAndPersistsChange() throws Exception {
        ApplicationController app = controller();
        importSmallExample(app);
        assertTrue(app.setPeriod(period(1, 2)).isValid());
        assertEquals(GenerationStatus.SUCCESS, app.generate().getStatus());
        long revision = app.getState().getDataRevision();
        Path changedRooms = csv("rooms2.csv", "ClassroomID;Capacity\nR1;8\n");
        assertTrue(app.importFile(InputFileKind.CLASSROOMS, changedRooms).isValid());
        assertTrue(app.getState().getSchedule().isEmpty());
        assertTrue(app.getState().getDataRevision() > revision);
        ApplicationController reopened = controller();
        reopened.initialize();
        assertTrue(reopened.getState().getSchedule().isEmpty());
        assertEquals(8, reopened.getState().getData().getClassroom("R1").orElseThrow().getCapacity());
    }

    @Test
    void malformedImportDoesNotReplacePreviousDataOrSchedule() throws Exception {
        ApplicationController app = controller();
        importSmallExample(app);
        app.setPeriod(period(1, 2));
        assertEquals(GenerationStatus.SUCCESS, app.generate().getStatus());
        long revision = app.getState().getDataRevision();
        Path bad = csv("bad.csv", "ClassroomID;Capacity\nR1;-10\n");
        assertFalse(app.importFile(InputFileKind.CLASSROOMS, bad).isValid());
        assertEquals(revision, app.getState().getDataRevision());
        assertTrue(app.getState().getSchedule().isPresent());
    }

    @Test
    void periodChangeInvalidatesScheduleAndIsSaved() throws Exception {
        ApplicationController app = controller();
        importSmallExample(app);
        app.setPeriod(period(1, 2));
        assertEquals(GenerationStatus.SUCCESS, app.generate().getStatus());
        assertTrue(app.setPeriod(period(2, 2)).isValid());
        assertTrue(app.getState().getSchedule().isEmpty());
        ApplicationController reopened = controller();
        reopened.initialize();
        assertEquals(2, reopened.getState().getPeriod().orElseThrow().totalDays());
        assertTrue(reopened.getState().getSchedule().isEmpty());
    }

    @Test
    void reportsCrossFileMismatchButKeepsValidIndividualImport() throws Exception {
        ApplicationController app = controller();
        importSmallExample(app);
        Path courses = csv("courses.csv", "Course\nC1\n");
        assertTrue(app.importFile(InputFileKind.COURSES, courses).isValid());
        assertFalse(app.getConsistencyIssues().isValid());
        app.setPeriod(period(1, 2));
        assertEquals(GenerationStatus.INVALID_INPUT, app.generate().getStatus());
        assertTrue(app.getState().getData().hasFile(InputFileKind.COURSES));
    }

    @Test
    void suggestionIsAttachedOnlyFollowingProvenNoSolution() throws Exception {
        ApplicationController app = controller();
        Path rooms = csv("rooms.csv", "ClassroomID;Capacity\nR1;2\n");
        Path attendance = csv("attendance.csv",
                "C1\n[S1]\n\nC2\n[S2]\n\nC3\n[S3]\n");
        app.importFile(InputFileKind.CLASSROOMS, rooms);
        app.importFile(InputFileKind.ATTENDANCE, attendance);
        app.setPeriod(period(1, 2));
        ScheduleResult result = app.generate();
        assertEquals(GenerationStatus.NO_SOLUTION, result.getStatus());
        ScheduleResult withDays = app.suggestDays();
        assertEquals(GenerationStatus.NO_SOLUTION, withDays.getStatus());
        assertTrue(withDays.getSuggestedDays().isPresent());
        assertTrue(withDays.getSuggestedDays().getAsInt() >= 2);
        assertTrue(app.getState().getSchedule().isEmpty());
    }

    @Test
    void corruptedStateIsBackedUpAndStartsEmptyWithM14() throws Exception {
        Path stateFile = dir.resolve("state.ser");
        String corruptedContent = "not a serialized AppState";
        Files.writeString(stateFile, corruptedContent);

        ApplicationController app = controller();
        app.initialize();

        assertTrue(app.getState().getSchedule().isEmpty());
        assertTrue(app.getState().getPeriod().isEmpty());
        assertTrue(app.getStartupWarning().isPresent());
        assertTrue(app.getStartupWarning().orElseThrow().equals(ApplicationController.SAVED_DATA_UNREADABLE));
        assertFalse(Files.exists(stateFile));
        assertEquals(corruptedContent, Files.readString(dir.resolve("state.ser.bak")));
    }

    @Test
    void existingBackupIsPreservedAndNewBackupGetsNumbered() throws Exception {
        Path stateFile = dir.resolve("state.ser");
        Path previousBackup = dir.resolve("state.ser.bak");
        String previousContent = "original backup must survive";
        String corruptedContent = "new corrupted state";
        Files.writeString(previousBackup, previousContent);
        Files.writeString(stateFile, corruptedContent);

        ApplicationController app = controller();
        app.initialize();

        assertTrue(app.getStartupWarning().orElseThrow().equals(ApplicationController.SAVED_DATA_UNREADABLE));
        assertEquals(previousContent, Files.readString(previousBackup));
        assertEquals(corruptedContent, Files.readString(dir.resolve("state.ser.bak.1")));
        assertFalse(Files.exists(stateFile));
    }

    @Test
    void inconsistentSavedScheduleIsBackedUpAndRejectedWithM14() throws Exception {
        ApplicationController app = controller();
        importSmallExample(app);
        assertTrue(app.setPeriod(period(1, 2)).isValid());
        ScheduleResult validResult = app.generate();
        assertEquals(GenerationStatus.SUCCESS, validResult.getStatus());
        
        Path incompleteCourses = csv("incomplete_courses.csv", "Course\nC1\n");
        assertTrue(app.importFile(InputFileKind.COURSES, incompleteCourses).isValid());
        assertFalse(app.getConsistencyIssues().isValid());
        
        app.getState().setSchedule(validResult);
        Path stateFile = dir.resolve("state.ser");
        new ScheduleStore(stateFile).save(app.getState());
        assertTrue(new ScheduleStore(stateFile).load().isPresent());

        ApplicationController reopened = controller();
        reopened.initialize();

        assertTrue(reopened.getState().getSchedule().isEmpty());
        assertTrue(reopened.getState().getPeriod().isEmpty());
        assertTrue(reopened.getState().getData().getCourses().isEmpty());
        assertTrue(reopened.getStartupWarning().orElseThrow().equals(ApplicationController.SAVED_DATA_UNREADABLE));
        assertFalse(Files.exists(stateFile));
        Path backup = dir.resolve("state.ser.bak");
        assertTrue(Files.exists(backup));
        assertTrue(new ScheduleStore(backup).load().isPresent(),
                "The backup should preserve the readable but inconsistent state");
    }

    @Test
    void failedRegenerationPreservesPreviousScheduleInMemoryAndOnDisk() throws Exception {
    
        SchedulingService controlledScheduler = new SchedulingService() {
            private int calls = 0;

            @Override
            public ScheduleResult generate(InputData data, ExamPeriod examPeriod) {
                calls++;
                if (calls == 2) {
                    return new ScheduleResult(GenerationStatus.TIMEOUT,
                            "Simulated timeout for M-24 regression test");
                }
                return super.generate(data, examPeriod);
            }
        };

        ApplicationController app = new ApplicationController(
                new CsvImportService(), new ValidationService(),
                controlledScheduler, new ScheduleStore(dir.resolve("state.ser")));
        importSmallExample(app);
        assertTrue(app.setPeriod(period(1, 2)).isValid());

        ScheduleResult first = app.generate();
        assertEquals(GenerationStatus.SUCCESS, first.getStatus());
        Schedule previous = app.getState().getSchedule().orElseThrow();
        long revision = app.getState().getDataRevision();
        Path stateFile = dir.resolve("state.ser");
        byte[] savedBeforeFailure = Files.readAllBytes(stateFile);

        ScheduleResult second = app.generate();
        assertEquals(GenerationStatus.TIMEOUT, second.getStatus());
        assertSame(previous, app.getState().getSchedule().orElseThrow(),
                "M-24: unsuccessful regeneration must preserve the previous schedule");
        assertEquals(revision, app.getState().getDataRevision(),
                "A failed generation must not change the input revision");
        assertArrayEquals(savedBeforeFailure, Files.readAllBytes(stateFile),
                "A failed generation must not overwrite the saved schedule");

        ApplicationController reopened = controller();
        reopened.initialize();
        assertTrue(reopened.getStartupWarning().isEmpty());
        Schedule restored = reopened.getState().getSchedule().orElseThrow();
        assertEquals(previous.getAssignments().size(), restored.getAssignments().size());
        assertTrue(reopened.byCourse("C1").isPresent());
        assertTrue(reopened.byCourse("C2").isPresent());
    }
}
