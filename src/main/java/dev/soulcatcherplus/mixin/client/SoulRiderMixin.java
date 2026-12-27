// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import dev.soulcatcherplus.client.SoulWyrmRenderer;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import com.mojang.blaze3d.vertex.PoseStack;

@Mixin(net.minecraft.client.renderer.entity.player.PlayerRenderer.class)
abstract class SoulRiderMixin {
    @Inject(method = "render(Lnet/minecraft/client/player/AbstractClientPlayer;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V", at = @At("HEAD"))
    private void place(AbstractClientPlayer player, float yaw, float tick, PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo ci) {
        SoulWyrmRenderer.placeRider(player, tick, pose);
    }
    @Inject(method = "render(Lnet/minecraft/client/player/AbstractClientPlayer;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V", at = @At("RETURN"))
    private void restore(AbstractClientPlayer player, float yaw, float tick, PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo ci) {
        SoulWyrmRenderer.restoreRiderTransform(player, pose);
    }
}
