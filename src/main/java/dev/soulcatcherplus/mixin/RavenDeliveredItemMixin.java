// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin;

import dev.soulcatcherplus.entity.RavenItemDelivery;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ItemEntity.class)
public abstract class RavenDeliveredItemMixin implements RavenItemDelivery.PickupTarget {
    @org.spongepowered.asm.mixin.Shadow(remap = true)
    private java.util.UUID target;
    @Override public java.util.UUID soulcatcherplus$pickupTarget() { return target; }
    // Entity soul data is not copied by native stack merging: keep the pickup guard attached.
    @Inject(method = {"isMergable()Z"}, at = @At("HEAD"), cancellable = true, require = 1)
    private void soulcatcherplus$keepDeliveredLootSeparate(CallbackInfoReturnable<Boolean> callback) {
        if (RavenItemDelivery.isProtected((ItemEntity)(Object)this)) callback.setReturnValue(false);
    }
}
