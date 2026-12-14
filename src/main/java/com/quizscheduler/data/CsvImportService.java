package com.quizscheduler.data;


import com.quizscheduler.domain.Classroom;
import com.quizscheduler.domain.ParseResult;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class CsvImportService {

    public ParseResult<Map<String, Classroom>> readRooms(Path file) throws IOException {
        List<String> lines = readLines(file);
        List<String> errors = new ArrayList<>();
        Map<String, Classroom> rooms = new LinkedHashMap<>();
        Map<String, Integer> firstLine = new LinkedHashMap<>();

        for (int i = 1; i < lines.size(); i++) {
            int lineNo = i + 1;
            String line = lines.get(i).trim();
            if (line.isEmpty()) continue;

            String[] parts = line.split(";", -1);
            if (parts.length != 2) {
                errors.add("Line " + lineNo + ": expected \"ClassroomID;Capacity\".");
                continue;
            }
            String id = parts[0].trim();
            String capacityText = parts[1].trim();
            if (id.isEmpty()) {
                errors.add("Line " + lineNo + ": classroom ID is missing.");
                continue;
            }
            Integer earlier = firstLine.putIfAbsent(id, lineNo);
            if (earlier != null) {
                errors.add("Line " + lineNo + ": classroom ID \"" + id
                        + "\" is already defined on line " + earlier + ".");
                continue;
            }
            int capacity = parsePositiveInt(capacityText);
            if (capacity <= 0) {
                errors.add("Line " + lineNo + ": capacity \"" + capacityText
                        + "\" is not a positive whole number.");
                continue;
            }
            rooms.put(id, new Classroom(id, capacity));
        }
        return result(Collections.unmodifiableMap(rooms), errors);
    }

    public ParseResult<Set<String>> readCourses(Path file) throws IOException {
        return readSingleColumn(file);
    }

    public ParseResult<Set<String>> readStudents(Path file) throws IOException {
        return readSingleColumn(file);
    }

    private ParseResult<Set<String>> readSingleColumn(Path file) throws IOException {
        List<String> lines = readLines(file);
        List<String> errors = new ArrayList<>();
        Map<String, Integer> firstLine = new LinkedHashMap<>();

        for (int i = 1; i < lines.size(); i++) {
            int lineNo = i + 1;
            String value = lines.get(i).trim();
            if (value.isEmpty()) continue;
            Integer earlier = firstLine.putIfAbsent(value, lineNo);
            if (earlier != null) {
                errors.add("Line " + lineNo + ": \"" + value
                        + "\" is repeated (first on line " + earlier + ").");
            }
        }
        return result(Collections.unmodifiableSet(new LinkedHashSet<>(firstLine.keySet())), errors);
    }

    public ParseResult<Map<String, Set<String>>> readAttendance(Path file) throws IOException {
        List<String> lines = readLines(file);
        List<String> errors = new ArrayList<>();
        Map<String, Set<String>> attendance = new LinkedHashMap<>();
        Set<String> seenCodes = new LinkedHashSet<>();

        List<String> block = new ArrayList<>();
        for (int i = 0; i <= lines.size(); i++) {
            String line = i < lines.size() ? lines.get(i).trim() : "";
            if (!line.isEmpty()) {
                block.add(line);
                continue;
            }
            if (!block.isEmpty()) {
                readBlock(block, attendance, seenCodes, errors);
                block.clear();
            }
        }
        return result(Collections.unmodifiableMap(attendance), errors);
    }

    private void readBlock(List<String> block, Map<String, Set<String>> attendance,
                           Set<String> seenCodes, List<String> errors) {
        String code = block.get(0);
        String prefix = "Course \"" + code + "\": ";
        if (block.size() == 1) {
            errors.add(prefix + "student list is missing.");
            return;
        }
        String list = block.get(1);
        if (block.size() > 2 || !list.startsWith("[") || !list.endsWith("]")) {
            errors.add(prefix + "student list is not in the expected format.");
            return;
        }
        if (!seenCodes.add(code)) {
            errors.add("Course \"" + code + "\" appears more than once.");
            return;
        }
        String body = list.substring(1, list.length() - 1);
        if (body.indexOf('[') >= 0 || body.indexOf(']') >= 0) {
            errors.add(prefix + "student list is not in the expected format.");
            return;
        }
        String inner = body.replace("'", "").replace(" ", "");
        String[] ids = inner.isEmpty() ? new String[0] : inner.split(",", -1);
        for (String id : ids) {
            if (id.isEmpty()) {
                errors.add(prefix + "student list is not in the expected format.");
                return;
            }
        }
        Set<String> students = new LinkedHashSet<>();
        Set<String> reported = new LinkedHashSet<>();
        for (String id : ids) {
            if (!students.add(id) && reported.add(id)) {
                errors.add(prefix + "\"" + id + "\" is listed twice.");
            }
        }
        if (students.isEmpty()) {
            errors.add("Course \"" + code + "\" has no students.");
            return;
        }
        attendance.put(code, Collections.unmodifiableSet(students));
    }

    static List<String> readLines(Path file) throws IOException {
        byte[] bytes = Files.readAllBytes(file);
        String text;
        try {
            text = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes)).toString();
        } catch (CharacterCodingException e) {
            throw new IOException("File is not valid UTF-8: " + file, e);
        }
        if (!text.isEmpty() && text.charAt(0) == '\uFEFF') text = text.substring(1);
        if (text.isEmpty()) return List.of();
        List<String> lines = new ArrayList<>(List.of(text.split("\r\n|\n|\r", -1)));

        if (lines.get(lines.size() - 1).isEmpty()) lines.remove(lines.size() - 1);
        return lines;
    }

    static int parsePositiveInt(String text) {
        if (text.isEmpty()) return -1;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c < '0' || c > '9') return -1;
        }
        try {
            int value = Integer.parseInt(text);
            return value > 0 ? value : -1;
        } catch (NumberFormatException tooLarge) {
            return -1;
        }
    }

    static <T> ParseResult<T> result(T data, List<String> errors) {
        return errors.isEmpty() ? ParseResult.success(data) : ParseResult.failure(errors);
    }
}
