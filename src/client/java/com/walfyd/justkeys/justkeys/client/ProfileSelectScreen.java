package com.walfyd.justkeys.justkeys.client;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;

import java.util.List;

public class ProfileSelectScreen extends Screen {
    private final Screen parent;

    private String listeningForProfile = null;
    private ButtonWidget listeningButton = null;

    public ProfileSelectScreen(Screen parent) {
        super(Text.translatable("justkeys.screen.profiles.title"));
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

            this.addDrawableChild(ButtonWidget.builder(Text.literal(name), btn -> {
                if (listeningForProfile != null) return;
                if (!ProfileManager.applyProfile(name)) return; // unreadable profile; details are in the log
                this.client.setScreen(new TrackedControlsScreen(this, this.client.options));
            }).dimensions(centerX - 130, rowY, 140, 20).build());

            String hotkeyLabel = getHotkeyLabel(name);
            ButtonWidget hotkeyBtn = ButtonWidget.builder(Text.literal(hotkeyLabel), btn -> {
                startListening(name, btn);
            }).dimensions(centerX + 14, rowY, 50, 20).build();
            this.addDrawableChild(hotkeyBtn);

            this.addDrawableChild(ButtonWidget.builder(Text.literal("✎"), btn -> {
                this.client.setScreen(new EditProfileScreen(this.parent, name));
            }).dimensions(centerX + 68, rowY, 30, 20).build());

            y += rowHeight;
        }

        this.addDrawableChild(ButtonWidget.builder(Text.translatable("justkeys.button.new_profile"), btn -> {
            this.client.setScreen(new CreateProfileScreen(this));
        }).dimensions(centerX - 100, 10, 200, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.translatable("justkeys.button.back"), btn -> {
            this.client.setScreen(this.parent);
        }).dimensions(centerX - 100, y + 10, 200, 20).build());
    }

    private String getHotkeyLabel(String profileName) {
        String switchKey = ProfileManager.loadProfileData(profileName).map(p -> p.switchKey).orElse(null);
        if (switchKey == null) return Text.translatable("justkeys.hotkey.unset").getString();
        try {
            return InputUtil.fromTranslationKey(switchKey).getLocalizedText().getString();
        } catch (IllegalArgumentException e) {
            return Text.translatable("justkeys.hotkey.unset").getString();
        }
    }

    private void startListening(String profileName, ButtonWidget button) {
        this.listeningForProfile = profileName;
        this.listeningButton = button;
        button.setMessage(Text.literal("> <"));
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (listeningForProfile != null) {
            if (input.key() == 256) { // Esc — отмена
                cancelListening();
                return true;
            }
            InputUtil.Key key = InputUtil.Type.KEYSYM.createFromCode(input.key());
            ProfileManager.setSwitchKey(listeningForProfile, key.getTranslationKey());
            listeningButton.setMessage(Text.literal(key.getLocalizedText().getString()));
            listeningForProfile = null;
            listeningButton = null;
            return true;
        }
        return super.keyPressed(input);
    }

    private void cancelListening() {
        if (listeningButton != null) {
            listeningButton.setMessage(Text.literal(getHotkeyLabel(listeningForProfile)));
        }
        listeningForProfile = null;
        listeningButton = null;
    }

    @Override
    public void close() {
        this.client.setScreen(this.parent);
    }
}