package com.quizscheduler.ui;

import java.util.List;

public class ClassroomView extends ResultView<String> {

    public ClassroomView() {
        super("Classroom:");
        table.getColumns().add(column("Course", ResultRow::course));
        table.getColumns().add(column("Day", ResultRow::day));
        table.getColumns().add(column("Slot", ResultRow::slot));
    }

    @Override
    protected List<String> choices() {
        return ResultRows.classroomIds(controller);
    }

    @Override
    protected List<ResultRow> rows(String roomId) {
        return ResultRows.forClassroom(controller, roomId);
    }
}
