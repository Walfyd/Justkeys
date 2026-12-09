package com.walfyd.justkeys.justkeys.client;

import com.walfyd.justkeys.justkeys.ProfileNames;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

public class CreateProfileScreen extends Screen {
    private final Screen parent;
    private TextFieldWidget nameField;
    private Text errorMessage = null;

    public CreateProfileScreen(Screen parent) {
        super(Text.translatable("justkeys.screen.create.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.nameField = new TextFieldWidget(this.textRenderer,
                this.width / 2 - 100, this.height / 2 - 20, 200, 20,
                Text.translatable("justkeys.field.name"));
        this.nameField.setMaxLength(ProfileNames.MAX_LENGTH);
        this.addDrawableChild(this.nameField);
        this.setInitialFocus(this.nameField);

        this.addDrawableChild(ButtonWidget.builder(Text.translatable("justkeys.button.save"), btn -> save())
                .dimensions(this.width / 2 - 100, this.height / 2 + 10, 95, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.translatable("justkeys.button.cancel"), btn ->
                        this.client.setScreen(this.parent))
                .dimensions(this.width / 2 + 5, this.height / 2 + 10, 95, 20).build());
    }

    private void save() {
        String name = this.nameField.getText().trim();
        if (name.isEmpty()) return;

        if (!ProfileNames.isValid(name)) {
            errorMessage = Text.translatable("justkeys.error.name_invalid");
            return;
        }
        if (ProfileManager.nameTaken(name)) {
            errorMessage = Text.translatable("justkeys.error.name_exists");
            return;
        }
        if (!ProfileManager.saveCurrentAsProfile(name)) {
            errorMessage = Text.translatable("justkeys.error.io");
            return;
        }
        this.client.setScreen(new ProfileSelectScreen(this.parent));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        if (errorMessage != null) {
            context.drawCenteredTextWithShadow(this.textRenderer, errorMessage,
                    this.width / 2, this.height / 2 + 40, 0xFFFF5555);
        }
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (input.key() == 257) { // Enter
            save();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public void close() {
        this.client.setScreen(this.parent);
    }
}
