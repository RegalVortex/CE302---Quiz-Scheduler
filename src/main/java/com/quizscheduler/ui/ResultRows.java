package com.quizscheduler.ui;

import com.quizscheduler.app.ApplicationController;
import com.quizscheduler.domain.ExamAssignment;
import com.quizscheduler.domain.ExamDay;
import com.quizscheduler.domain.ExamPeriod;
import com.quizscheduler.domain.InputData;
import com.quizscheduler.domain.RoomAllocation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.TreeSet;

public final class ResultRows {

    static final Comparator<ResultRow> BY_DAY_AND_SLOT = Comparator.comparingInt(ResultRow::dayIndex)
            .thenComparingInt(ResultRow::slotIndex)
            .thenComparing(ResultRow::course);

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
        rows.sort(BY_DAY_AND_SLOT);
        return rows;
    }

    public static List<String> courseCodes(ApplicationController controller) {
        return new ArrayList<>(new TreeSet<>(controller.getState().getData().getCourses().keySet()));
    }

    public static List<ResultRow> forCourse(ApplicationController controller, String courseCode) {
        ExamPeriod period = period(controller);
        return controller.byCourse(courseCode)
                .map(exam -> List.of(row(period, exam, String.join(", ", roomIds(exam)))))
                .orElseGet(List::of);
    }

    public static List<String> classroomIds(ApplicationController controller) {
        return new ArrayList<>(new TreeSet<>(controller.getState().getData().getClassrooms().keySet()));
    }

    public static List<ResultRow> forClassroom(ApplicationController controller, String roomId) {
        ExamPeriod period = period(controller);
        List<ResultRow> rows = new ArrayList<>();
        for (ExamAssignment exam : controller.byRoom(roomId)) {
            rows.add(row(period, exam, roomId));
        }
        rows.sort(BY_DAY_AND_SLOT);
        return rows;
    }

    public static List<DayChoice> dayChoices(ApplicationController controller) {
        ExamPeriod period = period(controller);
        List<DayChoice> choices = new ArrayList<>();
        if (period == null) {
            return choices;
        }
        for (ExamDay day : period.getDays()) {
            choices.add(new DayChoice(day.getDayIndex(), ResultLabels.day(period, day.getDayIndex())));
        }
        return choices;
    }

    public static List<ResultRow> forDay(ApplicationController controller, int dayIndex) {
        ExamPeriod period = period(controller);
        List<ResultRow> rows = new ArrayList<>();
        for (ExamAssignment exam : controller.byDay(dayIndex)) {
            rows.add(row(period, exam, String.join(", ", roomIds(exam))));
        }
        rows.sort(BY_DAY_AND_SLOT);
        return rows;
    }

    static List<String> roomIds(ExamAssignment exam) {
        List<String> ids = new ArrayList<>();
        for (RoomAllocation allocation : exam.getAllocations()) {
            ids.add(allocation.getRoomId());
        }
        return ids;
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
