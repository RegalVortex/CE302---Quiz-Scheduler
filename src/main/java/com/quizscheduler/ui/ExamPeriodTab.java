package com.quizscheduler.ui;

import com.quizscheduler.app.ApplicationController;
import com.quizscheduler.domain.Classroom;
import com.quizscheduler.domain.Course;
import com.quizscheduler.domain.ExamPeriod;
import com.quizscheduler.domain.GenerationStatus;
import com.quizscheduler.domain.InputData;
import com.quizscheduler.domain.ScheduleResult;
import com.quizscheduler.domain.ValidationResult;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.Separator;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import javafx.util.Duration;

import java.io.UncheckedIOException;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Consumer;

public class ExamPeriodTab {

    private final VBox root;
    private final TextField daysField = new TextField();
    private final TextField slotsField = new TextField();
    private final Label daysError = errorLabel();
    private final Label slotsError = errorLabel();
    private final Button datesButton = new Button("Dates and Times...");
    private final Button generateButton = new Button("Generate");
    private final Label resultLabel = new Label();
    private final Tooltip generateTooltip = new Tooltip();
    private final ProgressIndicator progress = new ProgressIndicator();
    private final VBox outcomePanel = new VBox(6);
    private final Label outcomeLabel = new Label();
    private final Label outcomeDetail = new Label();
    private final Label earlierKeptLabel = new Label(ExamPeriodMessages.EARLIER_SCHEDULE_KEPT);
    private final Label suggestionLabel = new Label();
    private final Button useSuggestedButton = new Button("Use suggested days");
    private final HBox suggestionRow = new HBox(10, suggestionLabel, useSuggestedButton);

    private ApplicationController controller;
    private Consumer<String> statusSink = message -> { };
    private Runnable datesAndTimesAction;
    private Runnable scheduleChanged = () -> { };
    private boolean loading;
    private final ReadOnlyBooleanWrapper running = new ReadOnlyBooleanWrapper(false);
    private int runToken;
    private int suggestedDays;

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
        generateButton.setOnAction(event -> generate());
        StackPane generateHolder = new StackPane(generateButton);
        generateTooltip.setShowDelay(Duration.millis(200));
        Tooltip.install(generateHolder, generateTooltip);

        progress.setPrefSize(22, 22);
        progress.setVisible(false);

        HBox buttons = new HBox(10, datesButton, generateHolder, progress);
        buttons.setAlignment(Pos.CENTER_LEFT);

        resultLabel.setWrapText(true);
        resultLabel.setStyle("-fx-text-fill: #2e7d32; -fx-font-weight: bold;");

        outcomeLabel.setWrapText(true);
        outcomeLabel.setStyle("-fx-font-weight: bold;");
        outcomeDetail.setWrapText(true);
        earlierKeptLabel.setWrapText(true);
        earlierKeptLabel.setStyle("-fx-font-style: italic;");
        suggestionLabel.setWrapText(true);
        suggestionRow.setAlignment(Pos.CENTER_LEFT);
        useSuggestedButton.setOnAction(event -> useSuggestedDays());
        outcomePanel.getChildren().addAll(outcomeLabel, outcomeDetail, earlierKeptLabel, suggestionRow);
        outcomePanel.setPadding(new Insets(10));
        outcomePanel.setStyle("-fx-border-color: #d0a000; -fx-background-color: #fff8e1;"
                + " -fx-border-radius: 4; -fx-background-radius: 4;");
        outcomePanel.setMaxWidth(640);
        hideOutcome();

        Label title = new Label("Exam period");
        title.setStyle("-fx-font-size: 15px; -fx-font-weight: bold;");

        root = new VBox(14, title, form, buttons, new Separator(), resultLabel, outcomePanel);
        root.setPadding(new Insets(20));

        for (TextField field : new TextField[] {daysField, slotsField}) {
            field.textProperty().addListener((observable, oldText, newText) -> updateErrors());
            field.setOnAction(event -> applyPeriod());
            field.focusedProperty().addListener((observable, wasFocused, focused) -> {
                if (!focused && !loading) {
                    applyPeriod();
                }
            });
        }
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

