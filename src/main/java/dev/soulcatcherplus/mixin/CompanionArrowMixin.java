// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin;

import dev.soulcatcherplus.companion.CompanionBrain;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.AbstractArrowEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A piercing arrow retries the same target if its impact event is simply cancelled. */
@Mixin(value = AbstractArrowEntity.class, remap = false)
public abstract class CompanionArrowMixin {
    @Inject(method = {"canHitEntity(Lnet/minecraft/entity/Entity;)Z", "func_230298_a_(Lnet/minecraft/entity/Entity;)Z"},
        at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private void soulcatcherplus$skipFriendlySouls(Entity target, CallbackInfoReturnable<Boolean> result) {
        if (result.getReturnValueZ() && CompanionBrain.isProtectedSoul(((AbstractArrowEntity)(Object)this).getOwner(), target))
            result.setReturnValue(false);
    }
}
