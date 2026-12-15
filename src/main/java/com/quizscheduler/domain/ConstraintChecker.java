package com.quizscheduler.domain;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.Collection;
import java.util.HashSet;
import java.util.TreeMap;

public class ConstraintChecker {

    public boolean canPlace(Course course, ExamDay day, TimeSlot slot, PartialSchedule partial) {
        int d = day.getDayIndex();
        int s = slot.getIndex();
        for (String studentId : course.getStudentIds()) {
            int examsThatDay = 0;
            for (PartialSchedule.Position p : partial.slotsOf(studentId)) {
                if (p.day() == d && p.slot() == s) {
                    return false;                                   // FR 7
                }
                if (p.day() == d && Math.abs(p.slot() - s) == 1) {
                    return false;                                   // FR 8
                }
                if (p.day() == d) {
                    examsThatDay++;
                }
            }
            if (examsThatDay >= 2) {
                return false;                                       // FR 9
            }
        }
        return true;
    }

    public boolean canAllocateRooms(Course course, ExamDay day, TimeSlot slot,
                                    PartialSchedule partial, List<Classroom> classrooms) {
        return allocateRooms(course, day, slot, partial, classrooms).isPresent();
    }

    /**
     * Finds separate classrooms for every exam of the slot, including the new course (FR 10-12),
      and seats the students (FR 13). Returns the room plan of the slot, or empty if nothing fits.
     */
    public Optional<Map<String, List<RoomAllocation>>> allocateRooms(Course course, ExamDay day, TimeSlot slot,
                                                                     PartialSchedule partial, List<Classroom> classrooms) {
        List<Course> exams = new ArrayList<>(partial.examsIn(day, slot));
        exams.add(course);
        exams.sort(Comparator.comparingInt((Course c) -> c.getStudentIds().size()).reversed()
                .thenComparing(Course::getCode));

        Map<String, List<Classroom>> rooms = fastRule(exams, classrooms);
        if (rooms == null) {
                rooms = new HashMap<>();
                List<Classroom> free = new ArrayList<>(classrooms);
                free.sort(Comparator.comparingInt(Classroom::getCapacity).reversed().thenComparing(Classroom::getRoomId));
                if (!exactSearch(exams, 0, free, rooms)) {
                    return Optional.empty();
                }
            }
        return Optional.of(seat(exams, rooms));
    }

    /** Smallest free room that fits; if none fits alone, the largest free rooms together. Null if it fails. */
    private Map<String, List<Classroom>> fastRule(List<Course> exams, List<Classroom> classrooms) {
        List<Classroom> free = new ArrayList<>(classrooms);
        free.sort(Comparator.comparingInt(Classroom::getCapacity).thenComparing(Classroom::getRoomId));
        Map<String, List<Classroom>> result = new HashMap<>();
        for (Course c : exams) {
            int size = c.getStudentIds().size();
            Classroom single = null;
            for (Classroom room : free) {
                if (room.getCapacity() >= size) {
                    single = room;
                    break;
                }
            }
            List<Classroom> chosen = new ArrayList<>();
            if (single != null) {
                chosen.add(single);
            } else {
                int seats = 0;
                for (int i = free.size() - 1; i >= 0 && seats < size; i--) {
                    chosen.add(free.get(i));
                    seats += free.get(i).getCapacity();
                }
                if (seats < size) {
                    return null;
                }
            }
            free.removeAll(chosen);
            result.put(c.getCode(), chosen);
        }
        return result;
    }

    /** Tries every way of giving the free rooms to the exams. */
    private boolean exactSearch(List<Course> exams, int i, List<Classroom> free, Map<String, List<Classroom>> result) {
        if (i == exams.size()) {
            return true;
        }
        Course c = exams.get(i);
        return chooseRooms(exams, i, c.getStudentIds().size(), 0, new ArrayList<>(), free, result);
    }

    private boolean chooseRooms(List<Course> exams, int i, int needed, int from, List<Classroom> chosen,
                                List<Classroom> free, Map<String, List<Classroom>> result) {
        if (needed <= 0) {
            List<Classroom> rest = new ArrayList<>(free);
            rest.removeAll(chosen);
            result.put(exams.get(i).getCode(), new ArrayList<>(chosen));
            if (exactSearch(exams, i + 1, rest, result)) {
                return true;
            }
            result.remove(exams.get(i).getCode());
            return false;
        }
        for (int k = from; k < free.size(); k++) {
            chosen.add(free.get(k));
            if (chooseRooms(exams, i, needed - free.get(k).getCapacity(), k + 1, chosen, free, result)) {
                return true;
            }
            chosen.remove(chosen.size() - 1);
        }
        return false;
    }

