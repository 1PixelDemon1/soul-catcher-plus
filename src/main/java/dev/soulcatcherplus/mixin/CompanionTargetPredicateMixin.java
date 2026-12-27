// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin;

import dev.soulcatcherplus.companion.CompanionBrain;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = TargetingConditions.class)
public abstract class CompanionTargetPredicateMixin {
    @Shadow(remap = true) private boolean allowNonAttackable;

    @Inject(method = {"test"}, at = @At("HEAD"), cancellable = true)
    private void soulcatcherplus$protectAllies(LivingEntity attacker, LivingEntity target,
            CallbackInfoReturnable<Boolean> callback) {
        // Keep social sensors that deliberately accept non-attackable entities intact.
        if (!allowNonAttackable && CompanionBrain.isFriendlyTarget(attacker, target)) callback.setReturnValue(false);
    }
}
