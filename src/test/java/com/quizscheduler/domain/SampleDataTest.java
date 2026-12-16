package com.quizscheduler.domain;

import static org.junit.jupiter.api.Assertions.*;

import com.quizscheduler.data.CsvImportService;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SampleDataTest {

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
        List<ExamDay> list = new ArrayList<>();
        for (int d = 1; d <= days; d++) {
            for (int k = 1; k <= slots; k++) {
                s.add(new TimeSlot(k));
            }
            list.add(new ExamDay(d, s));
        }
        return new ExamPeriod(list);
    }

    @Test
    void sampleDataHasTwentyCoursesAndTenRooms() {
        assertEquals(20, courses.size());
        assertEquals(10, rooms.size());
    }

    @Test
    void fiveDaysWithFourSlotsHasNoSolutionAndTenDaysAreSuggested() {
        ScheduleResult result = service.generate(courses, rooms, period(5, 4));

        assertEquals(GenerationStatus.NO_SOLUTION, result.getStatus());
        assertEquals(OptionalInt.of(10), service.suggestDays(courses, rooms, 4));
    }

    @Test
    void tenDaysWithFourSlotsSucceeds() {
        ExamPeriod period = period(10, 4);

        ScheduleResult result = service.generate(courses, rooms, period);

        assertEquals(GenerationStatus.SUCCESS, result.getStatus());
        Schedule schedule = result.getSchedule().orElseThrow();
        assertEquals(20, schedule.getAssignments().size());
        assertTrue(new ConstraintChecker().checkComplete(schedule.getAssignments(), courses, rooms, period));
    }

    @Test
    void fiveDaysWithFiveSlotsSuggestsSevenDays() {
        ScheduleResult result = service.generate(courses, rooms, period(5, 5));

        assertEquals(GenerationStatus.NO_SOLUTION, result.getStatus());
        assertEquals(OptionalInt.of(7), service.suggestDays(courses, rooms, 5));
    }
}