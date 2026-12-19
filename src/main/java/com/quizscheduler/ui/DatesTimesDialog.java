package com.quizscheduler.ui;

import com.quizscheduler.app.ApplicationController;
import com.quizscheduler.domain.ExamDay;
import com.quizscheduler.domain.ExamPeriod;
import com.quizscheduler.domain.TimeSlot;
import com.quizscheduler.domain.ValidationResult;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.time.LocalDate;
import java.time.LocalTime;
import java.io.UncheckedIOException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

public class DatesTimesDialog {
private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final Pattern HHMM = Pattern.compile("([01]\\d|2[0-3]):[0-5]\\d");

    static final String M15 = "Dates must be different and must increase from day to day.";
    static final String M16 = "Start times must be written as HH:MM and must increase from slot to slot.";

    private final ApplicationController controller;
    private final ExamPeriod oldPeriod;
    private final Stage stage = new Stage();
    private final List<DatePicker> datePickers = new ArrayList<>();
    private final List<TextField> timeFields = new ArrayList<>();
    private final Label m15 = errorLabel(M15);
    private final Label m16 = errorLabel(M16);
    private final Button okButton = new Button("OK");

    private boolean applied = false;
    private boolean saved = true;

    public DatesTimesDialog(Window owner, ApplicationController controller) {
        this.controller = controller;
        this.oldPeriod = controller.getState().getPeriod().orElseThrow();
        build(owner);
    }

    public boolean showAndWait() {
        stage.showAndWait();
        return applied;
    }

    public boolean isSaved() {
        return saved;
    }

    private void build(Window owner) {
        stage.initOwner(owner);
        stage.initModality(Modality.WINDOW_MODAL);
        stage.setTitle("Dates and Times");

        int days = oldPeriod.totalDays();
        int slots = oldPeriod.slotsPerDay();

        GridPane dayGrid = grid();
        dayGrid.add(bold("Day"), 0, 0);
        dayGrid.add(bold("Date"), 1, 0);
        for (int i = 0; i < days; i++) {
            DatePicker dp = new DatePicker(oldPeriod.getDays().get(i).getDate().orElse(null));
            dp.setEditable(false);
            dp.valueProperty().addListener((o, a, b) -> validate());
            Button clear = new Button("Clear");
            clear.setOnAction(e -> dp.setValue(null));
            datePickers.add(dp);
            dayGrid.add(new Label("Day " + (i + 1)), 0, i + 1);
            dayGrid.add(dp, 1, i + 1);
            dayGrid.add(clear, 2, i + 1);
        }

        GridPane slotGrid = grid();
        slotGrid.add(bold("Slot"), 0, 0);
        slotGrid.add(bold("Start time (HH:MM)"), 1, 0);
        ExamDay first = oldPeriod.getDays().get(0);
        for (int j = 0; j < slots; j++) {
            LocalTime t = first.getSlots().get(j).getStartTime().orElse(null);
            TextField tf = new TextField(t == null ? "" : t.format(TIME));
            tf.setPromptText("HH:MM");
            tf.setPrefColumnCount(6);
            tf.textProperty().addListener((o, a, b) -> validate());
            timeFields.add(tf);
            slotGrid.add(new Label("Slot " + (j + 1)), 0, j + 1);
            slotGrid.add(tf, 1, j + 1);
        }

        ScrollPane dayScroll = new ScrollPane(dayGrid);
        ScrollPane slotScroll = new ScrollPane(slotGrid);
        dayScroll.setPrefViewportHeight(200);
        slotScroll.setPrefViewportHeight(140);
        dayScroll.setFitToWidth(true);
        slotScroll.setFitToWidth(true);

        Button cancel = new Button("Cancel");
        cancel.setCancelButton(true);
        cancel.setOnAction(e -> stage.close());
        okButton.setDefaultButton(true);
        okButton.setOnAction(e -> onOk());
        HBox buttons = new HBox(8, okButton, cancel);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        VBox root = new VBox(8,
                bold("Date of each exam day (optional)"), dayScroll, m15,
                bold("Start time of each slot (optional)"), slotScroll, m16,
                buttons);
        root.setPadding(new Insets(12));
        stage.setScene(new Scene(root, 420, 560));
        stage.setMinWidth(380);
        validate();
    }

