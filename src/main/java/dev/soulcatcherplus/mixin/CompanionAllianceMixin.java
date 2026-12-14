// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin;

import dev.soulcatcherplus.companion.CompanionBrain;
import net.minecraft.entity.Entity;
import net.minecraft.entity.MobEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Sweeping attacks skip allies but do not fire a player attack event for secondary hits. */
@Mixin(value = Entity.class, remap = false)
public abstract class CompanionAllianceMixin {
    @Inject(method = {"isAlliedTo(Lnet/minecraft/entity/Entity;)Z", "func_184191_r(Lnet/minecraft/entity/Entity;)Z"},
        at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void soulcatcherplus$recognizeOwnedSoul(Entity target, CallbackInfoReturnable<Boolean> result) {
        // The nested team check is player-to-player, so it skips the MobEntity branch.
        if ((Object)this instanceof ServerPlayerEntity player && target instanceof MobEntity
                && CompanionBrain.isProtectedSoul(player, target))
            result.setReturnValue(true);
    }
}
