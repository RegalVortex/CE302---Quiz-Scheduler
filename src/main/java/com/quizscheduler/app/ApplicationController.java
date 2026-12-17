package com.quizscheduler.app;

import com.quizscheduler.data.CsvImportService;
import com.quizscheduler.data.ScheduleStore;
import com.quizscheduler.domain.*;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

public final class ApplicationController {
    private AppState state;
    private final CsvImportService importer;
    private final ValidationService validator;
    private final SchedulingService scheduler;
    private final ScheduleStore store;
    private ScheduleResult lastResult;
    private String startupWarning;

    public ApplicationController() {
        this(new CsvImportService(), new ValidationService(),
                new SchedulingService(), new ScheduleStore());
    }

  
    public ApplicationController(CsvImportService importer, ValidationService validator,
                                 SchedulingService scheduler, ScheduleStore store) {
        this.importer = Objects.requireNonNull(importer, "importer");
        this.validator = Objects.requireNonNull(validator, "validator");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.store = Objects.requireNonNull(store, "store");
        this.state = new AppState();
    }

    public void initialize() {
        state = new AppState();
        lastResult = null;
        startupWarning = null;
        try {
            Optional<AppState> loaded = store.load();
            if (loaded.isPresent()) {
                AppState candidate = loaded.get();
                if (!isUsableState(candidate)) {
                    throw new IOException("Stored application state failed validation");
                }
                state = candidate;
            }
        } catch (IOException | RuntimeException problem) {
            state = new AppState();
            startupWarning = "M-14: Saved data could not be loaded. The application started empty.";
            Path file = store.getFile();
            if (Files.exists(file)) {
                try {
                    Path backup = file.resolveSibling(file.getFileName() + ".bak");
                    
                    int counter = 1;

                    while (Files.exists(backup)) {
                        backup = file.resolveSibling(
                            file.getFileName() + ".bak." + counter
                        );
                        counter++;
                    }
                    Files.move(file, backup);
                } catch (IOException backupFailure) {
                    startupWarning += " Could not preserve the damaged file: " + backupFailure.getMessage();
                }
            }
        }
    }

