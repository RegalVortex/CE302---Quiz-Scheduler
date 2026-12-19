package com.quizscheduler.ui;

import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.util.List;

public class AboutDialog {

    static final String APP_NAME = "University Exam Scheduling System";
    static final String DEFAULT_VERSION = "1.0.0";

    static final List<String> TEAM = List.of(
            "Oğuz Kağan Tekin",
            "İlker Gedik",
            "Irmak Önder",
            "Ceren Balbaros",
            "Yavuz Mete Afşar"
    );

    private final Alert alert;

    public AboutDialog(Window owner) {
        alert = new Alert(Alert.AlertType.NONE, "", ButtonType.CLOSE);
        alert.initOwner(owner);
        alert.setTitle("About");
        alert.setHeaderText(APP_NAME);

        Label version = new Label("Version " + version());
        Label course = new Label("SE302 Principles of Software Engineering\nSection 2, Team 4");
        Label teamTitle = new Label("Team members:");
        teamTitle.setStyle("-fx-font-weight: bold;");
        Label team = new Label(String.join("\n", TEAM));

        VBox content = new VBox(8, version, course, teamTitle, team);
        content.setPadding(new Insets(10, 20, 10, 20));
        alert.getDialogPane().setContent(content);
    }

    public void showAndWait() {
        alert.showAndWait();
    }

    static String version() {
        String version = AboutDialog.class.getPackage().getImplementationVersion();
        return version == null || version.isBlank() ? DEFAULT_VERSION : version;
    }
}
