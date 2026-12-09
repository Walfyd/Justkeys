package com.walfyd.justkeys.justkeys.client;

import com.walfyd.justkeys.justkeys.ProfileNames;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

public class EditProfileScreen extends Screen {
    private final Screen parent;
    private final String profileName;
    private TextFieldWidget nameField;
    private boolean confirmingDelete = false;
    private Text errorMessage = null;

    public EditProfileScreen(Screen parent, String profileName) {
        super(Text.translatable("justkeys.screen.edit.title"));
        this.parent = parent;
        this.profileName = profileName;
    }

    @Override
    protected void init() {
        this.nameField = new TextFieldWidget(this.textRenderer,
                this.width / 2 - 100, this.height / 2 - 40, 200, 20,
                Text.translatable("justkeys.field.name"));
        this.nameField.setMaxLength(ProfileNames.MAX_LENGTH);
        this.nameField.setText(profileName);
        this.addDrawableChild(this.nameField);

        this.addDrawableChild(ButtonWidget.builder(Text.translatable("justkeys.button.rename"), btn -> rename())
                .dimensions(this.width / 2 - 100, this.height / 2 - 10, 200, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.translatable("justkeys.button.delete"), btn -> {
            if (!confirmingDelete) {
                confirmingDelete = true;
                btn.setMessage(Text.translatable("justkeys.button.delete_confirm"));
            } else {
                if (!ProfileManager.deleteProfile(profileName)) {
                    errorMessage = Text.translatable("justkeys.error.io");
                    return;
                }
                this.client.setScreen(new ProfileSelectScreen(this.parent));
            }
        }).dimensions(this.width / 2 - 100, this.height / 2 + 15, 200, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.translatable("justkeys.button.back"), btn ->
                        this.client.setScreen(new ProfileSelectScreen(this.parent)))
                .dimensions(this.width / 2 - 100, this.height / 2 + 45, 200, 20).build());
    }

    private void rename() {
        String newName = this.nameField.getText().trim();
        if (newName.isEmpty() || newName.equals(profileName)) {
            this.client.setScreen(new ProfileSelectScreen(this.parent));
            return;
        }
        if (!ProfileNames.isValid(newName)) {
            this.errorMessage = Text.translatable("justkeys.error.name_invalid");
            return;
        }
        // A change of letter case only ("Main" -> "main") is a legal rename of the same profile.
        if (!newName.equalsIgnoreCase(profileName) && ProfileManager.nameTaken(newName)) {
            this.errorMessage = Text.translatable("justkeys.error.name_exists");
            return;
        }
        if (!ProfileManager.renameProfile(profileName, newName)) {
            this.errorMessage = Text.translatable("justkeys.error.io");
            return;
        }
        this.client.setScreen(new ProfileSelectScreen(this.parent));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        if (errorMessage != null) {
            context.drawCenteredTextWithShadow(this.textRenderer, errorMessage,
                    this.width / 2, this.height / 2 + 70, 0xFFFF5555);
        }
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (input.key() == 257) { // Enter
            rename();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public void close() {
        this.client.setScreen(new ProfileSelectScreen(this.parent));
    }
}