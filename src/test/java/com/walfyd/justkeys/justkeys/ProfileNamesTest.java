package com.walfyd.justkeys.justkeys;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ProfileNamesTest {
    @ParameterizedTest
    @ValueSource(strings = {"Main", "PVP keybinds", "Building keybind", "4525", "Профиль 1", "a.b", "my-profile_(2)"})
    void acceptsOrdinaryNames(String name) {
        assertTrue(ProfileNames.isValid(name), name);
    }

    @ParameterizedTest
    @ValueSource(strings = {"../x", "..\\x", "a/b", "a\\b", "C:evil", "a*b", "a?b", "a\"b", "a<b", "a|b", "a\u0000b", "a\nb"})
    void rejectsPathAndForbiddenCharacters(String name) {
        assertFalse(ProfileNames.isValid(name), name);
    }

    @ParameterizedTest
    @ValueSource(strings = {"..", ".", ".hidden", "trailing.", " lead", "trail "})
    void rejectsBadEdges(String name) {
        assertEquals(ProfileNames.Problem.BAD_EDGE, ProfileNames.check(name));
    }

    @ParameterizedTest
    @ValueSource(strings = {"CON", "con", "NUL", "com1", "LPT9", "aux.txt"})
    void rejectsWindowsReservedNames(String name) {
        assertEquals(ProfileNames.Problem.RESERVED, ProfileNames.check(name));
    }

    @Test
    void rejectsEmptyAndTooLong() {
        assertEquals(ProfileNames.Problem.EMPTY, ProfileNames.check(null));
        assertEquals(ProfileNames.Problem.EMPTY, ProfileNames.check(""));
        assertEquals(ProfileNames.Problem.EMPTY, ProfileNames.check("   "));
        assertNull(ProfileNames.check("a".repeat(ProfileNames.MAX_LENGTH)));
        assertEquals(ProfileNames.Problem.TOO_LONG, ProfileNames.check("a".repeat(ProfileNames.MAX_LENGTH + 1)));
    }
}
