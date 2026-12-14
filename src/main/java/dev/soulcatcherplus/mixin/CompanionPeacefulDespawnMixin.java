// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin;

import dev.soulcatcherplus.companion.CompanionBrain;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// The Wither overrides the normal mob despawn check without calling it.
@Mixin(value = {Mob.class, WitherBoss.class}, remap = false)
public abstract class CompanionPeacefulDespawnMixin {
    @Inject(method = {"checkDespawn()V", "m_6043_()V"}, at = @At("HEAD"), cancellable = true, remap = false)
    private void soulcatcherplus$keepSoulInPeaceful(CallbackInfo callback) {
        Mob mob = (Mob)(Object)this;
        if (mob.level().getDifficulty() == Difficulty.PEACEFUL && CompanionBrain.isSoul(mob)) {
            callback.cancel();
        }
    }
}
