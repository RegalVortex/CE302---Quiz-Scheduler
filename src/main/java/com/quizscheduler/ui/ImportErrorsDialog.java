package com.quizscheduler.ui;

import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.util.ArrayList;
import java.util.List;

public class ImportErrorsDialog {
private final Stage stage = new Stage();

    public ImportErrorsDialog(Window owner, String title, List<String> errors) {
        stage.initModality(Modality.WINDOW_MODAL);
        if (owner != null) {
            stage.initOwner(owner);
        }
        stage.setTitle(title);

        Label titleLabel = new Label(title);
        titleLabel.setStyle("-fx-font-size: 15px; -fx-font-weight: bold;");

        List<Row> rows = new ArrayList<>();
        for (int i = 0; i < errors.size(); i++) {
            rows.add(new Row(i + 1, errors.get(i)));
        }

        TableView<Row> table = new TableView<>(FXCollections.observableArrayList(rows));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        TableColumn<Row, Number> noColumn = new TableColumn<>("No.");
        noColumn.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().no));
        noColumn.setMinWidth(50);
        noColumn.setMaxWidth(70);

        TableColumn<Row, String> messageColumn = new TableColumn<>("Message");
        messageColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().message));

        table.getColumns().add(noColumn);
        table.getColumns().add(messageColumn);
        VBox.setVgrow(table, Priority.ALWAYS);

        Button close = new Button("Close");
        close.setDefaultButton(true);
        close.setOnAction(e -> stage.close());
        HBox buttons = new HBox(close);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        VBox root = new VBox(12, titleLabel, table, buttons);
        root.setPadding(new Insets(16));

        Scene scene = new Scene(root, 620, 380);
        scene.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ESCAPE) {
                stage.close();
            }
        });
        stage.setScene(scene);
        stage.setMinWidth(420);
        stage.setMinHeight(260);
    }

    public void showAndWait() {
        stage.showAndWait();
    }

    private record Row(int no, String message) { }
}
