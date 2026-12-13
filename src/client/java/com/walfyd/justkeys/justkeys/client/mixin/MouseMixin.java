package com.walfyd.justkeys.justkeys.client.mixin;

import com.walfyd.justkeys.justkeys.client.RadialMenuManager;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public class MouseMixin {

    @Shadow private double accumulatedDX;
    @Shadow private double accumulatedDY;

    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void justkeys$blockScrollDuringRadial(long handle, double xoffset, double yoffset, CallbackInfo ci) {
        if (RadialMenuManager.isOpen()) {
            ci.cancel();
        }
    }

    @Inject(method = "turnPlayer", at = @At("HEAD"), cancellable = true)
    private void justkeys$interceptUpdateMouse(double mousea, CallbackInfo ci) {
        if (RadialMenuManager.isOpen()) {
            RadialMenuManager.addMouseDelta(this.accumulatedDX, this.accumulatedDY);
            ci.cancel(); // отменяем поворот камеры игрока
        }
    }
}