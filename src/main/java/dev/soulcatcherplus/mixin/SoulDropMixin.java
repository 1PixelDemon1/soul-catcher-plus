// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

@Mixin(Player.class)
abstract class SoulDropMixin {
    @Inject(method = "drop(Lnet/minecraft/world/item/ItemStack;ZZ)Lnet/minecraft/world/entity/item/ItemEntity;", at = @At("RETURN"))
    private void rememberOwner(ItemStack stack, boolean random, boolean trace, CallbackInfoReturnable<ItemEntity> ci) {
        ItemEntity item = ci.getReturnValue();
        if (item != null && item.getItem().getItem() instanceof dev.soulcatcherplus.item.InactiveSoulScroll)
            item.setThrower(((Player)(Object)this).getUUID());
    }
}