    private void applyPeriod() {
        if (controller == null || running.get()) {
            return;
        }
        OptionalInt days = PeriodInput.parseCount(daysField.getText());
        OptionalInt slots = PeriodInput.parseCount(slotsField.getText());
        if (days.isEmpty() || slots.isEmpty()) {
            return;
        }
        ExamPeriod previous = controller.getState().getPeriod().orElse(null);
        if (previous != null && previous.totalDays() == days.getAsInt()
                && previous.slotsPerDay() == slots.getAsInt()) {
            return;
        }
        boolean hadSchedule = controller.getState().getSchedule().isPresent();
        ExamPeriod period = PeriodInput.buildPeriod(days.getAsInt(), slots.getAsInt(), previous);
        ValidationResult result;
        boolean saved = true;
        try {
            result = controller.setPeriod(period);
        } catch (UncheckedIOException e) {
            result = ValidationResult.success();
            saved = false;
        }
        if (!result.isValid()) {
            statusSink.accept(String.join(" ", result.getErrors()));
            return;
        }
        resultLabel.setText("");
        hideOutcome();
        scheduleChanged.run();
        if (!saved) {
            statusSink.accept(ExamPeriodMessages.NOT_SAVED);
        } else if (hadSchedule) {
            statusSink.accept(ExamPeriodMessages.SCHEDULE_DISCARDED);
        } else {
            statusSink.accept("Exam period set to " + days.getAsInt() + " days × "
                    + slots.getAsInt() + " slots.");
        }
        updateErrors();
    }

    public ReadOnlyBooleanProperty runningProperty() {
        return running.getReadOnlyProperty();
    }

    public ReadOnlyBooleanProperty datesDisabledProperty() {
        return datesButton.disableProperty();
    }

    public ReadOnlyBooleanProperty generateDisabledProperty() {
        return generateButton.disableProperty();
    }

    public void refresh() {
        updateErrors();
    }

    public void generate() {
        if (controller == null || running.get()) {
            return;
        }
        applyPeriod();
        if (generateButton.isDisabled()) {
            return;
        }
        ApplicationController current = controller;
        boolean hadSchedule = controller.getState().getSchedule().isPresent();
        Task<ScheduleResult> task = new Task<>() {
            @Override
            protected ScheduleResult call() {
                return current.generate();
            }
        };
        task.setOnSucceeded(event -> {
            setRunning(false);
            showResult(task.getValue(), hadSchedule);
        });
        task.setOnFailed(event -> {
            setRunning(false);
            showFailure(task.getException());
        });
        setRunning(true);
        resultLabel.setText("");
        hideOutcome();
        statusSink.accept(ExamPeriodMessages.GENERATING);
        Thread thread = new Thread(task, "schedule-generation");
        thread.setDaemon(true);
        thread.start();
    }

    private void showResult(ScheduleResult result, boolean hadSchedule) {
        ExamPeriod period = controller.getState().getPeriod().orElse(null);
        int days = period == null ? 0 : period.totalDays();
        int slots = period == null ? 0 : period.slotsPerDay();
        String text = ExamPeriodMessages.outcome(result.getStatus(), days, slots);
        statusSink.accept(text);
        scheduleChanged.run();
        if (result.isSuccess()) {
            resultLabel.setText(text);
            return;
        }
        outcomeLabel.setText(text);
        String detail = result.getMessage();
        outcomeDetail.setText(detail == null ? "" : detail);
        outcomeDetail.setVisible(detail != null && !detail.isBlank());
        outcomeDetail.setManaged(outcomeDetail.isVisible());
        boolean kept = hadSchedule && controller.getState().getSchedule().isPresent();
        earlierKeptLabel.setVisible(kept);
        earlierKeptLabel.setManaged(kept);
        showSuggestionRow(false);
        outcomePanel.setVisible(true);
        outcomePanel.setManaged(true);
        if (result.getStatus() == GenerationStatus.NO_SOLUTION) {
            startSuggestion(slots);
        }
    }

    private void startSuggestion(int slots) {
        ApplicationController current = controller;
        int token = runToken;
        Task<ScheduleResult> task = new Task<>() {
            @Override
            protected ScheduleResult call() {
                return current.suggestDays();
            }
        };
        task.setOnSucceeded(event -> {
            setRunning(false);
            if (token == runToken) {
                showSuggestion(task.getValue(), slots);
            }
        });
        task.setOnFailed(event -> {
            setRunning(false);
            if (token == runToken) {
                suggestionLabel.setText(ExamPeriodMessages.noSuggestion(null));
                useSuggestedButton.setVisible(false);
            }
        });
        setRunning(true);
        suggestedDays = 0;
        suggestionLabel.setText(ExamPeriodMessages.LOOKING_FOR_SUGGESTION);
        useSuggestedButton.setVisible(false);
        showSuggestionRow(true);
        Thread thread = new Thread(task, "day-suggestion");
        thread.setDaemon(true);
        thread.start();
    }

