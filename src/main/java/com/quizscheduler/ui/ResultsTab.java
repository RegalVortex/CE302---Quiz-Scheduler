package com.quizscheduler.ui;

import com.quizscheduler.app.ApplicationController;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;

public class ResultsTab {

    public static final String NO_SCHEDULE = "No current schedule. Import data and generate one.";

    private final StudentView studentView = new StudentView();
    private final CourseView courseView = new CourseView();
    private final ClassroomView classroomView = new ClassroomView();
    private final DayView dayView = new DayView();
    private final List<ResultView<?>> views = List.of(studentView, courseView, classroomView, dayView);
    private final TabPane tabs = new TabPane();
    private final Label emptyLabel = new Label(NO_SCHEDULE);
    private final VBox root;

    private ApplicationController controller;

    public ResultsTab() {
        tabs.getTabs().addAll(
                subTab("Student", studentView.getContent()),
                subTab("Course", courseView.getContent()),
                subTab("Classroom", classroomView.getContent()),
                subTab("Day", dayView.getContent())
        );
        VBox.setVgrow(tabs, Priority.ALWAYS);

        emptyLabel.setWrapText(true);
        emptyLabel.setStyle("-fx-font-style: italic;");

        root = new VBox(10, emptyLabel, tabs);
        root.setPadding(new Insets(12));
        refresh();
    }

    public Node getContent() {
        return root;
    }

    public void setApplicationController(ApplicationController controller) {
        this.controller = controller;
        for (ResultView<?> view : views) {
            view.setApplicationController(controller);
        }
        refresh();
    }

    public void refresh() {
        boolean hasSchedule = controller != null && controller.getState().getSchedule().isPresent();
        emptyLabel.setVisible(!hasSchedule);
        emptyLabel.setManaged(!hasSchedule);
        tabs.setDisable(!hasSchedule);
        for (ResultView<?> view : views) {
            if (hasSchedule) {
                view.refresh();
            } else {
                view.clear();
            }
        }
    }

    private static Tab subTab(String title, Node content) {
        Tab tab = new Tab(title, content);
        tab.setClosable(false);
        return tab;
    }
}
