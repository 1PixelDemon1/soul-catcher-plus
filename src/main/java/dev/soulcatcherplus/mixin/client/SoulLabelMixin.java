// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(net.minecraft.client.renderer.entity.EntityRenderer.class)
abstract class SoulLabelMixin {
    @Inject(method = "renderNameTag", at = @At("HEAD"), cancellable = true)
    private void hideLabel(net.minecraft.world.entity.Entity entity, net.minecraft.network.chat.Component label,
            com.mojang.blaze3d.vertex.PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers, int light, CallbackInfo ci) {
        if (dev.soulcatcherplus.companion.CompanionBrain.isSoul(entity)) ci.cancel();
    }
}
