package com.quizscheduler.data;

import com.quizscheduler.domain.Classroom;
import com.quizscheduler.domain.ParseResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.*;

class CsvImportServiceTest {

    @TempDir Path dir;
    private final CsvImportService service = new CsvImportService();

    private Path file(String content) throws IOException {
        Path p = dir.resolve("f.csv");
        Files.write(p, content.getBytes(StandardCharsets.UTF_8));
        return p;
    }

    @Test
    void roomsAreReadInFileOrder() throws IOException {
        ParseResult<Map<String, Classroom>> r =
                service.readRooms(file("ClassroomID;Capacity\nClassroom_01;40\nClassroom_02;25\n"));
        assertTrue(r.isValid());
        Map<String, Classroom> rooms = r.getData().orElseThrow();
        assertEquals(List.of("Classroom_01", "Classroom_02"), List.copyOf(rooms.keySet()));
        assertEquals(40, rooms.get("Classroom_01").getCapacity());
    }

    @Test
    void bomCrlfSpacesAndEmptyLinesAreHandled() throws IOException {
        ParseResult<Map<String, Classroom>> r = service.readRooms(
                file("\uFEFFClassroomID;Capacity\r\n\r\n  Classroom_01 ; 40 \r\n\r\nClassroom_02;25"));
        assertTrue(r.isValid());
        assertEquals(40, r.getData().orElseThrow().get("Classroom_01").getCapacity());
        assertEquals(2, r.getData().orElseThrow().size());
    }

    @Test
    void cr1WrongFormat() throws IOException {
        ParseResult<Map<String, Classroom>> r = service.readRooms(
                file("ClassroomID;Capacity\nClassroom_01;40\nClassroom_02\nA;1;2\n"));
        assertEquals(List.of(
                "Line 3: expected \"ClassroomID;Capacity\".",
                "Line 4: expected \"ClassroomID;Capacity\"."), r.getErrors());
        assertTrue(r.getData().isEmpty());
    }

    @Test
    void cr2MissingId() throws IOException {
        ParseResult<Map<String, Classroom>> r = service.readRooms(file("H\n ;30\n"));
        assertEquals(List.of("Line 2: classroom ID is missing."), r.getErrors());
    }

    @Test
    void cr3CapacityNotPositiveWholeNumber() throws IOException {
        ParseResult<Map<String, Classroom>> r = service.readRooms(
                file("H\nA;abc\nB;0\nC;-5\nD;3.5\nE;\nF;99999999999\n"));
        assertEquals(6, r.getErrors().size());
        assertEquals("Line 2: capacity \"abc\" is not a positive whole number.", r.getErrors().get(0));
        assertEquals("Line 5: capacity \"3.5\" is not a positive whole number.", r.getErrors().get(3));
    }

    @Test
    void cr4RepeatedIdNamesFirstLine() throws IOException {
        ParseResult<Map<String, Classroom>> r = service.readRooms(
                file("H\nClassroom_02;30\nX;10\nClassroom_02;50\n"));
        assertEquals(List.of("Line 4: classroom ID \"Classroom_02\" is already defined on line 2."),
                r.getErrors());
    }

    @Test
    void allErrorsAreCollectedAndLineNumbersCountEmptyLines() throws IOException {
        ParseResult<Map<String, Classroom>> r = service.readRooms(file("H\n\nA;x\n\nB\n"));
        assertEquals(List.of(
                "Line 3: capacity \"x\" is not a positive whole number.",
                "Line 5: expected \"ClassroomID;Capacity\"."), r.getErrors());
    }

    @Test
    void coursesAreReadInFileOrder() throws IOException {
        ParseResult<Set<String>> r = service.readCourses(file("Course\nCourseCode_01\n\n CourseCode_02 \n"));
        assertTrue(r.isValid());
        assertEquals(List.of("CourseCode_01", "CourseCode_02"), List.copyOf(r.getData().orElseThrow()));
    }

    @Test
    void cs1RepeatedValueNamesFirstLine() throws IOException {
        ParseResult<Set<String>> r = service.readStudents(file("Student\nS1\nS2\nS3\nS2\nS1\n"));
        assertEquals(List.of(
                "Line 5: \"S2\" is repeated (first on line 3).",
                "Line 6: \"S1\" is repeated (first on line 2)."), r.getErrors());
    }

    @Test
    void headerOnlyFileGivesEmptyContent() throws IOException {
        assertTrue(service.readCourses(file("Course\n")).getData().orElseThrow().isEmpty());
    }

