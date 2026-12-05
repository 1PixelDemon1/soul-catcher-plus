// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.item;

import dev.soulcatcherplus.SoulCatcherPlus;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.SmithingTransformRecipe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

/** The result is a single copy of the input, including its Forge capabilities. */
public final class SoulConduitRecipe extends SmithingTransformRecipe {
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
        DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, SoulCatcherPlus.ID);
    private static final RegistryObject<RecipeSerializer<SoulConduitRecipe>> SERIALIZER =
        SERIALIZERS.register("apply_soul_medium", () -> new RecipeSerializer<SoulConduitRecipe>() {
            @Override public SoulConduitRecipe fromJson(ResourceLocation id, com.google.gson.JsonObject json) {
                return new SoulConduitRecipe(id);
            }
            @Override public SoulConduitRecipe fromNetwork(ResourceLocation id, net.minecraft.network.FriendlyByteBuf buffer) {
                return new SoulConduitRecipe(id);
            }
            @Override public void toNetwork(net.minecraft.network.FriendlyByteBuf buffer, SoulConduitRecipe recipe) {}
        });

    private SoulConduitRecipe(ResourceLocation id) {
        super(id, Ingredient.EMPTY, Ingredient.EMPTY, Ingredient.of(SoulCatcherPlus.SOUL_CONDUIT.get()), ItemStack.EMPTY);
    }

    @Override public boolean matches(Container inventory, Level world) {
        return isTemplateIngredient(inventory.getItem(0)) && isBaseIngredient(inventory.getItem(1))
            && isAdditionIngredient(inventory.getItem(2));
    }

    @Override public boolean isBaseIngredient(ItemStack stack) {
        return !stack.isEmpty() && !SoulMedium.worksWith(stack);
    }

    @Override public ItemStack assemble(Container inventory, net.minecraft.core.RegistryAccess registries) {
        ItemStack result = inventory.getItem(1).copy();
        if (result.isEmpty()) return ItemStack.EMPTY;
        result.setCount(1);
        SoulMedium.apply(result);
        return result;
    }

    @Override public boolean isIncomplete() { return false; }
    @Override public boolean isSpecial() { return true; }
    @Override public RecipeSerializer<?> getSerializer() { return SERIALIZER.get(); }
}
