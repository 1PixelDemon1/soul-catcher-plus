// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import dev.soulcatcherplus.companion.CompanionBrain;
import dev.soulcatcherplus.network.SoulNetwork;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;

@Mixin(ServerEntity.class)
abstract class SoulTrackingMixin {
    @Shadow @Final private Entity entity;

    // The client must receive the spawn packet before it can apply ownership and tint.
    @Inject(method = "addPairing", at = @At("TAIL"))
    private void sendAppearance(ServerPlayer player, CallbackInfo ci) {
        if (CompanionBrain.isSoul(entity)) SoulNetwork.ghost(player, entity);
    }
}
