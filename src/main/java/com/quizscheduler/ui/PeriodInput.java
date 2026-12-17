package com.quizscheduler.ui;

import com.quizscheduler.domain.ExamDay;
import com.quizscheduler.domain.ExamPeriod;
import com.quizscheduler.domain.TimeSlot;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;

public final class PeriodInput {

    public static final String DAYS_ERROR = "Number of days must be a whole number of at least 1.";
    public static final String SLOTS_ERROR = "Number of time slots per day must be a whole number of at least 1.";

    private PeriodInput() {
    }

    public static OptionalInt parseCount(String text) {
        if (text == null) {
            return OptionalInt.empty();
        }
        String trimmed = text.trim();
        if (!trimmed.matches("\\d{1,4}")) {
            return OptionalInt.empty();
        }
        int value = Integer.parseInt(trimmed);
        return value >= 1 ? OptionalInt.of(value) : OptionalInt.empty();
    }

    public static ExamPeriod buildPeriod(int days, int slots, ExamPeriod previous) {
        List<ExamDay> examDays = new ArrayList<>();
        for (int d = 1; d <= days; d++) {
            List<TimeSlot> timeSlots = new ArrayList<>();
            for (int s = 1; s <= slots; s++) {
                timeSlots.add(new TimeSlot(s, previousStartTime(previous, s)));
            }
            examDays.add(new ExamDay(d, previousDate(previous, d), timeSlots));
        }
        return new ExamPeriod(examDays);
    }

    private static LocalDate previousDate(ExamPeriod previous, int dayIndex) {
        if (previous == null || dayIndex > previous.totalDays()) {
            return null;
        }
        return previous.getDays().get(dayIndex - 1).getDate().orElse(null);
    }

    private static LocalTime previousStartTime(ExamPeriod previous, int slotIndex) {
        if (previous == null || slotIndex > previous.slotsPerDay()) {
            return null;
        }
        return previous.getDays().get(0).getSlots().get(slotIndex - 1).getStartTime().orElse(null);
    }
}
