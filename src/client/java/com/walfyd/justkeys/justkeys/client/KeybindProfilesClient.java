package com.walfyd.justkeys.justkeys.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.walfyd.justkeys.justkeys.ProfileNames;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Client entrypoint: registers key bindings, the HUD overlay, tick handling and /keybinds. */
public class KeybindProfilesClient implements ClientModInitializer {
    private static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath("justkeys", "main"));

    private static KeyMapping radialMenuKey;

    @Override
    public void onInitializeClient() {
        // TODO(owner decision): this binding is registered but has no handler yet (it was already unused
        // in 0.2.0). Switching currently works only through the per-profile hotkeys set in the profile screen.
        KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.justkeys.cycle",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_F6,
                CATEGORY
        ));

        radialMenuKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.justkeys.radial_menu",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_LALT,
                CATEGORY
        ));

        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath("justkeys", "radial_menu"),
                RadialMenuRenderer::render
        );

        ClientLifecycleEvents.CLIENT_STOPPING.register(client ->
                ProfileManager.updateProfileBindings(ProfileManager.getActiveProfile()));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            ProfileManager.checkProfileHotkeys();
            updateRadialMenu(client);
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommands.literal("keybinds")
                        .then(ClientCommands.literal("save")
                                .then(ClientCommands.argument("name", StringArgumentType.string())
                                        .executes(ctx -> {
                                            String name = StringArgumentType.getString(ctx, "name").trim();
                                            if (!ProfileNames.isValid(name)) {
                                                ctx.getSource().sendError(Component.translatable("justkeys.error.name_invalid"));
                                                return 0;
                                            }
                                            if (!ProfileManager.saveCurrentAsProfile(name)) {
                                                ctx.getSource().sendError(Component.translatable("justkeys.error.io"));
                                                return 0;
                                            }
                                            ctx.getSource().sendFeedback(Component.translatable("justkeys.message.profile_saved", name));
                                            return 1;
                                        })))
                        .then(ClientCommands.literal("load")
                                .then(ClientCommands.argument("name", StringArgumentType.string())
                                        .executes(ctx -> {
                                            String name = StringArgumentType.getString(ctx, "name").trim();
                                            if (!ProfileManager.applyProfile(name)) {
                                                ctx.getSource().sendError(Component.translatable("justkeys.error.not_found", name));
                                                return 0;
                                            }
                                            ctx.getSource().sendFeedback(Component.translatable("justkeys.message.profile_loaded", name));
                                            return 1;
                                        })))
                        .then(ClientCommands.literal("list")
                                .executes(ctx -> {
                                    var names = ProfileManager.listProfiles();
                                    ctx.getSource().sendFeedback(names.isEmpty()
                                            ? Component.translatable("justkeys.message.no_profiles")
                                            : Component.literal(String.join(", ", names)));
                                    return 1;
                                }))));
    }

    /** Holding the radial menu key opens the menu; it closes on release or when a screen opens. */
    private static void updateRadialMenu(Minecraft client) {
        boolean wanted = radialMenuKey.isDown() && client.gui.screen() == null && client.player != null;
        if (wanted && !RadialMenuManager.isOpen()) {
            RadialMenuManager.open();
        } else if (!wanted && RadialMenuManager.isOpen()) {
            RadialMenuManager.close();
        }
    }
}
