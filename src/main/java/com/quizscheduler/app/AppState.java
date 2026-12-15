package com.quizscheduler.app;

import com.quizscheduler.domain.Classroom;
import com.quizscheduler.domain.Course;
import com.quizscheduler.domain.ExamPeriod;
import com.quizscheduler.domain.GenerationStatus;
import com.quizscheduler.domain.InputData;
import com.quizscheduler.domain.InputFileKind;
import com.quizscheduler.domain.Schedule;
import com.quizscheduler.domain.ScheduleResult;

import java.io.Serial;
import java.io.Serializable;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public final class AppState implements Serializable {
    @Serial private static final long serialVersionUID = 1L;

    private InputData data;
    private ExamPeriod period;    
    private Schedule schedule;     
    private final Map<InputFileKind, String> importedSources;
    private long dataRevision;

    public AppState() {
        this.data = InputData.empty();
        this.importedSources = new EnumMap<>(InputFileKind.class);
    }

    public InputData getData() { return data; }
    public Optional<ExamPeriod> getPeriod() { return Optional.ofNullable(period); }
    public Optional<Schedule> getSchedule() { return Optional.ofNullable(schedule); }
    public Map<InputFileKind, String> getImportedSources() {
        return Collections.unmodifiableMap(new EnumMap<>(importedSources));
    }
    public long getDataRevision() { return dataRevision; }


    public void replaceData(InputFileKind kind, Object parsed) {
        replaceData(kind, parsed, null);
    }

    public void replaceData(InputFileKind kind, Object parsed, String sourcePath) {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(parsed, "parsed");

      
        Set<InputFileKind> kinds = EnumSet.noneOf(InputFileKind.class);
        kinds.addAll(data.getProvidedFiles());
        kinds.add(kind);

        Set<String> listedCourses = data.getListedCourseCodes();
        Set<String> listedStudents = data.getListedStudentIds();
        Map<String, Classroom> classrooms = data.getClassrooms();
        Map<String, Set<String>> attendance = currentAttendance();

        switch (kind) {
            case COURSES -> listedCourses = checkedIds(parsed);
            case STUDENTS -> listedStudents = checkedIds(parsed);
            case CLASSROOMS -> classrooms = checkedClassrooms(parsed);
            case ATTENDANCE -> attendance = checkedAttendance(parsed);
        }

        InputData replacement = InputData.fromAttendance(attendance, classrooms,
                kinds, listedCourses, listedStudents);
        if (sourcePath != null && sourcePath.isBlank()) {
            throw new IllegalArgumentException("sourcePath cannot be blank");
        }

        data = replacement;
        schedule = null; 
        dataRevision++;
        if (sourcePath == null) importedSources.remove(kind);
        else importedSources.put(kind, sourcePath);
    }

  
    public void changePeriod(ExamPeriod newPeriod) {
        period = Objects.requireNonNull(newPeriod, "period");
        schedule = null;
        dataRevision++;
    }


    public void setSchedule(ScheduleResult result) {
        Objects.requireNonNull(result, "result");
        if (result.getStatus() != GenerationStatus.SUCCESS || result.getSchedule().isEmpty()) {
            throw new IllegalArgumentException("Only a SUCCESS result can be stored");
        }
        schedule = result.getSchedule().orElseThrow();
    }

  
    public boolean setSchedule(ScheduleResult result, long expectedRevision) {
        if (expectedRevision != dataRevision) return false;
        setSchedule(result);
        return true;
    }

    public void clearSchedule() {
        schedule = null;
        dataRevision++;
    }

    private Map<String, Set<String>> currentAttendance() {
        Map<String, Set<String>> attendance = new LinkedHashMap<>();
        for (Map.Entry<String, Course> entry : data.getCourses().entrySet()) {
            attendance.put(entry.getKey(), entry.getValue().getStudentIds());
        }
        return attendance;
    }

    private static Set<String> checkedIds(Object value) {
        if (!(value instanceof Set<?> values)) {
            throw new IllegalArgumentException("Expected Set<String>");
        }
        Set<String> result = new LinkedHashSet<>();
        for (Object item : values) {
            if (!(item instanceof String id) || id.isBlank())
                throw new IllegalArgumentException("Expected nonblank String ID");
            result.add(id);
        }
        return result;
    }

    private static Map<String, Classroom> checkedClassrooms(Object value) {
        if (!(value instanceof Map<?, ?> values)) {
            throw new IllegalArgumentException("Expected Map<String, Classroom>");
        }
        Map<String, Classroom> result = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : values.entrySet()) {
            if (!(entry.getKey() instanceof String id) || id.isBlank()
                    || !(entry.getValue() instanceof Classroom classroom)
                    || !id.equals(classroom.getRoomId())) {
                throw new IllegalArgumentException("Invalid classroom key or classroom object");
            }
            result.put(id, classroom);
        }
        return result;
    }

    private static Map<String, Set<String>> checkedAttendance(Object value) {
        if (!(value instanceof Map<?, ?> values)) {
            throw new IllegalArgumentException("Expected Map<String, Set<String>>");
        }
        Map<String, Set<String>> result = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : values.entrySet()) {
            if (!(entry.getKey() instanceof String code) || code.isBlank()) {
                throw new IllegalArgumentException("Invalid course code");
            }
            result.put(code, checkedIds(entry.getValue()));
        }
        return result;
    }
}
