package com.quizscheduler.data;

import com.quizscheduler.app.AppState;
import com.quizscheduler.domain.Classroom;
import com.quizscheduler.domain.ExamAssignment;
import com.quizscheduler.domain.ExamDay;
import com.quizscheduler.domain.ExamPeriod;
import com.quizscheduler.domain.GenerationStatus;
import com.quizscheduler.domain.InputData;
import com.quizscheduler.domain.InputFileKind;
import com.quizscheduler.domain.RoomAllocation;
import com.quizscheduler.domain.Schedule;
import com.quizscheduler.domain.ScheduleResult;
import com.quizscheduler.domain.TimeSlot;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class ScheduleStoreTest {

    @TempDir Path dir;

    private Path stateFile() {
        return dir.resolve("app").resolve("state.ser");
    }


    private static ExamPeriod period(int days, int slots) {
        List<ExamDay> list = new ArrayList<>();
        for (int d = 1; d <= days; d++) {
            List<TimeSlot> s = new ArrayList<>();
            for (int i = 1; i <= slots; i++) s.add(new TimeSlot(i));
            list.add(new ExamDay(d, s));
        }
        return new ExamPeriod(list);
    }

    private static AppState stateWithPeriod(int days, int slots) {
        AppState state = new AppState();
        state.changePeriod(period(days, slots));
        return state;
    }

    private static Path sample(String name) {
        return Path.of("src", "test", "resources", "sample", name);
    }

    private static AppState fullState() throws IOException {
        CsvImportService csv = new CsvImportService();
        Map<String, Classroom> rooms = csv.readRooms(sample("rooms.csv")).getData().orElseThrow();
        Set<String> courses = csv.readCourses(sample("courses.csv")).getData().orElseThrow();
        Set<String> students = csv.readStudents(sample("students.csv")).getData().orElseThrow();
        Map<String, Set<String>> attendance = csv.readAttendance(sample("attendance.csv")).getData().orElseThrow();

        List<ExamDay> days = new ArrayList<>();
        for (int d = 1; d <= 10; d++) {
            List<TimeSlot> slots = new ArrayList<>();
            for (int i = 1; i <= 4; i++) slots.add(new TimeSlot(i, LocalTime.of(8 + 2 * i, 30)));
            days.add(new ExamDay(d, LocalDate.of(2027, 1, 10 + d), slots));
        }

        String roomId = rooms.keySet().iterator().next();
        List<ExamAssignment> exams = new ArrayList<>();
        int n = 0;
        for (Map.Entry<String, Set<String>> e : attendance.entrySet()) {
            exams.add(new ExamAssignment(e.getKey(), n / 2 + 1, (n % 2) * 2 + 1,
                    List.of(new RoomAllocation(roomId, e.getValue()))));
            n++;
        }

        AppState state = new AppState();
        state.replaceData(InputFileKind.CLASSROOMS, rooms, "rooms.csv");
        state.replaceData(InputFileKind.COURSES, courses, "courses.csv");
        state.replaceData(InputFileKind.STUDENTS, students, "students.csv");
        state.replaceData(InputFileKind.ATTENDANCE, attendance, "attendance.csv");
        state.changePeriod(new ExamPeriod(days));
        state.setSchedule(new ScheduleResult(GenerationStatus.SUCCESS, new Schedule(exams), "ok"));
        return state;
    }

    private static long tmpFilesIn(Path folder) throws IOException {
        try (Stream<Path> files = Files.list(folder)) {
            return files.filter(p -> p.getFileName().toString().endsWith(".tmp")).count();
        }
    }


    @Test
    void saveThenLoadRestoresTheWholeState() throws IOException {
        AppState original = fullState();
        new ScheduleStore(stateFile()).save(original);

        AppState loaded = new ScheduleStore(stateFile()).load().orElseThrow();

        InputData d = loaded.getData();
        assertEquals(10, d.getClassrooms().size());
        assertEquals(20, d.getCourses().size());
        assertEquals(250, d.getListedStudentIds().size());
        assertEquals(original.getData().getCourses().keySet(), d.getCourses().keySet());
        assertTrue(d.hasRequiredFiles());
        assertEquals(original.getImportedSources(), loaded.getImportedSources());
        assertEquals(4, loaded.getImportedSources().size());
        assertEquals(original.getDataRevision(), loaded.getDataRevision());

        ExamPeriod p = loaded.getPeriod().orElseThrow();
        assertEquals(10, p.totalDays());
        assertEquals(4, p.slotsPerDay());
        assertEquals(LocalDate.of(2027, 1, 11), p.getDays().get(0).getDate().orElseThrow());
        assertEquals(LocalTime.of(10, 30), p.getDays().get(0).getSlots().get(0).getStartTime().orElseThrow());

        Schedule s = loaded.getSchedule().orElseThrow();
        assertEquals(20, s.getAssignments().size());
        ExamAssignment first = original.getSchedule().orElseThrow().getAssignments().get(0);
        ExamAssignment copy = s.byCourse(first.getCourseCode()).orElseThrow();
        assertEquals(first.getDayIndex(), copy.getDayIndex());
        assertEquals(first.getSlotIndex(), copy.getSlotIndex());
        assertEquals(first.assignedStudents(), copy.assignedStudents());
    }

    @Test
    void emptyDatesAndTimesStayEmptyAfterRoundTrip() throws IOException {
        ScheduleStore store = new ScheduleStore(stateFile());
        store.save(stateWithPeriod(3, 2));

        ExamPeriod p = store.load().orElseThrow().getPeriod().orElseThrow();
        assertTrue(p.getDays().get(0).getDate().isEmpty());
        assertTrue(p.getDays().get(0).getSlots().get(0).getStartTime().isEmpty());
    }

    @Test
    void stateWithoutScheduleOrPeriodIsSavedAndLoaded() throws IOException {
        ScheduleStore store = new ScheduleStore(stateFile());
        store.save(new AppState());

        AppState loaded = store.load().orElseThrow();
        assertTrue(loaded.getPeriod().isEmpty());
        assertTrue(loaded.getSchedule().isEmpty());
        assertFalse(loaded.getData().hasRequiredFiles());
    }

    @Test
    void discardedScheduleIsNotRestored() throws IOException {
        ScheduleStore store = new ScheduleStore(stateFile());
        AppState state = fullState();
        store.save(state);
        state.changePeriod(period(12, 4));
        store.save(state);

        AppState loaded = store.load().orElseThrow();
        assertTrue(loaded.getSchedule().isEmpty());
        assertEquals(12, loaded.getPeriod().orElseThrow().totalDays());
    }

    @Test
    void saveCreatesTheMissingFolder() throws IOException {
        Path file = dir.resolve("a").resolve("b").resolve("state.ser");
        new ScheduleStore(file).save(stateWithPeriod(1, 1));
        assertTrue(Files.isRegularFile(file));
    }

    @Test
    void secondSaveReplacesTheFirst() throws IOException {
        ScheduleStore store = new ScheduleStore(stateFile());
        store.save(stateWithPeriod(5, 4));
        store.save(stateWithPeriod(7, 5));

        ExamPeriod p = store.load().orElseThrow().getPeriod().orElseThrow();
        assertEquals(7, p.totalDays());
        assertEquals(5, p.slotsPerDay());
    }

    @Test
    void saveLeavesNoTemporaryFileBehind() throws IOException {
        ScheduleStore store = new ScheduleStore(stateFile());
        store.save(stateWithPeriod(2, 2));
        store.save(stateWithPeriod(3, 3));
        assertEquals(0, tmpFilesIn(stateFile().getParent()));
    }

    @Test
    void saveNullStateIsRejected() {
        assertThrows(NullPointerException.class, () -> new ScheduleStore(stateFile()).save(null));
    }

    @Test
    void failedSaveThrowsAndCleansUpTheTemporaryFile() throws IOException {
    
        Path target = dir.resolve("state.ser");
        Files.createDirectories(target);
        Files.writeString(target.resolve("keep.txt"), "x");

        ScheduleStore store = new ScheduleStore(target);
        assertThrows(IOException.class, () -> store.save(stateWithPeriod(2, 2)));
        assertEquals(0, tmpFilesIn(dir));
        assertTrue(Files.exists(target.resolve("keep.txt")));
    }


    @Test
    void loadWithoutFileReturnsEmptyOptional() throws IOException {
        assertTrue(new ScheduleStore(stateFile()).load().isEmpty());
    }

    @Test
    void loadWithMissingFolderReturnsEmptyOptional() throws IOException {
        assertTrue(new ScheduleStore(dir.resolve("nofolder").resolve("state.ser")).load().isEmpty());
    }


    @Test
    void loadGarbageThrowsIOException() throws IOException {
        Files.createDirectories(stateFile().getParent());
        Files.write(stateFile(), new byte[]{1, 2, 3, 4, 5, 6, 7, 8});
        assertThrows(IOException.class, () -> new ScheduleStore(stateFile()).load());
    }

    @Test
    void loadEmptyFileThrowsIOException() throws IOException {
        Files.createDirectories(stateFile().getParent());
        Files.write(stateFile(), new byte[0]);
        assertThrows(IOException.class, () -> new ScheduleStore(stateFile()).load());
    }

    @Test
    void loadTruncatedFileThrowsIOException() throws IOException {
        ScheduleStore store = new ScheduleStore(stateFile());
        store.save(fullState());
        byte[] bytes = Files.readAllBytes(stateFile());
        Files.write(stateFile(), Arrays.copyOf(bytes, bytes.length / 2));
        assertThrows(IOException.class, store::load);
    }

    @Test
    void loadFileWithAnotherObjectTypeThrowsIOException() throws IOException {
        Files.createDirectories(stateFile().getParent());
        try (ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(stateFile()))) {
            out.writeObject("this is not an AppState");
        }
        assertThrows(IOException.class, () -> new ScheduleStore(stateFile()).load());
    }

    @Test
    void damagedFileIsNotDeletedByLoad() throws IOException {
        Files.createDirectories(stateFile().getParent());
        Files.write(stateFile(), new byte[]{9, 9, 9});
        assertThrows(IOException.class, () -> new ScheduleStore(stateFile()).load());
        assertTrue(Files.exists(stateFile()));
    }
}