package com.walfyd.justkeys.justkeys.client;

import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.controls.ControlsScreen;

public class TrackedControlsScreen extends ControlsScreen {

    public TrackedControlsScreen(Screen parent, Options options) {
        super(parent, options);
    }

    @Override
    public void onClose() {
        ProfileManager.updateProfileBindings(ProfileManager.getActiveProfile());
        super.onClose();
    }
}