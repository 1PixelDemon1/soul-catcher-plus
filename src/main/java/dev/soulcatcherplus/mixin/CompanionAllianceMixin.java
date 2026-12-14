// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin;

import dev.soulcatcherplus.companion.CompanionBrain;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Sweeping attacks skip allies but do not fire a player attack event for secondary hits. */
@Mixin(value = Entity.class, remap = false)
public abstract class CompanionAllianceMixin {
    @Inject(method = {"isAlliedTo(Lnet/minecraft/world/entity/Entity;)Z", "m_7307_(Lnet/minecraft/world/entity/Entity;)Z"},
        at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void soulcatcherplus$recognizeOwnedSoul(Entity target, CallbackInfoReturnable<Boolean> result) {
        // The nested team check is player-to-player, so it skips the Mob branch.
        if ((Object)this instanceof ServerPlayer player && target instanceof Mob
                && CompanionBrain.isProtectedSoul(player, target))
            result.setReturnValue(true);
    }
}
