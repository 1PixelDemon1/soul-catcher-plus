// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.renderer.block.model.ItemTransforms.TransformType;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import com.llamalad7.mixinextras.sugar.Local;

@Mixin(ItemRenderer.class)
abstract class SoulScytheRenderMixin {
    @ModifyVariable(method = "render", at = @At("HEAD"), argsOnly = true)
    private BakedModel handModel(BakedModel model, @Local(argsOnly = true) ItemStack stack,
            @Local(argsOnly = true) TransformType display) {
        if (!(stack.getItem() instanceof dev.soulcatcherplus.item.SoulScythe)) return model;
        return switch (display) {
            case FIRST_PERSON_LEFT_HAND, FIRST_PERSON_RIGHT_HAND, THIRD_PERSON_LEFT_HAND, THIRD_PERSON_RIGHT_HAND -> {
                var id = net.minecraft.core.Registry.ITEM.getKey(stack.getItem());
                yield net.fabricmc.fabric.api.client.model.BakedModelManagerHelper.getModel(net.minecraft.client.Minecraft.getInstance().getModelManager(),
                    new net.minecraft.resources.ResourceLocation(id.getNamespace(), "item/" + id.getPath() + "_hand"));
            }
            default -> model;
        };
    }
}
