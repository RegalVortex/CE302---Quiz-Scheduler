package com.quizscheduler.domain;

import java.io.Serial;
import java.io.Serializable;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;


public final class InputData implements Serializable {
    @Serial private static final long serialVersionUID = 1L;
    private final Map<String, Course> courses;
    private final Map<String, Student> students;
    private final Map<String, Classroom> classrooms;
    private final Set<InputFileKind> providedFiles;
    private final Set<String> listedCourseCodes;
    private final Set<String> listedStudentIds;

    public InputData(Map<String, Course> courses,
                     Map<String, Student> students,
                     Map<String, Classroom> classrooms,
                     Set<InputFileKind> providedFiles,
                     Set<String> listedCourseCodes,
                     Set<String> listedStudentIds) {
        this.courses = immutableMap(courses, "courses");
        this.students = immutableMap(students, "students");
        this.classrooms = immutableMap(classrooms, "classrooms");
        Objects.requireNonNull(providedFiles, "providedFiles");
        EnumSet<InputFileKind> kinds = EnumSet.noneOf(InputFileKind.class);
        for (InputFileKind kind : providedFiles) kinds.add(Objects.requireNonNull(kind, "file kind"));
        this.providedFiles = Collections.unmodifiableSet(kinds);
        this.listedCourseCodes = immutableIds(listedCourseCodes, "listedCourseCodes");
        this.listedStudentIds = immutableIds(listedStudentIds, "listedStudentIds");
    }

    private static <V> Map<String, V> immutableMap(Map<String, V> source, String field) {
        Objects.requireNonNull(source, field);
        LinkedHashMap<String, V> copy = new LinkedHashMap<>();
        source.forEach((id, item) -> copy.put(Student.requireId(id, field + " key"),
                Objects.requireNonNull(item, field + " value")));
        return Collections.unmodifiableMap(copy);
    }

    private static Set<String> immutableIds(Set<String> source, String field) {
        Objects.requireNonNull(source, field);
        LinkedHashSet<String> copy = new LinkedHashSet<>();
        for (String id : source) copy.add(Student.requireId(id, field + " ID"));
        return Collections.unmodifiableSet(copy);
    }

    public static InputData empty() {
        return new InputData(Map.of(), Map.of(), Map.of(),
                Set.of(), Set.of(), Set.of());
    }

    public static InputData fromAttendance(Map<String, Set<String>> attendance,
                                           Map<String, Classroom> classrooms,
                                           Set<InputFileKind> providedFiles,
                                           Set<String> listedCourseCodes,
                                           Set<String> listedStudentIds) {
        Objects.requireNonNull(attendance, "attendance");
        Map<String, Course> courses = new LinkedHashMap<>();
        Map<String, Student> students = new LinkedHashMap<>();
        for (Map.Entry<String, Set<String>> entry : attendance.entrySet()) {
            String code = Student.requireId(entry.getKey(), "course code");
            Course course = new Course(code, entry.getValue());
            courses.put(code, course);
            for (String id : course.getStudentIds()) students.putIfAbsent(id, new Student(id));
        }
        return new InputData(courses, students, classrooms, providedFiles,
                listedCourseCodes, listedStudentIds);
    }

    public Map<String, Course> getCourses() { return courses; }
    public Map<String, Student> getStudents() { return students; }
    public Map<String, Classroom> getClassrooms() { return classrooms; }
    public Set<InputFileKind> getProvidedFiles() { return providedFiles; }
    public Set<String> getListedCourseCodes() { return listedCourseCodes; }
    public Set<String> getListedStudentIds() { return listedStudentIds; }
    public boolean hasFile(InputFileKind kind) { return providedFiles.contains(kind); }
    public boolean hasRequiredFiles() {
        return hasFile(InputFileKind.ATTENDANCE) && hasFile(InputFileKind.CLASSROOMS);
    }
    public Optional<Course> getCourse(String code) { return Optional.ofNullable(courses.get(code)); }
    public Optional<Student> getStudent(String id) { return Optional.ofNullable(students.get(id)); }
    public Optional<Classroom> getClassroom(String id) { return Optional.ofNullable(classrooms.get(id)); }
}
