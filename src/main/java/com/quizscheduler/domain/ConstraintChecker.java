package com.quizscheduler.domain;

public class ConstraintChecker {
    public boolean canPlace(Course course, ExamDay day, TimeSlot slot, PartialSchedule partial) {
        int d = day.getDayIndex();
        int s = slot.getIndex();
        for (String studentId : course.getStudentIds()) {
            int examsThatDay = 0;
            for (PartialSchedule.Position p : partial.slotsOf(studentId)) {
                if (p.day() == d && p.slot() == s) {
                    return false;                                   // FR 7
                }
                if (p.day() == d && Math.abs(p.slot() - s) == 1) {
                    return false;                                   // FR 8
                }
                if (p.day() == d) {
                    examsThatDay++;
                }
            }
            if (examsThatDay >= 2) {
                return false;                                       // FR 9
            }
        }
        return true;
    }
}

