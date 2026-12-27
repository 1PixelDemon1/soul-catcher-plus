// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(net.minecraft.world.entity.monster.ZombieVillager.class)
abstract class SoulCureMixin {
    @Inject(method = {"startConverting", "finishConversion"}, at = @At("HEAD"), cancellable = true)
    private void preventCure(CallbackInfo ci) {
        if (dev.soulcatcherplus.companion.CompanionBrain.isSoul((net.minecraft.world.entity.Entity)(Object)this)) ci.cancel();
    }
}
