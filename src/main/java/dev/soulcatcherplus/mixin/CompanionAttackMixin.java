// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin;

import dev.soulcatcherplus.companion.CompanionBrain;
import dev.soulcatcherplus.pylon.PylonSouls;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = LivingEntity.class, remap = false)
public abstract class CompanionAttackMixin {
    @Shadow(remap = true) protected Player lastHurtByPlayer;
    @Shadow(remap = true) protected int lastHurtByPlayerTime;

    // The second death check follows vanilla tameable credit and precedes loot and XP.
    @Inject(method = {"hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z", "m_6469_(Lnet/minecraft/world/damagesource/DamageSource;F)Z"},
        at = {
            @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isDeadOrDying()Z", ordinal = 1),
            @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;m_21224_()Z", ordinal = 1)
        }, remap = false, require = 1)
    private void soulcatcherplus$creditOwner(DamageSource source, float amount, CallbackInfoReturnable<Boolean> callback) {
        var attacker = source.getEntity();
        if (attacker == null || attacker.level().isClientSide || !CompanionBrain.isSoul(attacker)
                || PylonSouls.isPylon(attacker)) return;
        // Vanilla keeps the timer even when the owner is offline.
        lastHurtByPlayer = attacker.getServer().getPlayerList().getPlayer(CompanionBrain.owner(attacker));
        lastHurtByPlayerTime = 100; // Vanilla tameable credit lasts five seconds.
    }

    @Inject(method = {"canAttack(Lnet/minecraft/world/entity/LivingEntity;)Z", "m_6779_(Lnet/minecraft/world/entity/LivingEntity;)Z"},
        at = @At("HEAD"), cancellable = true, remap = false)
    private void soulcatcherplus$protectAllies(LivingEntity target, CallbackInfoReturnable<Boolean> callback) {
        if (CompanionBrain.isFriendlyTarget((LivingEntity) (Object) this, target)) callback.setReturnValue(false);
    }
}
