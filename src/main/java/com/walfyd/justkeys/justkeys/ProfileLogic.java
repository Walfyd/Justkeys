package com.walfyd.justkeys.justkeys;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Pure profile-switching logic with no Minecraft dependencies. */
public final class ProfileLogic {
    private ProfileLogic() {}

    /**
     * Groups profile names by their switch key. Profiles sharing a key cycle only among themselves;
     * profiles without a switch key are omitted. Iteration order follows the input order.
     */
    public static Map<String, List<String>> groupBySwitchKey(List<KeybindProfile> profilesInOrder) {
        Map<String, List<String>> groups = new LinkedHashMap<>();
        for (KeybindProfile profile : profilesInOrder) {
            if (profile == null || profile.name == null || profile.switchKey == null) continue;
            groups.computeIfAbsent(profile.switchKey, k -> new ArrayList<>()).add(profile.name);
        }
        return groups;
    }

    /**
     * @return the profile that follows {@code active} in {@code group} (wrapping around), or the
     *         first one if {@code active} is null or not a member; {@code null} for an empty group.
     */
    public static String nextInGroup(List<String> group, String active) {
        if (group == null || group.isEmpty()) return null;
        int index = active == null ? -1 : group.indexOf(active);
        return group.get((index + 1) % group.size());
    }
}
