package com.quizscheduler.ui;

import com.quizscheduler.app.ApplicationController;
import com.quizscheduler.data.CsvImportService;
import com.quizscheduler.data.ScheduleStore;
import com.quizscheduler.domain.ExamAssignment;
import com.quizscheduler.domain.InputFileKind;
import com.quizscheduler.domain.SchedulingService;
import com.quizscheduler.domain.ValidationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResultRowsTest {

    @TempDir
    Path dir;

    private ApplicationController controller;

    @BeforeEach
    void generateSampleSchedule() throws Exception {
        controller = new ApplicationController(new CsvImportService(), new ValidationService(),
                new SchedulingService(), new ScheduleStore(dir.resolve("state.ser")));
        controller.initialize();
        Path sample = Path.of(getClass().getResource("/sample/rooms.csv").toURI()).getParent();
        assertTrue(controller.importFile(InputFileKind.CLASSROOMS, sample.resolve("rooms.csv")).isValid());
        assertTrue(controller.importFile(InputFileKind.ATTENDANCE, sample.resolve("attendance.csv")).isValid());
        assertTrue(controller.setPeriod(PeriodInput.buildPeriod(10, 4, null)).isValid());
        assertTrue(controller.generate().isSuccess());
    }

    @Test
    void studentRowsShowTheStudentsOwnClassroom() {
        String student = controller.getState().getData().getCourses().get("CourseCode_01")
                .getStudentIds().iterator().next();

        List<ResultRow> rows = ResultRows.forStudent(controller, student);

        assertFalse(rows.isEmpty());
        for (ResultRow row : rows) {
            ExamAssignment exam = controller.byCourse(row.course()).orElseThrow();
            assertEquals(exam.roomOf(student).orElseThrow(), row.classrooms());
            assertEquals("Day " + exam.getDayIndex(), row.day());
            assertEquals("Slot " + exam.getSlotIndex(), row.slot());
        }
        assertTrue(rows.stream().anyMatch(row -> row.course().equals("CourseCode_01")));
    }

    @Test
    void studentRowsAreSortedByDayAndSlot() {
        for (String student : ResultRows.studentIds(controller)) {
            List<ResultRow> rows = ResultRows.forStudent(controller, student);
            List<ResultRow> sorted = new ArrayList<>(rows);
            sorted.sort(ResultRows.BY_DAY_AND_SLOT);
            assertEquals(sorted, rows);
        }
    }

    @Test
    void everyStudentInTheAttendanceListsCanBeSelected() {
        List<String> ids = ResultRows.studentIds(controller);

        assertEquals(controller.getState().getData().getStudents().size(), ids.size());
        List<String> sorted = new ArrayList<>(ids);
        sorted.sort(null);
        assertEquals(sorted, ids);
    }
}
