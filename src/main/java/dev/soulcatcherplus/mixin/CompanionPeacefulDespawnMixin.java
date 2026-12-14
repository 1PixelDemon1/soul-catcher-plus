// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin;

import dev.soulcatcherplus.companion.CompanionBrain;
import net.minecraft.world.Difficulty;
import net.minecraft.entity.MobEntity;
import net.minecraft.entity.boss.WitherEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// The Wither overrides the normal mob despawn check without calling it.
@Mixin(value = {MobEntity.class, WitherEntity.class}, remap = false)
public abstract class CompanionPeacefulDespawnMixin {
    @Inject(method = {"checkDespawn()V", "func_70623_bb()V"}, at = @At("HEAD"), cancellable = true, remap = false)
    private void soulcatcherplus$keepSoulInPeaceful(CallbackInfo callback) {
        MobEntity mob = (MobEntity)(Object)this;
        if (mob.level.getDifficulty() == Difficulty.PEACEFUL && CompanionBrain.isSoul(mob)) {
            callback.cancel();
        }
    }
}
