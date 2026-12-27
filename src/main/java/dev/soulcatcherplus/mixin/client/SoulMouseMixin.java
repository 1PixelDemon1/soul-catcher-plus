// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(net.minecraft.client.MouseHandler.class)
abstract class SoulMouseMixin {
    @Inject(method = "onButton", at = @At("HEAD"))
    private void onClick(long window, net.minecraft.client.input.MouseButtonInfo info, int action, CallbackInfo ci) {
        dev.soulcatcherplus.client.ClientControls.mouse(action, info);
    }
}
