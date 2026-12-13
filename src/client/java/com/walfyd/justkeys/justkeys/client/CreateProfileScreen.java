package com.walfyd.justkeys.justkeys.client;

import com.walfyd.justkeys.justkeys.ProfileNames;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

public class CreateProfileScreen extends Screen {
    private final Screen parent;
    private EditBox nameField;
    private Component errorMessage = null;

    public CreateProfileScreen(Screen parent) {
        super(Component.translatable("justkeys.screen.create.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.nameField = new EditBox(this.font,
                this.width / 2 - 100, this.height / 2 - 20, 200, 20,
                Component.translatable("justkeys.field.name"));
        this.nameField.setMaxLength(ProfileNames.MAX_LENGTH);
        this.addRenderableWidget(this.nameField);
        this.setInitialFocus(this.nameField);

        this.addRenderableWidget(Button.builder(Component.translatable("justkeys.button.save"), btn -> save())
                .bounds(this.width / 2 - 100, this.height / 2 + 10, 95, 20).build());

        this.addRenderableWidget(Button.builder(Component.translatable("justkeys.button.cancel"), btn ->
                        this.minecraft.gui.setScreen(this.parent))
                .bounds(this.width / 2 + 5, this.height / 2 + 10, 95, 20).build());
    }

    private void save() {
        String name = this.nameField.getValue().trim();
        if (name.isEmpty()) return;

        if (!ProfileNames.isValid(name)) {
            errorMessage = Component.translatable("justkeys.error.name_invalid");
            return;
        }
        if (ProfileManager.nameTaken(name)) {
            errorMessage = Component.translatable("justkeys.error.name_exists");
            return;
        }
        if (!ProfileManager.saveCurrentAsProfile(name)) {
            errorMessage = Component.translatable("justkeys.error.io");
            return;
        }
        this.minecraft.gui.setScreen(new ProfileSelectScreen(this.parent));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        if (errorMessage != null) {
            graphics.centeredText(this.font, errorMessage,
                    this.width / 2, this.height / 2 + 40, 0xFFFF5555);
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.isConfirmation()) {
            save();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(this.parent);
    }
}
