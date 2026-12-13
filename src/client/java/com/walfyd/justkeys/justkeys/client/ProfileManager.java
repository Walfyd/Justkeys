package com.walfyd.justkeys.justkeys.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.walfyd.justkeys.justkeys.KeybindProfile;
import com.walfyd.justkeys.justkeys.ProfileLogic;
import com.walfyd.justkeys.justkeys.ProfileNames;
import com.walfyd.justkeys.justkeys.ProfileStore;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Client-side profile operations: captures the live keybindings into profiles, applies profiles
 * to the game options and handles the per-profile switch hotkeys.
 *
 * <p>Disk access goes through {@link ProfileStore}. Failures are logged and reported through
 * return values; a profile that cannot be read is never overwritten.
 */
public final class ProfileManager {
    private static final Logger LOGGER = LoggerFactory.getLogger("justkeys");

    private static final Path CONFIG_DIR = FabricLoader.getInstance().getConfigDir();
    private static final ProfileStore STORE = new ProfileStore(CONFIG_DIR.resolve("keybindprofiles"));
    private static final Path STATE_FILE = CONFIG_DIR.resolve("justkeys-state.json");

    /** A switch hotkey together with the profiles that cycle on it. */
    private record Hotkey(InputConstants.Key key, List<String> profiles) {}

    private static String activeProfile = ProfileStore.readActive(STATE_FILE)
            .filter(STORE::exists)
            .orElse(null);

    private static int profileVersion = 0;
    private static int cachedVersion = -1;
    private static Map<String, Hotkey> cachedHotkeys = new LinkedHashMap<>();
    /** Last observed pressed state per switch key, for edge detection. */
    private static final Map<String, Boolean> hotkeyPressedState = new HashMap<>();

    private ProfileManager() {}

    public static String getActiveProfile() {
        return activeProfile;
    }

    public static List<String> listProfiles() {
        try {
            return STORE.list();
        } catch (IOException e) {
            LOGGER.error("Could not list keybind profiles", e);
            return new ArrayList<>();
        }
    }

    /** Case-insensitive check used by the UI to refuse duplicate names. */
    public static boolean nameTaken(String name) {
        try {
            return STORE.existsIgnoreCase(name);
        } catch (IOException e) {
            LOGGER.error("Could not list keybind profiles", e);
            return true; // fail safe: do not allow a possible overwrite
        }
    }

    public static Optional<KeybindProfile> loadProfileData(String name) {
        try {
            return STORE.load(name);
        } catch (IOException e) {
            LOGGER.error("Could not read keybind profile '{}'", name, e);
            return Optional.empty();
        }
    }

    /**
     * Saves the current live keybindings as profile {@code name} and makes it the active profile.
     * An existing profile keeps its switch key. Returns false (and changes nothing) on any failure.
     */
    public static boolean saveCurrentAsProfile(String name) {
        if (!ProfileNames.isValid(name)) return false;
        try {
            Optional<KeybindProfile> existing = STORE.load(name);
            KeybindProfile profile = new KeybindProfile(name);
            profile.switchKey = existing.map(p -> p.switchKey).orElse(null);
            captureLiveBindings(profile);
            STORE.save(profile);
            profileVersion++;
        } catch (IOException e) {
            LOGGER.error("Could not save keybind profile '{}'", name, e);
            return false;
        }
        setActive(name);
        return true;
    }

    /**
     * Writes the current live keybindings into an existing profile, keeping its switch key.
     * Does nothing if the profile is missing, unreadable or already up to date.
     */
    public static void updateProfileBindings(String name) {
        if (name == null) return;
        try {
            Optional<KeybindProfile> existing = STORE.load(name);
            if (existing.isEmpty()) return;
            KeybindProfile profile = existing.get();
            Map<String, String> before = profile.bindings;
            profile.bindings = new LinkedHashMap<>();
            captureLiveBindings(profile);
            if (profile.bindings.equals(before)) return;
            STORE.save(profile);
            profileVersion++;
        } catch (IOException e) {
            LOGGER.error("Could not update keybind profile '{}'", name, e);
        }
    }

    /** Applies a profile to the game options. Returns false if it could not be loaded. */
    public static boolean applyProfile(String name) {
        Optional<KeybindProfile> loaded = loadProfileData(name);
        if (loaded.isEmpty()) return false;
        KeybindProfile profile = loaded.get();

        // Keep edits made under the profile we are leaving.
        if (activeProfile != null && !activeProfile.equals(name)) {
            updateProfileBindings(activeProfile);
        }

        Minecraft client = Minecraft.getInstance();
        for (KeyMapping binding : client.options.keyMappings) {
            String saved = profile.bindings.get(binding.getName());
            if (saved == null) continue;
            try {
                binding.setKey(InputConstants.getKey(saved));
            } catch (IllegalArgumentException e) {
                LOGGER.warn("Profile '{}': ignoring unknown key '{}' for '{}'", name, saved, binding.getName());
            }
        }
        KeyMapping.resetMapping();
        client.options.save();
        setActive(name);
        return true;
    }

