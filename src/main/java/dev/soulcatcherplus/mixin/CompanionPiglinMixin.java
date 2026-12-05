// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin;

import dev.soulcatcherplus.companion.CompanionBrain;
import java.util.Optional;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = PiglinAi.class, remap = false)
public abstract class CompanionPiglinMixin {
    @Inject(method = "findNearestValidAttackTarget", at = @At("HEAD"),
        cancellable = true, remap = false)
    private static void soulcatcherplus$useCompanionTarget(net.minecraft.server.level.ServerLevel level, Piglin piglin,
            CallbackInfoReturnable<Optional<? extends LivingEntity>> callback) {
        if (CompanionBrain.isSoul(piglin)) {
            callback.setReturnValue(Optional.ofNullable(piglin.getTarget())
                .filter(target -> CompanionBrain.canAttack(piglin, target)));
        }
    }
}
