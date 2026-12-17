package com.quizscheduler.ui;

import com.quizscheduler.app.ApplicationController;
import com.quizscheduler.data.CsvImportService;
import com.quizscheduler.data.ScheduleStore;
import com.quizscheduler.domain.GenerationStatus;
import com.quizscheduler.domain.InputFileKind;
import com.quizscheduler.domain.ScheduleResult;
import com.quizscheduler.domain.SchedulingService;
import com.quizscheduler.domain.ValidationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExamPeriodFlowTest {

    @TempDir
    Path dir;

    private ApplicationController controller;

    @BeforeEach
    void importSampleData() throws Exception {
        controller = new ApplicationController(new CsvImportService(), new ValidationService(),
                new SchedulingService(), new ScheduleStore(dir.resolve("state.ser")));
        controller.initialize();
        Path sample = Path.of(getClass().getResource("/sample/rooms.csv").toURI()).getParent();
        assertTrue(controller.importFile(InputFileKind.CLASSROOMS, sample.resolve("rooms.csv")).isValid());
        assertTrue(controller.importFile(InputFileKind.ATTENDANCE, sample.resolve("attendance.csv")).isValid());
    }

    @Test
    void tooShortPeriodLeadsToNoScheduleAndASuggestion() {
        assertTrue(controller.setPeriod(PeriodInput.buildPeriod(5, 4, null)).isValid());

        ScheduleResult result = controller.generate();
        assertEquals(GenerationStatus.NO_SOLUTION, result.getStatus());
        assertEquals("No valid schedule found for 5 days × 4 slots.",
                ExamPeriodMessages.outcome(result.getStatus(), 5, 4));

        ScheduleResult suggested = controller.suggestDays();
        assertEquals(10, suggested.getSuggestedDays().getAsInt());
        assertEquals("Suggested: 10 days with 4 slots per day.",
                ExamPeriodMessages.suggestion(suggested.getSuggestedDays().getAsInt(), 4));
    }

    @Test
    void usingTheSuggestionGivesASchedule() {
        controller.setPeriod(PeriodInput.buildPeriod(5, 4, null));
        controller.generate();
        int days = controller.suggestDays().getSuggestedDays().getAsInt();

        controller.setPeriod(PeriodInput.buildPeriod(days, 4, controller.getState().getPeriod().orElseThrow()));
        ScheduleResult result = controller.generate();

        assertEquals(GenerationStatus.SUCCESS, result.getStatus());
        assertTrue(controller.getState().getSchedule().isPresent());
    }

    @Test
    void changingThePeriodDiscardsTheSchedule() {
        controller.setPeriod(PeriodInput.buildPeriod(10, 4, null));
        assertTrue(controller.generate().isSuccess());

        controller.setPeriod(PeriodInput.buildPeriod(11, 4, controller.getState().getPeriod().orElseThrow()));

        assertTrue(controller.getState().getSchedule().isEmpty());
    }
}
