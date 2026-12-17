package com.quizscheduler.ui;

import com.quizscheduler.domain.ExamDay;
import com.quizscheduler.domain.ExamPeriod;
import com.quizscheduler.domain.TimeSlot;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ResultLabelsTest {

    @Test
    void numbersAreShownWhenNoDatesOrTimesAreGiven() {
        ExamPeriod period = PeriodInput.buildPeriod(3, 2, null);

        assertEquals("Day 2", ResultLabels.day(period, 2));
        assertEquals("Slot 1", ResultLabels.slot(period, 2, 1));
        assertEquals("", ResultLabels.dateTime(period, 2, 1));
    }

    @Test
    void datesAndStartTimesReplaceTheNumbers() {
        ExamPeriod period = new ExamPeriod(List.of(
                new ExamDay(1, LocalDate.of(2027, 1, 12), List.of(
                        new TimeSlot(1, LocalTime.of(9, 0)), new TimeSlot(2, LocalTime.of(11, 0)))),
                new ExamDay(2, LocalDate.of(2027, 1, 13), List.of(
                        new TimeSlot(1, LocalTime.of(9, 0)), new TimeSlot(2, LocalTime.of(11, 0))))));

        assertEquals("Tue 12.01.2027", ResultLabels.day(period, 1));
        assertEquals("11:00", ResultLabels.slot(period, 1, 2));
        assertEquals("Tue 12.01.2027 - 09:00", ResultLabels.dateTime(period, 1, 1));
        assertEquals("Wed 13.01.2027 - 11:00", ResultLabels.dateTime(period, 2, 2));
    }

    @Test
    void aMissingStartTimeKeepsTheSlotNumber() {
        ExamPeriod period = new ExamPeriod(List.of(
                new ExamDay(1, LocalDate.of(2027, 1, 12), List.of(new TimeSlot(1), new TimeSlot(2)))));

        assertEquals("Slot 2", ResultLabels.slot(period, 1, 2));
        assertEquals("Tue 12.01.2027", ResultLabels.dateTime(period, 1, 2));
    }

    @Test
    void aDayOutsideThePeriodKeepsItsNumber() {
        assertEquals("Day 5", ResultLabels.day(null, 5));
        assertEquals("Slot 3", ResultLabels.slot(PeriodInput.buildPeriod(2, 2, null), 1, 3));
    }
}
