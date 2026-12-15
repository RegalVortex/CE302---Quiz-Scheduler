package com.quizscheduler.ui;

import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.ListView;
import javafx.scene.control.SplitPane;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.nio.file.Path;

public class HelpWindow {

    private static final String HELP_FOLDER = "src/main/resources/help";

    private final Stage stage;
    private final ListView<HelpTopic> topicList;
    private final WebEngine engine;

    public HelpWindow(Window owner) {
        topicList = new ListView<>();
        topicList.getItems().addAll(HelpTopic.ALL);
        topicList.setPrefWidth(210);
        topicList.setMinWidth(170);
        topicList.setPadding(new Insets(4));

        WebView webView = new WebView();
        engine = webView.getEngine();

        topicList.getSelectionModel().selectedItemProperty().addListener(
                (observable, oldTopic, newTopic) -> {
                    if (newTopic != null) {
                        engine.load(urlOf(newTopic));
                    }
                });

        SplitPane splitPane = new SplitPane(topicList, webView);
        splitPane.setDividerPositions(0.25);
        SplitPane.setResizableWithParent(topicList, false);

        stage = new Stage();
        stage.initOwner(owner);
        stage.setTitle("User Guide - University Exam Scheduling System");
        stage.setScene(new Scene(splitPane, 900, 600));
        stage.setMinWidth(600);
        stage.setMinHeight(400);
    }

    public void show() {
        if (topicList.getSelectionModel().isEmpty()) {
            topicList.getSelectionModel().selectFirst();
        }
        stage.show();
        stage.toFront();
    }

    private String urlOf(HelpTopic topic) {
        return Path.of(HELP_FOLDER, topic.fileName()).toUri().toString();
    }
}
