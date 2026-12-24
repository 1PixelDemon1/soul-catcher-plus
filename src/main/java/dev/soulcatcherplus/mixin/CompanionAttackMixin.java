// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin;

import dev.soulcatcherplus.companion.CompanionBrain;
import dev.soulcatcherplus.pylon.PylonSouls;
import net.minecraft.util.DamageSource;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = LivingEntity.class, remap = false)
public abstract class CompanionAttackMixin {
    @Shadow(remap = true) protected PlayerEntity lastHurtByPlayer;
    @Shadow(remap = true) protected int lastHurtByPlayerTime;

    // The second death check follows vanilla tameable credit and precedes loot and XP.
    @Inject(method = {"hurt(Lnet/minecraft/util/DamageSource;F)Z", "func_70097_a(Lnet/minecraft/util/DamageSource;F)Z"},
        at = {
            @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;isDeadOrDying()Z", ordinal = 1),
            @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;func_233643_dh_()Z", ordinal = 1)
        }, remap = false, require = 1)
    private void soulcatcherplus$creditOwner(DamageSource source, float amount, CallbackInfoReturnable<Boolean> callback) {
        var attacker = source.getEntity();
        if (attacker == null || attacker.level.isClientSide || !CompanionBrain.isSoul(attacker)
                || PylonSouls.isPylon(attacker)) return;
        // Vanilla keeps the timer even when the owner is offline.
        lastHurtByPlayer = attacker.getServer().getPlayerList().getPlayer(CompanionBrain.owner(attacker));
        lastHurtByPlayerTime = 100; // Vanilla tameable credit lasts five seconds.
    }

    @Inject(method = {"canAttack(Lnet/minecraft/entity/LivingEntity;)Z", "func_213336_c(Lnet/minecraft/entity/LivingEntity;)Z"},
        at = @At("HEAD"), cancellable = true, remap = false)
    private void soulcatcherplus$protectAllies(LivingEntity target, CallbackInfoReturnable<Boolean> callback) {
        if (CompanionBrain.isFriendlyTarget((LivingEntity) (Object) this, target)) callback.setReturnValue(false);
    }
}