    private void validate() {
        List<LocalDate> dates = new ArrayList<>();
        datePickers.forEach(dp -> dates.add(dp.getValue()));
        List<String> times = new ArrayList<>();
        timeFields.forEach(tf -> times.add(tf.getText()));

        boolean datesOk = datesValid(dates);
        boolean timesOk = timesValid(times);
        show(m15, !datesOk);
        show(m16, !timesOk);
        okButton.setDisable(!(datesOk && timesOk));
    }

    private void onOk() {
        int days = oldPeriod.totalDays();
        int slots = oldPeriod.slotsPerDay();

        LocalDate[] dates = new LocalDate[days];
        for (int i = 0; i < days; i++) dates[i] = datePickers.get(i).getValue();
        LocalTime[] times = new LocalTime[slots];
        for (int j = 0; j < slots; j++) times[j] = parse(timeFields.get(j).getText());

        if (!changed(dates, times)) {
            stage.close();
            return;
        }

        List<ExamDay> newDays = new ArrayList<>();
        for (int i = 0; i < days; i++) {
            List<TimeSlot> newSlots = new ArrayList<>();
             for (int j = 0; j < slots; j++) {
                newSlots.add(new TimeSlot(j + 1, times[j]));
            }
            newDays.add(new ExamDay(i + 1, dates[i], newSlots));
        }
        ExamPeriod np = new ExamPeriod(newDays);

        ValidationResult r;
        try {
            r = controller.setPeriod(np);
        } catch (UncheckedIOException e) {
            saved = false;
            applied = true;
            stage.close();
            return;
        }
        if (!r.isValid()) {
            new Alert(Alert.AlertType.ERROR, String.join("\n", r.getErrors()), ButtonType.OK).showAndWait();
            return;
        }
        applied = true;
        stage.close();
    }

    private boolean changed(LocalDate[] dates, LocalTime[] times) {
        for (int i = 0; i < dates.length; i++) {
            if (!Objects.equals(dates[i], oldPeriod.getDays().get(i).getDate().orElse(null))) return true;
        }
        ExamDay first = oldPeriod.getDays().get(0);
        for (int j = 0; j < times.length; j++) {
            if (!Objects.equals(times[j], first.getSlots().get(j).getStartTime().orElse(null))) return true;
        }
        return false;
    }

    private static GridPane grid() {
        GridPane g = new GridPane();
        g.setHgap(10);
        g.setVgap(6);
        g.setPadding(new Insets(6));
        return g;
    }

    private static Label bold(String s) {
        Label l = new Label(s);
        l.setStyle("-fx-font-weight: bold;");
        return l;
    }

    private static Label errorLabel(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-text-fill: #c62828;");
        l.setWrapText(true);
        show(l, false);
        return l;
    }

    private static void show(Label l, boolean visible) {
        l.setVisible(visible);
        l.setManaged(visible);
    }

    static boolean datesValid(List<LocalDate> dates) {
        LocalDate prev = null;
        for (LocalDate d : dates) {
            if (d == null) continue;
            if (prev != null && !d.isAfter(prev)) return false;
            prev = d;
        }
        return true;
    }

    static boolean timesValid(List<String> texts) {
        LocalTime prev = null;
        for (String t : texts) {
            LocalTime cur = parse(t);
            if (t != null && !t.isBlank() && cur == null) return false;
            if (cur == null) continue;
            if (prev != null && !cur.isAfter(prev)) return false;
            prev = cur;
        }
        return true;
    }

    static LocalTime parse(String text) {
        if (text == null) return null;
        String s = text.trim();
        return HHMM.matcher(s).matches() ? LocalTime.parse(s) : null;
    }
}
