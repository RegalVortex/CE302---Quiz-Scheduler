package com.quizscheduler.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

public class SchedulingService {
    public static final long DEFAULT_TIME_LIMIT_MS = 9_000;

    private enum Outcome { FOUND, NOT_FOUND, TIMEOUT }

    private final ConstraintChecker checker = new ConstraintChecker();
    private final long timeLimitMs;

    public SchedulingService() {
        this(DEFAULT_TIME_LIMIT_MS);
    }

    public SchedulingService(long timeLimitMs) {
        if (timeLimitMs < 0) {
            throw new IllegalArgumentException("timeLimitMs must not be negative");
        }
        this.timeLimitMs = timeLimitMs;
    }

    List<Course> orderCourses(List<Course> courses) {
        Map<String, Integer> degree = new HashMap<>();
        for (Course a : courses) {
            int d = 0;
            for (Course b : courses) {
                if (a != b && !Collections.disjoint(a.getStudentIds(), b.getStudentIds())) {
                    d++;
                }
            }
            degree.put(a.getCode(), d);
        }
        List<Course> order = new ArrayList<>(courses);

        order.sort(Comparator.comparing((Course c) -> degree.get(c.getCode()), Comparator.reverseOrder())
                .thenComparing(c -> c.getStudentIds().size(), Comparator.reverseOrder())
                .thenComparing(Course::getCode));
        return order;
    }
}
