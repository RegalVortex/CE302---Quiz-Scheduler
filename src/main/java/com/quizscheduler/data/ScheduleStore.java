package com.quizscheduler.data;
import com.quizscheduler.app.AppState;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Objects;
import java.util.Optional;

public class ScheduleStore {
public static final String FOLDER_NAME = ".examscheduler";
    public static final String FILE_NAME = "state.ser";

    private final Path file;

    public ScheduleStore() {
        this(Path.of(System.getProperty("user.home"), FOLDER_NAME, FILE_NAME));
    }

    public ScheduleStore(Path file) {
        this.file = Objects.requireNonNull(file, "file").toAbsolutePath();
    }

    public Path getFile() {
        return file;
    }

    public void save(AppState state) throws IOException {
        Objects.requireNonNull(state, "state");
        Files.createDirectories(file.getParent());

        Path tmp = Files.createTempFile(file.getParent(), "state", ".tmp");
        try {
            try (ObjectOutputStream out =
                         new ObjectOutputStream(new BufferedOutputStream(Files.newOutputStream(tmp)))) {
                out.writeObject(state);
            }
            moveOverOldFile(tmp);
        } catch (IOException | RuntimeException e) {
            try {
                Files.deleteIfExists(tmp);
            } catch (IOException ignored) {
                
            }
            throw e;
        }
    }

    public Optional<AppState> load() throws IOException {
        if (Files.notExists(file)) return Optional.empty();

        try (ObjectInputStream in =
                     new ObjectInputStream(new BufferedInputStream(Files.newInputStream(file)))) {
            Object obj = in.readObject();
            if (!(obj instanceof AppState state)) {
                throw new IOException("State file does not contain an application state: " + file);
            }
            return Optional.of(state);
        } catch (ClassNotFoundException | RuntimeException e) {
            throw new IOException("State file could not be loaded: " + file, e);
        }
    }

    private void moveOverOldFile(Path tmp) throws IOException {
        try {
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
