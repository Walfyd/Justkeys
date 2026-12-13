package com.walfyd.justkeys.justkeys.client.mixin;

import com.walfyd.justkeys.justkeys.client.ProfileSelectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.function.Supplier;

@Mixin(OptionsScreen.class)
public class OptionsScreenMixin {

    @ModifyArg(
            method = "init",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/screens/options/OptionsScreen;openScreenButton(Lnet/minecraft/network/chat/Component;Ljava/util/function/Supplier;)Lnet/minecraft/client/gui/components/Button;",
                    ordinal = 3
            ),
            index = 1
    )
    private Supplier<Screen> justkeys$replaceControlsButton(Supplier<Screen> original) {
        return () -> new ProfileSelectScreen((Screen) (Object) this);
    }
}