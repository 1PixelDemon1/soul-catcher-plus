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
    @Inject(method = "resolvePlayerResponsibleForDamage", at = @At("HEAD"), remap = false)
    private void soulcatcherplus$creditOwner(net.minecraft.world.damagesource.DamageSource source,
            CallbackInfoReturnable<net.minecraft.world.entity.player.Player> callback) {
        var attacker = source.getEntity();
        if (attacker != null && CompanionBrain.isSoul(attacker) && !dev.soulcatcherplus.pylon.PylonSouls.isPylon(attacker))
            ((LivingEntity)(Object)this).setLastHurtByPlayer(CompanionBrain.owner(attacker), 100);
    }

    @Inject(method = "canAttack(Lnet/minecraft/world/entity/LivingEntity;)Z",
        at = @At("HEAD"), cancellable = true, remap = false)
    private void soulcatcherplus$protectAllies(LivingEntity target, CallbackInfoReturnable<Boolean> callback) {
        if (CompanionBrain.isFriendlyTarget((LivingEntity) (Object) this, target)) callback.setReturnValue(false);
    }
}
