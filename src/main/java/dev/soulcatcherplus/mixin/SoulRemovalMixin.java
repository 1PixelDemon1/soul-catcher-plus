// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(net.minecraft.server.level.ServerLevel.class)
abstract class SoulRemovalMixin {
    @Inject(method = "onEntityRemoved", at = @At("TAIL"))
    private void leave(net.minecraft.world.entity.Entity entity, CallbackInfo ci) {
        dev.soulcatcherplus.event.SoulEvents.leave(entity, (net.minecraft.server.level.ServerLevel)(Object)this);
    }
}
