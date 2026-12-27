// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(net.minecraft.server.level.ServerPlayer.class)
abstract class SoulPlayerDeathMixin {
    @Inject(method = "die", at = @At("HEAD"))
    private void recall(CallbackInfo ci) {
        dev.soulcatcherplus.companion.SoulService.recallAll((net.minecraft.server.level.ServerPlayer)(Object)this);
    }
}
