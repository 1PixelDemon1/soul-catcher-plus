// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Mob.class)
abstract class SoulMobMixin {
    @ModifyVariable(method = "setTarget", at = @At("HEAD"), argsOnly = true)
    private LivingEntity validateTarget(LivingEntity target) {
        return dev.soulcatcherplus.event.SoulEvents.target((Mob)(Object)this, target);
    }

    @Inject(method = "convertTo", at = @At("HEAD"), cancellable = true)
    private void preventConversion(CallbackInfoReturnable<Mob> ci) {
        if (dev.soulcatcherplus.companion.CompanionBrain.isSoul((Mob)(Object)this)) ci.setReturnValue(null);
    }
}
