# Performance and Timeout Report

**Project:** University Exam Scheduling System  
**Milestone:** Milestone 3  
**Author:** Irmak Önder  
**Date:** 19.12.2026

## 1. Purpose

NFR 5 requires a valid schedule, or a clear "no solution" answer, within 10 seconds for inputs the size of the sample data. To meet this requirement, the design (Section 4.5.7) limits the search to 9 seconds and returns TIMEOUT when the limit is reached. This report examines the following points:

1. The time the scheduler needs on the sample data, compared with the estimates in Table 4.5 of the design report (Section 4.5.9).
2. The time the user waits after pressing Generate.
3. Whether an input with no schedule stops at the limit and shows the TIMEOUT message.

## 2. Test Environment

| Item | Details |
|---|---|
| Computer | MacBook, macOS 26.6.2 |
| Application | Started with `mvn javafx:run` on JDK 23 |
| Algorithm timings | `PerformanceTest` (JUnit 5), run from IntelliJ IDEA on JDK 26 (the tests do not load JavaFX Web, so they also run on JDK versions newer than 23) |
| Sample data | Instructor's files (20 courses, 250 students, 10 classrooms of 40 seats) in `src/test/resources/sample` |

## 3. Scheduler on the Sample Data

`PerformanceTest.sampleDataIsScheduledWellWithinTheLimit` runs each case five times and prints the fastest and the average time. The first run is slower while the JVM warms up, so the averages are somewhat higher than the fastest runs.

| Case | Result | Fastest | Average | Design Estimate |
|---|---|---|---|---|
| Generate, 5 days × 4 slots | NO_SOLUTION | 1.2 ms | 2.4 ms | About 1 ms |
| Suggested days, 4 slots | 10 days | 6.7 ms | 7.8 ms | About 8 ms |
| Generate, 10 days × 4 slots | SUCCESS (20 exams) | 2.9 ms | 4.6 ms | About 3 ms |
| Generate, 5 days × 5 slots | NO_SOLUTION | 0.5 ms | 0.6 ms | About 1 ms |
| Suggested days, 5 slots | 7 days | 3.7 ms | 4.2 ms | About 5 ms |

All results and suggested day counts agree with Table 4.5, and the times are close to those of the prototype. The slowest case stays under 10 ms, roughly one thousandth of the 9-second limit. The test fails if any case takes longer than one second, so a large slowdown would be caught in the regular test run.

## 4. Application Test

The four sample files were imported on the Data tab, and schedules were generated from the Exam Period tab.

| Exam Period | Message Shown | Waiting Time |
|---|---|---|
| 10 days × 4 slots | "Schedule generated for 10 days × 4 slots." | No noticeable delay (under 1 s) |
| 5 days × 4 slots | "No valid schedule found for 5 days × 4 slots.", followed by the reason (20 courses share students, and at most 10 of them fit into 5 days) and "Suggested: 10 days with 4 slots per day." | No noticeable delay (under 1 s) |

These waiting times were not measured more precisely. Since the scheduler needs only a few milliseconds, any delay a stopwatch could detect here would come from drawing the screen.

## 5. Timeout Test

The sample data never comes close to the limit, so a separate input was prepared for this test (`docs/timeout_data`): 13 courses with one different student each, one classroom with 40 seats, and an exam period of 3 days × 4 slots. This gives 13 exams for 12 slots. The input was chosen on purpose to pass the three impossibility checks of the design (Section 4.5.4): no student takes more than one course, so there is no student load or conflict group to reject, and the classroom is large enough for every course. The search therefore starts, and it can only establish that no schedule exists by trying the possible arrangements, which takes far longer than 9 seconds.

| Test | Limit | Result | Time |
|---|---|---|---|
| `PerformanceTest.hardInputStopsWithTimeoutAtTheLimit` | 1 s (set in the test) | TIMEOUT | 1006.1 ms |
| Application, Exam Period tab | 9 s (default) | "The search was stopped before a schedule was found. This does not mean that no schedule exists." and "No schedule found within 9.0 seconds" | About 9 s (8.9 s, hand-timed) |

The application time was measured with a phone stopwatch and is accurate only to a few tenths of a second. The test gives the precise value: the search stopped 6 ms after the limit. During the search the window could still be moved and the tabs could be clicked, because Generate runs the search on a background thread.

## 6. Findings

1. The deadline is checked before each course is placed, but not inside the exact classroom search (GitHub issue #31). Since the search stopped only 6 ms after the limit, this has no practical effect at this input size, and the code was left unchanged.
2. None of the three impossibility checks compares the number of exams with the number of room slots. Every exam needs at least one classroom in its slot, so an input with more exams than classrooms × days × slots per day, such as the timeout input above (13 exams, 1 × 3 × 4 = 12 room slots), can never be scheduled. Such an input is currently found only by the search and ends in TIMEOUT instead of an immediate NO_SOLUTION. Adding this count as a fourth check would be a simple improvement; it is recorded as a GitHub issue and is not part of this report's changes.
3. The application does not start on JDK 24 or later. JavaFX Web 23 requires the `jdk.jsobject` module, which newer JDKs no longer include. The application runs correctly on JDK 23, as stated in the README, and the setup file should also be built with JDK 23.

## 7. Conclusion

On the sample data, every exam period is decided in under 10 ms, and the result appears without a noticeable delay. When no schedule can be found in time, the search stops at 9 seconds and the application shows the TIMEOUT message without freezing. NFR 5 is therefore met. The missing room-slot count check (Finding 2) does not affect this result, but adding it would let some impossible inputs end with NO_SOLUTION at once instead of after the time limit.

## 8. Reproducing the Results

1. Algorithm timings: run `PerformanceTest` in `src/test/java/com/quizscheduler/domain`. The times appear in the test output.
2. Application: import the files from `src/test/resources/sample` or `docs/timeout_data` on the Data tab, then generate schedules with the exam periods listed above.
