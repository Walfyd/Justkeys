package com.walfyd.justkeys.justkeys;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A named set of keybindings, serialised to JSON as one file per profile.
 *
 * <p>The field names are part of the on-disk format and must not be renamed.
 */
public class KeybindProfile {
    public String name;
    /** Keybinding id (e.g. {@code key.jump}) to key translation key (e.g. {@code key.keyboard.space}). */
    public Map<String, String> bindings = new LinkedHashMap<>();
    /** Optional hotkey (translation key, e.g. {@code key.keyboard.f7}) that cycles profiles sharing it. */
    public String switchKey;

    public KeybindProfile() {}

    public KeybindProfile(String name) {
        this.name = name;
    }

    /** Repairs fields that Gson leaves {@code null} when a hand-edited file omits them. */
    void normalize(String fallbackName) {
        if (name == null || name.isBlank()) name = fallbackName;
        if (bindings == null) bindings = new LinkedHashMap<>();
        if (switchKey != null && switchKey.isBlank()) switchKey = null;
    }
}
