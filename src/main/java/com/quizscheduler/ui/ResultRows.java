package com.quizscheduler.ui;

import com.quizscheduler.app.ApplicationController;
import com.quizscheduler.domain.ExamAssignment;
import com.quizscheduler.domain.ExamPeriod;
import com.quizscheduler.domain.InputData;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

public final class ResultRows {

    private ResultRows() {
    }

    public static List<String> studentIds(ApplicationController controller) {
        InputData data = controller.getState().getData();
        TreeSet<String> ids = new TreeSet<>(data.getStudents().keySet());
        ids.addAll(data.getListedStudentIds());
        return new ArrayList<>(ids);
    }

    public static List<ResultRow> forStudent(ApplicationController controller, String studentId) {
        ExamPeriod period = period(controller);
        List<ResultRow> rows = new ArrayList<>();
        for (ExamAssignment exam : controller.byStudent(studentId)) {
            rows.add(row(period, exam, exam.roomOf(studentId).orElse("")));
        }
        return rows;
    }

    static ResultRow row(ExamPeriod period, ExamAssignment exam, String classrooms) {
        int day = exam.getDayIndex();
        int slot = exam.getSlotIndex();
        return new ResultRow(exam.getCourseCode(), day, slot,
                ResultLabels.day(period, day),
                ResultLabels.slot(period, day, slot),
                ResultLabels.dateTime(period, day, slot),
                classrooms);
    }

    static ExamPeriod period(ApplicationController controller) {
        return controller.getState().getPeriod().orElse(null);
    }
}
