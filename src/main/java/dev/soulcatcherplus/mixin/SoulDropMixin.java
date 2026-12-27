// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(net.minecraft.server.level.ServerPlayer.class)
abstract class SoulDropMixin {
    @Inject(method = "drop(Lnet/minecraft/world/item/ItemStack;ZLnet/minecraft/util/Prediction;)Lnet/minecraft/world/entity/item/ItemEntity;", at = @At("RETURN"))
    private void rememberOwner(CallbackInfoReturnable<net.minecraft.world.entity.item.ItemEntity> ci) {
        var item = ci.getReturnValue();
        if (item != null && item.getItem().getItem() instanceof dev.soulcatcherplus.item.InactiveSoulScroll)
            item.setThrower((net.minecraft.server.level.ServerPlayer)(Object)this);
    }
}
