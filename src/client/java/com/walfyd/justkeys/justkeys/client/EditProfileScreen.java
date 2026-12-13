package com.walfyd.justkeys.justkeys.client;

import com.walfyd.justkeys.justkeys.ProfileNames;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

public class EditProfileScreen extends Screen {
    private final Screen parent;
    private final String profileName;
    private EditBox nameField;
    private boolean confirmingDelete = false;
    private Component errorMessage = null;

    public EditProfileScreen(Screen parent, String profileName) {
        super(Component.translatable("justkeys.screen.edit.title"));
        this.parent = parent;
        this.profileName = profileName;
    }

    @Override
    protected void init() {
        this.nameField = new EditBox(this.font,
                this.width / 2 - 100, this.height / 2 - 40, 200, 20,
                Component.translatable("justkeys.field.name"));
        this.nameField.setMaxLength(ProfileNames.MAX_LENGTH);
        this.nameField.setValue(profileName);
        this.addRenderableWidget(this.nameField);

        this.addRenderableWidget(Button.builder(Component.translatable("justkeys.button.rename"), btn -> rename())
                .bounds(this.width / 2 - 100, this.height / 2 - 10, 200, 20).build());

        this.addRenderableWidget(Button.builder(Component.translatable("justkeys.button.delete"), btn -> {
            if (!confirmingDelete) {
                confirmingDelete = true;
                btn.setMessage(Component.translatable("justkeys.button.delete_confirm"));
            } else {
                if (!ProfileManager.deleteProfile(profileName)) {
                    errorMessage = Component.translatable("justkeys.error.io");
                    return;
                }
                this.minecraft.gui.setScreen(new ProfileSelectScreen(this.parent));
            }
        }).bounds(this.width / 2 - 100, this.height / 2 + 15, 200, 20).build());

        this.addRenderableWidget(Button.builder(Component.translatable("justkeys.button.back"), btn ->
                        this.minecraft.gui.setScreen(new ProfileSelectScreen(this.parent)))
                .bounds(this.width / 2 - 100, this.height / 2 + 45, 200, 20).build());
    }

    private void rename() {
        String newName = this.nameField.getValue().trim();
        if (newName.isEmpty() || newName.equals(profileName)) {
            this.minecraft.gui.setScreen(new ProfileSelectScreen(this.parent));
            return;
        }
        if (!ProfileNames.isValid(newName)) {
            this.errorMessage = Component.translatable("justkeys.error.name_invalid");
            return;
        }
        // A change of letter case only ("Main" -> "main") is a legal rename of the same profile.
        if (!newName.equalsIgnoreCase(profileName) && ProfileManager.nameTaken(newName)) {
            this.errorMessage = Component.translatable("justkeys.error.name_exists");
            return;
        }
        if (!ProfileManager.renameProfile(profileName, newName)) {
            this.errorMessage = Component.translatable("justkeys.error.io");
            return;
        }
        this.minecraft.gui.setScreen(new ProfileSelectScreen(this.parent));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        if (errorMessage != null) {
            graphics.centeredText(this.font, errorMessage,
                    this.width / 2, this.height / 2 + 70, 0xFFFF5555);
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.isConfirmation()) {
            rename();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(new ProfileSelectScreen(this.parent));
    }
}