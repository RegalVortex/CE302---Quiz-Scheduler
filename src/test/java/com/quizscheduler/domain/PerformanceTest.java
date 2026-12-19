package com.quizscheduler.domain;

import static org.junit.jupiter.api.Assertions.*;

import com.quizscheduler.data.CsvImportService;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PerformanceTest {

    private static final int RUNS = 5;

    private final List<Course> courses = new ArrayList<>();
    private final List<Classroom> rooms = new ArrayList<>();
    private final SchedulingService service = new SchedulingService();

    @BeforeEach
    void loadSampleData() throws Exception {
        CsvImportService csv = new CsvImportService();
        Map<String, Classroom> roomMap = csv.readRooms(sample("rooms.csv")).getData().orElseThrow();
        Map<String, Set<String>> attendance = csv.readAttendance(sample("attendance.csv")).getData().orElseThrow();
        rooms.addAll(roomMap.values());
        for (Map.Entry<String, Set<String>> e : attendance.entrySet()) {
            courses.add(new Course(e.getKey(), e.getValue()));
        }
    }

    private Path sample(String name) throws Exception {
        return Path.of(getClass().getResource("/sample/" + name).toURI());
    }

    private ExamPeriod period(int days, int slots) {
        List<TimeSlot> s = new ArrayList<>();
        for (int k = 1; k <= slots; k++) {
            s.add(new TimeSlot(k));
        }
        List<ExamDay> list = new ArrayList<>();
        for (int d = 1; d <= days; d++) {
            list.add(new ExamDay(d, s));
        }
        return new ExamPeriod(list);
    }

    /** Runs the task RUNS times, prints the fastest and the average time, and returns the slowest in ms. */
    private <T> double measure(String label, Supplier<T> task) {
        double min = Double.MAX_VALUE;
        double max = 0;
        double total = 0;
        for (int i = 0; i < RUNS; i++) {
            long start = System.nanoTime();
            task.get();
            double ms = (System.nanoTime() - start) / 1_000_000.0;
            min = Math.min(min, ms);
            max = Math.max(max, ms);
            total += ms;
        }
        System.out.printf("%-28s fastest %8.1f ms   average %8.1f ms%n", label, min, total / RUNS);
        return max;
    }

    @Test
    void sampleDataIsScheduledWellWithinTheLimit() {
        double slowest = 0;
        slowest = Math.max(slowest, measure("generate 5 x 4", () -> service.generate(courses, rooms, period(5, 4))));
        slowest = Math.max(slowest, measure("generate 10 x 4", () -> service.generate(courses, rooms, period(10, 4))));
        slowest = Math.max(slowest, measure("generate 5 x 5", () -> service.generate(courses, rooms, period(5, 5))));
        slowest = Math.max(slowest, measure("suggestDays, 4 slots", () -> service.suggestDays(courses, rooms, 4)));
        slowest = Math.max(slowest, measure("suggestDays, 5 slots", () -> service.suggestDays(courses, rooms, 5)));

        assertTrue(slowest < 1_000, "sample data took " + slowest + " ms");
    }

    @Test
    void hardInputStopsWithTimeoutAtTheLimit() {
        // 13 single-student courses, one room, 12 slots: passes every impossibility check,
        // but no schedule exists and the search has to try every arrangement to find out.
        List<Course> hard = new ArrayList<>();
        for (int i = 1; i <= 13; i++) {
            hard.add(new Course(String.format("CourseCode_%02d", i), Set.of(String.format("Std_ID_%03d", i))));
        }
        List<Classroom> oneRoom = List.of(new Classroom("Classroom_01", 40));
        SchedulingService oneSecond = new SchedulingService(1_000);

        long start = System.nanoTime();
        ScheduleResult result = oneSecond.generate(hard, oneRoom, period(3, 4));
        double ms = (System.nanoTime() - start) / 1_000_000.0;
        System.out.printf("hard input, 1 s limit         %s after %.1f ms%n", result.getStatus(), ms);

        assertEquals(GenerationStatus.TIMEOUT, result.getStatus());
        assertTrue(result.getSchedule().isEmpty());
        assertTrue(ms < 2_000, "TIMEOUT came after " + ms + " ms");
    }
}
