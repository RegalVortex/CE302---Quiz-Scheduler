package com.quizscheduler.ui;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HelpPagesTest {

    private static final Pattern LINK = Pattern.compile("href=\"([^\"#:]+)\"");

    @Test
    void thereAreSevenTopicsWithDifferentPages() {
        assertEquals(7, HelpTopic.ALL.size());
        Set<String> files = new HashSet<>();
        for (HelpTopic topic : HelpTopic.ALL) {
            assertTrue(files.add(topic.fileName()), "repeated page " + topic.fileName());
        }
    }

    @Test
    void everyTopicPageIsPackagedOnTheClasspath() {
        for (HelpTopic topic : HelpTopic.ALL) {
            assertNotNull(HelpWindow.urlOf(topic), "missing help page " + topic.fileName());
        }
    }

    @Test
    void everyPageStartsWithItsTopicTitle() throws IOException {
        for (HelpTopic topic : HelpTopic.ALL) {
            String html = read(topic.fileName());
            assertTrue(html.contains("<h1>" + topic.title() + "</h1>"),
                    topic.fileName() + " does not show the title " + topic.title());
        }
    }

    @Test
    void linksPointOnlyToPackagedFiles() throws IOException {
        for (HelpTopic topic : HelpTopic.ALL) {
            Matcher matcher = LINK.matcher(read(topic.fileName()));
            while (matcher.find()) {
                String target = matcher.group(1);
                assertNotNull(HelpWindow.class.getResource(HelpWindow.HELP_FOLDER + target),
                        topic.fileName() + " links to missing file " + target);
            }
        }
    }

    @Test
    void pagesDoNotNeedTheInternet() throws IOException {
        for (HelpTopic topic : HelpTopic.ALL) {
            String html = read(topic.fileName());
            assertTrue(!html.contains("http://") && !html.contains("https://"),
                    topic.fileName() + " refers to an online resource");
        }
    }

    @Test
    void aboutDialogFallsBackToDefaultVersionAndListsTheTeam() {
        assertEquals(AboutDialog.DEFAULT_VERSION, AboutDialog.version());
        assertEquals(5, AboutDialog.TEAM.size());
    }

    private static String read(String fileName) throws IOException {
        URL url = HelpWindow.class.getResource(HelpWindow.HELP_FOLDER + fileName);
        assertNotNull(url, "missing help page " + fileName);
        try (InputStream in = url.openStream()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
