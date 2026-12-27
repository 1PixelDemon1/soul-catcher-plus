// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import dev.soulcatcherplus.event.SoulEvents;
import dev.soulcatcherplus.companion.CompanionBrain;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.damagesource.DamageSource;

@Mixin(LivingEntity.class)
abstract class SoulLivingMixin {
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void companionTick(CallbackInfo ci) {
        if (SoulEvents.tick((LivingEntity)(Object)this)) ci.cancel();
    }

    @Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
    private void protectAllies(net.minecraft.server.level.ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> ci) {
        if (SoulEvents.preventDamage((LivingEntity)(Object)this, source)) ci.setReturnValue(false);
    }

    @Inject(method = "die", at = @At("HEAD"))
    private void onDeath(DamageSource source, CallbackInfo ci) {
        SoulEvents.death((LivingEntity)(Object)this, source);
    }

    @Inject(method = "dropAllDeathLoot", at = @At("HEAD"), cancellable = true)
    private void preventLoot(CallbackInfo ci) {
        if (CompanionBrain.isSoul((LivingEntity)(Object)this)) ci.cancel();
    }
}
