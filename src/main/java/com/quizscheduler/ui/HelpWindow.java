package com.quizscheduler.ui;

import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.ListView;
import javafx.scene.control.SplitPane;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.net.URL;

public class HelpWindow {

    static final String HELP_FOLDER = "/help/";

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
                        load(newTopic);
                    }
                });

        engine.locationProperty().addListener(
                (observable, oldLocation, newLocation) -> selectTopicOf(newLocation));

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

    static URL urlOf(HelpTopic topic) {
        return HelpWindow.class.getResource(HELP_FOLDER + topic.fileName());
    }

    private void load(HelpTopic topic) {
        URL url = urlOf(topic);
        if (url == null) {
            engine.loadContent("<html><body><h1>" + topic.title() + "</h1>"
                    + "<p>This help page could not be found.</p></body></html>");
            return;
        }
        String location = url.toExternalForm();
        if (!location.equals(engine.getLocation())) {
            engine.load(location);
        }
    }

    private void selectTopicOf(String location) {
        if (location == null) {
            return;
        }
        for (HelpTopic topic : HelpTopic.ALL) {
            if (location.endsWith("/" + topic.fileName())) {
                topicList.getSelectionModel().select(topic);
                return;
            }
        }
    }
}
