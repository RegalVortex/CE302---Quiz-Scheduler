package com.quizscheduler.ui;

import com.quizscheduler.domain.ExamDay;
import com.quizscheduler.domain.ExamPeriod;
import com.quizscheduler.domain.TimeSlot;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Optional;

public final class ResultLabels {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("EEE dd.MM.yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH);
    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("EEE dd.MM.yyyy - HH:MM", Locale.ENGLISH);

    private ResultLabels() {
    }

    public static String day(ExamPeriod period, int dayIndex) {
        return date(period, dayIndex).map(DATE::format).orElse("Day " + dayIndex);
    }

    public static String slot(ExamPeriod period, int dayIndex, int slotIndex) {
        return startTime(period, dayIndex, slotIndex).map(TIME::format).orElse("Slot " + slotIndex);
    }

    public static String dateTime(ExamPeriod period, int dayIndex, int slotIndex) {
        Optional<LocalDate> date = date(period, dayIndex);
        Optional<LocalTime> time = startTime(period, dayIndex, slotIndex);
        if (date.isPresent() && time.isPresent()) {
            return DATE_TIME.format(LocalDateTime.of(date.get(), time.get()));
        }
        if (date.isPresent()) {
            return DATE.format(date.get());
        }
        return time.map(TIME::format).orElse("");
    }

    private static Optional<LocalDate> date(ExamPeriod period, int dayIndex) {
        return examDay(period, dayIndex).flatMap(ExamDay::getDate);
    }

    private static Optional<LocalTime> startTime(ExamPeriod period, int dayIndex, int slotIndex) {
        return examDay(period, dayIndex)
                .filter(day -> slotIndex >= 1 && slotIndex <= day.slotCount())
                .map(day -> day.getSlots().get(slotIndex - 1))
                .flatMap(TimeSlot::getStartTime);
    }

    private static Optional<ExamDay> examDay(ExamPeriod period, int dayIndex) {
        if (period == null || dayIndex < 1 || dayIndex > period.totalDays()) {
            return Optional.empty();
        }
        return Optional.of(period.getDays().get(dayIndex - 1));
    }
}
