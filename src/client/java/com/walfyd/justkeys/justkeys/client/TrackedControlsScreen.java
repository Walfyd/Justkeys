package com.walfyd.justkeys.justkeys.client;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.option.ControlsOptionsScreen;
import net.minecraft.client.option.GameOptions;

public class TrackedControlsScreen extends ControlsOptionsScreen {

    public TrackedControlsScreen(Screen parent, GameOptions options) {
        super(parent, options);
    }

    @Override
    public void close() {
        ProfileManager.updateProfileBindings(ProfileManager.getActiveProfile());
        super.close();
    }
}