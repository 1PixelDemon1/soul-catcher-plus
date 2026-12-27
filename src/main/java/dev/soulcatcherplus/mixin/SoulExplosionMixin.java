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
import net.minecraft.world.level.Explosion;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

@Mixin(Explosion.class)
abstract class SoulExplosionMixin {
    @ModifyExpressionValue(method = "explode", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/Level;getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"))
    private List<Entity> protectAllies(List<Entity> targets) {
        Explosion explosion = (Explosion)(Object)this;
        if (explosion.getIndirectSourceEntity() instanceof Mob mob && VanillaBossEvents.isSoulBoss(mob)) {
            explosion.clearToBlow();
            targets.removeIf(target -> VanillaBossEvents.allied(mob, target));
        }
        return targets;
    }
}
