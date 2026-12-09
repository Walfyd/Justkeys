package com.walfyd.justkeys.justkeys.client;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.walfyd.justkeys.justkeys.ProfileNames;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

/** Client entrypoint: registers key bindings, the HUD overlay, tick handling and /keybinds. */
public class KeybindProfilesClient implements ClientModInitializer {
    private static final KeyBinding.Category CATEGORY =
            KeyBinding.Category.create(Identifier.of("justkeys", "main"));

    private static KeyBinding radialMenuKey;

    @Override
    public void onInitializeClient() {
        // TODO(owner decision): this binding is registered but has no handler yet (it was already unused
        // in 0.2.0). Switching currently works only through the per-profile hotkeys set in the profile screen.
        KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.justkeys.cycle",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_F6,
                CATEGORY
        ));

        radialMenuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.justkeys.radial_menu",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_LEFT_ALT,
                CATEGORY
        ));

        HudRenderCallback.EVENT.register((drawContext, tickCounter) -> RadialMenuRenderer.render(drawContext));

        ClientLifecycleEvents.CLIENT_STOPPING.register(client ->
                ProfileManager.updateProfileBindings(ProfileManager.getActiveProfile()));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            ProfileManager.checkProfileHotkeys();
            updateRadialMenu(client);
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommandManager.literal("keybinds")
                        .then(ClientCommandManager.literal("save")
                                .then(ClientCommandManager.argument("name", StringArgumentType.string())
                                        .executes(ctx -> {
                                            String name = StringArgumentType.getString(ctx, "name").trim();
                                            if (!ProfileNames.isValid(name)) {
                                                ctx.getSource().sendError(Text.translatable("justkeys.error.name_invalid"));
                                                return 0;
                                            }
                                            if (!ProfileManager.saveCurrentAsProfile(name)) {
                                                ctx.getSource().sendError(Text.translatable("justkeys.error.io"));
                                                return 0;
                                            }
                                            ctx.getSource().sendFeedback(Text.translatable("justkeys.message.profile_saved", name));
                                            return 1;
                                        })))
                        .then(ClientCommandManager.literal("load")
                                .then(ClientCommandManager.argument("name", StringArgumentType.string())
                                        .executes(ctx -> {
                                            String name = StringArgumentType.getString(ctx, "name").trim();
                                            if (!ProfileManager.applyProfile(name)) {
                                                ctx.getSource().sendError(Text.translatable("justkeys.error.not_found", name));
                                                return 0;
                                            }
                                            ctx.getSource().sendFeedback(Text.translatable("justkeys.message.profile_loaded", name));
                                            return 1;
                                        })))
                        .then(ClientCommandManager.literal("list")
                                .executes(ctx -> {
                                    var names = ProfileManager.listProfiles();
                                    ctx.getSource().sendFeedback(names.isEmpty()
                                            ? Text.translatable("justkeys.message.no_profiles")
                                            : Text.literal(String.join(", ", names)));
                                    return 1;
                                }))));
    }

    /** Holding the radial menu key opens the menu; it closes on release or when a screen opens. */
    private static void updateRadialMenu(MinecraftClient client) {
        boolean wanted = radialMenuKey.isPressed() && client.currentScreen == null && client.player != null;
        if (wanted && !RadialMenuManager.isOpen()) {
            RadialMenuManager.open();
        } else if (!wanted && RadialMenuManager.isOpen()) {
            RadialMenuManager.close();
        }
    }
}
