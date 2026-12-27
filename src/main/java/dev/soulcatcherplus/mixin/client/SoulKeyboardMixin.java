// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(net.minecraft.client.KeyboardHandler.class)
abstract class SoulKeyboardMixin {
    @Inject(method = "keyPress", at = @At("HEAD"))
    private void onKey(long window, int key, int scan, int action, int modifiers, CallbackInfo ci) {
        if (window == net.minecraft.client.Minecraft.getInstance().getWindow().getWindow()) {
            dev.soulcatcherplus.client.ClientControls.key(key, scan, action);
        }
    }
}
