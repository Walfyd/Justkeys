package com.walfyd.justkeys.justkeys;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ProfileLogicTest {
    private static KeybindProfile p(String name, String key) {
        KeybindProfile profile = new KeybindProfile(name);
        profile.switchKey = key;
        return profile;
    }

    @Test
    void groupsBySharedKeyAndSkipsUnassigned() {
        Map<String, List<String>> groups = ProfileLogic.groupBySwitchKey(List.of(
                p("A", "key.keyboard.f7"), p("B", null), p("C", "key.keyboard.f7"), p("D", "key.keyboard.f8")));
        assertEquals(List.of("A", "C"), groups.get("key.keyboard.f7"));
        assertEquals(List.of("D"), groups.get("key.keyboard.f8"));
        assertEquals(2, groups.size());
    }

    @Test
    void emptyInputGivesNoGroups() {
        assertTrue(ProfileLogic.groupBySwitchKey(List.of()).isEmpty());
    }

    @Test
    void cyclesAndWraps() {
        List<String> g = List.of("A", "B", "C");
        assertEquals("B", ProfileLogic.nextInGroup(g, "A"));
        assertEquals("A", ProfileLogic.nextInGroup(g, "C"));
    }

    @Test
    void unknownOrNullActiveStartsAtFirst() {
        List<String> g = List.of("A", "B");
        assertEquals("A", ProfileLogic.nextInGroup(g, null));
        assertEquals("A", ProfileLogic.nextInGroup(g, "Z"));
    }

    @Test
    void singleMemberGroupReselectsItself() {
        assertEquals("A", ProfileLogic.nextInGroup(List.of("A"), "A"));
    }

    @Test
    void emptyGroupGivesNull() {
        assertNull(ProfileLogic.nextInGroup(List.of(), "A"));
    }
}
