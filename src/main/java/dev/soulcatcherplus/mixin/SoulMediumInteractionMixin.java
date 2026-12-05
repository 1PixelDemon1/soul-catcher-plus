// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin;

import dev.soulcatcherplus.item.SoulMedium;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class SoulMediumInteractionMixin {
    // The final PASS is reached after normal entity and item interactions have both passed.
    @Inject(method = "interactOn", at = @At("TAIL"), cancellable = true )
    private void soulcatcherplus$useMedium(Entity target, InteractionHand hand, net.minecraft.world.phys.Vec3 hitLocation, CallbackInfoReturnable<InteractionResult> callback) {
        Player player = (Player) (Object) this;
        ItemStack held = player.getItemInHand(hand);
        if (!SoulMedium.isApplied(held)) return;
        if (target instanceof EnderDragonPart part) target = part.parentMob;
        if (target instanceof LivingEntity living) callback.setReturnValue(SoulMedium.interact(held, player, living));
    }
}
