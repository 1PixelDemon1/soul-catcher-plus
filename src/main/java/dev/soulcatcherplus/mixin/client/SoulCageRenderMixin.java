// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.renderer.block.model.ItemTransforms.TransformType;
import net.minecraft.world.item.ItemStack;
import dev.soulcatcherplus.client.SoulCageItemRenderer;

@Mixin(ItemRenderer.class)
abstract class SoulCageRenderMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void renderCage(ItemStack stack, TransformType transform, boolean leftHand, PoseStack pose,
            MultiBufferSource buffers, int light, int overlay, BakedModel model, CallbackInfo ci) {
        if (!(stack.getItem() instanceof dev.soulcatcherplus.item.SoulCage)
                || stack.is(dev.soulcatcherplus.SoulCatcherPlus.DEBUG_SOUL_CAGE.get())) return;
        pose.pushPose();
        switch (transform) {
            case FIRST_PERSON_LEFT_HAND:
            case FIRST_PERSON_RIGHT_HAND:
                pose.translate(leftHand ? -.28 : .28, .4, -.15);
                pose.mulPose(Vector3f.YP.rotationDegrees(leftHand ? -30 : 30));
                pose.scale(.5f, .5f, .5f);
                break;
            case THIRD_PERSON_LEFT_HAND:
            case THIRD_PERSON_RIGHT_HAND:
                // HeldItemLayer rotates item space across the arm; keep the cage hanging below its grip.
                // Keep the handle at the lower edge of the fist, rather than inside the palm.
                pose.translate(0, -.125, 0);
                pose.mulPose(Vector3f.XP.rotationDegrees(90));
                pose.scale(.55f, .55f, .55f);
                break;
            default:
                pose.popPose();
                return;
        }
        pose.translate(-.5, -.5, -.5);
        SoulCageItemRenderer.getInstance().renderByItem(stack, transform, pose, buffers, light, overlay);
        pose.popPose();
        ci.cancel();
    }
}
