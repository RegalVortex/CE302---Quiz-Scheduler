package com.quizscheduler.ui;

import com.quizscheduler.app.ApplicationController;
import com.quizscheduler.domain.InputData;
import com.quizscheduler.domain.InputFileKind;
import com.quizscheduler.domain.ValidationResult;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.VPos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.File;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public class DataTab {
private static final List<InputFileKind> ORDER = List.of(
            InputFileKind.CLASSROOMS,
            InputFileKind.ATTENDANCE,
            InputFileKind.COURSES,
            InputFileKind.STUDENTS);

    private static final String REQUIRED_STYLE = "-fx-font-weight: bold; -fx-text-fill: #b71c1c;";
    private static final String OPTIONAL_STYLE = "-fx-text-fill: #616161;";
    private static final String IMPORTED_STYLE = "-fx-text-fill: #2e7d32;";
    private static final String NOT_IMPORTED_STYLE = "-fx-text-fill: #616161;";
    private static final String ERROR_STYLE = "-fx-text-fill: #b71c1c; -fx-font-weight: bold;";

    private final VBox root;
    private final Map<InputFileKind, Label> statusLabels = new EnumMap<>(InputFileKind.class);
    private final Map<InputFileKind, Hyperlink> showLinks = new EnumMap<>(InputFileKind.class);
    private final Map<InputFileKind, Button> importButtons = new EnumMap<>(InputFileKind.class);

    private final Map<InputFileKind, List<String>> importErrors = new EnumMap<>(InputFileKind.class);
    private final Map<InputFileKind, String> rejectedNames = new EnumMap<>(InputFileKind.class);

    private final Label consistencyLabel = new Label();
    private final Hyperlink consistencyLink = new Hyperlink("Show");

    private ApplicationController controller;
    private Consumer<String> statusMessage = message -> { };
    private Runnable onDataChanged = () -> { };
    private File lastDirectory;
    private boolean locked;

    public DataTab() {
        Label title = new Label("Input files");
        title.setStyle("-fx-font-size: 15px; -fx-font-weight: bold;");

        Label hint = new Label("The classroom file and the attendance lists are required. "
                + "The course and student files are optional and are only used to check the attendance lists.");
        hint.setWrapText(true);

        GridPane grid = new GridPane();
        grid.setHgap(20);
        grid.setVgap(12);
        grid.getColumnConstraints().addAll(
                column(190), column(90), fillingColumn(), column(110));

        grid.add(header("File"), 0, 0);
        grid.add(header("Type"), 1, 0);
        grid.add(header("Status"), 2, 0);

        int rowIndex = 1;
        for (InputFileKind kind : ORDER) {
            Label name = new Label(fileName(kind));
            name.setStyle("-fx-font-weight: bold;");

            boolean required = isRequired(kind);
            Label requirement = new Label(required ? "Required" : "Optional");
            requirement.setStyle(required ? REQUIRED_STYLE : OPTIONAL_STYLE);

            Label status = new Label();
            Hyperlink show = new Hyperlink("Show");
            show.setVisible(false);
            show.setManaged(false);
            show.setOnAction(event -> showImportErrors(kind));
            HBox statusBox = new HBox(6, status, show);
            statusBox.setAlignment(Pos.CENTER_LEFT);

            Button button = new Button();
            button.setMaxWidth(Double.MAX_VALUE);
            button.setOnAction(event -> requestImport(kind));

            statusLabels.put(kind, status);
            showLinks.put(kind, show);
            importButtons.put(kind, button);

            grid.add(name, 0, rowIndex);
            grid.add(requirement, 1, rowIndex);
            grid.add(statusBox, 2, rowIndex);
            grid.add(button, 3, rowIndex);
            GridPane.setValignment(name, VPos.CENTER);
            rowIndex++;
        }

        Label consistencyTitle = new Label("Consistency:");
        consistencyTitle.setStyle("-fx-font-weight: bold;");
        consistencyLink.setOnAction(event -> showConsistencyIssues());
        HBox consistencyBox = new HBox(8, consistencyTitle, consistencyLabel, consistencyLink);
        consistencyBox.setAlignment(Pos.CENTER_LEFT);

        root = new VBox(14, title, hint, grid, consistencyBox);
        root.setPadding(new Insets(20));
        root.setAlignment(Pos.TOP_LEFT);

        refresh();
    }

    public Node getContent() {
        return root;
    }

    public void setApplicationController(ApplicationController controller) {
        this.controller = controller;
        refresh();
    }

    public void setOnStatusMessage(Consumer<String> consumer) {
        this.statusMessage = consumer == null ? message -> { } : consumer;
    }

    public void setOnDataChanged(Runnable runnable) {
        this.onDataChanged = runnable == null ? () -> { } : runnable;
    }

  
    public void setLocked(boolean locked) {
        this.locked = locked;
        importButtons.values().forEach(button -> button.setDisable(locked));
    }

    public void requestImport(InputFileKind kind) {
        if (controller == null || locked) {
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Select " + fileName(kind));
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV files (*.csv)", "*.csv"));
        if (lastDirectory != null && lastDirectory.isDirectory()) {
            chooser.setInitialDirectory(lastDirectory);
        }
        Window owner = owner();
        File chosen = chooser.showOpenDialog(owner);
        if (chosen == null) {
            return;
        }
        lastDirectory = chosen.getParentFile();
        importChosenFile(kind, chosen.toPath());
    }

    private void importChosenFile(InputFileKind kind, Path path) {
        boolean scheduleExisted = controller.getState().getSchedule().isPresent();
        String name = path.getFileName().toString();
        ValidationResult result;
        try {
            result = controller.importFile(kind, path);
        } catch (UncheckedIOException e) {
            importErrors.remove(kind);
            rejectedNames.remove(kind);
            statusMessage.accept(ExamPeriodMessages.NOT_SAVED);
            refresh();
            onDataChanged.run();
            return;
        }

        if (result.isValid()) {
            importErrors.remove(kind);
            rejectedNames.remove(kind);
            String message = "\u201c" + name + "\u201d imported: "
                    + entryCount(kind, controller.getState().getData()) + " entries.";
            if (scheduleExisted && controller.getState().getSchedule().isEmpty()) {
                message += " The previous schedule was discarded because the input data or exam period changed.";
            }
            statusMessage.accept(message);
        } else {
            importErrors.put(kind, result.getErrors());
            rejectedNames.put(kind, name);
            statusMessage.accept("\u201c" + name + "\u201d was not imported: "
                    + result.getErrors().size() + " errors found. The previous data was kept.");
        }
        refresh();
        onDataChanged.run();
    }

    private void showImportErrors(InputFileKind kind) {
        List<String> errors = importErrors.get(kind);
        if (errors == null) {
            return;
        }
        String name = rejectedNames.getOrDefault(kind, fileName(kind));
        new ImportErrorsDialog(owner(), "Errors in " + name, errors).showAndWait();
    }

    private void showConsistencyIssues() {
        if (controller == null) {
            return;
        }
        List<String> issues = controller.getConsistencyIssues().getErrors();
        new ImportErrorsDialog(owner(), "Consistency issues", issues).showAndWait();
    }

    public void refresh() {
        InputData data = controller == null ? InputData.empty() : controller.getState().getData();
        for (InputFileKind kind : ORDER) {
            boolean imported = data.hasFile(kind);
            List<String> errors = importErrors.get(kind);
            Label status = statusLabels.get(kind);
            Hyperlink show = showLinks.get(kind);
            boolean hasErrors = errors != null;
            if (hasErrors) {
                status.setText("Errors (" + errors.size() + ") \u2013");
                status.setStyle(ERROR_STYLE);
            } else if (imported) {
                status.setText("Imported (" + entryCount(kind, data) + " entries)");
                status.setStyle(IMPORTED_STYLE);
            } else {
                status.setText("Not imported");
                status.setStyle(NOT_IMPORTED_STYLE);
            }
            show.setVisible(hasErrors);
            show.setManaged(hasErrors);
            importButtons.get(kind).setText(imported ? "Re-import" : "Import");
        }
        refreshConsistency(data);
    }

    private void refreshConsistency(InputData data) {
        boolean optionalImported = data.hasFile(InputFileKind.COURSES) || data.hasFile(InputFileKind.STUDENTS);
        boolean active = controller != null && data.hasFile(InputFileKind.ATTENDANCE) && optionalImported;
        if (!active) {
            consistencyLabel.setText("Not checked (import the attendance lists and an optional file)");
            consistencyLabel.setStyle(NOT_IMPORTED_STYLE);
            consistencyLink.setVisible(false);
            consistencyLink.setManaged(false);
            return;
        }
        ValidationResult issues = controller.getConsistencyIssues();
        if (issues.isValid()) {
            consistencyLabel.setText("Consistent");
            consistencyLabel.setStyle(IMPORTED_STYLE);
            consistencyLink.setVisible(false);
            consistencyLink.setManaged(false);
        } else {
            consistencyLabel.setText(issues.getErrors().size() + " issues \u2013");
            consistencyLabel.setStyle(ERROR_STYLE);
            consistencyLink.setVisible(true);
            consistencyLink.setManaged(true);
        }
    }

    private Window owner() {
        return root.getScene() == null ? null : root.getScene().getWindow();
    }

    private static String fileName(InputFileKind kind) {
        return switch (kind) {
            case CLASSROOMS -> "Classroom File";
            case ATTENDANCE -> "Attendance Lists File";
            case COURSES -> "Course File";
            case STUDENTS -> "Student File";
        };
    }

    private static boolean isRequired(InputFileKind kind) {
        return kind == InputFileKind.CLASSROOMS || kind == InputFileKind.ATTENDANCE;
    }

    private static int entryCount(InputFileKind kind, InputData data) {
        return switch (kind) {
            case CLASSROOMS -> data.getClassrooms().size();
            case ATTENDANCE -> data.getCourses().size();
            case COURSES -> data.getListedCourseCodes().size();
            case STUDENTS -> data.getListedStudentIds().size();
        };
    }

    private static Label header(String text) {
        Label label = new Label(text);
        label.setStyle("-fx-font-weight: bold; -fx-text-fill: #424242;");
        return label;
    }

    private static ColumnConstraints column(double width) {
        ColumnConstraints constraints = new ColumnConstraints();
        constraints.setMinWidth(width);
        constraints.setPrefWidth(width);
        return constraints;
    }

    private static ColumnConstraints fillingColumn() {
        ColumnConstraints constraints = new ColumnConstraints();
        constraints.setHgrow(Priority.ALWAYS);
        constraints.setMinWidth(160);
        return constraints;
    }
}
