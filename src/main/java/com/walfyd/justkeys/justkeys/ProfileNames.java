package com.walfyd.justkeys.justkeys;

import java.util.Locale;
import java.util.Set;

/**
 * Validation of user-supplied profile names. A profile name becomes a file name, so anything
 * that could escape the profile directory or be rejected by a file system is refused.
 */
public final class ProfileNames {
    public static final int MAX_LENGTH = 64;

    private static final String FORBIDDEN_CHARS = "/\\:*?\"<>|";
    private static final Set<String> WINDOWS_RESERVED = Set.of(
            "CON", "PRN", "AUX", "NUL",
            "COM1", "COM2", "COM3", "COM4", "COM5", "COM6", "COM7", "COM8", "COM9",
            "LPT1", "LPT2", "LPT3", "LPT4", "LPT5", "LPT6", "LPT7", "LPT8", "LPT9");

    public enum Problem { EMPTY, TOO_LONG, FORBIDDEN_CHARACTER, BAD_EDGE, RESERVED }

    private ProfileNames() {}

    /** @return the first problem found, or {@code null} if the name is acceptable as-is. */
    public static Problem check(String name) {
        if (name == null || name.isBlank()) return Problem.EMPTY;
        if (name.length() > MAX_LENGTH) return Problem.TOO_LONG;
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (Character.isISOControl(c) || FORBIDDEN_CHARS.indexOf(c) >= 0) {
                return Problem.FORBIDDEN_CHARACTER;
            }
        }
        // Windows silently strips trailing dots/spaces; leading dots make hidden files and ".." is a traversal.
        if (name.startsWith(".") || name.endsWith(".") || name.startsWith(" ") || name.endsWith(" ")) {
            return Problem.BAD_EDGE;
        }
        String base = name;
        int dot = base.indexOf('.');
        if (dot >= 0) base = base.substring(0, dot);
        if (WINDOWS_RESERVED.contains(base.trim().toUpperCase(Locale.ROOT))) return Problem.RESERVED;
        return null;
    }

    public static boolean isValid(String name) {
        return check(name) == null;
    }
}
