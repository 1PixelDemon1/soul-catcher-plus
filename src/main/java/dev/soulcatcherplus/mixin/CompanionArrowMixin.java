// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin;

import dev.soulcatcherplus.companion.CompanionBrain;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A piercing arrow retries the same target if its impact event is simply cancelled. */
@Mixin(value = AbstractArrow.class, remap = false)
public abstract class CompanionArrowMixin {
    @Inject(method = {"canHitEntity(Lnet/minecraft/world/entity/Entity;)Z", "m_5603_(Lnet/minecraft/world/entity/Entity;)Z"},
        at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private void soulcatcherplus$skipFriendlySouls(Entity target, CallbackInfoReturnable<Boolean> result) {
        if (result.getReturnValueZ() && CompanionBrain.isProtectedSoul(((AbstractArrow)(Object)this).getOwner(), target))
            result.setReturnValue(false);
    }
}