    private void showSuggestion(ScheduleResult result, int slots) {
        if (result.getSuggestedDays().isPresent()) {
            suggestedDays = result.getSuggestedDays().getAsInt();
            suggestionLabel.setText(ExamPeriodMessages.suggestion(suggestedDays, slots));
            useSuggestedButton.setVisible(true);
        } else if (result.getStatus() == GenerationStatus.NO_SOLUTION) {
            suggestionLabel.setText(ExamPeriodMessages.noSuggestion(courseLargerThanAllRooms()));
            useSuggestedButton.setVisible(false);
        } else {
            showSuggestionRow(false);
        }
    }

    private String courseLargerThanAllRooms() {
        InputData data = controller.getState().getData();
        int seats = data.getClassrooms().values().stream().mapToInt(Classroom::getCapacity).sum();
        return data.getCourses().values().stream()
                .filter(course -> course.getStudentIds().size() > seats)
                .map(Course::getCode)
                .sorted()
                .findFirst()
                .orElse(null);
    }

    private void useSuggestedDays() {
        if (suggestedDays < 1 || running.get()) {
            return;
        }
        daysField.setText(String.valueOf(suggestedDays));
        applyPeriod();
    }

    private void showSuggestionRow(boolean visible) {
        suggestionRow.setVisible(visible);
        suggestionRow.setManaged(visible);
    }

    private void showFailure(Throwable error) {
        String text = error instanceof UncheckedIOException
                ? ExamPeriodMessages.NOT_SAVED
                : ExamPeriodMessages.INTERNAL_ERROR;
        statusSink.accept(text);
        outcomeLabel.setText(text);
        outcomeDetail.setVisible(false);
        outcomeDetail.setManaged(false);
        earlierKeptLabel.setVisible(false);
        earlierKeptLabel.setManaged(false);
        showSuggestionRow(false);
        outcomePanel.setVisible(true);
        outcomePanel.setManaged(true);
    }

    private void hideOutcome() {
        runToken++;
        suggestedDays = 0;
        outcomePanel.setVisible(false);
        outcomePanel.setManaged(false);
    }

    private void setRunning(boolean value) {
        running.set(value);
        progress.setVisible(value);
        daysField.setDisable(value);
        slotsField.setDisable(value);
        updateErrors();
    }

    public void setStatusSink(Consumer<String> statusSink) {
        this.statusSink = statusSink == null ? message -> { } : statusSink;
    }

    public void setOnScheduleChanged(Runnable action) {
        this.scheduleChanged = action == null ? () -> { } : action;
    }

    public void setOnDatesAndTimes(Runnable action) {
        this.datesAndTimesAction = action;
    }

    private void updateErrors() {
        boolean daysValid = PeriodInput.parseCount(daysField.getText()).isPresent();
        boolean slotsValid = PeriodInput.parseCount(slotsField.getText()).isPresent();
        showError(daysError, !daysField.getText().isBlank() && !daysValid, PeriodInput.DAYS_ERROR);
        showError(slotsError, !slotsField.getText().isBlank() && !slotsValid, PeriodInput.SLOTS_ERROR);
        datesButton.setDisable(running.get() || !(daysValid && slotsValid));
        updateGenerateState(daysValid && slotsValid);
    }

    private void updateGenerateState(boolean fieldsValid) {
        String reason = generateBlockedReason(fieldsValid);
        generateButton.setDisable(running.get() || reason != null);
        generateTooltip.setText(reason == null ? "Generate a schedule (Ctrl+G)" : reason);
    }

    private String generateBlockedReason(boolean fieldsValid) {
        if (controller == null) {
            return "The application is still starting.";
        }
        if (!controller.getState().getData().hasRequiredFiles()) {
            return ExamPeriodMessages.IMPORT_REQUIRED;
        }
        if (!controller.getConsistencyIssues().isValid()) {
            return ExamPeriodMessages.FIX_CONSISTENCY;
        }
        if (!fieldsValid || controller.getState().getPeriod().isEmpty()) {
            return "Enter a valid number of days and time slots per day.";
        }
        return null;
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
