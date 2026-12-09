package com.walfyd.justkeys.justkeys;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Reads and writes profile files in one directory.
 *
 * <ul>
 *   <li>Names are validated and paths are checked to stay inside the directory.</li>
 *   <li>Writes go to a temporary file first and are moved into place, so a crash cannot leave a
 *       truncated profile behind.</li>
 *   <li>Unreadable or corrupt files are reported with an {@link IOException} and never overwritten
 *       or deleted by this class.</li>
 * </ul>
 */
public final class ProfileStore {
    private static final String EXTENSION = ".json";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Path dir;

    public ProfileStore(Path dir) {
        this.dir = dir.toAbsolutePath().normalize();
    }

    public Path directory() {
        return dir;
    }

    /** Names of all profile files with valid names, in natural (case-sensitive) sort order. */
    public List<String> list() throws IOException {
        if (!Files.isDirectory(dir)) return new ArrayList<>();
        List<String> names = new ArrayList<>();
        try (Stream<Path> files = Files.list(dir)) {
            files.filter(Files::isRegularFile).forEach(p -> {
                String file = p.getFileName().toString();
                if (file.endsWith(EXTENSION)) {
                    String name = file.substring(0, file.length() - EXTENSION.length());
                    if (ProfileNames.isValid(name)) names.add(name);
                }
            });
        }
        Collections.sort(names);
        return names;
    }

    public boolean exists(String name) {
        return ProfileNames.isValid(name) && Files.isRegularFile(resolve(name));
    }

    /** True if a different profile whose name differs only by letter case exists. */
    public boolean existsIgnoreCase(String name) throws IOException {
        for (String existing : list()) {
            if (existing.equalsIgnoreCase(name)) return true;
        }
        return false;
    }

    /**
     * @return the profile, or empty if no such profile exists.
     * @throws IOException if the file cannot be read or does not contain valid profile JSON.
     */
    public Optional<KeybindProfile> load(String name) throws IOException {
        if (!ProfileNames.isValid(name)) return Optional.empty();
        Path file = resolve(name);
        if (!Files.isRegularFile(file)) return Optional.empty();
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            KeybindProfile profile = GSON.fromJson(reader, KeybindProfile.class);
            if (profile == null) throw new IOException("Profile file is empty: " + file.getFileName());
            profile.normalize(name);
            return Optional.of(profile);
        } catch (JsonParseException e) {
            throw new IOException("Profile file is corrupt: " + file.getFileName(), e);
        }
    }

    /** Atomically writes (creates or replaces) the profile file named {@code profile.name}. */
    public void save(KeybindProfile profile) throws IOException {
        requireValid(profile.name);
        writeAtomically(resolve(profile.name), GSON.toJson(profile));
    }

    public void delete(String name) throws IOException {
        requireValid(name);
        Files.deleteIfExists(resolve(name));
    }

    /**
     * Renames a profile. The new file is fully written before the old one is removed.
     *
     * @throws IOException if the source cannot be read, or another profile already uses the new
     *                     name (case-insensitively; a change of letter case alone is allowed).
     */
    public void rename(String oldName, String newName) throws IOException {
        requireValid(oldName);
        requireValid(newName);
        if (oldName.equals(newName)) return;
        for (String existing : list()) {
            if (existing.equalsIgnoreCase(newName) && !existing.equals(oldName)) {
                throw new IOException("A profile named '" + existing + "' already exists");
            }
        }
        KeybindProfile profile = load(oldName)
                .orElseThrow(() -> new IOException("Profile does not exist: " + oldName));
        profile.name = newName;
        Path oldFile = resolve(oldName);
        Path newFile = resolve(newName);
        writeAtomically(newFile, GSON.toJson(profile));
        // On case-insensitive file systems a letter-case rename targets the very same file.
        if (!Files.isSameFile(oldFile, newFile)) Files.deleteIfExists(oldFile);
    }

    private static void requireValid(String name) throws IOException {
        ProfileNames.Problem problem = ProfileNames.check(name);
        if (problem != null) throw new IOException("Invalid profile name (" + problem + ")");
    }

    /** Resolves a validated name to a file inside {@link #dir}; throws if it would escape. */
    private Path resolve(String name) {
        Path file = dir.resolve(name + EXTENSION).normalize();
        if (!dir.equals(file.getParent())) {
            throw new IllegalArgumentException("Profile path escapes profile directory");
        }
        return file;
    }

    /** Writes {@code content} to {@code target} via a temporary sibling file and a move. */
    static void writeAtomically(Path target, String content) throws IOException {
        Path parent = target.getParent();
        Files.createDirectories(parent);
        Path tmp = parent.resolve("." + target.getFileName() + ".tmp");
        try {
            try (Writer writer = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
                writer.write(content);
            }
            try {
                Files.move(tmp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(tmp);
        }
    }

    /** Reads the persisted active-profile name from {@code stateFile}; empty if absent or unreadable. */
    public static Optional<String> readActive(Path stateFile) {
        if (!Files.isRegularFile(stateFile)) return Optional.empty();
        try (Reader reader = Files.newBufferedReader(stateFile, StandardCharsets.UTF_8)) {
            State state = GSON.fromJson(reader, State.class);
            return Optional.ofNullable(state == null ? null : state.activeProfile);
        } catch (IOException | JsonParseException e) {
            return Optional.empty();
        }
    }

    public static void writeActive(Path stateFile, String activeProfile) throws IOException {
        State state = new State();
        state.activeProfile = activeProfile;
        writeAtomically(stateFile, GSON.toJson(state));
    }

    private static final class State {
        String activeProfile;
    }
}
