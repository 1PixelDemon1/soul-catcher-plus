// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;

@Mixin(ItemEntity.class)
abstract class SoulPickupMixin {
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void fallenScroll(CallbackInfo ci) {
        ItemEntity item = (ItemEntity)(Object)this;
        if (item.getItem().getItem() instanceof dev.soulcatcherplus.item.InactiveSoulScroll scroll
                && scroll.onEntityItemUpdate(item.getItem(), item)) ci.cancel();
    }

    @Inject(method = "playerTouch", at = @At("HEAD"), cancellable = true)
    private void protectDelivery(Player player, CallbackInfo ci) {
        ItemEntity item = (ItemEntity)(Object)this;
        if (dev.soulcatcherplus.entity.RavenItemDelivery.guardCreativeOverflow(player, item)
                || dev.soulcatcherplus.integration.PatchouliGuide.protectCreativeOverflow(player, item.getItem())) ci.cancel();
    }
}
