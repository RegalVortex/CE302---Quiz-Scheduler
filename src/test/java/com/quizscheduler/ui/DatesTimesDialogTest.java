package com.quizscheduler.ui;

import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

public class DatesTimesDialogTest {
 private static LocalDate d(int day) { return LocalDate.of(2026, 12, day); }
    @Test void increasingDatesWithGapsAreValid() {
        assertTrue(DatesTimesDialog.datesValid(List.of(d(21), d(22), d(28))));
    }

    @Test void emptyRowsAreSkipped() {
        assertTrue(DatesTimesDialog.datesValid(Arrays.asList(d(21), null, d(23))));
        assertTrue(DatesTimesDialog.datesValid(Arrays.asList(null, null)));
    }

    @Test void equalDatesAreInvalid() {
        assertFalse(DatesTimesDialog.datesValid(List.of(d(21), d(21))));
    }

    @Test void decreasingDatesAreInvalid() {
        assertFalse(DatesTimesDialog.datesValid(List.of(d(22), d(21))));
        assertFalse(DatesTimesDialog.datesValid(Arrays.asList(d(22), null, d(21))));
    }

    @Test void validTimes() {
        assertTrue(DatesTimesDialog.timesValid(List.of("09:00", "11:00", "13:30", "15:30")));
        assertTrue(DatesTimesDialog.timesValid(Arrays.asList("09:00", "", null, "15:30")));
    }

    @Test void badFormatIsInvalid() {
        assertFalse(DatesTimesDialog.timesValid(List.of("9:00")));
        assertFalse(DatesTimesDialog.timesValid(List.of("25:00")));
        assertFalse(DatesTimesDialog.timesValid(List.of("09:60")));
        assertFalse(DatesTimesDialog.timesValid(List.of("abc")));
        assertFalse(DatesTimesDialog.timesValid(List.of("0900")));
    }

    @Test void nonIncreasingTimesAreInvalid() {
        assertFalse(DatesTimesDialog.timesValid(List.of("11:00", "09:00")));
        assertFalse(DatesTimesDialog.timesValid(List.of("09:00", "09:00")));
    }

    @Test void parseTrimsAndReturnsNullWhenInvalid() {
        assertEquals(LocalTime.of(9, 5), DatesTimesDialog.parse(" 09:05 "));
        assertNull(DatesTimesDialog.parse(""));
        assertNull(DatesTimesDialog.parse("x"));
    }
}
