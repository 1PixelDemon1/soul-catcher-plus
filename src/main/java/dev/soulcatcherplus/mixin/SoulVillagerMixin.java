// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.Villager;
import dev.soulcatcherplus.companion.CompanionBrain;

@Mixin(net.minecraft.world.entity.monster.Zombie.class)
abstract class SoulVillagerMixin {
    @Inject(method = "wasKilled", at = @At("HEAD"), cancellable = true)
    private void preventInfection(net.minecraft.server.level.ServerLevel level, LivingEntity victim, CallbackInfoReturnable<Boolean> ci) {
        if (victim instanceof Villager && CompanionBrain.isSoul(victim)) ci.setReturnValue(true);
    }
}