    /** Students sorted by ID fill each course's rooms in order (FR 13). */
    private Map<String, List<RoomAllocation>> seat(List<Course> exams, Map<String, List<Classroom>> rooms) {
        Map<String, List<RoomAllocation>> plan = new HashMap<>();
        for (Course c : exams) {
            List<String> students = new ArrayList<>(c.getStudentIds());
            students.sort(null);
            List<RoomAllocation> allocations = new ArrayList<>();
            int next = 0;
            for (Classroom room : rooms.get(c.getCode())) {
                int end = Math.min(next + room.getCapacity(), students.size());
                Set<String> seated = new LinkedHashSet<>(students.subList(next, end));
                if (!seated.isEmpty()) {
                    allocations.add(new RoomAllocation(room.getRoomId(), seated));
                }
                next = end;
            }
            plan.put(c.getCode(), allocations);
        }
        return plan;
    }

    /**
     * Stage 1 of the algorithm (Design Document, Section 4.5.4). Each check is a proof that no schedule
     exists for this period. Returns the reason for the first check that fails, or empty if all pass.
     */
    public Optional<String> impossibilityReason(List<Course> courses, List<Classroom> classrooms, ExamPeriod period) {
        int days = period.totalDays();
        int slots = period.slotsPerDay();

        // Capacity: all students of a course need a seat at the same time
        int totalSeats = 0;
        for (Classroom room : classrooms) {
            totalSeats += room.getCapacity();
        }
        for (Course c : courses) {
            if (c.getStudentIds().size() > totalSeats) {
                return Optional.of(c.getCode() + " has " + c.getStudentIds().size()
                        + " students, but all classrooms together have only " + totalSeats + " seats.");
            }
        }

        // Student load: at most one exam a day when S <= 2, otherwise two (FR 8, FR 9)
        int perDay = slots <= 2 ? 1 : 2;
        Map<String, Integer> examsPerStudent = new TreeMap<>();
        for (Course c : courses) {
            for (String studentId : c.getStudentIds()) {
                examsPerStudent.merge(studentId, 1, Integer::sum);
            }
        }
        for (Map.Entry<String, Integer> e : examsPerStudent.entrySet()) {
            if (e.getValue() > days * perDay) {
                return Optional.of(e.getKey() + " has " + e.getValue() + " exams, but at most "
                        + days * perDay + " fit into " + days + " days.");
            }
        }

        // Conflict group: courses that all share students need different, non-neighbouring slots (FR 7, FR 8)
        List<Course> group = largestConflictGroup(courses);
        int perDayInGroup = (slots + 1 ) / 2;
        if (group.size() > days * perDayInGroup) {
            return Optional.of(group.size() + " courses share students with each other, but at most "
                    + days * perDayInGroup + " of them fit into " + days + " days.");
        }
        return Optional.empty();
    }

    /** Builds a group greedily from each course; any group found is a valid proof. */
    private List<Course> largestConflictGroup(List<Course> courses) {
        List<Course> best = List.of();
        for (Course start : courses) {
            List<Course> group = new ArrayList<>();
            group.add(start);
            for (Course other : courses) {
                if (other != start && sharesWithAll(other, group)) {
                    group.add(other);
                }
            }
            if (group.size() > best.size()) {
                best = group;
            }
        }
        return best;
    }

    private boolean sharesWithAll(Course course, List<Course> group) {
        for (Course member : group) {
            boolean shares = false;
            for (String studentId : course.getStudentIds()) {
                if (member.getStudentIds().contains(studentId)) {
                    shares = true;
                    break;
                }
            }
            if (!shares) {
                return false;
            }
        }
        return true;
    }

    public boolean checkComplete(Collection<ExamAssignment> exams, List<Course> courses,
                                 List<Classroom> classrooms, ExamPeriod period) {
        return findViolations(exams, courses, classrooms, period).isEmpty();
    }

