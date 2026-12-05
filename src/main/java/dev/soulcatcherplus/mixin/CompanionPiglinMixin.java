// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin;

import dev.soulcatcherplus.companion.CompanionBrain;
import java.util.Optional;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.monster.piglin.PiglinEntity;
import net.minecraft.entity.monster.piglin.PiglinTasks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = PiglinTasks.class, remap = false)
public abstract class CompanionPiglinMixin {
    @Inject(method = {"findNearestValidAttackTarget", "func_234526_m_"}, at = @At("HEAD"),
        cancellable = true, remap = false)
    private static void soulcatcherplus$useCompanionTarget(PiglinEntity piglin,
            CallbackInfoReturnable<Optional<? extends LivingEntity>> callback) {
        if (CompanionBrain.isSoul(piglin)) {
            callback.setReturnValue(Optional.ofNullable(piglin.getTarget())
                .filter(target -> CompanionBrain.canAttack(piglin, target)));
        }
    }
}
