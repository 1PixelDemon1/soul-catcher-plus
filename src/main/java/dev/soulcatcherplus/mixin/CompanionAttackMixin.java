// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin;

import dev.soulcatcherplus.companion.CompanionBrain;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = LivingEntity.class, remap = false)
public abstract class CompanionAttackMixin {
    @Inject(method = {"canAttack(Lnet/minecraft/world/entity/LivingEntity;)Z", "m_6779_(Lnet/minecraft/world/entity/LivingEntity;)Z"},
        at = @At("HEAD"), cancellable = true, remap = false)
    private void soulcatcherplus$protectAllies(LivingEntity target, CallbackInfoReturnable<Boolean> callback) {
        if (CompanionBrain.isFriendlyTarget((LivingEntity) (Object) this, target)) callback.setReturnValue(false);
    }
}