    @Test
    void missingFileThrowsIOException() {
        assertThrows(IOException.class, () -> service.readRooms(dir.resolve("none.csv")));
    }

    @Test
    void invalidUtf8ThrowsIOException() throws IOException {
        Path p = dir.resolve("bad.csv");
        Files.write(p, new byte[]{'H', '\n', (byte) 0xFF, (byte) 0xFE, '\n'});
        assertThrows(IOException.class, () -> service.readStudents(p));
    }

    @Test
    void attendanceBlocksAreReadWithEmptyLinesAsSeparators() throws IOException {
        ParseResult<Map<String, Set<String>>> r = service.readAttendance(file(
                "\uFEFFCourseCode_01\r\n['Std_1', 'Std_2']\r\n\r\n\r\nCourseCode_02\r\n[Std_2,Std_3]"));
        assertTrue(r.isValid());
        Map<String, Set<String>> a = r.getData().orElseThrow();
        assertEquals(List.of("CourseCode_01", "CourseCode_02"), List.copyOf(a.keySet()));
        assertEquals(List.of("Std_1", "Std_2"), List.copyOf(a.get("CourseCode_01")));
        assertEquals(Set.of("Std_2", "Std_3"), a.get("CourseCode_02"));
    }

    @Test
    void at1MissingStudentList() throws IOException {
        ParseResult<Map<String, Set<String>>> r = service.readAttendance(file("C1\n['a']\n\nC5\n"));
        assertEquals(List.of("Course \"C5\": student list is missing."), r.getErrors());
    }

    @Test
    void at2ListNotInBracketForm() throws IOException {
        ParseResult<Map<String, Set<String>>> r = service.readAttendance(file("C5\na, b\n\nC6\n['a']\nextra\n"));
        assertEquals(List.of(
                "Course \"C5\": student list is not in the expected format.",
                "Course \"C6\": student list is not in the expected format."), r.getErrors());
    }

    @Test
    void at3RepeatedCourse() throws IOException {
        ParseResult<Map<String, Set<String>>> r = service.readAttendance(file("C1\n['a']\n\nC1\n['b']\n"));
        assertEquals(List.of("Course \"C1\" appears more than once."), r.getErrors());
    }

    @Test
    void at4EmptyStudentList() throws IOException {
        ParseResult<Map<String, Set<String>>> r = service.readAttendance(file("C1\n[]\n\nC2\n[ ]\n"));
        assertEquals(List.of("Course \"C1\" has no students.", "Course \"C2\" has no students."), r.getErrors());
    }

    @Test
    void at5SameStudentTwice() throws IOException {
        ParseResult<Map<String, Set<String>>> r = service.readAttendance(file("C5\n['Std_012', 'Std_1', 'Std_012']\n"));
        assertEquals(List.of("Course \"C5\": \"Std_012\" is listed twice."), r.getErrors());
    
        r = service.readAttendance(file("C1\n['a','a','a']\n"));
        assertEquals(List.of("Course \"C1\": \"a\" is listed twice."), r.getErrors());
    }

    @Test
    void attendanceCollectsAllErrorsAcrossBlocks() throws IOException {
        ParseResult<Map<String, Set<String>>> r = service.readAttendance(file("A\n[]\n\nB\n\nC\n['x','x']\n"));
        assertEquals(3, r.getErrors().size());
    }

    @Test
    void emptyAttendanceFileGivesEmptyContent() throws IOException {
        assertTrue(service.readAttendance(file("\n\n")).getData().orElseThrow().isEmpty());
    }

    @Test
    void attendanceMissingFileThrowsIOException() {
        assertThrows(IOException.class, () -> service.readAttendance(dir.resolve("none.csv")));
    }


    @Test
    void headerContentIsIgnoredEvenWithSemicolons() throws IOException {
        ParseResult<Map<String, Classroom>> r = service.readRooms(
                file("ALL OF THE CLASSROOMS; AND THEIR CAPACITIES IN THE SYSTEM\nClassroom_01;40 \n"));
        assertTrue(r.isValid());
        assertEquals(1, r.getData().orElseThrow().size());
    }

