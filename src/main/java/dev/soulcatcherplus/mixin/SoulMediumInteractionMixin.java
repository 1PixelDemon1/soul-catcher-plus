// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin;

import dev.soulcatcherplus.item.SoulMedium;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.boss.dragon.EnderDragonPartEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = PlayerEntity.class, remap = false)
public abstract class SoulMediumInteractionMixin {
    // The final PASS is reached after normal entity and item interactions have both passed.
    @Inject(method = {"interactOn", "func_190775_a"}, at = @At("TAIL"), cancellable = true, remap = false)
    private void soulcatcherplus$useMedium(Entity target, Hand hand, CallbackInfoReturnable<ActionResultType> callback) {
        PlayerEntity player = (PlayerEntity) (Object) this;
        ItemStack held = player.getItemInHand(hand);
        if (!SoulMedium.isApplied(held)) return;
        if (target instanceof EnderDragonPartEntity part) target = part.parentMob;
        if (target instanceof LivingEntity living) callback.setReturnValue(SoulMedium.interact(held, player, living));
    }
}
