
package com.quizscheduler.ui;

import com.quizscheduler.app.ApplicationController;
import com.quizscheduler.domain.InputFileKind;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.application.Platform;

public class MainController {

    static final String EXIT_DURING_GENERATION = "A schedule is still being generated. Exit anyway?";

    @FXML
    private BorderPane root;

    private ApplicationController applicationController;

    private Label statusLabel;

    private HelpWindow helpWindow;

    private final ExamPeriodTab examPeriodTab = new ExamPeriodTab();

    private final ResultsTab resultsView = new ResultsTab();

    private final DataTab dataTabView = new DataTab();

    private TabPane tabPane;

    private Tab periodTab;

    private Tab resultsTab;

    @FXML
    private void initialize() {
        createMenuBar();
        createTabs();
        createStatusBar();
    }

    public void setApplicationController(
            ApplicationController applicationController) {
        this.applicationController = applicationController;
        examPeriodTab.setApplicationController(applicationController);
        resultsView.setApplicationController(applicationController);
        dataTabView.setApplicationController(applicationController);
        applicationController.getStartupWarning().ifPresent(this::showStartupWarning);
        selectStartTab();
    }

    private void selectStartTab() {
        if (applicationController.getState().getSchedule().isPresent()) {
            tabPane.getSelectionModel().select(resultsTab);
        } else if (applicationController.getState().getData().hasRequiredFiles()) {
            tabPane.getSelectionModel().select(periodTab);
        }
    }

