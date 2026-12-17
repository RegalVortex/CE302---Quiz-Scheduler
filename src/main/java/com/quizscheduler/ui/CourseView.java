package com.quizscheduler.ui;

import java.util.List;

public class CourseView extends ResultView<String> {

    public CourseView() {
        super("Course:");
        table.getColumns().add(column("Day", ResultRow::day));
        table.getColumns().add(column("Slot", ResultRow::slot));
        table.getColumns().add(column("Date/Time", ResultRow::dateTime));
        table.getColumns().add(column("Classroom(s)", ResultRow::classrooms));
    }

    @Override
    protected List<String> choices() {
        return ResultRows.courseCodes(controller);
    }

    @Override
    protected List<ResultRow> rows(String courseCode) {
        return ResultRows.forCourse(controller, courseCode);
    }
}
