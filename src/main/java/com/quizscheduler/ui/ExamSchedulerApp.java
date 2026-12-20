
package com.quizscheduler.ui;

import com.quizscheduler.app.ApplicationController;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class ExamSchedulerApp extends Application {

    @Override
    public void start(Stage stage) throws IOException {

        ApplicationController applicationController =
                new ApplicationController();

        applicationController.initialize();

        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/fxml/MainView.fxml")
        );

        Parent root = loader.load();

        MainController mainController = loader.getController();
        mainController.setApplicationController(applicationController);

        Scene scene = new Scene(root, 1000, 650);

        stage.setTitle("University Exam Scheduling System");
        stage.setScene(scene);
        stage.setMinWidth(900);
        stage.setMinHeight(600);
        stage.setOnCloseRequest(event -> {
            if (!mainController.confirmExit()) {
                event.consume();
            }
        });
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
