package com.quizscheduler.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SchedulingServiceTest {

    private final SchedulingService service = new SchedulingService();
    private final ConstraintChecker checker = new ConstraintChecker();

    private ExamPeriod period(int days, int slots) {
        List<ExamDay> list = new ArrayList<>();
        for (int d = 1; d <= days; d++) {
            List<TimeSlot> s = new ArrayList<>();
            for (int k = 1; k <= slots; k++) {
                s.add(new TimeSlot(k));
            }
            list.add(new ExamDay(d, s));
        }
        return new ExamPeriod(list);
    }

    // 01 and 03 share Std_ID_243, 01 and 02 share Std_ID_139, 03 and 04 share Std_ID_136
    private List<Course> chain() {
        return List.of(
                new Course("CourseCode_01", Set.of("Std_ID_243", "Std_ID_139")),
                new Course("CourseCode_02", Set.of("Std_ID_139")),
                new Course("CourseCode_03", Set.of("Std_ID_243", "Std_ID_136")),
                new Course("CourseCode_04", Set.of("Std_ID_136")));
    }

    @Test
    void ordersByConflictsThenSizeThenCode() {
        List<String> codes = service.orderCourses(chain()).stream().map(Course::getCode).toList();
        assertEquals(List.of("CourseCode_01", "CourseCode_03", "CourseCode_02", "CourseCode_04"), codes);
    }
}