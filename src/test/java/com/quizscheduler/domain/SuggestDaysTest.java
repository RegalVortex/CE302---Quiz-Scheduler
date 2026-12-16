package com.quizscheduler.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.OptionalInt;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

class SuggestDaysTest {

    private final SchedulingService service = new SchedulingService();

    @Test
    void suggestsOneDayWhenOneDayIsEnough() {
        List<Course> courses = List.of(
                new Course("CourseCode_01", Set.of("Std_ID_243", "Std_ID_139")),
                new Course("CourseCode_02", Set.of("Std_ID_139")),
                new Course("CourseCode_03", Set.of("Std_ID_243", "Std_ID_136")),
                new Course("CourseCode_04", Set.of("Std_ID_136")));
        List<Classroom> rooms = List.of(new Classroom("Classroom_01", 2));

        assertEquals(OptionalInt.of(1), service.suggestDays(courses, rooms, 4));
    }

    @Test
    void canSuggestOneDayPerCourse() {
        // One slot a day and both courses share Std_ID_243, so each needs its own day
        List<Course> courses = List.of(
                new Course("CourseCode_01", Set.of("Std_ID_243")),
                new Course("CourseCode_03", Set.of("Std_ID_243")));
        List<Classroom> rooms = List.of(new Classroom("Classroom_01", 40));

        assertEquals(OptionalInt.of(2), service.suggestDays(courses, rooms, 1));
    }

    @Test
    void noSuggestionWhenACourseIsLargerThanAllRooms() {
        Set<String> students = new TreeSet<>();
        for (int i = 1; i <= 81; i++) {
            students.add(String.format("Std_ID_%03d", i));
        }
        List<Course> courses = List.of(new Course("CourseCode_01", students));
        List<Classroom> rooms = List.of(new Classroom("Classroom_01", 40), new Classroom("Classroom_02", 40));

        assertTrue(service.suggestDays(courses, rooms, 4).isEmpty());
    }
}