    @Test
    void headerIsSkippedInCourseAndStudentFiles() throws IOException {
        assertEquals(List.of("C1"), List.copyOf(
                service.readCourses(file("ALL OF THE COURSES IN THE SYSTEM\nC1\n")).getData().orElseThrow()));
        assertEquals(List.of("S1"), List.copyOf(
                service.readStudents(file("\uFEFFALL OF THE STUDENTS IN THE SYSTEM\r\nS1\r\n")).getData().orElseThrow()));
    }

    @Test
    void bareCarriageReturnIsALineBreak() throws IOException {
        ParseResult<Map<String, Classroom>> r = service.readRooms(file("H\rA;x\rB;5"));
        assertEquals(List.of("Line 2: capacity \"x\" is not a positive whole number."), r.getErrors());
    }

    @Test
    void at2NestedBracketsAreRejected() throws IOException {
        ParseResult<Map<String, Set<String>>> r = service.readAttendance(file(
                "C1\n[[a]]\n\nC2\n['a', [b]]\n\nC3\n[a]]\n\nC4\n[[a]\n"));
        assertEquals(List.of(
                "Course \"C1\": student list is not in the expected format.",
                "Course \"C2\": student list is not in the expected format.",
                "Course \"C3\": student list is not in the expected format.",
                "Course \"C4\": student list is not in the expected format."), r.getErrors());
    }

    @Test
    void at2EmptyElementsAreRejected() throws IOException {
        ParseResult<Map<String, Set<String>>> r = service.readAttendance(file(
                "C1\n[Std_1,,Std_2]\n\nC2\n['a',]\n\nC3\n[,a]\n\nC4\n['a', '' ,'b']\n"));
        assertEquals(4, r.getErrors().size());
        assertEquals("Course \"C1\": student list is not in the expected format.", r.getErrors().get(0));
    }


    @Test
    void malformedCourseDoesNotBlockOtherCourses() throws IOException {
        ParseResult<Map<String, Set<String>>> r = service.readAttendance(file(
                "C1\n[a,,b]\n\nC2\n['x']\n"));
        assertEquals(1, r.getErrors().size());
        assertTrue(r.getData().isEmpty());
    }

    @Test
    void validQuotedAndUnquotedListsStillWork() throws IOException {
        ParseResult<Map<String, Set<String>>> r = service.readAttendance(file(
                "C1\n['Std_ID_170', 'Std_ID_077','Std_ID_097']\n\nC2\n[Std_1, Std_2]\n"));
        assertTrue(r.isValid());
        assertEquals(3, r.getData().orElseThrow().get("C1").size());
        assertEquals(2, r.getData().orElseThrow().get("C2").size());
    }
    
    private Path sample(String name) throws Exception {
        Path path = Path.of("src", "test", "resources", "sample", name);

    if (!Files.exists(path)) {
        throw new IllegalStateException(
            "Sample CSV file not found: " + path.toAbsolutePath()
        );
    }

    return path;
    }

    @Test
    void sampleFilesAreReadWithoutErrors() throws Exception {
        ParseResult<Map<String, Classroom>> rooms = service.readRooms(sample("rooms.csv"));
        ParseResult<Set<String>> courses = service.readCourses(sample("courses.csv"));
        ParseResult<Set<String>> students = service.readStudents(sample("students.csv"));
        ParseResult<Map<String, Set<String>>> att = service.readAttendance(sample("attendance.csv"));

        assertTrue(rooms.isValid() && courses.isValid() && students.isValid() && att.isValid());
        assertEquals(10, rooms.getData().orElseThrow().size());
        assertTrue(rooms.getData().orElseThrow().values().stream().allMatch(c -> c.getCapacity() == 40));
        assertEquals(20, courses.getData().orElseThrow().size());
        assertEquals(250, students.getData().orElseThrow().size());

        Map<String, Set<String>> a = att.getData().orElseThrow();
        assertEquals(20, a.size());
        assertEquals(courses.getData().orElseThrow(), a.keySet());
        assertTrue(a.values().stream().allMatch(s -> s.size() == 40));

        Set<String> enrolled = new HashSet<>();
        a.values().forEach(enrolled::addAll);
        assertTrue(students.getData().orElseThrow().containsAll(enrolled));
        assertEquals(11, students.getData().orElseThrow().size() - enrolled.size());
    }

    @Test
    void courseFileDuplicateAfterTrimIsCs1() throws IOException {
        ParseResult<Set<String>> r = service.readCourses(file("H\nC1\n C1 \n"));
        assertEquals(List.of("Line 3: \"C1\" is repeated (first on line 2)."), r.getErrors());
    }
}
