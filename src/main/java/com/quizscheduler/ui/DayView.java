package com.quizscheduler.ui;

import java.util.List;

public class DayView extends ResultView<DayChoice> {

    public DayView() {
        super("Day:");
        table.getColumns().add(column("Slot", ResultRow::slot));
        table.getColumns().add(column("Course", ResultRow::course));
    }

    @Override
    protected List<DayChoice> choices() {
        return ResultRows.dayChoices(controller);
    }

    @Override
    protected List<ResultRow> rows(DayChoice day) {
        return ResultRows.forDay(controller, day.dayIndex());
    }
}
