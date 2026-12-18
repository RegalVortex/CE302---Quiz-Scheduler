package com.quizscheduler.ui;

import com.quizscheduler.app.ApplicationController;
import com.quizscheduler.data.CsvImportService;
import com.quizscheduler.data.ScheduleStore;
import com.quizscheduler.domain.ExamAssignment;
import com.quizscheduler.domain.ExamDay;
import com.quizscheduler.domain.ExamPeriod;
import com.quizscheduler.domain.InputFileKind;
import com.quizscheduler.domain.RoomAllocation;
import com.quizscheduler.domain.SchedulingService;
import com.quizscheduler.domain.TimeSlot;
import com.quizscheduler.domain.ValidationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResultViewsTest {

    @TempDir
    Path dir;

    private ApplicationController controller;
    private Path sample;

    @BeforeEach
    void generateSampleSchedule() throws Exception {
        controller = new ApplicationController(new CsvImportService(), new ValidationService(),
                new SchedulingService(), new ScheduleStore(dir.resolve("state.ser")));
        controller.initialize();
        sample = Path.of(getClass().getResource("/sample/rooms.csv").toURI()).getParent();
        assertTrue(controller.importFile(InputFileKind.CLASSROOMS, sample.resolve("rooms.csv")).isValid());
        assertTrue(controller.importFile(InputFileKind.ATTENDANCE, sample.resolve("attendance.csv")).isValid());
        assertTrue(controller.setPeriod(PeriodInput.buildPeriod(10, 4, null)).isValid());
        assertTrue(controller.generate().isSuccess());
    }

    @Test
    void courseRowShowsEveryClassroomOfTheExam() {
        assertEquals(20, ResultRows.courseCodes(controller).size());
        for (String code : ResultRows.courseCodes(controller)) {
            List<ResultRow> rows = ResultRows.forCourse(controller, code);
            assertEquals(1, rows.size());
            ExamAssignment exam = controller.byCourse(code).orElseThrow();
            List<String> rooms = new ArrayList<>();
            for (RoomAllocation allocation : exam.getAllocations()) {
                rooms.add(allocation.getRoomId());
            }
            assertEquals(String.join(", ", rooms), rows.get(0).classrooms());
            assertEquals("", rows.get(0).dateTime());
        }
    }

    @Test
    void unknownCourseHasNoRows() {
        assertTrue(ResultRows.forCourse(controller, "CourseCode_99").isEmpty());
    }

    @Test
    void classroomRowsListEveryExamInThatClassroom() {
        int total = 0;
        for (String room : ResultRows.classroomIds(controller)) {
            List<ResultRow> rows = ResultRows.forClassroom(controller, room);
            for (ResultRow row : rows) {
                assertEquals(room, row.classrooms());
                assertTrue(controller.byCourse(row.course()).orElseThrow().getAllocations().stream()
                        .anyMatch(allocation -> allocation.getRoomId().equals(room)));
            }
            List<ResultRow> sorted = new ArrayList<>(rows);
            sorted.sort(ResultRows.BY_DAY_AND_SLOT);
            assertEquals(sorted, rows);
            total += rows.size();
        }
        int allocations = 0;
        for (String code : ResultRows.courseCodes(controller)) {
            allocations += controller.byCourse(code).orElseThrow().getAllocations().size();
        }
        assertEquals(allocations, total);
    }

    @Test
    void dayChoicesStartAtDayOneAndCoverTheWholePeriod() {
        List<DayChoice> days = ResultRows.dayChoices(controller);

        assertEquals(10, days.size());
        assertEquals(1, days.get(0).dayIndex());
        assertEquals("Day 1", days.get(0).toString());
        assertEquals(10, days.get(9).dayIndex());
        assertEquals("Day 10", days.get(9).toString());
    }

    @Test
    void dayRowsShowEveryExamOfTheSelectedDay() {
        int total = 0;
        for (DayChoice day : ResultRows.dayChoices(controller)) {
            List<ResultRow> rows = ResultRows.forDay(controller, day.dayIndex());
            assertEquals(controller.byDay(day.dayIndex()).size(), rows.size());
            for (int i = 0; i < rows.size(); i++) {
                assertEquals(day.dayIndex(), rows.get(i).dayIndex());
                if (i > 0) {
                    assertTrue(rows.get(i - 1).slotIndex() <= rows.get(i).slotIndex());
                }
            }
            total += rows.size();
        }
        assertEquals(20, total);
    }

    @Test
    void studentWithNoCourseCanBeSelectedButHasNoRows() {
        assertTrue(controller.importFile(InputFileKind.STUDENTS, sample.resolve("students.csv")).isValid());
        assertTrue(controller.setPeriod(PeriodInput.buildPeriod(10, 4, null)).isValid());
        assertTrue(controller.generate().isSuccess());

        List<String> ids = ResultRows.studentIds(controller);
        String withoutCourse = ids.stream()
                .filter(id -> !controller.getState().getData().getStudents().containsKey(id))
                .findFirst()
                .orElseThrow();

        assertTrue(ResultRows.forStudent(controller, withoutCourse).isEmpty());
        String withCourse = controller.getState().getData().getStudents().keySet().iterator().next();
        assertFalse(ResultRows.forStudent(controller, withCourse).isEmpty());
    }

    @Test
    void labelsUseTheDatesAndTimesOfThePeriod() {
        ExamPeriod plain = controller.getState().getPeriod().orElseThrow();
        List<ExamDay> days = new ArrayList<>();
        for (ExamDay day : plain.getDays()) {
            List<TimeSlot> slots = new ArrayList<>();
            for (TimeSlot slot : day.getSlots()) {
                slots.add(new TimeSlot(slot.getSlotIndex(), LocalTime.of(8 + 2 * slot.getSlotIndex(), 30)));
            }
            days.add(new ExamDay(day.getDayIndex(), LocalDate.of(2027, 1, 10 + day.getDayIndex()), slots));
        }
        ExamPeriod dated = new ExamPeriod(days);

        ExamAssignment exam = controller.byCourse("CourseCode_01").orElseThrow();
        ResultRow row = ResultRows.row(dated, exam, "");

        LocalDate date = LocalDate.of(2027, 1, 10 + exam.getDayIndex());
        LocalTime time = LocalTime.of(8 + 2 * exam.getSlotIndex(), 30);
        assertEquals(ResultLabels.day(dated, exam.getDayIndex()), row.day());
        assertTrue(row.day().endsWith(String.format("%02d.01.2027", date.getDayOfMonth())));
        assertEquals(String.format("%02d:30", time.getHour()), row.slot());
        assertEquals(row.day() + " - " + row.slot(), row.dateTime());
    }
}
