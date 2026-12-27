// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import dev.soulcatcherplus.enchantment.SoulEnchantments;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

@Mixin(EnchantmentHelper.class)
abstract class SoulEnchantingMixin {
    @ModifyExpressionValue(method = "getAvailableEnchantmentResults", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/item/enchantment/EnchantmentCategory;canEnchant(Lnet/minecraft/world/item/Item;)Z"))
    private static boolean soulItems(boolean original, @Local Enchantment enchantment,
            @Local(argsOnly = true) net.minecraft.world.item.ItemStack stack) {
        if (enchantment == SoulEnchantments.SOUL_HARVESTER.get() || enchantment == SoulEnchantments.SOUL_CAPACITY.get())
            return enchantment.canEnchant(stack);
        return original;
    }
}