    private boolean isUsableState(AppState candidate) {
        try {
            InputData data = candidate.getData();
            if (data == null || candidate.getImportedSources() == null
                    || candidate.getDataRevision() < 0) return false;
            if (candidate.getSchedule().isPresent()) {
                if (!validator.validateFiles(data).isValid()) {
                    return false;
                }
                if (!validator.checkCrossFile(data).isValid()) {
                    return false;
                }
            }
            for (Map.Entry<String, Classroom> e : data.getClassrooms().entrySet()) {
                if (e.getValue() == null || !e.getKey().equals(e.getValue().getRoomId())) return false;
            }
            for (Map.Entry<String, Course> e : data.getCourses().entrySet()) {
                if (e.getValue() == null || !e.getKey().equals(e.getValue().getCode())) return false;
            }
            if (candidate.getPeriod().isPresent()
                    && !validator.validatePeriod(candidate.getPeriod().orElseThrow()).isValid()) return false;
            if (candidate.getSchedule().isPresent()) {
                if (candidate.getPeriod().isEmpty() || !data.hasRequiredFiles()) return false;
                List<String> violations = new ConstraintChecker().findViolations(
                        candidate.getSchedule().orElseThrow().getAssignments(),
                        new ArrayList<>(data.getCourses().values()),
                        new ArrayList<>(data.getClassrooms().values()),
                        candidate.getPeriod().orElseThrow());
                if (!violations.isEmpty()) return false;
            }
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }

    public Optional<String> getStartupWarning() {
        return Optional.ofNullable(startupWarning);
    }


    public AppState getState() { return state; }

    public ValidationResult getConsistencyIssues() {
        return validator.checkCrossFile(state.getData());
    }

    public ValidationResult importFile(InputFileKind kind, Path path) {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(path, "path");
        ParseResult<?> parsed;
        try {
            parsed = switch (kind) {
                case COURSES -> importer.readCourses(path);
                case STUDENTS -> importer.readStudents(path);
                case CLASSROOMS -> importer.readRooms(path);
                case ATTENDANCE -> importer.readAttendance(path);
            };
        } catch (IOException | RuntimeException e) {
            return ValidationResult.failure(List.of("M-13: Could not read " + path + ": " + e.getMessage()));
        }
        if (!parsed.isValid()) {
            return ValidationResult.failure(parsed.getErrors().isEmpty()
                    ? List.of("File could not be parsed") : parsed.getErrors());
        }

        try {
            state.replaceData(kind, parsed.getData().orElseThrow(), path.toString());
        } catch (RuntimeException e) {
            return ValidationResult.failure(List.of("Invalid imported data: " + e.getMessage()));
        }
        lastResult = null;
        saveState();
        return ValidationResult.success();
    }

    public ValidationResult setPeriod(ExamPeriod period) {
        ValidationResult checked = validator.validatePeriod(period);
        if (!checked.isValid()) return checked;
        state.changePeriod(period);
        lastResult = null;
        saveState();
        return ValidationResult.success();
    }

    public ScheduleResult generate() {
        ValidationResult files = validator.validateFiles(state.getData());
        if (!files.isValid()) return result(GenerationStatus.INVALID_INPUT, files.getErrors());
        ValidationResult consistency = validator.checkCrossFile(state.getData());
        if (!consistency.isValid()) return result(GenerationStatus.INVALID_INPUT, consistency.getErrors());
        ValidationResult period = validator.validatePeriod(state.getPeriod().orElse(null));
        if (!period.isValid()) return result(GenerationStatus.INVALID_PERIOD, period.getErrors());

        long revision = state.getDataRevision();
        InputData snapshot = state.getData();
        ExamPeriod periodSnapshot = state.getPeriod().orElseThrow();
        ScheduleResult generated = scheduler.generate(snapshot, periodSnapshot);
        if (revision != state.getDataRevision()) {
            return result(GenerationStatus.INVALID_INPUT, List.of("Input data changed during generation."));
        }
        lastResult = generated;
        if (generated.isSuccess()) {
            if (!state.setSchedule(generated, revision)) {
                return result(GenerationStatus.INVALID_INPUT, List.of("Input data changed during generation."));
            }
            saveState();
        }
        return generated;
    }

    public ScheduleResult suggestDays() {
        if (lastResult == null || lastResult.getStatus() != GenerationStatus.NO_SOLUTION) {
            return new ScheduleResult(GenerationStatus.INVALID_INPUT,
                    "A NO_SOLUTION result is required before requesting suggested days.");
        }
        if (state.getPeriod().isEmpty()) {
            return new ScheduleResult(GenerationStatus.INVALID_PERIOD, "Exam period is not set.");
        }
        long revision = state.getDataRevision();
        OptionalInt suggestion = scheduler.suggestDays(state.getData(),
                state.getPeriod().orElseThrow().slotsPerDay());
        if (revision != state.getDataRevision()) {
            return new ScheduleResult(GenerationStatus.INVALID_INPUT,
                    "Input data changed while calculating suggested days.");
        }
        if (suggestion.isPresent()) lastResult = lastResult.withSuggestedDays(suggestion.getAsInt());
        return lastResult;
    }

    public Optional<ScheduleResult> getLastResult() { return Optional.ofNullable(lastResult); }

    public List<ExamAssignment> byStudent(String id) {
        return state.getSchedule().map(s -> s.byStudent(id)).orElseGet(List::of);
    }
    public Optional<ExamAssignment> byCourse(String code) {
        return state.getSchedule().flatMap(s -> s.byCourse(code));
    }
    public List<ExamAssignment> byRoom(String id) {
        return state.getSchedule().map(s -> s.byRoom(id)).orElseGet(List::of);
    }
    public List<ExamAssignment> byDay(int dayIndex) {
        return state.getSchedule().map(s -> s.byDay(dayIndex)).orElseGet(List::of);
    }

    private ScheduleResult result(GenerationStatus status, List<String> errors) {
        lastResult = new ScheduleResult(status, String.join("; ", errors));
        return lastResult;
    }

    private void saveState() {
        try {
            store.save(state);
        } catch (IOException e) {
            throw new UncheckedIOException("M-25: The changes could not be saved", e);
        }
    }
}
