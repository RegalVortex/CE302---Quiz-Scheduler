package com.quizscheduler.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PartialScheduleTest {

    private ExamDay day1;
    private ExamDay day2;
    private PartialSchedule partial;

    @BeforeEach
    void setUp() {
        day1 = new ExamDay(1, List.of(new TimeSlot(1), new TimeSlot(2), new TimeSlot(3), new TimeSlot(4)));
        day2 = new ExamDay(2, List.of(new TimeSlot(1), new TimeSlot(2), new TimeSlot(3), new TimeSlot(4)));
        partial = new PartialSchedule();
    }

    private TimeSlot slot(ExamDay day, int index) {
        return day.getSlots().get(index - 1);
    }

    @Test
    void addRemembersStudentsAndSlot() {
        Course c = new Course("CourseCode_01", Set.of("Std_ID_243", "Std_ID_139"));
        partial.add(c, day1, slot(day1, 2));

        assertEquals(List.of(new PartialSchedule.Position(1, 2)), partial.slotsOf("Std_ID_243"));
        assertEquals(List.of(new PartialSchedule.Position(1, 2)), partial.slotsOf("Std_ID_139"));
        assertEquals(List.of(c), partial.examsIn(day1, slot(day1, 2)));
        assertEquals(1, partial.size());
    }

    @Test
    void removeLastUndoesOnlyTheLastExam() {
        Course first = new Course("CourseCode_01", Set.of("Std_ID_243"));
        Course second = new Course("CourseCode_03", Set.of("Std_ID_243", "Std_ID_139"));
        partial.add(first, day1, slot(day1, 1));
        partial.add(second, day2, slot(day2, 3));

        assertSame(second, partial.removeLast());
        assertEquals(List.of(new PartialSchedule.Position(1, 1)), partial.slotsOf("Std_ID_243"));
        assertTrue(partial.slotsOf("Std_ID_139").isEmpty());
        assertTrue(partial.examsIn(day2, slot(day2, 3)).isEmpty());
    }

    @Test
    void removeLastOnEmptyScheduleThrows() {
        assertThrows(IllegalStateException.class, () -> partial.removeLast());
    }
}