package com.quizscheduler.domain;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public class ValidationService {
 public static final String MSG_DAYS_INVALID =
            "Number of days must be a whole number of at least 1.";
    public static final String MSG_SLOTS_INVALID =
            "Number of time slots per day must be a whole number of at least 1.";
    public static final String MSG_CLASSROOMS_MISSING =
            "The classroom file has not been imported without errors.";
    public static final String MSG_ATTENDANCE_MISSING =
            "The attendance list file has not been imported without errors.";

    public ValidationResult validateFiles(InputData data) {
        Objects.requireNonNull(data, "data");
        List<String> errors = new ArrayList<>();
        if (!data.hasFile(InputFileKind.CLASSROOMS)) errors.add(MSG_CLASSROOMS_MISSING);
        if (!data.hasFile(InputFileKind.ATTENDANCE)) errors.add(MSG_ATTENDANCE_MISSING);
        return toResult(errors);
    }

    public ValidationResult checkCrossFile(InputData data) {
        Objects.requireNonNull(data, "data");
        List<String> errors = new ArrayList<>();
        if (!data.hasFile(InputFileKind.ATTENDANCE)) return ValidationResult.success();

        if (data.hasFile(InputFileKind.COURSES)) {
            Set<String> listed = data.getListedCourseCodes();
            for (String code : data.getCourses().keySet()) {
                if (!listed.contains(code)) {
                    errors.add("Course \"" + code
                            + "\" is in the attendance lists but not in the course file.");
                }
            }
            for (String code : listed) {
                if (!data.getCourses().containsKey(code)) {
                    errors.add("Course \"" + code + "\" has no attendance list.");
                }
            }
        }

        if (data.hasFile(InputFileKind.STUDENTS)) {
            Set<String> listed = data.getListedStudentIds();
            Set<String> reported = new LinkedHashSet<>();
            for (Map.Entry<String, Course> entry : data.getCourses().entrySet()) {
                for (String id : entry.getValue().getStudentIds()) {
                    if (!listed.contains(id) && reported.add(id)) {
                        errors.add("Student \"" + id + "\" (course \"" + entry.getKey()
                                + "\") is not in the student file.");
                    }
                }
            }
        }
        return toResult(errors);
    }

    public ValidationResult validatePeriod(ExamPeriod period) {
        if (period == null) return validatePeriod(0, 0);
        List<String> errors = new ArrayList<>(validatePeriod(period.totalDays(),
                period.slotsPerDay()).getErrors());
        int expected = period.slotsPerDay();
        for (ExamDay day : period.getDays()) {
            if (day.slotCount() != expected && !errors.contains(MSG_SLOTS_INVALID)) {
                errors.add(MSG_SLOTS_INVALID);
            }
        }
        return toResult(errors);
    }

    public ValidationResult validatePeriod(int days, int slotsPerDay) {
        List<String> errors = new ArrayList<>();
        if (days < 1) errors.add(MSG_DAYS_INVALID);
        if (slotsPerDay < 1) errors.add(MSG_SLOTS_INVALID);
        return toResult(errors);
    }

    private static ValidationResult toResult(List<String> errors) {
        return errors.isEmpty() ? ValidationResult.success() : ValidationResult.failure(errors);
    }
}