    public static boolean setSwitchKey(String profileName, String translationKey) {
        try {
            Optional<KeybindProfile> loaded = STORE.load(profileName);
            if (loaded.isEmpty()) return false;
            KeybindProfile profile = loaded.get();
            profile.switchKey = translationKey;
            STORE.save(profile);
            profileVersion++;
            return true;
        } catch (IOException e) {
            LOGGER.error("Could not set switch key of '{}'", profileName, e);
            return false;
        }
    }

    public static void ensureDefaultProfile() {
        if (listProfiles().isEmpty()) {
            saveCurrentAsProfile("Default");
        }
    }

    public static boolean renameProfile(String oldName, String newName) {
        try {
            STORE.rename(oldName, newName);
            profileVersion++;
        } catch (IOException e) {
            LOGGER.error("Could not rename keybind profile '{}' to '{}'", oldName, newName, e);
            return false;
        }
        if (oldName.equals(activeProfile)) setActive(newName);
        return true;
    }

    public static boolean deleteProfile(String name) {
        try {
            STORE.delete(name);
            profileVersion++;
        } catch (IOException e) {
            LOGGER.error("Could not delete keybind profile '{}'", name, e);
            return false;
        }
        if (name.equals(activeProfile)) setActive(null);
        return true;
    }

    private static void setActive(String name) {
        activeProfile = name;
        try {
            ProfileStore.writeActive(STATE_FILE, name);
        } catch (IOException e) {
            LOGGER.warn("Could not persist the active keybind profile", e);
        }
    }

    private static void captureLiveBindings(KeybindProfile profile) {
        for (KeyMapping binding : Minecraft.getInstance().options.keyMappings) {
            profile.bindings.put(binding.getName(), binding.saveString());
        }
    }

    /** Re-reads all profiles from disk and groups them by switch key. Runs only after a change. */
    private static Map<String, Hotkey> buildHotkeys() {
        List<KeybindProfile> profiles = new ArrayList<>();
        for (String name : listProfiles()) {
            loadProfileData(name).ifPresent(profiles::add);
        }
        Map<String, Hotkey> hotkeys = new LinkedHashMap<>();
        ProfileLogic.groupBySwitchKey(profiles).forEach((translationKey, names) -> {
            try {
                hotkeys.put(translationKey, new Hotkey(InputConstants.getKey(translationKey), names));
            } catch (IllegalArgumentException e) {
                LOGGER.warn("Ignoring unknown switch key '{}' of profiles {}", translationKey, names);
            }
        });
        return hotkeys;
    }

    /**
     * Called every client tick. Switch hotkeys only fire while no screen is open, so typing in chat
     * or assigning a hotkey never switches profiles. The pressed state is tracked either way, so a
     * key that is still held when a screen closes does not trigger a switch.
     */
    public static void checkProfileHotkeys() {
        if (cachedVersion != profileVersion) {
            cachedHotkeys = buildHotkeys();
            cachedVersion = profileVersion;
        }
        if (cachedHotkeys.isEmpty()) return;

        Minecraft client = Minecraft.getInstance();
        if (client.getWindow() == null) return;
        boolean inGame = client.gui.screen() == null && client.player != null;

        for (Map.Entry<String, Hotkey> entry : cachedHotkeys.entrySet()) {
            Hotkey hotkey = entry.getValue();
            if (hotkey.key().getType() != InputConstants.Type.KEYBOARD
                    || hotkey.key().getValue() == InputConstants.UNKNOWN.getValue()) {
                continue;
            }
            boolean down = InputConstants.isKeyDown(hotkey.key().getValue());
            boolean wasDown = hotkeyPressedState.getOrDefault(entry.getKey(), down);
            hotkeyPressedState.put(entry.getKey(), down);
            if (inGame && down && !wasDown) {
                cycleWithinGroup(hotkey.profiles());
            }
        }
    }

    private static void cycleWithinGroup(List<String> group) {
        // If the next profile cannot be loaded (e.g. corrupt file), try the ones after it.
        String candidate = activeProfile;
        for (int i = 0; i < group.size(); i++) {
            candidate = ProfileLogic.nextInGroup(group, candidate);
            if (candidate != null && applyProfile(candidate)) {
                Minecraft client = Minecraft.getInstance();
                if (client.player != null) {
                    client.player.sendOverlayMessage(
                            Component.translatable("justkeys.message.profile_switched", candidate));
                }
                return;
            }
        }
    }
}
