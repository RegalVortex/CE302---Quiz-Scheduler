package com.quizscheduler.domain;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ValidationServiceTest {
    private final ValidationService service = new ValidationService();

    private static Map<String, Set<String>> attendance(String... codeAndStudents) {
        Map<String, Set<String>> map = new LinkedHashMap<>();
        for (String entry : codeAndStudents) {
            String[] parts = entry.split(":");
            map.put(parts[0], new LinkedHashSet<>(List.of(parts[1].split(","))));
        }
        return map;
    }

    private static Map<String, Classroom> rooms() {
        return Map.of("R1", new Classroom("R1", 40));
    }

    private static InputData data(Map<String, Set<String>> att, boolean withRooms,
                                  Set<String> listedCourses, Set<String> listedStudents) {
        Set<InputFileKind> kinds = EnumSet.noneOf(InputFileKind.class);
        if (att != null) kinds.add(InputFileKind.ATTENDANCE);
        if (withRooms) kinds.add(InputFileKind.CLASSROOMS);
        if (listedCourses != null) kinds.add(InputFileKind.COURSES);
        if (listedStudents != null) kinds.add(InputFileKind.STUDENTS);
        return InputData.fromAttendance(
                att == null ? Map.of() : att,
                withRooms ? rooms() : Map.of(),
                kinds,
                listedCourses == null ? Set.of() : listedCourses,
                listedStudents == null ? Set.of() : listedStudents);
    }

    private static Set<String> set(String... values) {
        return new LinkedHashSet<>(List.of(values));
    }

    private static ExamPeriod period(int days, int slots) {
        List<ExamDay> list = new ArrayList<>();
        for (int d = 1; d <= days; d++) {
            List<TimeSlot> s = new ArrayList<>();
            for (int i = 1; i <= slots; i++) s.add(new TimeSlot(i));
            list.add(new ExamDay(d, s));
        }
        return new ExamPeriod(list);
    }

    @Test
    void p2EmptyDataReportsBothRequiredFiles() {
        ValidationResult r = service.validateFiles(InputData.empty());
        assertFalse(r.isValid());
        assertEquals(List.of(ValidationService.MSG_CLASSROOMS_MISSING,
                ValidationService.MSG_ATTENDANCE_MISSING), r.getErrors());
    }

    @Test
    void p2OnlyClassroomsImportedReportsAttendance() {
        ValidationResult r = service.validateFiles(data(null, true, null, null));
        assertEquals(List.of(ValidationService.MSG_ATTENDANCE_MISSING), r.getErrors());
    }

    @Test
    void p2OnlyAttendanceImportedReportsClassrooms() {
        ValidationResult r = service.validateFiles(data(attendance("C1:a"), false, null, null));
        assertEquals(List.of(ValidationService.MSG_CLASSROOMS_MISSING), r.getErrors());
    }

    @Test
    void p2RequiredFilesPresentIsValidWithoutOptionalFiles() {
        assertTrue(service.validateFiles(data(attendance("C1:a"), true, null, null)).isValid());
    }

    @Test
    void p2OptionalFilesAloneDoNotSatisfyTheRequiredOnes() {
        ValidationResult r = service.validateFiles(data(null, false, set("C1"), set("a")));
        assertEquals(2, r.getErrors().size());
    }

    @Test
    void p2NullDataIsRejected() {
        assertThrows(NullPointerException.class, () -> service.validateFiles(null));
    }

    @Test
    void crossFileWithoutOptionalFilesIsValid() {
        assertTrue(service.checkCrossFile(data(attendance("C1:a,b"), true, null, null)).isValid());
    }

    @Test
    void crossFileConsistentFilesAreValid() {
        InputData d = data(attendance("C1:a,b", "C2:b,c"), true,
                set("C1", "C2"), set("a", "b", "c"));
        assertTrue(service.checkCrossFile(d).isValid());
    }

    @Test
    void x1AttendanceCourseMissingFromCourseFile() {
        InputData d = data(attendance("C1:a", "C2:b", "C3:c"), true, set("C1"), null);
        ValidationResult r = service.checkCrossFile(d);
        assertEquals(List.of(
                "Course \"C2\" is in the attendance lists but not in the course file.",
                "Course \"C3\" is in the attendance lists but not in the course file."),
                r.getErrors());
    }

    @Test
    void x2ListedCourseWithoutAttendanceList() {
        InputData d = data(attendance("C1:a"), true, set("C1", "C9"), null);
        assertEquals(List.of("Course \"C9\" has no attendance list."),
                service.checkCrossFile(d).getErrors());
    }

    @Test
    void x1AndX2AreBothReportedInOneRun() {
        InputData d = data(attendance("C1:a", "C2:b"), true, set("C2", "C9"), null);
        assertEquals(List.of(
                "Course \"C1\" is in the attendance lists but not in the course file.",
                "Course \"C9\" has no attendance list."),
                service.checkCrossFile(d).getErrors());
    }

    @Test
    void x3AttendanceStudentMissingFromStudentFile() {
        InputData d = data(attendance("C1:a,zzz"), true, null, set("a"));
        assertEquals(List.of("Student \"zzz\" (course \"C1\") is not in the student file."),
                service.checkCrossFile(d).getErrors());
    }

    @Test
    void x3StudentInSeveralCoursesIsReportedOnceWithFirstCourse() {
        InputData d = data(attendance("C1:a,zzz", "C2:zzz,b"), true, null, set("a", "b"));
        assertEquals(List.of("Student \"zzz\" (course \"C1\") is not in the student file."),
                service.checkCrossFile(d).getErrors());
    }

    @Test
    void x3EveryUnknownStudentIsReported() {
        InputData d = data(attendance("C1:a,x", "C2:y,b"), true, null, set("a", "b"));
        assertEquals(List.of(
                "Student \"x\" (course \"C1\") is not in the student file.",
                "Student \"y\" (course \"C2\") is not in the student file."),
                service.checkCrossFile(d).getErrors());
    }

    @Test
    void x4ListedStudentWithoutAnyCourseIsNotAnError() {
        InputData d = data(attendance("C1:a,b"), true, set("C1"), set("a", "b", "idle1", "idle2"));
        ValidationResult r = service.checkCrossFile(d);
        assertTrue(r.isValid());
        assertTrue(r.getErrors().isEmpty());
    }

    @Test
    void courseFileImportedBeforeAttendanceIsNotReported() {
        InputData d = data(null, true, set("C1", "C2"), set("a"));
        assertTrue(service.checkCrossFile(d).isValid());
    }

    @Test
    void studentFileImportedBeforeAttendanceIsNotReported() {
        assertTrue(service.checkCrossFile(data(null, false, null, set("a"))).isValid());
    }

    @Test
    void errorsOfAllThreeChecksAreCollectedTogether() {
        InputData d = data(attendance("C1:a,zzz"), true, set("C9"), set("a"));
        assertEquals(List.of(
                "Course \"C1\" is in the attendance lists but not in the course file.",
                "Course \"C9\" has no attendance list.",
                "Student \"zzz\" (course \"C1\") is not in the student file."),
                service.checkCrossFile(d).getErrors());
    }

    @Test
    void crossFileNullDataIsRejected() {
        assertThrows(NullPointerException.class, () -> service.checkCrossFile(null));
    }

    @Test
    void p1ValidPeriodsPass() {
        assertTrue(service.validatePeriod(period(1, 1)).isValid());
        assertTrue(service.validatePeriod(period(5, 4)).isValid());
        assertTrue(service.validatePeriod(period(10, 4)).isValid());
    }

    @Test
    void p1NullPeriodReportsDaysAndSlots() {
        assertEquals(List.of(ValidationService.MSG_DAYS_INVALID, ValidationService.MSG_SLOTS_INVALID),
                service.validatePeriod((ExamPeriod) null).getErrors());
    }

    @Test
    void p1ZeroOrNegativeDaysUseM01() {
        assertEquals(List.of(ValidationService.MSG_DAYS_INVALID),
                service.validatePeriod(0, 4).getErrors());
        assertEquals(List.of(ValidationService.MSG_DAYS_INVALID),
                service.validatePeriod(-3, 4).getErrors());
    }

    @Test
    void p1ZeroOrNegativeSlotsUseM02() {
        assertEquals(List.of(ValidationService.MSG_SLOTS_INVALID),
                service.validatePeriod(5, 0).getErrors());
        assertEquals(List.of(ValidationService.MSG_SLOTS_INVALID),
                service.validatePeriod(5, -1).getErrors());
    }

    @Test
    void p1BothInvalidReportsBothMessages() {
        assertEquals(List.of(ValidationService.MSG_DAYS_INVALID, ValidationService.MSG_SLOTS_INVALID),
                service.validatePeriod(0, 0).getErrors());
    }

    @Test
    void p1NumbersOverloadAcceptsMinimumValues() {
        assertTrue(service.validatePeriod(1, 1).isValid());
    }

    @Test
    void messagesMatchTheMessageCatalogue() {
        assertEquals("Number of days must be a whole number of at least 1.",
                ValidationService.MSG_DAYS_INVALID);
        assertEquals("Number of time slots per day must be a whole number of at least 1.",
                ValidationService.MSG_SLOTS_INVALID);
    }
}