    public boolean confirmExit() {
        if (!examPeriodTab.runningProperty().get()) {
            return true;
        }
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, EXIT_DURING_GENERATION,
                ButtonType.YES, ButtonType.NO);
        alert.setTitle("Exit");
        alert.setHeaderText(null);
        if (root.getScene() != null) {
            alert.initOwner(root.getScene().getWindow());
        }
        return alert.showAndWait().filter(ButtonType.YES::equals).isPresent();
    }

    private void showStartupWarning(String message) {
        setStatus(message);
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.WARNING, message, ButtonType.OK);
            alert.setTitle("Saved data");
            alert.setHeaderText(null);
            if (root.getScene() != null) {
                alert.initOwner(root.getScene().getWindow());
            }
            alert.showAndWait();
        });
    }

    private void createMenuBar() {

        MenuBar menuBar = new MenuBar();

        // File menu
        Menu fileMenu = new Menu("File");

        MenuItem importClassroom =
                new MenuItem("Import Classroom File...");

        MenuItem importAttendance =
                new MenuItem("Import Attendance Lists...");

        MenuItem importCourse =
                new MenuItem("Import Course File...");

        MenuItem importStudent =
                new MenuItem("Import Student File...");

        MenuItem exitItem = new MenuItem("Exit");
        exitItem.setOnAction(event -> {
            if (confirmExit()) {
                Platform.exit();
            }
        });

        importClassroom.setOnAction(event ->
                dataTabView.requestImport(InputFileKind.CLASSROOMS));
        importAttendance.setOnAction(event ->
                dataTabView.requestImport(InputFileKind.ATTENDANCE));

        importCourse.setOnAction(event ->
                dataTabView.requestImport(InputFileKind.COURSES));

        importStudent.setOnAction(event ->
                dataTabView.requestImport(InputFileKind.STUDENTS));

        for (MenuItem item : new MenuItem[] {importClassroom, importAttendance, importCourse, importStudent}) {
            item.disableProperty().bind(examPeriodTab.runningProperty());
        }
        examPeriodTab.runningProperty().addListener(
                (observable, wasRunning, running) -> dataTabView.setLocked(running));

        fileMenu.getItems().addAll(
                importClassroom,
                importAttendance,
                importCourse,
                importStudent,
                new SeparatorMenuItem(),
                exitItem
        );

        // Schedule menu
        Menu scheduleMenu = new Menu("Schedule");

        MenuItem generateItem =
                new MenuItem("Generate Schedule");

        generateItem.setAccelerator(
                new KeyCodeCombination(KeyCode.G, KeyCombination.SHORTCUT_DOWN)
        );
        generateItem.disableProperty().bind(examPeriodTab.generateDisabledProperty());
        generateItem.setOnAction(event -> examPeriodTab.generate());

       MenuItem datesTimesItem = new MenuItem("Dates and Times...");
       datesTimesItem.setOnAction(event -> openDatesTimes());
       datesTimesItem.disableProperty().bind(examPeriodTab.datesDisabledProperty());
        scheduleMenu.getItems().addAll(generateItem, datesTimesItem);

        // Help menu
        Menu helpMenu = new Menu("Help");

        MenuItem userGuideItem = new MenuItem("User Guide");

        userGuideItem.setAccelerator(
                new KeyCodeCombination(KeyCode.F1)
        );

        userGuideItem.setOnAction(event -> openHelp());

        MenuItem aboutItem = new MenuItem("About");

        aboutItem.setOnAction(event -> showAboutDialog());

        helpMenu.getItems().addAll(userGuideItem, aboutItem);

        menuBar.getMenus().addAll(
                fileMenu,
                scheduleMenu,
                helpMenu
        );

        root.setTop(menuBar);
    }

    private void createTabs() {

        tabPane = new TabPane();

        Tab dataTab = new Tab("Data");
        dataTab.setClosable(false);
        dataTabView.setOnStatusMessage(this::setStatus);

    dataTabView.setOnDataChanged(() -> {
        examPeriodTab.refresh();
        resultsView.refresh();
    });

    dataTab.setContent(dataTabView.getContent());

    dataTab.setOnSelectionChanged(event -> {
        if (dataTab.isSelected()) {
            dataTabView.refresh();
        }
    });

        periodTab = new Tab("Exam Period");
        periodTab.setClosable(false);
        examPeriodTab.setStatusSink(this::setStatus);
        examPeriodTab.setOnScheduleChanged(resultsView::refresh);
        examPeriodTab.setOnDatesAndTimes(this::openDatesTimes);
        periodTab.setContent(examPeriodTab.getContent());
        periodTab.setOnSelectionChanged(event -> {
            if (periodTab.isSelected()) {
                examPeriodTab.refresh();
            }
        });

        resultsTab = new Tab("Results");
        resultsTab.setClosable(false);
        resultsTab.setContent(resultsView.getContent());
        resultsTab.setOnSelectionChanged(event -> {
            if (resultsTab.isSelected()) {
                resultsView.refresh();
            }
        });

        tabPane.getTabs().addAll(
                dataTab,
                periodTab,
                resultsTab
        );

        root.setCenter(tabPane);
    }

    private void createStatusBar() {

        statusLabel = new Label("Ready");

        HBox statusBar = new HBox(statusLabel);
        statusBar.setStyle(
                "-fx-padding: 8px;" +
                "-fx-border-color: lightgray transparent transparent transparent;"
        );

        root.setBottom(statusBar);
    }

    public void setStatus(String message) {
        if (statusLabel != null) {
            statusLabel.setText(message);
        }
    }

    private void openHelp() {
        if (helpWindow == null) {
            helpWindow = new HelpWindow(root.getScene().getWindow());
        }
        helpWindow.show();
    }

    private void showAboutDialog() {
        new AboutDialog(root.getScene().getWindow()).showAndWait();
    }
    private void openDatesTimes() {
    if (applicationController == null
            || examPeriodTab.runningProperty().get()
            || applicationController.getState().getPeriod().isEmpty()) {
        return;
    }
    boolean hadSchedule =
            applicationController.getState().getSchedule().isPresent();

    DatesTimesDialog dialog = new DatesTimesDialog(
            root.getScene().getWindow(), applicationController);
    boolean changed = dialog.showAndWait();

    if (changed) {
        examPeriodTab.refresh();
        resultsView.refresh();
        if (!dialog.isSaved()) {
            setStatus(ExamPeriodMessages.NOT_SAVED);
        } else {
            setStatus(hadSchedule ? ExamPeriodMessages.SCHEDULE_DISCARDED : "Dates and times saved.");
        }
    }
}
}
