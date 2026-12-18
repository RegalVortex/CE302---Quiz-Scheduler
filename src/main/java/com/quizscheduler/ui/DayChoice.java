package com.quizscheduler.ui;

public record DayChoice(int dayIndex, String label) {

    @Override
    public String toString() {
        return label;
    }
}
