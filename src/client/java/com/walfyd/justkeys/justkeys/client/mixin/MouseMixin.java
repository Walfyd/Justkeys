package com.walfyd.justkeys.justkeys.client.mixin;

import com.walfyd.justkeys.justkeys.client.RadialMenuManager;
import net.minecraft.client.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mouse.class)
public class MouseMixin {

    @Shadow private double cursorDeltaX;
    @Shadow private double cursorDeltaY;

    @Inject(method = "onMouseScroll", at = @At("HEAD"), cancellable = true)
    private void justkeys$blockScrollDuringRadial(long window, double horizontal, double vertical, CallbackInfo ci) {
        if (RadialMenuManager.isOpen()) {
            ci.cancel();
        }
    }

    @Inject(method = "updateMouse", at = @At("HEAD"), cancellable = true)
    private void justkeys$interceptUpdateMouse(double timeDelta, CallbackInfo ci) {
        if (RadialMenuManager.isOpen()) {
            RadialMenuManager.addMouseDelta(this.cursorDeltaX, this.cursorDeltaY);
            ci.cancel(); // отменяем поворот камеры игрока
        }
    }
}