package com.quizscheduler.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.OptionalInt;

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

    public ScheduleResult generate(InputData data, ExamPeriod period) {
        return generate(new ArrayList<>(data.getCourses().values()),
                new ArrayList<>(data.getClassrooms().values()), period);
    }

    public ScheduleResult generate(List<Course> courses, List<Classroom> rooms, ExamPeriod period) {
        Optional<String> reason = checker.impossibilityReason(courses, rooms, period);
        if (reason.isPresent()) {
            return new ScheduleResult(GenerationStatus.NO_SOLUTION, reason.get());
        }

        List<Course> order = orderCourses(courses);
        PartialSchedule partial = new PartialSchedule();
        long deadline = System.nanoTime() + timeLimitMs * 1_000_000;

        Outcome outcome = search(order, 0, partial, rooms, period, deadline);
        if (outcome == Outcome.TIMEOUT) {
            return new ScheduleResult(GenerationStatus.TIMEOUT,
                    "No schedule found within " + timeLimitMs / 1000.0 + " seconds");
        }
        if (outcome == Outcome.NOT_FOUND) {
            return new ScheduleResult(GenerationStatus.NO_SOLUTION,
                    "No schedule satisfies all constraints in this exam period");
        }

        List<ExamAssignment> exams = toAssignments(partial, period);
        List<String> violations = checker.findViolations(exams, courses, rooms, period);
        if (!violations.isEmpty()) {
            throw new IllegalStateException("Generated schedule breaks the rules: " + violations);
        }
        return new ScheduleResult(GenerationStatus.SUCCESS, new Schedule(exams),
                exams.size() + " exams scheduled");
    }

    private Outcome search(List<Course> order, int index, PartialSchedule partial,
                           List<Classroom> rooms, ExamPeriod period, long deadline) {
        if (index == order.size()) {
            return Outcome.FOUND;
        }
        if (System.nanoTime() >= deadline) {
            return Outcome.TIMEOUT;
        }
        Course course = order.get(index);
        for (ExamDay day : period.getDays()) {
            for (TimeSlot slot : day.getSlots()) {
                if (!checker.canPlace(course, day, slot, partial)) {
                    continue;
                }
                Optional<Map<String, List<RoomAllocation>>> plan =
                        checker.allocateRooms(course, day, slot, partial, rooms);
                if (plan.isEmpty()) {
                    continue;
                }
                partial.add(course, day, slot, plan.get());
                Outcome result = search(order, index + 1, partial, rooms, period, deadline);
                if (result != Outcome.NOT_FOUND) {
                    return result;
                }
                partial.removeLast();
            }
        }
        return Outcome.NOT_FOUND;
    }

    private List<ExamAssignment> toAssignments(PartialSchedule partial, ExamPeriod period) {
        List<ExamAssignment> exams = new ArrayList<>();
        for (ExamDay day : period.getDays()) {
            for (TimeSlot slot : day.getSlots()) {
                Map<String, List<RoomAllocation>> slotRooms = new TreeMap<>(partial.roomsIn(day, slot));
                for (Map.Entry<String, List<RoomAllocation>> e : slotRooms.entrySet()) {
                    exams.add(new ExamAssignment(e.getKey(), day.getDayIndex(), slot.getIndex(), e.getValue()));
                }
            }
        }
        return exams;
    }

    public OptionalInt suggestDays(InputData data, int slotsPerDay) {
        return suggestDays(new ArrayList<>(data.getCourses().values()),
                new ArrayList<>(data.getClassrooms().values()), slotsPerDay);
    }

    public OptionalInt suggestDays(List<Course> courses, List<Classroom> rooms, int slotsPerDay) {
        int totalSeats = 0;
        for (Classroom r : rooms) {
            totalSeats += r.getCapacity();
        }
        for (Course c : courses) {
            if (c.getStudentIds().size() > totalSeats) {
                return OptionalInt.empty();
            }
        }
        int days = 1;
        while (days <= courses.size()
                && checker.impossibilityReason(courses, rooms, period(days, slotsPerDay)).isPresent()) {
            days++;
        }
        for (; days <= courses.size(); days++) {
            if (generate(courses, rooms, period(days, slotsPerDay)).isSuccess()) {
                return OptionalInt.of(days);
            }
        }
        return OptionalInt.empty();
    }

    private static ExamPeriod period(int days, int slotsPerDay) {
        List<TimeSlot> slots = new ArrayList<>();
        for (int s = 1; s <= slotsPerDay; s++) {
            slots.add(new TimeSlot(s));
        }
        List<ExamDay> list = new ArrayList<>();
        for (int d = 1; d <= days; d++) {
            list.add(new ExamDay(d, slots));
        }
        return new ExamPeriod(list);
    }
}
