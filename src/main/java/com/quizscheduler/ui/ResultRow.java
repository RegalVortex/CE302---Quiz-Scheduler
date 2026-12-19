package com.quizscheduler.ui;

public record ResultRow(String course, int dayIndex, int slotIndex,
                        String day, String slot, String dateTime, String classrooms) {
}
