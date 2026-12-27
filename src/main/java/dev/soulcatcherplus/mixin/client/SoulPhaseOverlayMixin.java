// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin.client;

import dev.soulcatcherplus.entity.SoulWyrmEntity;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelExtractor.class)
abstract class SoulPhaseOverlayMixin {
    @Inject(method = "extractPlayerState", at = @At("TAIL"))
    private void clearBlockOverlay(Camera camera, DeltaTracker time, float partialTick, PlayerRenderState state, CallbackInfo ci) {
        var player = Minecraft.getInstance().player;
        if (player != null && player.getVehicle() instanceof SoulWyrmEntity wyrm && wyrm.isPhasing()) {
            state.blockOverlay = null;
        }
    }
}