    /** Checks a complete schedule against FR 6-13 and lists every rule that is broken. */
    public List<String> findViolations(Collection<ExamAssignment> exams, List<Course> courses,
                                       List<Classroom> classrooms, ExamPeriod period) {
        List<String> problems = new ArrayList<>();
        Map<String, Course> courseByCode = new HashMap<>();
        for (Course c : courses) {
            courseByCode.put(c.getCode(), c);
        }
        Map<String, Classroom> roomById = new HashMap<>();
        for (Classroom r : classrooms) {
            roomById.put(r.getRoomId(), r);
        }

        // FR 6: every course has exactly one exam
        Map<String, Integer> examsPerCourse = new HashMap<>();
        for (ExamAssignment e : exams) {
            examsPerCourse.merge(e.getCourseCode(), 1, Integer::sum);
            if (!courseByCode.containsKey(e.getCourseCode())) {
                problems.add("FR 6: " + e.getCourseCode() + " is not a known course.");
            }
            if (e.getDayIndex() > period.totalDays() || e.getSlotIndex() > period.slotsPerDay()) {
                problems.add("FR 6: " + e.getCourseCode() + " is outside the exam period.");
            }
        }
        for (Course c : courses) {
            int n = examsPerCourse.getOrDefault(c.getCode(), 0);
            if (n != 1) {
                problems.add("FR 6: " + c.getCode() + " has " + n + " exams instead of one.");
            }
        }

        // FR 7-9: student rules
        Map<String, List<PartialSchedule.Position>> positions = new TreeMap<>();
        for (ExamAssignment e : exams) {
            Course c = courseByCode.get(e.getCourseCode());
            if (c == null) {
                continue;
            }
            for (String studentId : c.getStudentIds()) {
                positions.computeIfAbsent(studentId, k -> new ArrayList<>())
                        .add(new PartialSchedule.Position(e.getDayIndex(), e.getSlotIndex()));
            }
        }
        for (Map.Entry<String, List<PartialSchedule.Position>> entry : positions.entrySet()) {
            List<PartialSchedule.Position> list = entry.getValue();
            Map<Integer, Integer> perDay = new HashMap<>();
            for (int i = 0; i < list.size(); i++) {
                PartialSchedule.Position a = list.get(i);
                for (int j = i + 1; j < list.size(); j++) {
                    PartialSchedule.Position b = list.get(j);
                    perDay.merge(a.day(), 1, Integer::sum);
                    if (a.equals(b)) {
                        problems.add("FR 7: " + entry.getKey() + " has two exams at the same time.");
                    } else if (a.day() == b.day() && Math.abs(a.slot() - b.slot()) == 1) {
                        problems.add("FR 8: " + entry.getKey() + " has exams in consecutive slots.");
                    }
                }
            }
            for (Map.Entry<Integer, Integer> d : perDay.entrySet()) {
                if (d.getValue() > 2) {
                    problems.add("FR 9: " + entry.getKey() + " has " + d.getValue() + " exams on day " + d.getKey() + ".");
                }
            }
        }

        // FR 10-13: rooms and seating
        Map<String, String> roomUse = new HashMap<>();
        for (ExamAssignment e : exams) {
            Set<String> seated = new HashSet<>();
            for (RoomAllocation a : e.getAllocations()) {
                String key = e.getDayIndex() + "/" + e.getSlotIndex() + "/" + a.getRoomId();
                String other = roomUse.put(key, e.getCourseCode());
                if (other != null) {
                    problems.add("FR 10: " + a.getRoomId() + " is used by " + other + " and "
                            + e.getCourseCode() + " in the same slot.");
                }
                Classroom room = roomById.get(a.getRoomId());
                if (room == null) {
                    problems.add("FR 10: " + a.getRoomId() + " is not a known classroom.");
                } else if (a.getStudentIds().size() > room.getCapacity()) {
                    problems.add("FR 12: " + a.getRoomId() + " has " + a.getStudentIds().size()
                            + " students but only " + room.getCapacity() + " seats.");
                }
                seated.addAll(a.getStudentIds());
            }
            Course c = courseByCode.get(e.getCourseCode());
            if (c != null && !seated.equals(c.getStudentIds())) {
                problems.add("FR 13: the students seated for " + e.getCourseCode()
                        + " are not exactly the students of the course.");
            }
        }
        return problems;
    }
}