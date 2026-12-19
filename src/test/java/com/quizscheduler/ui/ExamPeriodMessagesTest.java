package com.quizscheduler.ui;

import com.quizscheduler.domain.GenerationStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ExamPeriodMessagesTest {

    @Test
    void everyStatusHasItsCatalogueText() {
        assertEquals("Schedule generated for 10 days × 4 slots.",
                ExamPeriodMessages.outcome(GenerationStatus.SUCCESS, 10, 4));
        assertEquals("No valid schedule found for 5 days × 4 slots.",
                ExamPeriodMessages.outcome(GenerationStatus.NO_SOLUTION, 5, 4));
        assertEquals(ExamPeriodMessages.INVALID_INPUT,
                ExamPeriodMessages.outcome(GenerationStatus.INVALID_INPUT, 5, 4));
        assertEquals(ExamPeriodMessages.INVALID_PERIOD,
                ExamPeriodMessages.outcome(GenerationStatus.INVALID_PERIOD, 5, 4));
        assertEquals(ExamPeriodMessages.TIMEOUT,
                ExamPeriodMessages.outcome(GenerationStatus.TIMEOUT, 5, 4));
    }

    @Test
    void suggestionTextsNameTheNumberOrTheCourse() {
        assertEquals("Suggested: 10 days with 4 slots per day.", ExamPeriodMessages.suggestion(10, 4));
        assertEquals("No valid number of exam days could be suggested: course CourseCode_07"
                        + " has more students than all classrooms together.",
                ExamPeriodMessages.noSuggestion("CourseCode_07"));
    }
}
