package com.quizscheduler.ui;

import com.quizscheduler.domain.GenerationStatus;

public final class ExamPeriodMessages {

    public static final String IMPORT_REQUIRED = "Import the classroom file and the attendance lists first.";
    public static final String FIX_CONSISTENCY = "Fix the consistency issues on the Data tab first.";
    public static final String GENERATING = "Generating...";
    public static final String SCHEDULE_DISCARDED =
            "The previous schedule was discarded because the input data or exam period changed.";
    public static final String INVALID_INPUT =
            "No schedule was generated because the input data is incomplete or inconsistent. See the Data tab.";
    public static final String TIMEOUT =
            "The search was stopped before a schedule was found. This does not mean that no schedule exists.";
    public static final String INVALID_PERIOD =
            "The exam period is not valid. Check Days and Slots on the Exam Period tab.";
    public static final String EARLIER_SCHEDULE_KEPT =
            "The new search gave no schedule. The previous schedule is still available.";
    public static final String NOT_SAVED =
            "Changes could not be saved. They will be lost when the application is closed.";
    public static final String INTERNAL_ERROR =
            "An unexpected error occurred during schedule generation. No new schedule was saved;"
                    + " the previous schedule is kept. Please try again.";

    public static final String LOOKING_FOR_SUGGESTION = "Looking for a suggestion...";

    private ExamPeriodMessages() {
    }

    public static String suggestion(int days, int slots) {
        return "Suggested: " + days + " days with " + slots + " slots per day.";
    }

    public static String noSuggestion(String courseCode) {
        if (courseCode == null) {
            return "No valid number of exam days could be suggested.";
        }
        return "No valid number of exam days could be suggested: course " + courseCode
                + " has more students than all classrooms together.";
    }

    public static String success(int days, int slots) {
        return "Schedule generated for " + days + " days × " + slots + " slots.";
    }

    public static String noSchedule(int days, int slots) {
        return "No valid schedule found for " + days + " days × " + slots + " slots.";
    }

    public static String outcome(GenerationStatus status, int days, int slots) {
        return switch (status) {
            case SUCCESS -> success(days, slots);
            case NO_SOLUTION -> noSchedule(days, slots);
            case INVALID_INPUT -> INVALID_INPUT;
            case INVALID_PERIOD -> INVALID_PERIOD;
            case TIMEOUT -> TIMEOUT;
        };
    }
}
