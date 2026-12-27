// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.util.List;
import dev.soulcatcherplus.event.VanillaBossEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ServerExplosion;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

@Mixin(ServerExplosion.class)
abstract class SoulExplosionMixin {
    @ModifyExpressionValue(method = "hurtEntities", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/level/ServerLevel;getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"))
    private List<Entity> protectAllies(List<Entity> targets) {
        if (((ServerExplosion)(Object)this).getIndirectSourceEntity() instanceof Mob mob && VanillaBossEvents.isSoulBoss(mob))
            targets.removeIf(target -> VanillaBossEvents.allied(mob, target));
        return targets;
    }

    @Inject(method = "calculateExplodedPositions", at = @At("HEAD"), cancellable = true)
    private void protectBlocks(CallbackInfoReturnable<List<net.minecraft.core.BlockPos>> ci) {
        if (VanillaBossEvents.isSoulBoss(((ServerExplosion)(Object)this).getIndirectSourceEntity()))
            ci.setReturnValue(new java.util.ArrayList<>());
    }
}
