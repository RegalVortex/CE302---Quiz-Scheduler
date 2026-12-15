package com.quizscheduler.ui;

import java.util.List;

public record HelpTopic(String title, String fileName) {

    public static final List<HelpTopic> ALL = List.of(
            new HelpTopic("Getting started", "getting-started.html"),
            new HelpTopic("Importing files", "importing-files.html"),
            new HelpTopic("File formats", "file-formats.html"),
            new HelpTopic("Setting the exam period", "exam-period.html"),
            new HelpTopic("Generating a schedule", "generating.html"),
            new HelpTopic("Reading the results", "results.html"),
            new HelpTopic("Error messages", "error-messages.html")
    );

    @Override
    public String toString() {
        return title;
    }
}
