package com.quizscheduler.domain;

import java.io.Serial;
import java.io.Serializable;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

public final class Course implements Serializable {
    @Serial private static final long serialVersionUID = 1L;
    private final String code;
    private final Set<String> studentIds;

    public Course(String code, Set<String> studentIds) {
        this.code = Student.requireId(code, "course code");
        Objects.requireNonNull(studentIds, "studentIds");
        LinkedHashSet<String> copy = new LinkedHashSet<>();
        for (String id : studentIds) copy.add(Student.requireId(id, "studentId"));
        this.studentIds = Collections.unmodifiableSet(copy);
    }

    public String getCode() { return code; }
    public Set<String> getStudentIds() { return studentIds; }
    public int enrollmentCount() { return studentIds.size(); }
    public boolean hasStudent(String id) { return studentIds.contains(id); }
}
