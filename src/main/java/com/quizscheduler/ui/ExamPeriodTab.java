package com.quizscheduler.ui;

import com.quizscheduler.app.ApplicationController;
import com.quizscheduler.domain.ExamPeriod;
import com.quizscheduler.domain.ValidationResult;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Consumer;

public class ExamPeriodTab {

    static final String SCHEDULE_DISCARDED =
            "The previous schedule was discarded because the input data or exam period changed.";

    private final VBox root;
    private final TextField daysField = new TextField();
    private final TextField slotsField = new TextField();
    private final Label daysError = errorLabel();
    private final Label slotsError = errorLabel();
    private final Button datesButton = new Button("Dates and Times...");
    private final Button generateButton = new Button("Generate");
    private final Label resultLabel = new Label();

    private ApplicationController controller;
    private Consumer<String> statusSink = message -> { };
    private Runnable datesAndTimesAction;
    private boolean loading;

    public ExamPeriodTab() {
        daysField.setPrefColumnCount(5);
        slotsField.setPrefColumnCount(5);
        daysField.setPromptText("e.g. 10");
        slotsField.setPromptText("e.g. 4");

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(8);
        form.addRow(0, new Label("Days:"), daysField, daysError);
        form.addRow(1, new Label("Slots per day:"), slotsField, slotsError);

        datesButton.setOnAction(event -> openDatesAndTimes());
        generateButton.setDisable(true);
        generateButton.setDefaultButton(false);

        HBox buttons = new HBox(10, datesButton, generateButton);
        buttons.setAlignment(Pos.CENTER_LEFT);

        resultLabel.setWrapText(true);

        Label title = new Label("Exam period");
        title.setStyle("-fx-font-size: 15px; -fx-font-weight: bold;");

        root = new VBox(14, title, form, buttons, new Separator(), resultLabel);
        root.setPadding(new Insets(20));

        daysField.textProperty().addListener((observable, oldText, newText) -> onFieldChanged());
        slotsField.textProperty().addListener((observable, oldText, newText) -> onFieldChanged());
        updateErrors();
    }

    public Node getContent() {
        return root;
    }

    public void setApplicationController(ApplicationController controller) {
        this.controller = controller;
        loadPeriodFromState();
    }

    private void loadPeriodFromState() {
        if (controller == null) {
            return;
        }
        loading = true;
        try {
            Optional<ExamPeriod> period = controller.getState().getPeriod();
            daysField.setText(period.map(p -> String.valueOf(p.totalDays())).orElse(""));
            slotsField.setText(period.map(p -> String.valueOf(p.slotsPerDay())).orElse(""));
        } finally {
            loading = false;
        }
        updateErrors();
    }

    private void onFieldChanged() {
        updateErrors();
        if (!loading) {
            applyPeriod();
        }
    }

    private void applyPeriod() {
        if (controller == null) {
            return;
        }
        OptionalInt days = PeriodInput.parseCount(daysField.getText());
        OptionalInt slots = PeriodInput.parseCount(slotsField.getText());
        if (days.isEmpty() || slots.isEmpty()) {
            return;
        }
        ExamPeriod previous = controller.getState().getPeriod().orElse(null);
        boolean hadSchedule = controller.getState().getSchedule().isPresent();
        ExamPeriod period = PeriodInput.buildPeriod(days.getAsInt(), slots.getAsInt(), previous);
        ValidationResult result = controller.setPeriod(period);
        if (!result.isValid()) {
            statusSink.accept(String.join(" ", result.getErrors()));
            return;
        }
        if (hadSchedule) {
            statusSink.accept(SCHEDULE_DISCARDED);
        } else {
            statusSink.accept("Exam period set to " + days.getAsInt() + " days × "
                    + slots.getAsInt() + " slots.");
        }
    }

    public void setStatusSink(Consumer<String> statusSink) {
        this.statusSink = statusSink == null ? message -> { } : statusSink;
    }

    public void setOnDatesAndTimes(Runnable action) {
        this.datesAndTimesAction = action;
    }

    private void updateErrors() {
        boolean daysValid = PeriodInput.parseCount(daysField.getText()).isPresent();
        boolean slotsValid = PeriodInput.parseCount(slotsField.getText()).isPresent();
        showError(daysError, !daysField.getText().isBlank() && !daysValid, PeriodInput.DAYS_ERROR);
        showError(slotsError, !slotsField.getText().isBlank() && !slotsValid, PeriodInput.SLOTS_ERROR);
        datesButton.setDisable(!(daysValid && slotsValid));
    }

    private void openDatesAndTimes() {
        if (datesAndTimesAction != null) {
            datesAndTimesAction.run();
        } else {
            statusSink.accept("The Dates and Times dialog is not connected yet.");
        }
    }

    private static void showError(Label label, boolean visible, String text) {
        label.setText(visible ? text : "");
        label.setVisible(visible);
        label.setManaged(visible);
    }

    private static Label errorLabel() {
        Label label = new Label();
        label.setStyle("-fx-text-fill: #c62828;");
        label.setVisible(false);
        label.setManaged(false);
        return label;
    }
}
