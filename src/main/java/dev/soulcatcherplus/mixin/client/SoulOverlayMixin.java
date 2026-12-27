// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import dev.soulcatcherplus.entity.SoulWyrmEntity;

@Mixin(net.minecraft.client.renderer.ScreenEffectRenderer.class)
abstract class SoulOverlayMixin {
    @Inject(method = "getViewBlockingState", at = @At("HEAD"), cancellable = true)
    private static void phaseVision(Player player, CallbackInfoReturnable<BlockState> ci) {
        if (player.getVehicle() instanceof SoulWyrmEntity wyrm && wyrm.isPhasing()) ci.setReturnValue(null);
    }
}
