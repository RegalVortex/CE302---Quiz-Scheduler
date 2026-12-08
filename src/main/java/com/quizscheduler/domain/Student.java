package com.quizscheduler.domain;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalTime;
import java.util.Optional;


import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

public final class Student implements Serializable {
    @Serial private static final long serialVersionUID = 1L;
    private final String studentId;

    public Student(String studentId) {
        this.studentId = requireId(studentId, "studentId");
    }

    public String getId() { return studentId; }
    public String getStudentId() { return studentId; }

    static String requireId(String value, String field) {
        Objects.requireNonNull(value, field);
        if (value.isBlank()) throw new IllegalArgumentException(field + " cannot be blank");
        return value;
    }
}
