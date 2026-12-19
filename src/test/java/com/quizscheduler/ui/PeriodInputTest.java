package com.quizscheduler.ui;

import com.quizscheduler.domain.ExamDay;
import com.quizscheduler.domain.ExamPeriod;
import com.quizscheduler.domain.TimeSlot;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PeriodInputTest {

    @Test
    void acceptsWholeNumbersOfAtLeastOne() {
        assertEquals(OptionalInt.of(1), PeriodInput.parseCount("1"));
        assertEquals(OptionalInt.of(10), PeriodInput.parseCount("10"));
        assertEquals(OptionalInt.of(4), PeriodInput.parseCount("  4 "));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"0", "-1", "1.5", "abc", "4a", " ", "99999", "+3"})
    void rejectsEverythingElse(String text) {
        assertTrue(PeriodInput.parseCount(text).isEmpty(), "accepted " + text);
    }

    @Test
    void buildsEveryDayWithTheSameNumberOfSlots() {
        ExamPeriod period = PeriodInput.buildPeriod(3, 4, null);

        assertEquals(3, period.totalDays());
        assertEquals(4, period.slotsPerDay());
        for (int d = 0; d < 3; d++) {
            ExamDay day = period.getDays().get(d);
            assertEquals(d + 1, day.getDayIndex());
            assertEquals(4, day.slotCount());
            assertFalse(day.getDate().isPresent());
            assertEquals(1, day.getSlots().get(0).getIndex());
        }
    }

    @Test
    void keepsLabelsOfDaysAndSlotsThatStillExist() {
        LocalDate monday = LocalDate.of(2027, 1, 11);
        LocalTime nine = LocalTime.of(9, 0);
        LocalTime eleven = LocalTime.of(11, 0);
        ExamPeriod previous = new ExamPeriod(List.of(
                new ExamDay(1, monday, List.of(new TimeSlot(1, nine), new TimeSlot(2, eleven))),
                new ExamDay(2, monday.plusDays(1), List.of(new TimeSlot(1, nine), new TimeSlot(2, eleven)))));

        ExamPeriod bigger = PeriodInput.buildPeriod(3, 3, previous);

        assertEquals(monday, bigger.getDays().get(0).getDate().orElseThrow());
        assertEquals(monday.plusDays(1), bigger.getDays().get(1).getDate().orElseThrow());
        assertFalse(bigger.getDays().get(2).getDate().isPresent());
        List<TimeSlot> slots = bigger.getDays().get(2).getSlots();
        assertEquals(nine, slots.get(0).getStartTime().orElseThrow());
        assertEquals(eleven, slots.get(1).getStartTime().orElseThrow());
        assertFalse(slots.get(2).getStartTime().isPresent());

        ExamPeriod smaller = PeriodInput.buildPeriod(1, 1, previous);

        assertEquals(monday, smaller.getDays().get(0).getDate().orElseThrow());
        assertEquals(nine, smaller.getDays().get(0).getSlots().get(0).getStartTime().orElseThrow());
    }
}
