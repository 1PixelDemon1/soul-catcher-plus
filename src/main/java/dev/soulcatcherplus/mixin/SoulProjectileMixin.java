// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import dev.soulcatcherplus.event.VanillaBossEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;

@Mixin(Projectile.class)
abstract class SoulProjectileMixin {
    @Inject(method = "canHitEntity", at = @At("HEAD"), cancellable = true)
    private void protectAllies(Entity target, CallbackInfoReturnable<Boolean> ci) {
        if (((Projectile)(Object)this).getOwner() instanceof Mob mob && VanillaBossEvents.isSoulBoss(mob)
                && VanillaBossEvents.allied(mob, target)) ci.setReturnValue(false);
    }
}
