package com.quizscheduler.ui;

import com.quizscheduler.app.ApplicationController;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.function.Function;

public abstract class ResultView<T> {

    protected final ComboBox<T> selector = new ComboBox<>();
    protected final TableView<ResultRow> table = new TableView<>();
    protected final Label message = new Label();
    private final VBox root;

    protected ApplicationController controller;

    protected ResultView(String selectorText) {
        selector.setPrefWidth(220);
        selector.valueProperty().addListener((observable, oldValue, newValue) -> showRows());

        HBox top = new HBox(10, new Label(selectorText), selector);
        top.setAlignment(Pos.CENTER_LEFT);

        message.setWrapText(true);
        message.setStyle("-fx-font-style: italic;");
        showMessage(null);

        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("Select an item to see its exams."));
        VBox.setVgrow(table, Priority.ALWAYS);

        root = new VBox(10, top, message, table);
        root.setPadding(new Insets(12));
    }

    public Node getContent() {
        return root;
    }

    public void setApplicationController(ApplicationController controller) {
        this.controller = controller;
    }

    public void refresh() {
        if (controller == null) {
            clear();
            return;
        }
        T selected = selector.getValue();
        List<T> choices = choices();
        setChoices(choices);
        selector.setValue(selected != null && choices.contains(selected) ? selected : null);
        showRows();
    }

    public void clear() {
        selector.setValue(null);
        setChoices(List.of());
        table.getItems().clear();
        showMessage(null);
    }

    protected void setChoices(List<T> choices) {
        selector.getItems().setAll(choices);
    }

    protected void showRows() {
        T value = selector.getValue();
        if (controller == null || value == null) {
            table.getItems().clear();
            showMessage(null);
            return;
        }
        List<ResultRow> rows = rows(value);
        table.getItems().setAll(rows);
        showMessage(rows.isEmpty() ? emptyMessage(value) : null);
    }

    protected String emptyMessage(T value) {
        return null;
    }

    protected void showMessage(String text) {
        boolean visible = text != null && !text.isBlank();
        message.setText(visible ? text : "");
        message.setVisible(visible);
        message.setManaged(visible);
    }

    protected abstract List<T> choices();

    protected abstract List<ResultRow> rows(T value);

    protected static TableColumn<ResultRow, String> column(String title, Function<ResultRow, String> value) {
        TableColumn<ResultRow, String> column = new TableColumn<>(title);
        column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(value.apply(cell.getValue())));
        column.setSortable(false);
        return column;
    }
}
