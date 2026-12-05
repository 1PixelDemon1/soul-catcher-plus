// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin;

import dev.soulcatcherplus.companion.CompanionBrain;
import net.minecraft.entity.EntityPredicate;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = EntityPredicate.class, remap = false)
public abstract class CompanionTargetPredicateMixin {
    @Shadow(aliases = "field_221021_f") private boolean allowNonAttackable;

    @Inject(method = {"test", "func_221015_a"}, at = @At("HEAD"), cancellable = true, remap = false)
    private void soulcatcherplus$protectAllies(LivingEntity attacker, LivingEntity target,
            CallbackInfoReturnable<Boolean> callback) {
        // Keep social sensors that deliberately accept non-attackable entities intact.
        if (!allowNonAttackable && CompanionBrain.isFriendlyTarget(attacker, target)) callback.setReturnValue(false);
    }
}
