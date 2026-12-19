package com.quizscheduler.ui;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;

import java.util.List;
import java.util.Locale;

public class StudentView extends ResultView<String> {

    public static final String NO_EXAMS = "This student is not registered for any course.";

    private final ObservableList<String> allIds = FXCollections.observableArrayList();
    private final FilteredList<String> filteredIds = new FilteredList<>(allIds);

    public StudentView() {
        super("Student ID:");
        selector.setEditable(true);
        selector.setItems(filteredIds);
        selector.setPromptText("Type to filter the list");
        selector.getEditor().textProperty().addListener((observable, oldText, newText) -> filter(newText));

        table.getColumns().add(column("Course", ResultRow::course));
        table.getColumns().add(column("Day", ResultRow::day));
        table.getColumns().add(column("Slot", ResultRow::slot));
        table.getColumns().add(column("Classroom", ResultRow::classrooms));
    }

    private void filter(String text) {
        String typed = text == null ? "" : text.trim();
        if (typed.equals(selector.getValue())) {
            return;
        }
        String lower = typed.toLowerCase(Locale.ROOT);
        filteredIds.setPredicate(id -> lower.isEmpty() || id.toLowerCase(Locale.ROOT).contains(lower));
        if (!lower.isEmpty() && !selector.isShowing() && selector.getScene() != null) {
            selector.show();
        }
    }

    @Override
    protected void setChoices(List<String> choices) {
        allIds.setAll(choices);
    }

    @Override
    protected List<String> choices() {
        return ResultRows.studentIds(controller);
    }

    @Override
    protected String emptyMessage(String studentId) {
        return allIds.contains(studentId) ? NO_EXAMS : null;
    }

    @Override
    protected List<ResultRow> rows(String studentId) {
        if (!allIds.contains(studentId)) {
            return List.of();
        }
        return ResultRows.forStudent(controller, studentId);
    }
}
