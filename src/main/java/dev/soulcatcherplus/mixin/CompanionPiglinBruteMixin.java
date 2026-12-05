// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin;

import dev.soulcatcherplus.companion.CompanionBrain;
import java.util.Optional;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.monster.piglin.AbstractPiglinEntity;
import net.minecraft.entity.monster.piglin.PiglinBruteBrain;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = PiglinBruteBrain.class, remap = false)
public abstract class CompanionPiglinBruteMixin {
    @Inject(method = {"findNearestValidAttackTarget", "func_242349_a"}, at = @At("HEAD"),
        cancellable = true, remap = false)
    private static void soulcatcherplus$useCompanionTarget(AbstractPiglinEntity piglin,
            CallbackInfoReturnable<Optional<? extends LivingEntity>> callback) {
        if (CompanionBrain.isSoul(piglin)) {
            callback.setReturnValue(Optional.ofNullable(piglin.getTarget())
                .filter(target -> CompanionBrain.canAttack(piglin, target)));
        }
    }
}
