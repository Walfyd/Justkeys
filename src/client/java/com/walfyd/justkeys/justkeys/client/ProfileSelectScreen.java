package com.walfyd.justkeys.justkeys.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

import java.util.List;

public class ProfileSelectScreen extends Screen {
    private final Screen parent;

    private String listeningForProfile = null;
    private Button listeningButton = null;

    public ProfileSelectScreen(Screen parent) {
        super(Component.translatable("justkeys.screen.profiles.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        ProfileManager.ensureDefaultProfile();
        List<String> profiles = ProfileManager.listProfiles();

        int y = 40;
        int rowHeight = 24;
        int centerX = this.width / 2;

        for (String name : profiles) {
            int rowY = y;

            this.addRenderableWidget(Button.builder(Component.literal(name), btn -> {
                if (listeningForProfile != null) return;
                if (!ProfileManager.applyProfile(name)) return; // unreadable profile; details are in the log
                this.minecraft.gui.setScreen(new TrackedControlsScreen(this, this.minecraft.options));
            }).bounds(centerX - 130, rowY, 140, 20).build());

            String hotkeyLabel = getHotkeyLabel(name);
            Button hotkeyBtn = Button.builder(Component.literal(hotkeyLabel), btn -> {
                startListening(name, btn);
            }).bounds(centerX + 14, rowY, 50, 20).build();
            this.addRenderableWidget(hotkeyBtn);

            this.addRenderableWidget(Button.builder(Component.literal("✎"), btn -> {
                this.minecraft.gui.setScreen(new EditProfileScreen(this.parent, name));
            }).bounds(centerX + 68, rowY, 30, 20).build());

            y += rowHeight;
        }

        this.addRenderableWidget(Button.builder(Component.translatable("justkeys.button.new_profile"), btn -> {
            this.minecraft.gui.setScreen(new CreateProfileScreen(this));
        }).bounds(centerX - 100, 10, 200, 20).build());

        this.addRenderableWidget(Button.builder(Component.translatable("justkeys.button.back"), btn -> {
            this.minecraft.gui.setScreen(this.parent);
        }).bounds(centerX - 100, y + 10, 200, 20).build());
    }

    private String getHotkeyLabel(String profileName) {
        String switchKey = ProfileManager.loadProfileData(profileName).map(p -> p.switchKey).orElse(null);
        if (switchKey == null) return Component.translatable("justkeys.hotkey.unset").getString();
        try {
            return InputConstants.getKey(switchKey).getDisplayName().getString();
        } catch (IllegalArgumentException e) {
            return Component.translatable("justkeys.hotkey.unset").getString();
        }
    }

    private void startListening(String profileName, Button button) {
        this.listeningForProfile = profileName;
        this.listeningButton = button;
        button.setMessage(Component.literal("> <"));
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (listeningForProfile != null) {
            if (event.isEscape()) {
                cancelListening();
                return true;
            }
            InputConstants.Key key = InputConstants.getKey(event);
            ProfileManager.setSwitchKey(listeningForProfile, key.getName());
            listeningButton.setMessage(Component.literal(key.getDisplayName().getString()));
            listeningForProfile = null;
            listeningButton = null;
            return true;
        }
        return super.keyPressed(event);
    }

    private void cancelListening() {
        if (listeningButton != null) {
            listeningButton.setMessage(Component.literal(getHotkeyLabel(listeningForProfile)));
        }
        listeningForProfile = null;
        listeningButton = null;
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(this.parent);
    }
}